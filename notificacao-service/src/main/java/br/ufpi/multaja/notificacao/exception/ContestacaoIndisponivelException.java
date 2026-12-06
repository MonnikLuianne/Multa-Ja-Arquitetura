package br.ufpi.multaja.notificacao.exception;

/**
 * Lançada pelo fallback do circuit breaker quando o contestacao-service não responde.
 * Não vira erro HTTP: o detalhe da notificação abre mesmo assim, com um aviso.
 */
public class ContestacaoIndisponivelException extends RuntimeException {

    public ContestacaoIndisponivelException(Throwable causa) {
        super("Serviço de contestações indisponível.", causa);
    }
}
