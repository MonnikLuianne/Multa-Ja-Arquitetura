package br.ufpi.multaja.notificacao.dto;

import java.time.LocalDate;

import br.ufpi.multaja.notificacao.model.TipoInfracao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corpo do POST /api/notificacoes (RF-A02). */
public record NotificacaoRequest(
        @NotNull(message = "Informe a unidade.")
        Long unidadeId,

        @NotNull(message = "Informe o tipo de infração.")
        TipoInfracao tipoInfracao,

        @NotBlank(message = "Informe a descrição.")
        @Size(max = 1000, message = "A descrição deve ter no máximo 1000 caracteres.")
        String descricao,

        @NotNull(message = "Informe a data da infração.")
        LocalDate dataInfracao) {
}
