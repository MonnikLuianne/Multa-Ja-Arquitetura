package br.ufpi.multaja.auth.service;

import br.ufpi.multaja.auth.dto.LoginRequest;
import br.ufpi.multaja.auth.dto.LoginResponse;
import br.ufpi.multaja.auth.exception.CredenciaisInvalidasException;
import br.ufpi.multaja.auth.model.Usuario;
import br.ufpi.multaja.auth.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** RF-A01 / RF-P01: login com e-mail e senha, retornando JWT. */
@Service
public class AuthService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        Usuario usuario = repository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(CredenciaisInvalidasException::new);

        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new CredenciaisInvalidasException(); // HTTP 401
        }

        String token = jwtService.gerarToken(usuario);
        return new LoginResponse(token, usuario.getId(), usuario.getNome(), usuario.getPerfil().name());
    }
}
