package br.ufpi.multaja.contestacao.dto;

/** Corpo do PUT /internal/notificacoes/{id}/status do notificacao-service. */
public record AtualizarStatusNotificacaoRequest(StatusNotificacao status) {
}
