package br.ufpi.multaja.notificacao.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.ufpi.multaja.notificacao.dto.NotificacaoDetalheResponse;
import br.ufpi.multaja.notificacao.dto.NotificacaoRequest;
import br.ufpi.multaja.notificacao.dto.NotificacaoResponse;
import br.ufpi.multaja.notificacao.dto.TipoInfracaoResponse;
import br.ufpi.multaja.notificacao.model.StatusNotificacao;
import br.ufpi.multaja.notificacao.security.UsuarioLogado;
import br.ufpi.multaja.notificacao.service.NotificacaoService;
import jakarta.validation.Valid;

/** Rotas públicas, acessadas pelo Gateway em /api/notificacoes/**. */
@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    private final NotificacaoService service;

    public NotificacaoController(NotificacaoService service) {
        this.service = service;
    }

    /** RF-A02 */
    @PostMapping
    public ResponseEntity<NotificacaoResponse> registrar(UsuarioLogado usuario,
                                                         @Valid @RequestBody NotificacaoRequest req) {
        NotificacaoResponse criada = service.registrar(usuario, req);
        return ResponseEntity.created(URI.create("/api/notificacoes/" + criada.id())).body(criada);
    }

    /** RF-A03, RF-P02 */
    @GetMapping
    public List<NotificacaoResponse> listar(UsuarioLogado usuario,
                                            @RequestParam(required = false) Long unidadeId,
                                            @RequestParam(required = false) StatusNotificacao status) {
        return service.listar(usuario, unidadeId, status);
    }

    /** RF-A04, RF-P04 */
    @GetMapping("/{id}")
    public NotificacaoDetalheResponse detalhar(UsuarioLogado usuario, @PathVariable Long id) {
        return service.detalhar(usuario, id);
    }

    /** Opções do campo "tipo de infração" no formulário. */
    @GetMapping("/tipos-infracao")
    public List<TipoInfracaoResponse> tiposInfracao(UsuarioLogado usuario) {
        return service.tiposInfracao();
    }
}
