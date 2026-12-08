package br.ufpi.multaja.contestacao.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.ufpi.multaja.contestacao.model.Contestacao;

public interface ContestacaoRepository extends JpaRepository<Contestacao, Long> {

    Optional<Contestacao> findByNotificacaoId(Long notificacaoId);

    boolean existsByNotificacaoId(Long notificacaoId);
}
