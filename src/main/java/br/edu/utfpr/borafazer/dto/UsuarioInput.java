package br.edu.utfpr.borafazer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// A senha chega em texto puro somente nesta entrada; o UsuarioService grava apenas o hash BCrypt.
public record UsuarioInput(@NotBlank @Size(max = 120) String nome,
                           @NotBlank @Email @Size(max = 254) String email,
                           @NotBlank @Size(min = 8, max = 72) String senha) { }
