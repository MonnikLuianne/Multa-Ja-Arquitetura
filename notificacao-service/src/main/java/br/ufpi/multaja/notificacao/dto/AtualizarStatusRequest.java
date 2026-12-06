package br.ufpi.multaja.notificacao.dto;

import br.ufpi.multaja.notificacao.model.StatusNotificacao;
import jakarta.validation.constraints.NotNull;

/** Corpo do PUT /internal/notificacoes/{id}/status. */
public record AtualizarStatusRequest(
        @NotNull(message = "Informe o novo status.")
        StatusNotificacao status) {
}
