package br.ufpi.multaja.notificacao.dto;

import br.ufpi.multaja.notificacao.model.TipoInfracao;

public record TipoInfracaoResponse(String codigo, String descricao) {

    public static TipoInfracaoResponse de(TipoInfracao t) {
        return new TipoInfracaoResponse(t.name(), t.getDescricao());
    }
}
