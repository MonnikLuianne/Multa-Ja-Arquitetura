package br.ufpi.multaja.contestacao.security;

/** Perfis emitidos no JWT pelo auth-service e repassados pelo Gateway em X-User-Role. */
public enum Perfil {
    ADMIN,
    PROPRIETARIO
}
