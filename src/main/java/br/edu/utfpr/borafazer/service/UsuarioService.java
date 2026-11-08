package br.edu.utfpr.borafazer.service;

import br.edu.utfpr.borafazer.dto.UsuarioInput;
import br.edu.utfpr.borafazer.dto.UsuarioResponse;
import br.edu.utfpr.borafazer.exception.RecursoNaoEncontradoException;
import br.edu.utfpr.borafazer.model.Usuario;
import br.edu.utfpr.borafazer.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UsuarioService {
    private final UsuarioRepository usuarios;

    public UsuarioService(UsuarioRepository usuarios) { this.usuarios = usuarios; }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() { return usuarios.findAll().stream().map(UsuarioResponse::de).toList(); }

    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(RecursoNaoEncontradoException::new);
    }

    public UsuarioResponse criar(UsuarioInput entrada) {
        return UsuarioResponse.de(usuarios.saveAndFlush(new Usuario(entrada.nome(), entrada.email(), entrada.senhaHash())));
    }

    public UsuarioResponse atualizar(Long id, UsuarioInput entrada) {
        Usuario usuario = buscar(id);
        usuario.atualizar(entrada.nome(), entrada.email(), entrada.senhaHash());
        return UsuarioResponse.de(usuarios.saveAndFlush(usuario));
    }

    public void excluir(Long id) { usuarios.delete(buscar(id)); usuarios.flush(); }

    public void atualizarAtivo(Long id, Boolean ativo) { buscar(id).setAtivo(ativo); usuarios.flush(); }
}
