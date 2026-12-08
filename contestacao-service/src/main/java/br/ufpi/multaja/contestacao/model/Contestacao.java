package br.ufpi.multaja.contestacao.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

/**
 * Contestação de uma notificação, enviada pelo proprietário (RF-P03) e respondida pelo
 * administrador (RF-A05).
 *
 * notificacaoId e proprietarioId são ids de outros serviços (notificacao-service e
 * auth-service): não há chave estrangeira entre bancos. A restrição única em notificacao_id
 * garante, no próprio banco, no máximo uma contestação por notificação, mesmo com dois
 * envios simultâneos.
 */
@Entity
@Table(name = "contestacao",
        uniqueConstraints = @UniqueConstraint(name = "uk_contestacao_notificacao", columnNames = "notificacao_id"))
public class Contestacao {

    public static final int TAMANHO_MAXIMO_TEXTO = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "notificacao_id", nullable = false)
    private Long notificacaoId;

    /** Proprietário que contestou: usado para liberar a consulta só ao dono. */
    @Column(name = "proprietario_id", nullable = false)
    private Long proprietarioId;

    @Column(nullable = false, length = TAMANHO_MAXIMO_TEXTO)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusContestacao status;

    @Column(name = "data_contestacao", nullable = false)
    private LocalDateTime dataContestacao;

    /** Justificativa do administrador: obrigatória ao rejeitar, opcional ao aceitar. */
    @Column(length = TAMANHO_MAXIMO_TEXTO)
    private String justificativa;

    @Column(name = "data_resposta")
    private LocalDateTime dataResposta;

    /** Id do administrador que respondeu. */
    @Column(name = "respondida_por")
    private Long respondidaPor;

    /** Bloqueio otimista: dois administradores não respondem a mesma contestação ao mesmo tempo. */
    @Version
    private Long versao;

    protected Contestacao() {
    }

    public Contestacao(Long notificacaoId, Long proprietarioId, String texto, LocalDateTime dataContestacao) {
        this.notificacaoId = notificacaoId;
        this.proprietarioId = proprietarioId;
        this.texto = texto;
        this.dataContestacao = dataContestacao;
        this.status = StatusContestacao.AGUARDANDO_ANALISE;
    }

    public boolean isAguardandoAnalise() {
        return status == StatusContestacao.AGUARDANDO_ANALISE;
    }

    public boolean pertenceA(Long usuarioId) {
        return proprietarioId.equals(usuarioId);
    }

    /** RF-A05: registra a decisão do administrador. Só vale para contestação aguardando análise. */
    public void responder(DecisaoContestacao decisao, String justificativa, Long administradorId,
                          LocalDateTime agora) {
        if (!isAguardandoAnalise()) {
            throw new IllegalStateException("A contestação " + id + " já foi respondida.");
        }
        this.status = decisao.getResultado();
        this.justificativa = justificativa;
        this.respondidaPor = administradorId;
        this.dataResposta = agora;
    }

    public Long getId() {
        return id;
    }

    public Long getNotificacaoId() {
        return notificacaoId;
    }

    public Long getProprietarioId() {
        return proprietarioId;
    }

    public String getTexto() {
        return texto;
    }

    public StatusContestacao getStatus() {
        return status;
    }

    public LocalDateTime getDataContestacao() {
        return dataContestacao;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public LocalDateTime getDataResposta() {
        return dataResposta;
    }

    public Long getRespondidaPor() {
        return respondidaPor;
    }
}
