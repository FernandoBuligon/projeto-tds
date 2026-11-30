package br.edu.utfpr.borafazer.controller;

import br.edu.utfpr.borafazer.dto.CategoriaInput;
import br.edu.utfpr.borafazer.dto.CategoriaResponse;
import br.edu.utfpr.borafazer.event.RecursoCriadoEvent;
import br.edu.utfpr.borafazer.service.CategoriaService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {
    private final CategoriaService service;
    private final ApplicationEventPublisher eventos;

    public CategoriaController(CategoriaService service, ApplicationEventPublisher eventos) {
        this.service = service;
        this.eventos = eventos;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_PESQUISAR_CATEGORIA')")
    public java.util.List<CategoriaResponse> listar(@RequestParam Long usuarioId) { return service.listar(usuarioId); }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_PESQUISAR_CATEGORIA')")
    public CategoriaResponse consultar(@PathVariable Long id) { return service.consultar(id); }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_CADASTRAR_CATEGORIA')")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse criar(@Valid @RequestBody CategoriaInput entrada, HttpServletResponse resposta) {
        CategoriaResponse criado = service.criar(entrada);
        eventos.publishEvent(new RecursoCriadoEvent(resposta, criado.id()));
        return criado;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_CADASTRAR_CATEGORIA')")
    public CategoriaResponse atualizar(@PathVariable Long id, @Valid @RequestBody CategoriaInput entrada) {
        return service.atualizar(id, entrada);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_REMOVER_CATEGORIA')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) { service.excluir(id); }
}
