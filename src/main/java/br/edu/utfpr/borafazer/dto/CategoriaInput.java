package br.edu.utfpr.borafazer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CategoriaInput(@NotBlank @Size(max = 80) String nome,
                             @NotNull @Positive Long usuarioId) { }
