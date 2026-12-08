package br.ufpi.multaja.contestacao.dto;

/**
 * Status da notificação, como o notificacao-service devolve e aceita nas rotas internas.
 * Ciclo de vida: PENDENTE -> CONTESTADA -> ENCERRADA.
 */
public enum StatusNotificacao {
    PENDENTE,
    CONTESTADA,
    ENCERRADA
}
