package br.edu.utfpr.borafazer.service;

import br.edu.utfpr.borafazer.dto.CategoriaInput;
import br.edu.utfpr.borafazer.dto.CategoriaResponse;
import br.edu.utfpr.borafazer.exception.RecursoNaoEncontradoException;
import br.edu.utfpr.borafazer.exception.RegraNegocioException;
import br.edu.utfpr.borafazer.model.Categoria;
import br.edu.utfpr.borafazer.repository.CategoriaRepository;
import br.edu.utfpr.borafazer.security.Acesso;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoriaService {
    private final CategoriaRepository categorias;
    private final UsuarioService usuarios;
    private final Acesso acesso;

    public CategoriaService(CategoriaRepository categorias, UsuarioService usuarios, Acesso acesso) {
        this.categorias = categorias;
        this.usuarios = usuarios;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar(Long usuarioId) {
        acesso.verificarUsuario(usuarioId);
        usuarios.buscar(usuarioId);
        return categorias.findByUsuarioIdOrderByNomeAsc(usuarioId).stream().map(CategoriaResponse::de).toList();
    }

    /** Busca sem verificar o proprietário; uso interno dos serviços. */
    @Transactional(readOnly = true)
    public Categoria buscar(Long id) {
        return categorias.findById(id).orElseThrow(RecursoNaoEncontradoException::new);
    }

    private Categoria buscarAcessivel(Long id) {
        Categoria categoria = buscar(id);
        if (!acesso.podeAcessar(categoria.getUsuario().getId())) {
            throw new RecursoNaoEncontradoException();
        }
        return categoria;
    }

    @Transactional(readOnly = true)
    public CategoriaResponse consultar(Long id) { return CategoriaResponse.de(buscarAcessivel(id)); }

    public CategoriaResponse criar(CategoriaInput entrada) {
        acesso.verificarUsuario(entrada.usuarioId());
        return CategoriaResponse.de(categorias.saveAndFlush(new Categoria(entrada.nome(), usuarios.buscar(entrada.usuarioId()))));
    }

    public CategoriaResponse atualizar(Long id, CategoriaInput entrada) {
        Categoria categoria = buscarAcessivel(id);
        if (!categoria.getUsuario().getId().equals(entrada.usuarioId())) {
            throw new RegraNegocioException("Não é permitido transferir a categoria para outro usuário.");
        }
        categoria.setNome(entrada.nome());
        return CategoriaResponse.de(categorias.saveAndFlush(categoria));
    }

    public void excluir(Long id) { categorias.delete(buscarAcessivel(id)); categorias.flush(); }
}
