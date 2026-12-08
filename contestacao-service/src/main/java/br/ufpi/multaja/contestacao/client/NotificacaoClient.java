package br.ufpi.multaja.contestacao.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import br.ufpi.multaja.contestacao.dto.AtualizarStatusNotificacaoRequest;
import br.ufpi.multaja.contestacao.dto.NotificacaoInterna;

/**
 * Cliente OpenFeign das rotas internas do notificacao-service. O endereço vem do Eureka
 * (nome lógico), sem URL fixa. Toda chamada passa pelo Circuit Breaker (Resilience4j); os
 * erros são traduzidos em exceções deste serviço pelo {@link NotificacaoClientFallbackFactory}.
 */
@FeignClient(name = "notificacao-service",
        contextId = "notificacaoClient",
        fallbackFactory = NotificacaoClientFallbackFactory.class)
public interface NotificacaoClient {

    /** Dono, status e prazo da notificação. 404 se não existir. */
    @GetMapping("/internal/notificacoes/{id}")
    NotificacaoInterna buscar(@PathVariable("id") Long id);

    /**
     * Muda o status. Idempotente do lado de lá: repetir o mesmo status devolve 200.
     * Transição fora do ciclo de vida devolve 409.
     */
    @PutMapping("/internal/notificacoes/{id}/status")
    NotificacaoInterna atualizarStatus(@PathVariable("id") Long id,
                                       @RequestBody AtualizarStatusNotificacaoRequest req);
}
