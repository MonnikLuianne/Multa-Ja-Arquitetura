package br.ufpi.multaja.notificacao.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Contestação vinda do contestacao-service (GET /internal/contestacoes/notificacao/{id}).
 * status: AGUARDANDO_ANALISE, ACEITA ou REJEITADA. Fica como String para este serviço
 * não quebrar se o outro acrescentar um valor.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ContestacaoResumo(
        Long id,
        Long notificacaoId,
        String texto,
        String status,
        LocalDateTime dataContestacao,
        String justificativa,
        LocalDateTime dataResposta) {
}
