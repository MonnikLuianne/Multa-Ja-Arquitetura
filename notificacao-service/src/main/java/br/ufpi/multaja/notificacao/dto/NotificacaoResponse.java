package br.ufpi.multaja.notificacao.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import br.ufpi.multaja.notificacao.model.Notificacao;
import br.ufpi.multaja.notificacao.model.StatusNotificacao;
import br.ufpi.multaja.notificacao.model.TipoInfracao;

/** Item da listagem (RF-A03, RF-P02). */
public record NotificacaoResponse(
        Long id,
        UnidadeResponse unidade,
        TipoInfracao tipoInfracao,
        String tipoInfracaoDescricao,
        String descricao,
        LocalDate dataInfracao,
        LocalDateTime dataRegistro,
        LocalDateTime prazoContestacao,
        StatusNotificacao status,
        boolean contestavel) {

    public static NotificacaoResponse de(Notificacao n, LocalDateTime agora) {
        return new NotificacaoResponse(
                n.getId(),
                UnidadeResponse.de(n.getUnidade()),
                n.getTipoInfracao(),
                n.getTipoInfracao().getDescricao(),
                n.getDescricao(),
                n.getDataInfracao(),
                n.getDataRegistro(),
                n.getPrazoContestacao(),
                n.getStatus(),
                n.isContestavel(agora));
    }
}
