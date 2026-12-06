package br.ufpi.multaja.notificacao.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * Detalhe da notificação (RF-A04, RF-P04): os mesmos campos da listagem, mais a contestação.
 * contestacao é null quando não existe; contestacaoIndisponivel é true quando o
 * contestacao-service não respondeu (fallback do circuit breaker).
 */
public record NotificacaoDetalheResponse(
        @JsonUnwrapped NotificacaoResponse notificacao,
        ContestacaoResumo contestacao,
        boolean contestacaoIndisponivel) {
}
