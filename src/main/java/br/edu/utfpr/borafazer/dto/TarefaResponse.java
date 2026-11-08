package br.edu.utfpr.borafazer.dto;

import br.edu.utfpr.borafazer.model.Prioridade;
import br.edu.utfpr.borafazer.model.StatusTarefa;
import br.edu.utfpr.borafazer.model.Tarefa;
import br.edu.utfpr.borafazer.model.TipoAtividade;
import java.time.LocalDate;
import java.time.LocalTime;

public record TarefaResponse(Long id, String titulo, String descricao, TipoAtividade tipo,
                             LocalDate dataPrazo, LocalTime horario, Prioridade prioridade,
                             StatusTarefa status, UsuarioResponse usuario, CategoriaResponse categoria) {
    public static TarefaResponse de(Tarefa tarefa) {
        return new TarefaResponse(tarefa.getId(), tarefa.getTitulo(), tarefa.getDescricao(), tarefa.getTipo(),
            tarefa.getDataPrazo(), tarefa.getHorario(), tarefa.getPrioridade(), tarefa.getStatus(),
            UsuarioResponse.de(tarefa.getUsuario()),
            tarefa.getCategoria() == null ? null : CategoriaResponse.de(tarefa.getCategoria()));
    }
}
