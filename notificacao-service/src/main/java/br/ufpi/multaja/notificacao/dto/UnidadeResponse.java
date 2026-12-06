package br.ufpi.multaja.notificacao.dto;

import br.ufpi.multaja.notificacao.model.Unidade;

public record UnidadeResponse(Long id, String bloco, String numero, String identificacao, Long proprietarioId) {

    public static UnidadeResponse de(Unidade u) {
        return new UnidadeResponse(u.getId(), u.getBloco(), u.getNumero(), u.getIdentificacao(), u.getProprietarioId());
    }
}
