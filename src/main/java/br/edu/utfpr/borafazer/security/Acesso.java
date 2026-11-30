package br.edu.utfpr.borafazer.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Identifica o usuário autenticado e restringe cada usuário aos próprios dados. */
@Component
public class Acesso {
    public static final String CLAIM_USUARIO_ID = "usuario_id";

    public Long usuarioId() {
        Object principal = autenticacao().getPrincipal();
        if (principal instanceof Jwt jwt && jwt.getClaim(CLAIM_USUARIO_ID) instanceof Number id) {
            return id.longValue();
        }
        if (principal instanceof UsuarioSistema usuario) {
            return usuario.getUsuarioId();
        }
        throw new AccessDeniedException("Usuário autenticado não identificado.");
    }

    public boolean administrador() {
        return autenticacao().getAuthorities().stream()
            .map(GrantedAuthority::getAuthority).anyMatch(Permissoes.ADMINISTRAR::equals);
    }

    /** Administradores acessam dados de qualquer usuário; os demais, somente os próprios. */
    public boolean podeAcessar(Long usuarioId) {
        return administrador() || usuarioId().equals(usuarioId);
    }

    public void verificarUsuario(Long usuarioId) {
        if (!podeAcessar(usuarioId)) {
            throw new AccessDeniedException("Acesso negado aos dados de outro usuário.");
        }
    }

    private Authentication autenticacao() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !autenticacao.isAuthenticated()) {
            throw new AccessDeniedException("Autenticação necessária.");
        }
        return autenticacao;
    }
}
