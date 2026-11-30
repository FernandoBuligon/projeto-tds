package br.edu.utfpr.borafazer.security;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Consumer;
import javax.crypto.SecretKey;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Emite access token (curta duração, com permissões) e refresh token (longa duração, sem permissões). */
@Service
@Profile("!basic-security")
public class TokenService {
    private final JwtEncoder encoder;
    private final JwtDecoder refreshDecoder;
    private final SegurancaProperties.Jwt configuracao;

    public TokenService(JwtEncoder encoder, SecretKey chaveJwt, SegurancaProperties propriedades) {
        this.encoder = encoder;
        this.refreshDecoder = OAuthSecurityConfig.decoder(chaveJwt, "refresh");
        this.configuracao = propriedades.jwt();
    }

    public Duration validadeAccessToken() { return configuracao.validadeAccessToken(); }
    public Duration validadeRefreshToken() { return configuracao.validadeRefreshToken(); }

    public String gerarAccessToken(UsuarioSistema usuario) {
        return gerar(usuario, "access", validadeAccessToken(), claims -> claims
            .claim("nome", usuario.getNome())
            .claim(OAuthSecurityConfig.CLAIM_AUTHORITIES,
                usuario.getAuthorities().stream().map(GrantedAuthority::getAuthority).sorted().toList()));
    }

    public String gerarRefreshToken(UsuarioSistema usuario) {
        return gerar(usuario, "refresh", validadeRefreshToken(), claims -> claims.id(UUID.randomUUID().toString()));
    }

    /** Lança JwtException se o token for inválido, expirado ou não for um refresh token. */
    public Jwt validarRefreshToken(String token) { return refreshDecoder.decode(token); }

    private String gerar(UsuarioSistema usuario, String tipo, Duration validade, Consumer<JwtClaimsSet.Builder> extras) {
        Instant agora = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
            .issuer(OAuthSecurityConfig.EMISSOR)
            .subject(usuario.getUsername())
            .issuedAt(agora)
            .expiresAt(agora.plus(validade))
            .claim(OAuthSecurityConfig.CLAIM_TIPO, tipo)
            .claim(Acesso.CLAIM_USUARIO_ID, usuario.getUsuarioId());
        extras.accept(claims);
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(cabecalho, claims.build())).getTokenValue();
    }
}
