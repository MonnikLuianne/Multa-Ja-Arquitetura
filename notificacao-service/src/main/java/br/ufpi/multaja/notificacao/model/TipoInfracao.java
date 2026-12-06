package br.ufpi.multaja.notificacao.model;

public enum TipoInfracao {
    BARULHO("Barulho excessivo"),
    ESTACIONAMENTO_IRREGULAR("Estacionamento irregular"),
    ANIMAIS("Animais em área comum"),
    LIXO("Descarte irregular de lixo"),
    USO_INDEVIDO_AREA_COMUM("Uso indevido de área comum"),
    OBRA_FORA_DO_HORARIO("Obra fora do horário permitido"),
    DANO_AO_PATRIMONIO("Dano ao patrimônio do condomínio"),
    OUTROS("Outros");

    private final String descricao;

    TipoInfracao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
