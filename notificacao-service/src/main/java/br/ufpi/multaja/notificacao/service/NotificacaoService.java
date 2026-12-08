package br.ufpi.multaja.notificacao.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.ufpi.multaja.notificacao.client.ContestacaoClient;
import br.ufpi.multaja.notificacao.dto.ContestacaoResumo;
import br.ufpi.multaja.notificacao.dto.NotificacaoDetalheResponse;
import br.ufpi.multaja.notificacao.dto.NotificacaoInternaResponse;
import br.ufpi.multaja.notificacao.dto.NotificacaoRequest;
import br.ufpi.multaja.notificacao.dto.NotificacaoResponse;
import br.ufpi.multaja.notificacao.dto.TipoInfracaoResponse;
import br.ufpi.multaja.notificacao.exception.AcessoNegadoException;
import br.ufpi.multaja.notificacao.exception.ConflitoException;
import br.ufpi.multaja.notificacao.exception.ContestacaoIndisponivelException;
import br.ufpi.multaja.notificacao.exception.RecursoNaoEncontradoException;
import br.ufpi.multaja.notificacao.exception.RegraNegocioException;
import br.ufpi.multaja.notificacao.model.Notificacao;
import br.ufpi.multaja.notificacao.model.StatusNotificacao;
import br.ufpi.multaja.notificacao.model.TipoInfracao;
import br.ufpi.multaja.notificacao.model.Unidade;
import br.ufpi.multaja.notificacao.repository.NotificacaoRepository;
import br.ufpi.multaja.notificacao.repository.UnidadeRepository;
import br.ufpi.multaja.notificacao.security.UsuarioLogado;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final UnidadeRepository unidadeRepository;
    private final ContestacaoClient contestacaoClient;
    private final Clock clock;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, UnidadeRepository unidadeRepository,
                              ContestacaoClient contestacaoClient, Clock clock) {
        this.notificacaoRepository = notificacaoRepository;
        this.unidadeRepository = unidadeRepository;
        this.contestacaoClient = contestacaoClient;
        this.clock = clock;
    }

    /** RF-A02: só o administrador registra. A notificação nasce PENDENTE. */
    @Transactional
    public NotificacaoResponse registrar(UsuarioLogado usuario, NotificacaoRequest req) {
        if (!usuario.isAdmin()) {
            throw new AcessoNegadoException("Apenas o administrador pode registrar notificações.");
        }
        Unidade unidade = unidadeRepository.findById(req.unidadeId())
                .orElseThrow(() -> new RegraNegocioException("Unidade " + req.unidadeId() + " não existe."));
        LocalDateTime agora = LocalDateTime.now(clock);
        if (req.dataInfracao().isAfter(agora.toLocalDate())) {
            throw new RegraNegocioException("A data da infração não pode estar no futuro.");
        }
        Notificacao nova = new Notificacao(unidade, req.tipoInfracao(), req.descricao().trim(),
                req.dataInfracao(), agora);
        return NotificacaoResponse.de(notificacaoRepository.save(nova), agora);
    }

    /**
     * RF-A03 e RF-P02: filtros opcionais por unidade e status. Para o proprietário o filtro
     * pelo próprio id é sempre aplicado aqui no servidor.
     */
    @Transactional(readOnly = true)
    public List<NotificacaoResponse> listar(UsuarioLogado usuario, Long unidadeId, StatusNotificacao status) {
        Long proprietarioId = null;
        if (!usuario.isAdmin()) {
            proprietarioId = usuario.id();
            if (unidadeId != null) {
                Unidade unidade = unidadeRepository.findById(unidadeId)
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade " + unidadeId + " não encontrada."));
                if (!unidade.getProprietarioId().equals(proprietarioId)) {
                    throw new AcessoNegadoException("Você não tem acesso a esta unidade.");
                }
            }
        }
        LocalDateTime agora = LocalDateTime.now(clock);
        return notificacaoRepository.buscar(unidadeId, status, proprietarioId).stream()
                .map(n -> NotificacaoResponse.de(n, agora))
                .toList();
    }

    /**
     * RF-A04 e RF-P04: detalhe com a contestação. Não é transacional de propósito: a chamada
     * HTTP ao contestacao-service não deve segurar uma conexão do banco aberta.
     */
    public NotificacaoDetalheResponse detalhar(UsuarioLogado usuario, Long id) {
        Notificacao n = buscarOuFalhar(id);
        if (!usuario.isAdmin() && !n.pertenceA(usuario.id())) {
            throw new AcessoNegadoException("Você não tem acesso a esta notificação.");
        }
        NotificacaoResponse dados = NotificacaoResponse.de(n, LocalDateTime.now(clock));

        // Notificação PENDENTE ainda não foi contestada: não precisa consultar o outro serviço.
        if (n.getStatus() == StatusNotificacao.PENDENTE) {
            return new NotificacaoDetalheResponse(dados, null, false);
        }
        try {
            ContestacaoResumo contestacao = contestacaoClient.buscarPorNotificacao(id);
            // Com dismiss404, o Feign converte o corpo de erro do 404 em um ContestacaoResumo
            // sem id (status "404"). Isso significa "não há contestação", então vira null.
            if (contestacao != null && contestacao.id() == null) {
                contestacao = null;
            }
            return new NotificacaoDetalheResponse(dados, contestacao, false);
        } catch (ContestacaoIndisponivelException e) {
            return new NotificacaoDetalheResponse(dados, null, true);
        }
    }

    public List<TipoInfracaoResponse> tiposInfracao() {
        return Arrays.stream(TipoInfracao.values()).map(TipoInfracaoResponse::de).toList();
    }

    // ----- rotas internas (usadas pelo contestacao-service) -----

    @Transactional(readOnly = true)
    public NotificacaoInternaResponse buscarInterna(Long id) {
        return NotificacaoInternaResponse.de(buscarOuFalhar(id), LocalDateTime.now(clock));
    }

    /**
     * Muda o status. É idempotente: pedir o status que a notificação já tem devolve 200 sem
     * alterar nada, então o contestacao-service pode repetir a chamada depois de um timeout.
     * Transição fora do ciclo de vida responde 409.
     */
    @Transactional
    public NotificacaoInternaResponse atualizarStatus(Long id, StatusNotificacao novoStatus) {
        Notificacao n = buscarOuFalhar(id);
        if (n.getStatus() != novoStatus) {
            if (!n.getStatus().podeIrPara(novoStatus)) {
                throw new ConflitoException("Não é possível mudar a notificação de "
                        + n.getStatus() + " para " + novoStatus + ".");
            }
            n.alterarStatus(novoStatus);
            notificacaoRepository.saveAndFlush(n);
        }
        return NotificacaoInternaResponse.de(n, LocalDateTime.now(clock));
    }

    private Notificacao buscarOuFalhar(Long id) {
        return notificacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Notificação " + id + " não encontrada."));
    }
}
