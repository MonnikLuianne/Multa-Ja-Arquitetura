package br.ufpi.multaja.contestacao.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio da aplicação. As datas da contestação e da resposta usam o fuso do condomínio,
 * o mesmo do notificacao-service, e não o do container (UTC).
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${multaja.fuso-horario:America/Fortaleza}") String fuso) {
        return Clock.system(ZoneId.of(fuso));
    }
}
