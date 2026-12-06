package br.ufpi.multaja.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Map;

/** Corpo padrão de erro, igual ao do notificacao-service. "campos" só aparece em erros de validação. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroResponse(int status, String erro, String mensagem, LocalDateTime timestamp,
                           Map<String, String> campos) {

    public static ErroResponse of(HttpStatus status, String mensagem, Map<String, String> campos) {
        return new ErroResponse(status.value(), status.getReasonPhrase(), mensagem, LocalDateTime.now(), campos);
    }
}
