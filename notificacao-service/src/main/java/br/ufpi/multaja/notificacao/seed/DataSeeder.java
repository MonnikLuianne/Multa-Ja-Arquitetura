package br.ufpi.multaja.notificacao.seed;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.ufpi.multaja.notificacao.model.Notificacao;
import br.ufpi.multaja.notificacao.model.TipoInfracao;
import br.ufpi.multaja.notificacao.model.Unidade;
import br.ufpi.multaja.notificacao.repository.NotificacaoRepository;
import br.ufpi.multaja.notificacao.repository.UnidadeRepository;

/**
 * Seed das unidades (cadastro está fora do escopo) e de algumas notificações de exemplo.
 *
 * Os ids de proprietário precisam ser os mesmos do seed do auth-service:
 * 1 = admin@multaja.com, 2 = ana@multaja.com, 3 = bruno@multaja.com.
 */
@Component
@ConditionalOnProperty(name = "multaja.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    static final long ANA_ID = 2L;
    static final long BRUNO_ID = 3L;

    private final UnidadeRepository unidadeRepository;
    private final NotificacaoRepository notificacaoRepository;
    private final Clock clock;

    public DataSeeder(UnidadeRepository unidadeRepository, NotificacaoRepository notificacaoRepository, Clock clock) {
        this.unidadeRepository = unidadeRepository;
        this.notificacaoRepository = notificacaoRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (unidadeRepository.count() == 0) {
            unidadeRepository.saveAll(List.of(
                    new Unidade(1L, "A", "101", ANA_ID),
                    new Unidade(2L, "A", "102", ANA_ID),
                    new Unidade(3L, "B", "201", BRUNO_ID),
                    new Unidade(4L, "B", "202", BRUNO_ID)));
            log.info("Seed: 4 unidades criadas.");
        }

        if (notificacaoRepository.count() == 0) {
            LocalDateTime agora = LocalDateTime.now(clock);
            Unidade a101 = unidadeRepository.getReferenceById(1L);
            Unidade a102 = unidadeRepository.getReferenceById(2L);
            Unidade b201 = unidadeRepository.getReferenceById(3L);

            notificacaoRepository.saveAll(List.of(
                    // Dentro do prazo: a Ana pode contestar.
                    new Notificacao(a101, TipoInfracao.BARULHO,
                            "Som alto após as 22h, com reclamação de vizinhos do bloco A.",
                            agora.toLocalDate().minusDays(3), agora.minusDays(2)),
                    // Registrada há 10 dias: prazo de contestação vencido.
                    new Notificacao(a102, TipoInfracao.LIXO,
                            "Sacos de lixo deixados no corredor do 1º andar.",
                            agora.toLocalDate().minusDays(11), agora.minusDays(10)),
                    // Dentro do prazo: o Bruno pode contestar.
                    new Notificacao(b201, TipoInfracao.ESTACIONAMENTO_IRREGULAR,
                            "Carro estacionado na vaga de visitantes por mais de 24h.",
                            agora.toLocalDate().minusDays(1), agora.minusHours(5))));
            log.info("Seed: 3 notificações de exemplo criadas.");
        }
    }
}
