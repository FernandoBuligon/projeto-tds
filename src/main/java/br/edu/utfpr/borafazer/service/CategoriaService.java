package br.edu.utfpr.borafazer.service;

import br.edu.utfpr.borafazer.dto.CategoriaInput;
import br.edu.utfpr.borafazer.dto.CategoriaResponse;
import br.edu.utfpr.borafazer.exception.RecursoNaoEncontradoException;
import br.edu.utfpr.borafazer.exception.RegraNegocioException;
import br.edu.utfpr.borafazer.model.Categoria;
import br.edu.utfpr.borafazer.repository.CategoriaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoriaService {
    private final CategoriaRepository categorias;
    private final UsuarioService usuarios;

    public CategoriaService(CategoriaRepository categorias, UsuarioService usuarios) {
        this.categorias = categorias;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar(Long usuarioId) {
        usuarios.buscar(usuarioId);
        return categorias.findByUsuarioIdOrderByNomeAsc(usuarioId).stream().map(CategoriaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public Categoria buscar(Long id) {
        return categorias.findById(id).orElseThrow(RecursoNaoEncontradoException::new);
    }

    @Transactional(readOnly = true)
    public CategoriaResponse consultar(Long id) { return CategoriaResponse.de(buscar(id)); }

    public CategoriaResponse criar(CategoriaInput entrada) {
        return CategoriaResponse.de(categorias.saveAndFlush(new Categoria(entrada.nome(), usuarios.buscar(entrada.usuarioId()))));
    }

    public CategoriaResponse atualizar(Long id, CategoriaInput entrada) {
        Categoria categoria = buscar(id);
        if (!categoria.getUsuario().getId().equals(entrada.usuarioId())) {
            throw new RegraNegocioException("Não é permitido transferir a categoria para outro usuário.");
        }
        categoria.setNome(entrada.nome());
        return CategoriaResponse.de(categorias.saveAndFlush(categoria));
    }

    public void excluir(Long id) { categorias.delete(buscar(id)); categorias.flush(); }
}
