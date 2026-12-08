package br.ufpi.multaja.contestacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import br.ufpi.multaja.contestacao.repository.ContestacaoRepository;

/**
 * Aqui o cliente Feign é o de verdade, e o notificacao-service não existe: a chamada falha,
 * o fallback do Circuit Breaker entra em ação e a resposta é 503 imediata (fail-fast).
 */
@SpringBootTest
@AutoConfigureMockMvc
class CircuitBreakerFallbackIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ContestacaoRepository repository;

    @Test
    void notificacaoServiceForaDoArResponde503SemGravarNada() throws Exception {
        repository.deleteAll();
        mvc.perform(post("/api/contestacoes")
                        .header("X-User-Id", 2).header("X-User-Role", "PROPRIETARIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notificacaoId\": 1, \"texto\": \"Não fui eu\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem").value(
                        "O serviço de notificações está indisponível no momento. Tente novamente em instantes."));

        assertThat(repository.count()).isZero();
    }
}
