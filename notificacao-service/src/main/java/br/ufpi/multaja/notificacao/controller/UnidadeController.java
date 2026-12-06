package br.ufpi.multaja.notificacao.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.ufpi.multaja.notificacao.dto.UnidadeResponse;
import br.ufpi.multaja.notificacao.security.UsuarioLogado;
import br.ufpi.multaja.notificacao.service.UnidadeService;

/** Rota pública, acessada pelo Gateway em /api/unidades (apoio às telas). */
@RestController
@RequestMapping("/api/unidades")
public class UnidadeController {

    private final UnidadeService service;

    public UnidadeController(UnidadeService service) {
        this.service = service;
    }

    @GetMapping
    public List<UnidadeResponse> listar(UsuarioLogado usuario) {
        return service.listar(usuario);
    }
}
