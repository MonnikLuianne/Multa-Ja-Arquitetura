package br.ufpi.multaja.contestacao.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.ufpi.multaja.contestacao.dto.ContestacaoRequest;
import br.ufpi.multaja.contestacao.dto.ContestacaoResponse;
import br.ufpi.multaja.contestacao.dto.RespostaRequest;
import br.ufpi.multaja.contestacao.security.UsuarioLogado;
import br.ufpi.multaja.contestacao.service.ContestacaoService;
import jakarta.validation.Valid;

/** Rotas públicas, acessadas pelo Gateway em /api/contestacoes/**. */
@RestController
@RequestMapping("/api/contestacoes")
public class ContestacaoController {

    private final ContestacaoService service;

    public ContestacaoController(ContestacaoService service) {
        this.service = service;
    }

    /** RF-P03 */
    @PostMapping
    public ResponseEntity<ContestacaoResponse> contestar(UsuarioLogado usuario,
                                                         @Valid @RequestBody ContestacaoRequest req) {
        ContestacaoResponse criada = service.contestar(usuario, req);
        return ResponseEntity.created(URI.create("/api/contestacoes/" + criada.id())).body(criada);
    }

    /** RF-A05 */
    @PutMapping("/{id}/resposta")
    public ContestacaoResponse responder(UsuarioLogado usuario, @PathVariable Long id,
                                         @Valid @RequestBody RespostaRequest req) {
        return service.responder(usuario, id, req);
    }

    /** RF-P04: consulta de uma contestação (administrador ou o proprietário que contestou). */
    @GetMapping("/{id}")
    public ContestacaoResponse buscar(UsuarioLogado usuario, @PathVariable Long id) {
        return service.buscar(usuario, id);
    }
}
