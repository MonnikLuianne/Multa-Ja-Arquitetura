package br.ufpi.multaja.auth.dto;

public record LoginResponse(String token, Long usuarioId, String nome, String perfil) {
}
