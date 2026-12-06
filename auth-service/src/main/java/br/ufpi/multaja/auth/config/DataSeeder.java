package br.ufpi.multaja.auth.config;

import br.ufpi.multaja.auth.model.Perfil;
import br.ufpi.multaja.auth.model.Usuario;
import br.ufpi.multaja.auth.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seed de usuários (cadastro de moradores está fora do escopo).
 * Os IDs precisam bater com o seed de unidades do notificacao-service.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;

    public DataSeeder(UsuarioRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        String senha = encoder.encode("123456");
        repository.save(new Usuario(1L, "Síndico Carlos", "admin@multaja.com", senha, Perfil.ADMIN));
        repository.save(new Usuario(2L, "Ana Souza", "ana@multaja.com", senha, Perfil.PROPRIETARIO));
        repository.save(new Usuario(3L, "Bruno Lima", "bruno@multaja.com", senha, Perfil.PROPRIETARIO));
    }
}
