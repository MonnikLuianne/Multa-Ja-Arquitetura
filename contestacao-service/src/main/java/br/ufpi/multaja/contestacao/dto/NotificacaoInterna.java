package br.ufpi.multaja.contestacao.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Resposta do GET /internal/notificacoes/{id} do notificacao-service: o mínimo para validar
 * uma contestação (dono, status e prazo). dentroDoPrazo é calculado lá, com o mesmo relógio
 * que gera o prazo, então este serviço não refaz a conta.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NotificacaoInterna(
        Long id,
        Long unidadeId,
        Long proprietarioId,
        StatusNotificacao status,
        LocalDateTime dataRegistro,
        LocalDateTime prazoContestacao,
        boolean dentroDoPrazo) {
}
