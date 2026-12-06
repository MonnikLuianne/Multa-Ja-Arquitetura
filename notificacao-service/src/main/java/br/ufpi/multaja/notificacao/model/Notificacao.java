package br.ufpi.multaja.notificacao.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "notificacao")
public class Notificacao {

    /** Prazo de contestação, em dias corridos a partir do registro (RF-P03). */
    public static final int PRAZO_CONTESTACAO_DIAS = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "unidade_id", nullable = false)
    private Unidade unidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_infracao", nullable = false, length = 40)
    private TipoInfracao tipoInfracao;

    @Column(nullable = false, length = 1000)
    private String descricao;

    /** Dia em que a infração aconteceu, informado pelo síndico. */
    @Column(name = "data_infracao", nullable = false)
    private LocalDate dataInfracao;

    /** Momento em que a notificação foi registrada no sistema; o prazo conta a partir daqui. */
    @Column(name = "data_registro", nullable = false)
    private LocalDateTime dataRegistro;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusNotificacao status;

    /** Bloqueio otimista: duas mudanças de status simultâneas não se sobrescrevem. */
    @Version
    private Long versao;

    protected Notificacao() {
    }

    public Notificacao(Unidade unidade, TipoInfracao tipoInfracao, String descricao,
                       LocalDate dataInfracao, LocalDateTime dataRegistro) {
        this.unidade = unidade;
        this.tipoInfracao = tipoInfracao;
        this.descricao = descricao;
        this.dataInfracao = dataInfracao;
        this.dataRegistro = dataRegistro;
        this.status = StatusNotificacao.PENDENTE;
    }

    public LocalDateTime getPrazoContestacao() {
        return dataRegistro.plusDays(PRAZO_CONTESTACAO_DIAS);
    }

    public boolean isDentroDoPrazo(LocalDateTime agora) {
        return !agora.isAfter(getPrazoContestacao());
    }

    /** Pode ser contestada agora: está pendente e dentro do prazo. */
    public boolean isContestavel(LocalDateTime agora) {
        return status == StatusNotificacao.PENDENTE && isDentroDoPrazo(agora);
    }

    public boolean pertenceA(Long proprietarioId) {
        return unidade.getProprietarioId().equals(proprietarioId);
    }

    public void alterarStatus(StatusNotificacao novoStatus) {
        this.status = novoStatus;
    }

    public Long getId() {
        return id;
    }

    public Unidade getUnidade() {
        return unidade;
    }

    public TipoInfracao getTipoInfracao() {
        return tipoInfracao;
    }

    public String getDescricao() {
        return descricao;
    }

    public LocalDate getDataInfracao() {
        return dataInfracao;
    }

    public LocalDateTime getDataRegistro() {
        return dataRegistro;
    }

    public StatusNotificacao getStatus() {
        return status;
    }
}
