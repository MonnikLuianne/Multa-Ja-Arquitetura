package br.ufpi.multaja.notificacao.model;

import static br.ufpi.multaja.notificacao.model.StatusNotificacao.CONTESTADA;
import static br.ufpi.multaja.notificacao.model.StatusNotificacao.ENCERRADA;
import static br.ufpi.multaja.notificacao.model.StatusNotificacao.PENDENTE;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class StatusNotificacaoTest {

    @Test
    void transicoesDoCicloDeVida() {
        assertThat(PENDENTE.podeIrPara(CONTESTADA)).isTrue();
        assertThat(PENDENTE.podeIrPara(ENCERRADA)).isFalse();
        assertThat(CONTESTADA.podeIrPara(ENCERRADA)).isTrue();
        assertThat(CONTESTADA.podeIrPara(PENDENTE)).isTrue(); // compensação
        assertThat(ENCERRADA.podeIrPara(PENDENTE)).isFalse();
        assertThat(ENCERRADA.podeIrPara(CONTESTADA)).isFalse();
    }

    @Test
    void prazoDeContestacaoEDeCincoDiasCorridosAPartirDoRegistro() {
        LocalDateTime registro = LocalDateTime.of(2026, 12, 1, 10, 0);
        Notificacao n = new Notificacao(new Unidade(1L, "A", "101", 2L), TipoInfracao.BARULHO,
                "desc", LocalDate.of(2026, 12, 1), registro);

        assertThat(n.getPrazoContestacao()).isEqualTo(LocalDateTime.of(2026, 12, 6, 10, 0));
        assertThat(n.isContestavel(LocalDateTime.of(2026, 12, 6, 10, 0))).isTrue();
        assertThat(n.isContestavel(LocalDateTime.of(2026, 12, 6, 10, 1))).isFalse();

        n.alterarStatus(CONTESTADA);
        assertThat(n.isContestavel(registro)).isFalse();
    }
}
