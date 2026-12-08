package br.ufpi.multaja.contestacao.client;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.ufpi.multaja.contestacao.dto.AtualizarStatusNotificacaoRequest;
import br.ufpi.multaja.contestacao.dto.StatusNotificacao;
import br.ufpi.multaja.contestacao.exception.ConflitoException;
import br.ufpi.multaja.contestacao.exception.RecursoNaoEncontradoException;
import br.ufpi.multaja.contestacao.exception.ServicoIndisponivelException;
import feign.FeignException;
import feign.Request;
import feign.Response;

/** Tradução das falhas da chamada Feign feita pelo fallback do Circuit Breaker. */
class NotificacaoClientFallbackFactoryTest {

    private final NotificacaoClientFallbackFactory factory = new NotificacaoClientFallbackFactory(new ObjectMapper());

    private static FeignException respostaHttp(int status, String corpo) {
        Request request = Request.create(Request.HttpMethod.PUT, "http://notificacao-service/internal/notificacoes/1/status",
                Map.of(), null, StandardCharsets.UTF_8, null);
        Response response = Response.builder()
                .status(status)
                .reason("erro")
                .request(request)
                .headers(Map.of())
                .body(corpo, StandardCharsets.UTF_8)
                .build();
        return FeignException.errorStatus("NotificacaoClient#atualizarStatus", response);
    }

    @Test
    void notFoundViraNaoEncontrado() {
        NotificacaoClient fallback = factory.create(respostaHttp(404, ""));
        assertThatThrownBy(() -> fallback.buscar(1L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("Notificação 1");
    }

    @Test
    void conflictViraConflitoComAMensagemDoOutroServico() {
        NotificacaoClient fallback = factory.create(
                respostaHttp(409, "{\"status\":409,\"mensagem\":\"Não é possível mudar a notificação de ENCERRADA para CONTESTADA.\"}"));
        assertThatThrownBy(() -> fallback.atualizarStatus(1L, new AtualizarStatusNotificacaoRequest(StatusNotificacao.CONTESTADA)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Não é possível mudar a notificação de ENCERRADA para CONTESTADA.");
    }

    @Test
    void erroDoServidorViraIndisponivel() {
        NotificacaoClient fallback = factory.create(respostaHttp(503, ""));
        assertThatThrownBy(() -> fallback.buscar(1L)).isInstanceOf(ServicoIndisponivelException.class);
    }

    @Test
    void timeoutOuCircuitoAbertoViraIndisponivel() {
        NotificacaoClient fallback = factory.create(new TimeoutException("3s"));
        assertThatThrownBy(() -> fallback.buscar(1L))
                .isInstanceOf(ServicoIndisponivelException.class)
                .hasMessage(NotificacaoClientFallbackFactory.MENSAGEM_INDISPONIVEL);
    }
}
