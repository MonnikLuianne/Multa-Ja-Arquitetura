package br.ufpi.multaja.contestacao.dto;

import java.time.LocalDateTime;

import br.ufpi.multaja.contestacao.model.Contestacao;
import br.ufpi.multaja.contestacao.model.StatusContestacao;

/**
 * Contestação devolvida pelas rotas públicas e pela rota interna. Os campos são o contrato
 * combinado com o notificacao-service (ContestacaoResumo), que a mostra no detalhe da notificação.
 */
public record ContestacaoResponse(
        Long id,
        Long notificacaoId,
        String texto,
        StatusContestacao status,
        LocalDateTime dataContestacao,
        String justificativa,
        LocalDateTime dataResposta) {

    public static ContestacaoResponse de(Contestacao c) {
        return new ContestacaoResponse(
                c.getId(),
                c.getNotificacaoId(),
                c.getTexto(),
                c.getStatus(),
                c.getDataContestacao(),
                c.getJustificativa(),
                c.getDataResposta());
    }
}
