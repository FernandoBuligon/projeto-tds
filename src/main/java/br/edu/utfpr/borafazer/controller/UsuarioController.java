package br.edu.utfpr.borafazer.controller;

import br.edu.utfpr.borafazer.dto.AtivoInput;
import br.edu.utfpr.borafazer.dto.UsuarioInput;
import br.edu.utfpr.borafazer.dto.UsuarioResponse;
import br.edu.utfpr.borafazer.event.RecursoCriadoEvent;
import br.edu.utfpr.borafazer.service.UsuarioService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final UsuarioService service;
    private final ApplicationEventPublisher eventos;

    public UsuarioController(UsuarioService service, ApplicationEventPublisher eventos) {
        this.service = service;
        this.eventos = eventos;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_ADMINISTRAR')")
    public java.util.List<UsuarioResponse> listar() { return service.listar(); }

    @GetMapping("/{id}")
    public UsuarioResponse consultar(@PathVariable Long id) { return service.consultar(id); }

    // Cadastro público: o novo usuário recebe as permissões padrão.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody UsuarioInput entrada, HttpServletResponse resposta) {
        UsuarioResponse criado = service.criar(entrada);
        eventos.publishEvent(new RecursoCriadoEvent(resposta, criado.id()));
        return criado;
    }

    @PutMapping("/{id}")
    public UsuarioResponse atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioInput entrada) {
        return service.atualizar(id, entrada);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) { service.excluir(id); }

    @PatchMapping("/{id}/ativo")
    @PreAuthorize("hasAuthority('ROLE_ADMINISTRAR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void atualizarAtivo(@PathVariable Long id, @Valid @RequestBody AtivoInput entrada) {
        service.atualizarAtivo(id, entrada.ativo());
    }
}
