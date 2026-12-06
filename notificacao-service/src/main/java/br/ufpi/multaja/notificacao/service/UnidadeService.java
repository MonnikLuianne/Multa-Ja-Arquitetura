package br.ufpi.multaja.notificacao.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.ufpi.multaja.notificacao.dto.UnidadeResponse;
import br.ufpi.multaja.notificacao.repository.UnidadeRepository;
import br.ufpi.multaja.notificacao.security.UsuarioLogado;

@Service
public class UnidadeService {

    private final UnidadeRepository unidadeRepository;

    public UnidadeService(UnidadeRepository unidadeRepository) {
        this.unidadeRepository = unidadeRepository;
    }

    /** Administrador vê todas; proprietário vê só as suas. */
    @Transactional(readOnly = true)
    public List<UnidadeResponse> listar(UsuarioLogado usuario) {
        var unidades = usuario.isAdmin()
                ? unidadeRepository.findAllByOrderByBlocoAscNumeroAsc()
                : unidadeRepository.findByProprietarioIdOrderByBlocoAscNumeroAsc(usuario.id());
        return unidades.stream().map(UnidadeResponse::de).toList();
    }
}
