package br.ufpi.multaja.notificacao.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.ufpi.multaja.notificacao.model.Notificacao;
import br.ufpi.multaja.notificacao.model.StatusNotificacao;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    /**
     * Listagem com filtros opcionais (parâmetro nulo = sem filtro).
     * proprietarioId restringe às unidades do proprietário (RF-P02).
     */
    @Query("""
            select n from Notificacao n
            where (:unidadeId is null or n.unidade.id = :unidadeId)
              and (:status is null or n.status = :status)
              and (:proprietarioId is null or n.unidade.proprietarioId = :proprietarioId)
            order by n.dataRegistro desc, n.id desc
            """)
    List<Notificacao> buscar(@Param("unidadeId") Long unidadeId,
                             @Param("status") StatusNotificacao status,
                             @Param("proprietarioId") Long proprietarioId);
}
