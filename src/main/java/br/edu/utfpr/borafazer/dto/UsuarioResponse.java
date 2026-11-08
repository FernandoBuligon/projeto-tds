package br.edu.utfpr.borafazer.dto;

import br.edu.utfpr.borafazer.model.Usuario;

public record UsuarioResponse(Long id, String nome, String email, Boolean ativo) {
    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getAtivo());
    }
}
