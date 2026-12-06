package br.ufpi.multaja.notificacao.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.ufpi.multaja.notificacao.dto.AtualizarStatusRequest;
import br.ufpi.multaja.notificacao.dto.NotificacaoInternaResponse;
import br.ufpi.multaja.notificacao.service.NotificacaoService;
import jakarta.validation.Valid;

/**
 * Rotas internas, chamadas pelo contestacao-service via OpenFeign. Não têm rota no Gateway,
 * então só são alcançáveis dentro da rede Docker.
 */
@RestController
@RequestMapping("/internal/notificacoes")
public class InternalNotificacaoController {

    private final NotificacaoService service;

    public InternalNotificacaoController(NotificacaoService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public NotificacaoInternaResponse buscar(@PathVariable Long id) {
        return service.buscarInterna(id);
    }

    @PutMapping("/{id}/status")
    public NotificacaoInternaResponse atualizarStatus(@PathVariable Long id,
                                                      @Valid @RequestBody AtualizarStatusRequest req) {
        return service.atualizarStatus(id, req.status());
    }
}
