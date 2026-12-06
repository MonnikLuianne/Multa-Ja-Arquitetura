package br.ufpi.multaja.notificacao.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import br.ufpi.multaja.notificacao.exception.ContestacaoIndisponivelException;

/**
 * Fallback do circuit breaker (Resilience4j). Lança uma exceção própria para o service
 * distinguir "serviço fora do ar" de "notificação sem contestação" (que vem como null).
 */
@Component
public class ContestacaoClientFallbackFactory implements FallbackFactory<ContestacaoClient> {

    private static final Logger log = LoggerFactory.getLogger(ContestacaoClientFallbackFactory.class);

    @Override
    public ContestacaoClient create(Throwable causa) {
        return notificacaoId -> {
            log.warn("contestacao-service indisponível ao buscar a contestação da notificação {}: {}",
                    notificacaoId, causa.toString());
            throw new ContestacaoIndisponivelException(causa);
        };
    }
}
