package br.edu.utfpr.borafazer.dto;

import br.edu.utfpr.borafazer.model.Prioridade;
import br.edu.utfpr.borafazer.model.StatusTarefa;
import br.edu.utfpr.borafazer.model.TipoAtividade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record TarefaInput(@NotBlank @Size(max = 160) String titulo,
                          String descricao, @NotNull TipoAtividade tipo,
                          LocalDate dataPrazo, LocalTime horario,
                          @NotNull Prioridade prioridade, @NotNull StatusTarefa status,
                          @NotNull @Positive Long usuarioId, @Positive Long categoriaId) { }
