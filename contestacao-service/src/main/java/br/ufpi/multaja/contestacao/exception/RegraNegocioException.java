package br.ufpi.multaja.contestacao.exception;

/** HTTP 400: dados válidos no formato, mas que violam uma regra de negócio. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
