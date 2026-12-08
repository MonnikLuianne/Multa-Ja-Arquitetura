package br.ufpi.multaja.contestacao.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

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
import br.ufpi.multaja.contestacao.exception.ServicoIndisponivelException;
import br.ufpi.multaja.contestacao.model.Contestacao;
import br.ufpi.multaja.contestacao.model.DecisaoContestacao;
import br.ufpi.multaja.contestacao.model.StatusContestacao;
import br.ufpi.multaja.contestacao.repository.ContestacaoRepository;
import br.ufpi.multaja.contestacao.security.Perfil;
import br.ufpi.multaja.contestacao.security.UsuarioLogado;

/** Regras de negócio do contestacao-service, sem banco e sem rede (tudo simulado com Mockito). */
@ExtendWith(MockitoExtension.class)
class ContestacaoServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 8, 10, 0);

    private static final UsuarioLogado ADMIN = new UsuarioLogado(1L, Perfil.ADMIN);
    private static final UsuarioLogado ANA = new UsuarioLogado(2L, Perfil.PROPRIETARIO);
    private static final UsuarioLogado BRUNO = new UsuarioLogado(3L, Perfil.PROPRIETARIO);

    private static final long NOTIFICACAO_ID = 10L;

    @Mock
    ContestacaoRepository repository;
    @Mock
    NotificacaoClient notificacaoClient;

    ContestacaoService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        service = new ContestacaoService(repository, notificacaoClient, mock(PlatformTransactionManager.class), clock);
    }

    /** Notificação da Ana (id 2), registrada há 2 dias. */
    private NotificacaoInterna notificacaoDaAna(StatusNotificacao status, boolean dentroDoPrazo) {
        LocalDateTime registro = AGORA.minusDays(2);
        return new NotificacaoInterna(NOTIFICACAO_ID, 1L, 2L, status, registro, registro.plusDays(5), dentroDoPrazo);
    }

    private ContestacaoRequest pedido() {
        return new ContestacaoRequest(NOTIFICACAO_ID, "  Não fui eu, estava viajando.  ");
    }

    private Contestacao aguardando() {
        return new Contestacao(NOTIFICACAO_ID, 2L, "Não fui eu", AGORA.minusDays(1));
    }

    // ---------- RF-P03: contestar ----------

    @Test
    void contestaNotificacaoPendenteDentroDoPrazo() {
        when(notificacaoClient.buscar(NOTIFICACAO_ID)).thenReturn(notificacaoDaAna(StatusNotificacao.PENDENTE, true));
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        ContestacaoResponse resp = service.contestar(ANA, pedido());

        assertThat(resp.status()).isEqualTo(StatusContestacao.AGUARDANDO_ANALISE);
        assertThat(resp.texto()).isEqualTo("Não fui eu, estava viajando.");
        assertThat(resp.dataContestacao()).isEqualTo(AGORA);
        verify(notificacaoClient).atualizarStatus(NOTIFICACAO_ID,
                new AtualizarStatusNotificacaoRequest(StatusNotificacao.CONTESTADA));
    }

    @Test
    void administradorNaoContesta() {
        assertThatThrownBy(() -> service.contestar(ADMIN, pedido())).isInstanceOf(AcessoNegadoException.class);
        verify(notificacaoClient, never()).buscar(anyLong());
    }

    @Test
    void validacaoA_soODonoContesta() {
        when(notificacaoClient.buscar(NOTIFICACAO_ID)).thenReturn(notificacaoDaAna(StatusNotificacao.PENDENTE, true));

        assertThatThrownBy(() -> service.contestar(BRUNO, pedido())).isInstanceOf(AcessoNegadoException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void validacaoB_soNotificacaoPendente() {
        when(notificacaoClient.buscar(NOTIFICACAO_ID)).thenReturn(notificacaoDaAna(StatusNotificacao.ENCERRADA, true));

        assertThatThrownBy(() -> service.contestar(ANA, pedido()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("Pendente");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void validacaoC_prazoDeCincoDiasVencido() {
        when(notificacaoClient.buscar(NOTIFICACAO_ID)).thenReturn(notificacaoDaAna(StatusNotificacao.PENDENTE, false));

        assertThatThrownBy(() -> service.contestar(ANA, pedido()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("prazo")
                .hasMessageContaining("11/12/2026 às 10:00");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void validacaoD_umaContestacaoPorNotificacao() {
        when(notificacaoClient.buscar(NOTIFICACAO_ID)).thenReturn(notificacaoDaAna(StatusNotificacao.PENDENTE, true));
        when(repository.existsByNotificacaoId(NOTIFICACAO_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.contestar(ANA, pedido())).isInstanceOf(ConflitoException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void notificacaoServiceForaDoArNaConsultaNaoGravaNada() {
        when(notificacaoClient.buscar(NOTIFICACAO_ID))
                .thenThrow(new ServicoIndisponivelException("fora do ar", null));

        assertThatThrownBy(() -> service.contestar(ANA, pedido())).isInstanceOf(ServicoIndisponivelException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void falhaAoMudarStatusPropagaAExcecao() {
        when(notificacaoClient.buscar(NOTIFICACAO_ID)).thenReturn(notificacaoDaAna(StatusNotificacao.PENDENTE, true));
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(notificacaoClient.atualizarStatus(eq(NOTIFICACAO_ID), any()))
                .thenThrow(new ServicoIndisponivelException("fora do ar", null));

        // A exceção sai da transação, que é desfeita (o teste de integração confere o banco).
        assertThatThrownBy(() -> service.contestar(ANA, pedido())).isInstanceOf(ServicoIndisponivelException.class);
    }

    // ---------- RF-A05: responder ----------

    @Test
    void aceitarSemJustificativaEncerraANotificacao() {
        when(repository.findById(5L)).thenReturn(Optional.of(aguardando()));

        ContestacaoResponse resp = service.responder(ADMIN, 5L, new RespostaRequest(DecisaoContestacao.ACEITAR, "  "));

        assertThat(resp.status()).isEqualTo(StatusContestacao.ACEITA);
        assertThat(resp.justificativa()).isNull();
        assertThat(resp.dataResposta()).isEqualTo(AGORA);
        verify(notificacaoClient).atualizarStatus(NOTIFICACAO_ID,
                new AtualizarStatusNotificacaoRequest(StatusNotificacao.ENCERRADA));
    }

    @Test
    void rejeitarComJustificativaEncerraANotificacao() {
        when(repository.findById(5L)).thenReturn(Optional.of(aguardando()));

        ContestacaoResponse resp = service.responder(ADMIN, 5L,
                new RespostaRequest(DecisaoContestacao.REJEITAR, " Há gravação da portaria. "));

        assertThat(resp.status()).isEqualTo(StatusContestacao.REJEITADA);
        assertThat(resp.justificativa()).isEqualTo("Há gravação da portaria.");
        verify(notificacaoClient).atualizarStatus(NOTIFICACAO_ID,
                new AtualizarStatusNotificacaoRequest(StatusNotificacao.ENCERRADA));
    }

    @Test
    void rejeitarExigeJustificativa() {
        when(repository.findById(5L)).thenReturn(Optional.of(aguardando()));

        assertThatThrownBy(() -> service.responder(ADMIN, 5L, new RespostaRequest(DecisaoContestacao.REJEITAR, " ")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("justificativa");
        verify(notificacaoClient, never()).atualizarStatus(anyLong(), any());
    }

    @Test
    void proprietarioNaoResponde() {
        assertThatThrownBy(() -> service.responder(ANA, 5L, new RespostaRequest(DecisaoContestacao.ACEITAR, null)))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void naoRespondeDuasVezes() {
        Contestacao respondida = aguardando();
        respondida.responder(DecisaoContestacao.ACEITAR, null, 1L, AGORA);
        when(repository.findById(5L)).thenReturn(Optional.of(respondida));

        assertThatThrownBy(() -> service.responder(ADMIN, 5L, new RespostaRequest(DecisaoContestacao.REJEITAR, "x")))
                .isInstanceOf(ConflitoException.class);
        verify(notificacaoClient, never()).atualizarStatus(anyLong(), any());
    }

    @Test
    void responderContestacaoInexistenteResponde404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.responder(ADMIN, 99L, new RespostaRequest(DecisaoContestacao.ACEITAR, null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    // ---------- consulta ----------

    @Test
    void outroProprietarioNaoVeAContestacao() {
        when(repository.findById(5L)).thenReturn(Optional.of(aguardando()));

        assertThatThrownBy(() -> service.buscar(BRUNO, 5L)).isInstanceOf(AcessoNegadoException.class);
        assertThat(service.buscar(ANA, 5L).notificacaoId()).isEqualTo(NOTIFICACAO_ID);
        assertThat(service.buscar(ADMIN, 5L).notificacaoId()).isEqualTo(NOTIFICACAO_ID);
    }
}
