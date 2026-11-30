package br.edu.utfpr.borafazer.security;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint de token do OAuth 2 (RFC 6749) com os grants password e refresh_token.
 * O refresh token trafega somente em cookie HttpOnly, inacessível ao JavaScript do front-end.
 */
@RestController
@Profile("!basic-security")
public class TokenController {
    static final String COOKIE_REFRESH = "refreshToken";
    static final String CAMINHO_TOKEN = "/oauth/token";

    private final AuthenticationManager autenticacao;
    private final AppUserDetailsService usuarios;
    private final TokenService tokens;
    private final ClienteOAuth cliente;
    private final boolean cookieSeguro;

    public TokenController(AuthenticationManager autenticacao, AppUserDetailsService usuarios, TokenService tokens,
                           ClienteOAuth cliente, SegurancaProperties propriedades) {
        this.autenticacao = autenticacao;
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.cliente = cliente;
        this.cookieSeguro = propriedades.cookieSeguro();
    }

    @PostMapping(path = CAMINHO_TOKEN, consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<?> token(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                   @RequestParam Map<String, String> parametros,
                                   @CookieValue(name = COOKIE_REFRESH, required = false) String refreshToken) {
        if (!cliente.autenticado(authorization)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"borafazer\"")
                .body(new ErroOAuth("invalid_client", "Cliente não autenticado."));
        }
        String grantType = parametros.get("grant_type");
        if ("password".equals(grantType)) {
            return senha(parametros.get("username"), parametros.get("password"));
        }
        if ("refresh_token".equals(grantType)) {
            return renovar(refreshToken);
        }
        return erro("unsupported_grant_type", "Use grant_type password ou refresh_token.");
    }

    /** Logout: remove o cookie do refresh token. O access token expira sozinho em pouco tempo. */
    @DeleteMapping("/tokens/revoke")
    public ResponseEntity<Void> revogar() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private ResponseEntity<?> senha(String email, String senha) {
        if (email == null || senha == null) {
            return erro("invalid_request", "Informe username e password.");
        }
        try {
            var autenticado = autenticacao.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, senha));
            return emitir((UsuarioSistema) autenticado.getPrincipal());
        } catch (AuthenticationException falha) {
            return erro("invalid_grant", "Usuário e/ou senha inválidos.");
        }
    }

    private ResponseEntity<?> renovar(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return erro("invalid_grant", "Refresh token ausente.");
        }
        try {
            Jwt jwt = tokens.validarRefreshToken(refreshToken);
            // Recarrega o usuário para refletir permissões atuais e bloquear contas desativadas.
            UsuarioSistema usuario = usuarios.loadUserByUsername(jwt.getSubject());
            if (!usuario.isEnabled() || !(jwt.getClaim(Acesso.CLAIM_USUARIO_ID) instanceof Number id)
                    || id.longValue() != usuario.getUsuarioId()) {
                return erro("invalid_grant", "Refresh token inválido.");
            }
            return emitir(usuario);
        } catch (JwtException | AuthenticationException invalido) {
            return erro("invalid_grant", "Refresh token inválido ou expirado.");
        }
    }

    private ResponseEntity<TokenResponse> emitir(UsuarioSistema usuario) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .header(HttpHeaders.PRAGMA, "no-cache")
            .header(HttpHeaders.SET_COOKIE, cookie(tokens.gerarRefreshToken(usuario), tokens.validadeRefreshToken()))
            .body(new TokenResponse(tokens.gerarAccessToken(usuario), "bearer",
                tokens.validadeAccessToken().toSeconds(), usuario.getUsuarioId(), usuario.getNome()));
    }

    private String cookie(String valor, Duration validade) {
        return ResponseCookie.from(COOKIE_REFRESH, valor)
            .httpOnly(true)
            .secure(cookieSeguro)
            .path(CAMINHO_TOKEN)
            .sameSite("Strict")
            .maxAge(validade)
            .build().toString();
    }

    private static ResponseEntity<ErroOAuth> erro(String codigo, String descricao) {
        return ResponseEntity.badRequest().body(new ErroOAuth(codigo, descricao));
    }

    public record TokenResponse(@JsonProperty("access_token") String accessToken,
                                @JsonProperty("token_type") String tokenType,
                                @JsonProperty("expires_in") long expiresIn,
                                @JsonProperty("usuario_id") Long usuarioId,
                                String nome) { }

    public record ErroOAuth(String error, @JsonProperty("error_description") String errorDescription) { }
}
