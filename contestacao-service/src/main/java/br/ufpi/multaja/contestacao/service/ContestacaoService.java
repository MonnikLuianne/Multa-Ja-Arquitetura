package br.ufpi.multaja.contestacao.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.ufpi.multaja.contestacao.client.NotificacaoClient;
import br.ufpi.multaja.contestacao.dto.AtualizarStatusNotificacaoRequest;
import br.ufpi.multaja.contestacao.dto.ContestacaoRequest;
import br.ufpi.multaja.contestacao.dto.ContestacaoResponse;
import br.ufpi.multaja.contestacao.dto.NotificacaoInterna;
import br.ufpi.multaja.contestacao.dto.RespostaRequest;
import br.ufpi.multaja.contestacao.dto.StatusNotificacao;
import br.ufpi.multaja.contestacao.exception.AcessoNegadoException;
import br.ufpi.multaja.contestacao.exception.ConflitoException;
import br.ufpi.multaja.contestacao.exception.RecursoNaoEncontradoException;
import br.ufpi.multaja.contestacao.exception.RegraNegocioException;
import br.ufpi.multaja.contestacao.model.Contestacao;
import br.ufpi.multaja.contestacao.model.DecisaoContestacao;
import br.ufpi.multaja.contestacao.repository.ContestacaoRepository;
import br.ufpi.multaja.contestacao.security.UsuarioLogado;

@Service
public class ContestacaoService {

    private static final Logger log = LoggerFactory.getLogger(ContestacaoService.class);
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final ContestacaoRepository repository;
    private final NotificacaoClient notificacaoClient;
    private final TransactionTemplate transacao;
    private final Clock clock;

    public ContestacaoService(ContestacaoRepository repository, NotificacaoClient notificacaoClient,
                              PlatformTransactionManager transactionManager, Clock clock) {
        this.repository = repository;
        this.notificacaoClient = notificacaoClient;
        this.transacao = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    /**
     * RF-P03: o proprietário contesta uma notificação. Segue o fluxo do documento de arquitetura:
     * <ol>
     *   <li>consulta a notificação no notificacao-service (dono, status e prazo);</li>
     *   <li>confere, nesta ordem: dono, status Pendente, prazo de 5 dias corridos e contestação única;</li>
     *   <li>grava a contestação como Aguardando análise;</li>
     *   <li>muda a notificação para Contestada. Se essa chamada falhar, a gravação é desfeita
     *       e o usuário recebe 503: não fica contestação "órfã".</li>
     * </ol>
     * A transação só abre no passo 3, para a consulta HTTP do passo 1 não segurar uma conexão
     * do banco.
     */
    public ContestacaoResponse contestar(UsuarioLogado usuario, ContestacaoRequest req) {
        if (!usuario.isProprietario()) {
            throw new AcessoNegadoException("Apenas o proprietário da unidade pode contestar uma notificação.");
        }
        Long notificacaoId = req.notificacaoId();
        NotificacaoInterna notificacao = notificacaoClient.buscar(notificacaoId);

        // Validações, na ordem: (a) é o dono, (b) está Pendente, (c) está dentro do prazo,
        // (d) não existe outra contestação.
        if (!usuario.id().equals(notificacao.proprietarioId())) {
            throw new AcessoNegadoException("Você só pode contestar notificações das suas unidades.");
        }
        if (notificacao.status() != StatusNotificacao.PENDENTE) {
            throw new ConflitoException("Só é possível contestar notificações com status Pendente.");
        }
        if (!notificacao.dentroDoPrazo()) {
            throw new RegraNegocioException("O prazo para contestar esta notificação terminou em "
                    + formatar(notificacao.prazoContestacao()) + ".");
        }
        if (repository.existsByNotificacaoId(notificacaoId)) {
            throw new ConflitoException("Esta notificação já foi contestada. Cada notificação admite uma única contestação.");
        }

        Contestacao nova = new Contestacao(notificacaoId, usuario.id(), req.texto().trim(), LocalDateTime.now(clock));
        return transacao.execute(status -> {
            // saveAndFlush: se outra contestação da mesma notificação entrou ao mesmo tempo, a
            // restrição única do banco falha aqui, antes de mexer no notificacao-service.
            Contestacao salva = repository.saveAndFlush(nova);
            devolverParaPendenteSeDesfeita(notificacaoId);
            atualizarStatusNotificacao(notificacaoId, StatusNotificacao.CONTESTADA);
            return ContestacaoResponse.de(salva);
        });
    }

    /**
     * RF-A05: o administrador aceita ou rejeita (com justificativa) e a notificação é encerrada.
     * Se o notificacao-service falhar, a resposta é desfeita (503) e a contestação continua
     * Aguardando análise. Como o PUT ENCERRADA é idempotente, o síndico pode tentar de novo.
     */
    @Transactional
    public ContestacaoResponse responder(UsuarioLogado usuario, Long id, RespostaRequest req) {
        if (!usuario.isAdmin()) {
            throw new AcessoNegadoException("Apenas o administrador pode responder contestações.");
        }
        Contestacao contestacao = buscarOuFalhar(id);
        if (!contestacao.isAguardandoAnalise()) {
            throw new ConflitoException("Esta contestação já foi respondida.");
        }
        String justificativa = textoOuNulo(req.justificativa());
        if (req.decisao() == DecisaoContestacao.REJEITAR && justificativa == null) {
            throw new RegraNegocioException("Informe a justificativa para rejeitar a contestação.");
        }

        contestacao.responder(req.decisao(), justificativa, usuario.id(), LocalDateTime.now(clock));
        // @Version: se outro administrador respondeu ao mesmo tempo, falha aqui com 409.
        repository.saveAndFlush(contestacao);
        atualizarStatusNotificacao(contestacao.getNotificacaoId(), StatusNotificacao.ENCERRADA);
        return ContestacaoResponse.de(contestacao);
    }

    /** RF-P04 / RF-A04: administrador ou o proprietário que contestou. */
    @Transactional(readOnly = true)
    public ContestacaoResponse buscar(UsuarioLogado usuario, Long id) {
        Contestacao contestacao = buscarOuFalhar(id);
        if (!usuario.isAdmin() && !contestacao.pertenceA(usuario.id())) {
            throw new AcessoNegadoException("Você não tem acesso a esta contestação.");
        }
        return ContestacaoResponse.de(contestacao);
    }

    /** Rota interna usada pelo notificacao-service no detalhe da notificação. */
    @Transactional(readOnly = true)
    public ContestacaoResponse buscarPorNotificacao(Long notificacaoId) {
        return repository.findByNotificacaoId(notificacaoId)
                .map(ContestacaoResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "A notificação " + notificacaoId + " não tem contestação."));
    }

    // ----- apoio -----

    private void atualizarStatusNotificacao(Long notificacaoId, StatusNotificacao status) {
        notificacaoClient.atualizarStatus(notificacaoId, new AtualizarStatusNotificacaoRequest(status));
    }

    /**
     * Compensação. Se a transação da contestação for desfeita depois de o PUT CONTESTADA ter sido
     * enviado (por exemplo, timeout com o PUT já aplicado do outro lado, ou falha no commit), a
     * notificação volta para PENDENTE. O notificacao-service aceita CONTESTADA -> PENDENTE só para
     * este caso, e PENDENTE -> PENDENTE não altera nada, então a chamada é segura mesmo quando o
     * PUT não chegou a ser aplicado.
     */
    private void devolverParaPendenteSeDesfeita(Long notificacaoId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_ROLLED_BACK) {
                    return;
                }
                try {
                    atualizarStatusNotificacao(notificacaoId, StatusNotificacao.PENDENTE);
                    log.info("Compensação: notificação {} devolvida para PENDENTE.", notificacaoId);
                } catch (RuntimeException e) {
                    log.error("Compensação da notificação {} não foi aplicada: {}", notificacaoId, e.getMessage());
                }
            }
        });
    }

    private Contestacao buscarOuFalhar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contestação " + id + " não encontrada."));
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static String formatar(LocalDateTime dataHora) {
        return dataHora == null ? "data desconhecida" : dataHora.format(DATA_HORA);
    }
}
