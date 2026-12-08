package br.ufpi.multaja.contestacao.dto;

import br.ufpi.multaja.contestacao.model.Contestacao;
import br.ufpi.multaja.contestacao.model.DecisaoContestacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo do PUT /api/contestacoes/{id}/resposta (RF-A05).
 * A justificativa é obrigatória para REJEITAR; essa regra fica no service.
 */
public record RespostaRequest(
        @NotNull(message = "Informe a decisão: ACEITAR ou REJEITAR.")
        DecisaoContestacao decisao,

        @Size(max = Contestacao.TAMANHO_MAXIMO_TEXTO,
                message = "A justificativa deve ter no máximo " + Contestacao.TAMANHO_MAXIMO_TEXTO + " caracteres.")
        String justificativa) {
}
