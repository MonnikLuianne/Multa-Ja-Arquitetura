package br.ufpi.multaja.notificacao.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio da aplicação. As datas (registro e prazo de contestação) usam o fuso do
 * condomínio, e não o do container (UTC), para o prazo de 5 dias não vencer 3 horas antes.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${multaja.fuso-horario:America/Fortaleza}") String fuso) {
        return Clock.system(ZoneId.of(fuso));
    }
}
