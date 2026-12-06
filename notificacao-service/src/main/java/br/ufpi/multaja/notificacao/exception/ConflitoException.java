package br.ufpi.multaja.notificacao.exception;

/** HTTP 409: a operação não combina com o estado atual do recurso. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
