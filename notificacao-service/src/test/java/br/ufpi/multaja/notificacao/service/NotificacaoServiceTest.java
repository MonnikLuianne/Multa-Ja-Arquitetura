package br.ufpi.multaja.notificacao.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.ufpi.multaja.notificacao.client.ContestacaoClient;
import br.ufpi.multaja.notificacao.dto.ContestacaoResumo;
import br.ufpi.multaja.notificacao.dto.NotificacaoRequest;
import br.ufpi.multaja.notificacao.exception.AcessoNegadoException;
import br.ufpi.multaja.notificacao.exception.ConflitoException;
import br.ufpi.multaja.notificacao.exception.ContestacaoIndisponivelException;
import br.ufpi.multaja.notificacao.exception.RegraNegocioException;
import br.ufpi.multaja.notificacao.model.Notificacao;
import br.ufpi.multaja.notificacao.model.StatusNotificacao;
import br.ufpi.multaja.notificacao.model.TipoInfracao;
import br.ufpi.multaja.notificacao.model.Unidade;
import br.ufpi.multaja.notificacao.repository.NotificacaoRepository;
import br.ufpi.multaja.notificacao.repository.UnidadeRepository;
import br.ufpi.multaja.notificacao.security.Perfil;
import br.ufpi.multaja.notificacao.security.UsuarioLogado;

@ExtendWith(MockitoExtension.class)
class NotificacaoServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 6, 15, 0);

    private static final UsuarioLogado ADMIN = new UsuarioLogado(1L, Perfil.ADMIN);
    private static final UsuarioLogado ANA = new UsuarioLogado(2L, Perfil.PROPRIETARIO);
    private static final UsuarioLogado BRUNO = new UsuarioLogado(3L, Perfil.PROPRIETARIO);

    @Mock
    NotificacaoRepository notificacaoRepository;
    @Mock
    UnidadeRepository unidadeRepository;
    @Mock
    ContestacaoClient contestacaoClient;

    NotificacaoService service;
    Unidade unidadeDaAna = new Unidade(1L, "A", "101", 2L);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        service = new NotificacaoService(notificacaoRepository, unidadeRepository, contestacaoClient, clock);
    }

    private Notificacao notificacao(StatusNotificacao status) {
        Notificacao n = new Notificacao(unidadeDaAna, TipoInfracao.BARULHO, "Som alto",
                AGORA.toLocalDate(), AGORA.minusDays(1));
        n.alterarStatus(status);
        return n;
    }

    @Test
    void proprietarioNaoRegistraNotificacao() {
        var req = new NotificacaoRequest(1L, TipoInfracao.BARULHO, "x", AGORA.toLocalDate());
        assertThatThrownBy(() -> service.registrar(ANA, req)).isInstanceOf(AcessoNegadoException.class);
        verify(notificacaoRepository, never()).save(any());
    }

    @Test
    void naoRegistraComDataNoFuturo() {
        when(unidadeRepository.findById(1L)).thenReturn(Optional.of(unidadeDaAna));
        var req = new NotificacaoRequest(1L, TipoInfracao.BARULHO, "x", LocalDate.of(2026, 12, 7));
        assertThatThrownBy(() -> service.registrar(ADMIN, req)).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void naoRegistraParaUnidadeInexistente() {
        when(unidadeRepository.findById(99L)).thenReturn(Optional.empty());
        var req = new NotificacaoRequest(99L, TipoInfracao.BARULHO, "x", AGORA.toLocalDate());
        assertThatThrownBy(() -> service.registrar(ADMIN, req)).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void registraPendenteComDataDeRegistroAtual() {
        when(unidadeRepository.findById(1L)).thenReturn(Optional.of(unidadeDaAna));
        when(notificacaoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var resp = service.registrar(ADMIN,
                new NotificacaoRequest(1L, TipoInfracao.LIXO, "  Lixo no corredor  ", AGORA.toLocalDate()));

        assertThat(resp.status()).isEqualTo(StatusNotificacao.PENDENTE);
        assertThat(resp.descricao()).isEqualTo("Lixo no corredor");
        assertThat(resp.dataRegistro()).isEqualTo(AGORA);
        assertThat(resp.prazoContestacao()).isEqualTo(AGORA.plusDays(5));
        assertThat(resp.contestavel()).isTrue();
    }

    @Test
    void proprietarioNaoFiltraPorUnidadeDeOutro() {
        when(unidadeRepository.findById(1L)).thenReturn(Optional.of(unidadeDaAna));
        assertThatThrownBy(() -> service.listar(BRUNO, 1L, null)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void listagemDoProprietarioSempreFiltraPeloProprioId() {
        service.listar(ANA, null, StatusNotificacao.PENDENTE);
        verify(notificacaoRepository).buscar(null, StatusNotificacao.PENDENTE, 2L);
    }

    @Test
    void listagemDoAdminNaoFiltraPorProprietario() {
        service.listar(ADMIN, 1L, null);
        verify(notificacaoRepository).buscar(1L, null, null);
    }

    @Test
    void proprietarioNaoVeDetalheDeNotificacaoDeOutro() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(StatusNotificacao.PENDENTE)));
        assertThatThrownBy(() -> service.detalhar(BRUNO, 10L)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void detalheDePendenteNaoConsultaContestacoes() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(StatusNotificacao.PENDENTE)));
        var resp = service.detalhar(ANA, 10L);
        assertThat(resp.contestacao()).isNull();
        assertThat(resp.contestacaoIndisponivel()).isFalse();
        verify(contestacaoClient, never()).buscarPorNotificacao(any());
    }

    @Test
    void detalheTrazAContestacao() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(StatusNotificacao.CONTESTADA)));
        var contestacao = new ContestacaoResumo(5L, 10L, "Não fui eu", "AGUARDANDO_ANALISE", AGORA, null, null);
        when(contestacaoClient.buscarPorNotificacao(10L)).thenReturn(contestacao);

        var resp = service.detalhar(ADMIN, 10L);

        assertThat(resp.contestacao()).isEqualTo(contestacao);
        assertThat(resp.contestacaoIndisponivel()).isFalse();
    }

    @Test
    void detalheAbreMesmoComContestacoesForaDoAr() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(StatusNotificacao.CONTESTADA)));
        when(contestacaoClient.buscarPorNotificacao(10L))
                .thenThrow(new ContestacaoIndisponivelException(new RuntimeException("timeout")));

        var resp = service.detalhar(ADMIN, 10L);

        assertThat(resp.notificacao().id()).isNull();
        assertThat(resp.notificacao().status()).isEqualTo(StatusNotificacao.CONTESTADA);
        assertThat(resp.contestacaoIndisponivel()).isTrue();
    }

    @Test
    void mudarParaOMesmoStatusEIdempotente() {
        Notificacao n = notificacao(StatusNotificacao.CONTESTADA);
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(n));

        var resp = service.atualizarStatus(10L, StatusNotificacao.CONTESTADA);

        assertThat(resp.status()).isEqualTo(StatusNotificacao.CONTESTADA);
        verify(notificacaoRepository, never()).saveAndFlush(any());
    }

    @Test
    void transicaoInvalidaDaConflito() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(StatusNotificacao.ENCERRADA)));
        assertThatThrownBy(() -> service.atualizarStatus(10L, StatusNotificacao.CONTESTADA))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void contestarMudaParaContestada() {
        Notificacao n = notificacao(StatusNotificacao.PENDENTE);
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(n));

        var resp = service.atualizarStatus(10L, StatusNotificacao.CONTESTADA);

        assertThat(resp.status()).isEqualTo(StatusNotificacao.CONTESTADA);
        verify(notificacaoRepository).saveAndFlush(n);
    }

    @Test
    void rotaInternaInformaDonoEPrazo() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(StatusNotificacao.PENDENTE)));

        var resp = service.buscarInterna(10L);

        assertThat(resp.proprietarioId()).isEqualTo(2L);
        assertThat(resp.unidadeId()).isEqualTo(1L);
        assertThat(resp.prazoContestacao()).isEqualTo(AGORA.minusDays(1).plusDays(5));
        assertThat(resp.dentroDoPrazo()).isTrue();
    }
}
