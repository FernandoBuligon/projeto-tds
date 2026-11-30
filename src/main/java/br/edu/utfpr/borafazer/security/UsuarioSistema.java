package br.edu.utfpr.borafazer.security;

import br.edu.utfpr.borafazer.model.Usuario;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/** Usuário autenticado: username é o email e as authorities vêm da tabela permissoes. */
public class UsuarioSistema extends User {
    private final Long usuarioId;
    private final String nome;

    public UsuarioSistema(Usuario usuario) {
        super(usuario.getEmail(), usuario.getSenhaHash(), Boolean.TRUE.equals(usuario.getAtivo()), true, true, true,
            usuario.getPermissoes().stream().map(p -> new SimpleGrantedAuthority(p.getDescricao())).toList());
        this.usuarioId = usuario.getId();
        this.nome = usuario.getNome();
    }

    public Long getUsuarioId() { return usuarioId; }
    public String getNome() { return nome; }
}
