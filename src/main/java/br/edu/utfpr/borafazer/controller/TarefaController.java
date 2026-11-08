package br.edu.utfpr.borafazer.controller;

import br.edu.utfpr.borafazer.dto.StatusInput;
import br.edu.utfpr.borafazer.dto.TarefaFiltro;
import br.edu.utfpr.borafazer.dto.TarefaInput;
import br.edu.utfpr.borafazer.dto.TarefaResponse;
import br.edu.utfpr.borafazer.event.RecursoCriadoEvent;
import br.edu.utfpr.borafazer.service.TarefaService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tarefas")
public class TarefaController {
    private final TarefaService service;
    private final ApplicationEventPublisher eventos;

    public TarefaController(TarefaService service, ApplicationEventPublisher eventos) {
        this.service = service;
        this.eventos = eventos;
    }

    @GetMapping
    public Page<TarefaResponse> pesquisar(@Valid @ModelAttribute TarefaFiltro filtro,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.pesquisar(filtro, page, size);
    }

    @GetMapping("/{id}")
    public TarefaResponse consultar(@PathVariable Long id) { return service.consultar(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TarefaResponse criar(@Valid @RequestBody TarefaInput entrada, HttpServletResponse resposta) {
        TarefaResponse criado = service.criar(entrada);
        eventos.publishEvent(new RecursoCriadoEvent(resposta, criado.id()));
        return criado;
    }

    @PutMapping("/{id}")
    public TarefaResponse atualizar(@PathVariable Long id, @Valid @RequestBody TarefaInput entrada) {
        return service.atualizar(id, entrada);
    }

    @PatchMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void atualizarStatus(@PathVariable Long id, @Valid @RequestBody StatusInput entrada) {
        service.atualizarStatus(id, entrada.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) { service.excluir(id); }
}
