package br.ufpi.multaja.notificacao.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Unidade do condomínio. Vem só do seed (cadastro está fora do escopo), por isso o id é fixo.
 * proprietarioId é o id do usuário no auth-service: não há chave estrangeira entre bancos.
 */
@Entity
@Table(name = "unidade", uniqueConstraints = @UniqueConstraint(columnNames = {"bloco", "numero"}))
public class Unidade {

    @Id
    private Long id;

    @Column(nullable = false, length = 20)
    private String bloco;

    @Column(nullable = false, length = 20)
    private String numero;

    @Column(name = "proprietario_id", nullable = false)
    private Long proprietarioId;

    protected Unidade() {
    }

    public Unidade(Long id, String bloco, String numero, Long proprietarioId) {
        this.id = id;
        this.bloco = bloco;
        this.numero = numero;
        this.proprietarioId = proprietarioId;
    }

    public Long getId() {
        return id;
    }

    public String getBloco() {
        return bloco;
    }

    public String getNumero() {
        return numero;
    }

    public Long getProprietarioId() {
        return proprietarioId;
    }

    /** Ex.: "Bloco A - 101". */
    public String getIdentificacao() {
        return "Bloco " + bloco + " - " + numero;
    }
}
