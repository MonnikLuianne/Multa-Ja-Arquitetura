package br.ufpi.multaja.contestacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.ufpi.multaja.contestacao.client.NotificacaoClient;
import br.ufpi.multaja.contestacao.dto.AtualizarStatusNotificacaoRequest;
import br.ufpi.multaja.contestacao.dto.NotificacaoInterna;
import br.ufpi.multaja.contestacao.dto.StatusNotificacao;
import br.ufpi.multaja.contestacao.exception.ServicoIndisponivelException;
import br.ufpi.multaja.contestacao.repository.ContestacaoRepository;

/**
 * Sobe o serviço inteiro com H2 e testa as rotas HTTP de ponta a ponta. O notificacao-service é
 * simulado (@MockBean), o que permite testar o que acontece quando ele falha no meio da contestação.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ContestacaoApiIntegrationTest {

    private static final long NOTIFICACAO_ID = 1L;
    private static final AtualizarStatusNotificacaoRequest CONTESTADA =
            new AtualizarStatusNotificacaoRequest(StatusNotificacao.CONTESTADA);
    private static final AtualizarStatusNotificacaoRequest PENDENTE =
            new AtualizarStatusNotificacaoRequest(StatusNotificacao.PENDENTE);
    private static final AtualizarStatusNotificacaoRequest ENCERRADA =
            new AtualizarStatusNotificacaoRequest(StatusNotificacao.ENCERRADA);

    @Autowired
    MockMvc mvc;
    @Autowired
    ContestacaoRepository repository;
    @Autowired
    ObjectMapper objectMapper;
    @MockBean
    NotificacaoClient notificacaoClient;

    @BeforeEach
    void dados() {
        repository.deleteAll();
        LocalDateTime registro = LocalDateTime.now().minusDays(1);
        // Notificação 1, da Ana (id 2), pendente e dentro do prazo.
        when(notificacaoClient.buscar(NOTIFICACAO_ID)).thenReturn(new NotificacaoInterna(
                NOTIFICACAO_ID, 1L, 2L, StatusNotificacao.PENDENTE, registro, registro.plusDays(5), true));
    }

    private MockHttpServletRequestBuilder comUsuario(MockHttpServletRequestBuilder req, long id, String perfil) {
        return req.header("X-User-Id", id).header("X-User-Role", perfil).contentType(MediaType.APPLICATION_JSON);
    }

    private long contestarComoAna() throws Exception {
        String corpo = mvc.perform(comUsuario(post("/api/contestacoes"), 2, "PROPRIETARIO")
                        .content("{\"notificacaoId\": 1, \"texto\": \"Não fui eu, estava viajando.\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(corpo);
        return json.get("id").asLong();
    }

    @Test
    void semCabecalhosDoGatewayResponde401() throws Exception {
        mvc.perform(post("/api/contestacoes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notificacaoId\": 1, \"texto\": \"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fluxoCompletoContestarERejeitar() throws Exception {
        // RF-P03: a Ana contesta
        mvc.perform(comUsuario(post("/api/contestacoes"), 2, "PROPRIETARIO")
                        .content("{\"notificacaoId\": 1, \"texto\": \"Não fui eu, estava viajando.\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("AGUARDANDO_ANALISE"))
                .andExpect(jsonPath("$.notificacaoId").value(1))
                .andExpect(jsonPath("$.justificativa").doesNotExist());
        verify(notificacaoClient).atualizarStatus(NOTIFICACAO_ID, CONTESTADA);
        long id = repository.findByNotificacaoId(NOTIFICACAO_ID).orElseThrow().getId();

        // Segunda contestação da mesma notificação: 409
        mvc.perform(comUsuario(post("/api/contestacoes"), 2, "PROPRIETARIO")
                        .content("{\"notificacaoId\": 1, \"texto\": \"De novo\"}"))
                .andExpect(status().isConflict());

        // Rota interna usada pelo detalhe da notificação (contrato com o notificacao-service)
        mvc.perform(get("/internal/contestacoes/notificacao/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.texto").value("Não fui eu, estava viajando."))
                .andExpect(jsonPath("$.status").value("AGUARDANDO_ANALISE"))
                .andExpect(jsonPath("$.dataContestacao").exists());

        // RF-A05: proprietário não responde; rejeitar sem justificativa não é aceito
        mvc.perform(comUsuario(put("/api/contestacoes/" + id + "/resposta"), 2, "PROPRIETARIO")
                        .content("{\"decisao\": \"ACEITAR\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(comUsuario(put("/api/contestacoes/" + id + "/resposta"), 1, "ADMIN")
                        .content("{\"decisao\": \"REJEITAR\", \"justificativa\": \"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Informe a justificativa para rejeitar a contestação."));

        mvc.perform(comUsuario(put("/api/contestacoes/" + id + "/resposta"), 1, "ADMIN")
                        .content("{\"decisao\": \"REJEITAR\", \"justificativa\": \"A câmera da portaria registrou o barulho.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJEITADA"))
                .andExpect(jsonPath("$.justificativa").value("A câmera da portaria registrou o barulho."))
                .andExpect(jsonPath("$.dataResposta").exists());
        verify(notificacaoClient).atualizarStatus(NOTIFICACAO_ID, ENCERRADA);

        // Já respondida: 409
        mvc.perform(comUsuario(put("/api/contestacoes/" + id + "/resposta"), 1, "ADMIN")
                        .content("{\"decisao\": \"ACEITAR\"}"))
                .andExpect(status().isConflict());

        // RF-P04: a Ana acompanha o resultado; o Bruno não vê a contestação dela
        mvc.perform(comUsuario(get("/api/contestacoes/" + id), 2, "PROPRIETARIO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJEITADA"));
        mvc.perform(comUsuario(get("/api/contestacoes/" + id), 3, "PROPRIETARIO"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aceitarSemJustificativa() throws Exception {
        long id = contestarComoAna();
        mvc.perform(comUsuario(put("/api/contestacoes/" + id + "/resposta"), 1, "ADMIN")
                        .content("{\"decisao\": \"ACEITAR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACEITA"));
        verify(notificacaoClient).atualizarStatus(NOTIFICACAO_ID, ENCERRADA);
    }

    @Test
    void outroProprietarioNaoContesta() throws Exception {
        mvc.perform(comUsuario(post("/api/contestacoes"), 3, "PROPRIETARIO")
                        .content("{\"notificacaoId\": 1, \"texto\": \"Não fui eu\"}"))
                .andExpect(status().isForbidden());
        assertThat(repository.count()).isZero();
    }

    @Test
    void corpoInvalidoRespondeCamposComErro() throws Exception {
        mvc.perform(comUsuario(post("/api/contestacoes"), 2, "PROPRIETARIO").content("{\"texto\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.notificacaoId").exists())
                .andExpect(jsonPath("$.campos.texto").exists());
        mvc.perform(comUsuario(put("/api/contestacoes/1/resposta"), 1, "ADMIN").content("{\"decisao\": \"TALVEZ\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void notificacaoSemContestacaoResponde404NaRotaInterna() throws Exception {
        mvc.perform(get("/internal/contestacoes/notificacao/999")).andExpect(status().isNotFound());
    }

    /**
     * "E se o serviço de notificações cair no meio da contestação?" A contestação já foi gravada
     * quando o PUT do status falha: a transação é desfeita, o usuário recebe 503 e a notificação
     * recebe a compensação (volta para PENDENTE, caso o PUT tenha chegado do outro lado).
     */
    @Test
    void falhaAoMudarStatusDesfazAContestacaoEResponde503() throws Exception {
        when(notificacaoClient.atualizarStatus(eq(NOTIFICACAO_ID), eq(CONTESTADA)))
                .thenThrow(new ServicoIndisponivelException("O serviço de notificações está indisponível no momento.", null));

        mvc.perform(comUsuario(post("/api/contestacoes"), 2, "PROPRIETARIO")
                        .content("{\"notificacaoId\": 1, \"texto\": \"Não fui eu\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));

        assertThat(repository.count()).isZero();
        verify(notificacaoClient).atualizarStatus(NOTIFICACAO_ID, PENDENTE);

        // Com o serviço de volta, a Ana consegue contestar normalmente.
        when(notificacaoClient.atualizarStatus(any(), any())).thenReturn(null);
        contestarComoAna();
        assertThat(repository.count()).isEqualTo(1);
    }
}
