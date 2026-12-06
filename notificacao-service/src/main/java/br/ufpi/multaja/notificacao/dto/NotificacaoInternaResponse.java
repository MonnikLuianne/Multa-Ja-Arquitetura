package br.ufpi.multaja.notificacao.dto;

import java.time.LocalDateTime;

import br.ufpi.multaja.notificacao.model.Notificacao;
import br.ufpi.multaja.notificacao.model.StatusNotificacao;

/**
 * Resposta do GET /internal/notificacoes/{id}, usada pelo contestacao-service para validar
 * uma contestação: dono, status e prazo.
 */
public record NotificacaoInternaResponse(
        Long id,
        Long unidadeId,
        Long proprietarioId,
        StatusNotificacao status,
        LocalDateTime dataRegistro,
        LocalDateTime prazoContestacao,
        boolean dentroDoPrazo) {

    public static NotificacaoInternaResponse de(Notificacao n, LocalDateTime agora) {
        return new NotificacaoInternaResponse(
                n.getId(),
                n.getUnidade().getId(),
                n.getUnidade().getProprietarioId(),
                n.getStatus(),
                n.getDataRegistro(),
                n.getPrazoContestacao(),
                n.isDentroDoPrazo(agora));
    }
}
