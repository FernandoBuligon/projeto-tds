package br.edu.utfpr.borafazer.dto;

import jakarta.validation.constraints.NotNull;

public record StatusInput(@NotNull br.edu.utfpr.borafazer.model.StatusTarefa status) { }
