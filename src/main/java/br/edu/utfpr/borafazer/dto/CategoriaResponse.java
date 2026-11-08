package br.edu.utfpr.borafazer.dto;

import br.edu.utfpr.borafazer.model.Categoria;

public record CategoriaResponse(Long id, String nome, UsuarioResponse usuario) {
    public static CategoriaResponse de(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), UsuarioResponse.de(categoria.getUsuario()));
    }
}
