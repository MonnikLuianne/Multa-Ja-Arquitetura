package br.ufpi.multaja.notificacao.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import br.ufpi.multaja.notificacao.dto.ContestacaoResumo;

/**
 * Cliente OpenFeign do contestacao-service. O endereço vem do Eureka (nome lógico),
 * sem URL fixa. 404 é tratado como "não há contestação" e devolve null (dismiss404),
 * sem contar como falha no circuit breaker. Timeout e queda caem no fallback.
 */
@FeignClient(name = "contestacao-service",
        contextId = "contestacaoClient",
        dismiss404 = true,
        fallbackFactory = ContestacaoClientFallbackFactory.class)
public interface ContestacaoClient {

    @GetMapping("/internal/contestacoes/notificacao/{notificacaoId}")
    ContestacaoResumo buscarPorNotificacao(@PathVariable("notificacaoId") Long notificacaoId);
}
