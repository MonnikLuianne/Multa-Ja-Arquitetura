package br.ufpi.multaja.contestacao.exception;

/**
 * HTTP 503: o notificacao-service não respondeu (fora do ar, timeout ou circuito aberto).
 * Como a exceção sai do método @Transactional, a gravação local é desfeita (fail-fast).
 */
public class ServicoIndisponivelException extends RuntimeException {

    public ServicoIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
