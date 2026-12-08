package br.ufpi.multaja.contestacao.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.ufpi.multaja.contestacao.dto.ContestacaoResponse;
import br.ufpi.multaja.contestacao.service.ContestacaoService;

/**
 * Rota interna, chamada pelo notificacao-service via OpenFeign no detalhe da notificação
 * (RF-A04 / RF-P04). Não tem rota no Gateway, então só é alcançável dentro da rede Docker.
 */
@RestController
@RequestMapping("/internal/contestacoes")
public class InternalContestacaoController {

    private final ContestacaoService service;

    public InternalContestacaoController(ContestacaoService service) {
        this.service = service;
    }

    /** 200 com a contestação, ou 404 se a notificação não tiver contestação. */
    @GetMapping("/notificacao/{notificacaoId}")
    public ContestacaoResponse buscarPorNotificacao(@PathVariable Long notificacaoId) {
        return service.buscarPorNotificacao(notificacaoId);
    }
}
