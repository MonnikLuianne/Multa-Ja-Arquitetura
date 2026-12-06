package br.ufpi.multaja.notificacao;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import br.ufpi.multaja.notificacao.model.Notificacao;
import br.ufpi.multaja.notificacao.model.StatusNotificacao;
import br.ufpi.multaja.notificacao.model.TipoInfracao;
import br.ufpi.multaja.notificacao.model.Unidade;
import br.ufpi.multaja.notificacao.repository.NotificacaoRepository;
import br.ufpi.multaja.notificacao.repository.UnidadeRepository;

/**
 * Sobe o serviço inteiro com H2 e testa as rotas HTTP de ponta a ponta. O contestacao-service
 * não existe neste teste: a chamada Feign falha de verdade e o fallback do circuit breaker
 * precisa entrar em ação.
 */
@SpringBootTest
@AutoConfigureMockMvc
class NotificacaoApiIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    UnidadeRepository unidadeRepository;
    @Autowired
    NotificacaoRepository notificacaoRepository;

    Notificacao daAna;
    Notificacao doBruno;

    @BeforeEach
    void dados() {
        notificacaoRepository.deleteAll();
        unidadeRepository.deleteAll();
        Unidade a101 = unidadeRepository.save(new Unidade(1L, "A", "101", 2L));
        Unidade b201 = unidadeRepository.save(new Unidade(3L, "B", "201", 3L));
        LocalDateTime agora = LocalDateTime.now();
        daAna = notificacaoRepository.save(new Notificacao(a101, TipoInfracao.BARULHO, "Som alto",
                LocalDate.now(), agora.minusDays(1)));
        doBruno = notificacaoRepository.save(new Notificacao(b201, TipoInfracao.LIXO, "Lixo",
                LocalDate.now(), agora));
    }

    private MockHttpServletRequestBuilder comUsuario(MockHttpServletRequestBuilder req, long id, String perfil) {
        return req.header("X-User-Id", id).header("X-User-Role", perfil);
    }

    @Test
    void semCabecalhosDoGatewayResponde401() throws Exception {
        mvc.perform(get("/api/notificacoes")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminRegistraNotificacao() throws Exception {
        String corpo = """
                {"unidadeId": 1, "tipoInfracao": "ANIMAIS", "descricao": "Cachorro solto no parquinho",
                 "dataInfracao": "%s"}""".formatted(LocalDate.now());

        mvc.perform(comUsuario(post("/api/notificacoes"), 1, "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.unidade.identificacao").value("Bloco A - 101"))
                .andExpect(jsonPath("$.tipoInfracaoDescricao").value("Animais em área comum"))
                .andExpect(jsonPath("$.contestavel").value(true));
    }

    @Test
    void proprietarioNaoRegistra() throws Exception {
        String corpo = """
                {"unidadeId": 1, "tipoInfracao": "ANIMAIS", "descricao": "x", "dataInfracao": "%s"}"""
                .formatted(LocalDate.now());
        mvc.perform(comUsuario(post("/api/notificacoes"), 2, "PROPRIETARIO")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());
    }

    @Test
    void corpoInvalidoRespondeCamposComErro() throws Exception {
        mvc.perform(comUsuario(post("/api/notificacoes"), 1, "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"descricao\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.unidadeId").exists())
                .andExpect(jsonPath("$.campos.descricao").exists())
                .andExpect(jsonPath("$.campos.tipoInfracao").exists())
                .andExpect(jsonPath("$.campos.dataInfracao").exists());
    }

    @Test
    void tipoDeInfracaoDesconhecidoResponde400() throws Exception {
        String corpo = """
                {"unidadeId": 1, "tipoInfracao": "XYZ", "descricao": "x", "dataInfracao": "2026-12-01"}""";
        mvc.perform(comUsuario(post("/api/notificacoes"), 1, "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminListaTodasEFiltra() throws Exception {
        mvc.perform(comUsuario(get("/api/notificacoes"), 1, "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(comUsuario(get("/api/notificacoes").param("unidadeId", "3"), 1, "ADMIN"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(doBruno.getId()));
        mvc.perform(comUsuario(get("/api/notificacoes").param("status", "ENCERRADA"), 1, "ADMIN"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void statusInvalidoNoFiltroResponde400() throws Exception {
        mvc.perform(comUsuario(get("/api/notificacoes").param("status", "QUALQUER"), 1, "ADMIN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void proprietarioSoVeAsSuas() throws Exception {
        mvc.perform(comUsuario(get("/api/notificacoes"), 2, "PROPRIETARIO"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(daAna.getId()));
        mvc.perform(comUsuario(get("/api/notificacoes").param("unidadeId", "3"), 2, "PROPRIETARIO"))
                .andExpect(status().isForbidden());
        mvc.perform(comUsuario(get("/api/notificacoes/" + doBruno.getId()), 2, "PROPRIETARIO"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unidadesPorPerfil() throws Exception {
        mvc.perform(comUsuario(get("/api/unidades"), 1, "ADMIN")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(comUsuario(get("/api/unidades"), 3, "PROPRIETARIO"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].numero").value("201"));
    }

    @Test
    void detalheInexistenteResponde404() throws Exception {
        mvc.perform(comUsuario(get("/api/notificacoes/9999"), 1, "ADMIN")).andExpect(status().isNotFound());
    }

    @Test
    void tiposDeInfracao() throws Exception {
        mvc.perform(comUsuario(get("/api/notificacoes/tipos-infracao"), 1, "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("BARULHO"));
    }

    @Test
    void fluxoInternoDeStatusEFallbackDoDetalhe() throws Exception {
        long id = daAna.getId();

        mvc.perform(get("/internal/notificacoes/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proprietarioId").value(2))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.dentroDoPrazo").value(true));

        mvc.perform(put("/internal/notificacoes/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"CONTESTADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONTESTADA"));

        // Repetir a mesma chamada (ex.: retry após timeout) não dá erro.
        mvc.perform(put("/internal/notificacoes/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"CONTESTADA\"}"))
                .andExpect(status().isOk());

        // contestacao-service não está no ar: o detalhe abre com o aviso.
        mvc.perform(comUsuario(get("/api/notificacoes/" + id), 2, "PROPRIETARIO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("CONTESTADA"))
                .andExpect(jsonPath("$.contestavel").value(false))
                .andExpect(jsonPath("$.contestacaoIndisponivel").value(true));

        mvc.perform(put("/internal/notificacoes/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"ENCERRADA\"}"))
                .andExpect(status().isOk());

        mvc.perform(put("/internal/notificacoes/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"CONTESTADA\"}"))
                .andExpect(status().isConflict());

        mvc.perform(put("/internal/notificacoes/9999/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"CONTESTADA\"}"))
                .andExpect(status().isNotFound());

        List<Notificacao> encerradas = notificacaoRepository.buscar(null, StatusNotificacao.ENCERRADA, null);
        org.assertj.core.api.Assertions.assertThat(encerradas).hasSize(1);
    }
}
