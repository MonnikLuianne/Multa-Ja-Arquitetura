package br.ufpi.multaja.notificacao.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.ufpi.multaja.notificacao.model.Unidade;

public interface UnidadeRepository extends JpaRepository<Unidade, Long> {

    List<Unidade> findAllByOrderByBlocoAscNumeroAsc();

    List<Unidade> findByProprietarioIdOrderByBlocoAscNumeroAsc(Long proprietarioId);
}
