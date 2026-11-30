package br.edu.utfpr.borafazer.security;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AcessoTest {
    private final Acesso acesso = new Acesso();

    @AfterEach
    void limpar() { SecurityContextHolder.clearContext(); }

    private void autenticar(long usuarioId, String... permissoes) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("ana@example.com")
            .claim(Acesso.CLAIM_USUARIO_ID, usuarioId).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt,
            List.of(permissoes).stream().map(SimpleGrantedAuthority::new).toList()));
    }

    @Test
    void usuarioComumAcessaSomenteOsPropriosDados() {
        autenticar(1L, Permissoes.PESQUISAR_TAREFA);
        assertThat(acesso.usuarioId()).isEqualTo(1L);
        assertThat(acesso.podeAcessar(1L)).isTrue();
        assertThat(acesso.podeAcessar(2L)).isFalse();
        assertThatThrownBy(() -> acesso.verificarUsuario(2L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void administradorAcessaDadosDeQualquerUsuario() {
        autenticar(1L, Permissoes.ADMINISTRAR);
        assertThat(acesso.podeAcessar(2L)).isTrue();
        acesso.verificarUsuario(2L);
    }

    @Test
    void semAutenticacaoNegaAcesso() {
        assertThatThrownBy(() -> acesso.podeAcessar(1L)).isInstanceOf(AccessDeniedException.class);
    }
}
