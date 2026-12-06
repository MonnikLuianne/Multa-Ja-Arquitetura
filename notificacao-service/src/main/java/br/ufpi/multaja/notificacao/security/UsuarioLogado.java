package br.ufpi.multaja.notificacao.security;

/**
 * Usuário da requisição, montado a partir dos cabeçalhos X-User-Id e X-User-Role.
 * O Gateway apaga esses cabeçalhos se vierem do cliente e os preenche com os dados do JWT,
 * então aqui eles são confiáveis.
 */
public record UsuarioLogado(Long id, Perfil perfil) {

    public static final String HEADER_ID = "X-User-Id";
    public static final String HEADER_PERFIL = "X-User-Role";

    public boolean isAdmin() {
        return perfil == Perfil.ADMIN;
    }

    public boolean isProprietario() {
        return perfil == Perfil.PROPRIETARIO;
    }
}
