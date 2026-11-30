package br.edu.utfpr.borafazer.service;

import br.edu.utfpr.borafazer.dto.UsuarioInput;
import br.edu.utfpr.borafazer.dto.UsuarioResponse;
import br.edu.utfpr.borafazer.exception.RecursoNaoEncontradoException;
import br.edu.utfpr.borafazer.exception.RegraNegocioException;
import br.edu.utfpr.borafazer.model.Usuario;
import br.edu.utfpr.borafazer.repository.PermissaoRepository;
import br.edu.utfpr.borafazer.repository.UsuarioRepository;
import br.edu.utfpr.borafazer.security.Acesso;
import br.edu.utfpr.borafazer.security.Permissoes;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final PermissaoRepository permissoes;
    private final PasswordEncoder encoder;
    private final Acesso acesso;

    public UsuarioService(UsuarioRepository usuarios, PermissaoRepository permissoes, PasswordEncoder encoder, Acesso acesso) {
        this.usuarios = usuarios;
        this.permissoes = permissoes;
        this.encoder = encoder;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() { return usuarios.findAll().stream().map(UsuarioResponse::de).toList(); }

    /** Busca sem verificar o proprietário; uso interno dos serviços. */
    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(RecursoNaoEncontradoException::new);
    }

    /** Busca restrita ao próprio usuário ou ao administrador; para os demais o recurso não existe. */
    @Transactional(readOnly = true)
    public Usuario buscarAcessivel(Long id) {
        Usuario usuario = buscar(id);
        if (!acesso.podeAcessar(usuario.getId())) {
            throw new RecursoNaoEncontradoException();
        }
        return usuario;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse consultar(Long id) { return UsuarioResponse.de(buscarAcessivel(id)); }

    public UsuarioResponse criar(UsuarioInput entrada) {
        return UsuarioResponse.de(salvarNovo(entrada.nome(), entrada.email(), entrada.senha(), Permissoes.PADRAO));
    }

    public UsuarioResponse criarAdministrador(String nome, String email, String senha) {
        List<String> todas = new ArrayList<>(Permissoes.PADRAO);
        todas.add(Permissoes.ADMINISTRAR);
        return UsuarioResponse.de(salvarNovo(nome, email, senha, todas));
    }

    public UsuarioResponse atualizar(Long id, UsuarioInput entrada) {
        Usuario usuario = buscarAcessivel(id);
        usuario.atualizar(entrada.nome(), entrada.email(), hash(entrada.senha()));
        return UsuarioResponse.de(usuarios.saveAndFlush(usuario));
    }

    public void excluir(Long id) { usuarios.delete(buscarAcessivel(id)); usuarios.flush(); }

    public void atualizarAtivo(Long id, Boolean ativo) { buscar(id).setAtivo(ativo); usuarios.flush(); }

    private Usuario salvarNovo(String nome, String email, String senha, List<String> descricoes) {
        Usuario usuario = new Usuario(nome, email, hash(senha));
        usuario.adicionarPermissoes(permissoes.findByDescricaoIn(descricoes));
        return usuarios.saveAndFlush(usuario);
    }

    private String hash(String senha) {
        // BCrypt considera no máximo 72 bytes; senhas maiores seriam truncadas.
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegraNegocioException("A senha deve ter no máximo 72 bytes.");
        }
        return encoder.encode(senha);
    }
}
