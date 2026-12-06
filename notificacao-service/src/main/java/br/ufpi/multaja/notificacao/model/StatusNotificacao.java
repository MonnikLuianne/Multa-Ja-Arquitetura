package br.ufpi.multaja.notificacao.model;

/**
 * Ciclo de vida: PENDENTE -> CONTESTADA -> ENCERRADA.
 */
public enum StatusNotificacao {
    PENDENTE,
    CONTESTADA,
    ENCERRADA;

    /**
     * Transições aceitas pela rota interna de status (usada pelo contestacao-service).
     * CONTESTADA -> PENDENTE existe só como compensação: permite ao contestacao-service
     * desfazer a mudança se a gravação da contestação falhar depois da chamada.
     */
    public boolean podeIrPara(StatusNotificacao destino) {
        return switch (this) {
            case PENDENTE -> destino == CONTESTADA;
            case CONTESTADA -> destino == ENCERRADA || destino == PENDENTE;
            case ENCERRADA -> false;
        };
    }
}
