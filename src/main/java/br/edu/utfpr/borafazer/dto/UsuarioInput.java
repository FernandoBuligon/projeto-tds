package br.edu.utfpr.borafazer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Recebe hash previamente calculado; não representa um fluxo de autenticação.
public record UsuarioInput(@NotBlank @Size(max = 120) String nome,
                           @NotBlank @Email @Size(max = 254) String email,
                           @NotBlank @Size(max = 255) String senhaHash) { }
