package br.edu.utfpr.borafazer.dto;

import br.edu.utfpr.borafazer.model.Prioridade;
import br.edu.utfpr.borafazer.model.StatusTarefa;
import br.edu.utfpr.borafazer.model.TipoAtividade;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public record TarefaFiltro(@NotNull @Positive Long usuarioId, @Size(max = 160) String titulo,
                           StatusTarefa status, Prioridade prioridade, TipoAtividade tipo,
                           @Positive Long categoriaId,
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataPrazoDe,
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataPrazoAte) { }
