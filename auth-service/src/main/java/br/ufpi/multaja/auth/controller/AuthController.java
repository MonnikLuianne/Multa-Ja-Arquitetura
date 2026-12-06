package br.ufpi.multaja.auth.controller;

import br.ufpi.multaja.auth.dto.LoginRequest;
import br.ufpi.multaja.auth.dto.LoginResponse;
import br.ufpi.multaja.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
