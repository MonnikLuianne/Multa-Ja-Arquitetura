package br.ufpi.multaja.contestacao.exception;

/** HTTP 401. */
public class NaoAutenticadoException extends RuntimeException {

    public NaoAutenticadoException(String mensagem) {
        super(mensagem);
    }
}
