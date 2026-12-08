package br.ufpi.multaja.contestacao.dto;

import br.ufpi.multaja.contestacao.model.Contestacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corpo do POST /api/contestacoes (RF-P03). */
public record ContestacaoRequest(
        @NotNull(message = "Informe a notificação.")
        Long notificacaoId,

        @NotBlank(message = "Escreva o texto da contestação.")
        @Size(max = Contestacao.TAMANHO_MAXIMO_TEXTO,
                message = "A contestação deve ter no máximo " + Contestacao.TAMANHO_MAXIMO_TEXTO + " caracteres.")
        String texto) {
}
