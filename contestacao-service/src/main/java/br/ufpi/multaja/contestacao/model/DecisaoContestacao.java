package br.ufpi.multaja.contestacao.model;

/** Decisão do administrador ao responder uma contestação (RF-A05). */
public enum DecisaoContestacao {
    ACEITAR(StatusContestacao.ACEITA),
    REJEITAR(StatusContestacao.REJEITADA);

    private final StatusContestacao resultado;

    DecisaoContestacao(StatusContestacao resultado) {
        this.resultado = resultado;
    }

    /** Status que a contestação recebe com esta decisão. */
    public StatusContestacao getResultado() {
        return resultado;
    }
}
