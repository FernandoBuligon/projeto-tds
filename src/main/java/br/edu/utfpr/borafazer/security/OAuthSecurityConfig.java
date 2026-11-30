package br.edu.utfpr.borafazer.security;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/** Segurança padrão: OAuth 2 (password flow) com access token JWT assinado por HMAC-SHA256. */
@Configuration
@Profile("!basic-security")
public class OAuthSecurityConfig {
    static final String EMISSOR = "borafazer-api";
    static final String CLAIM_TIPO = "tipo";
    static final String CLAIM_AUTHORITIES = "authorities";

    @Bean
    public SecurityFilterChain oauthSecurityFilterChain(HttpSecurity http) throws Exception {
        return SegurancaConfig.regrasComuns(http)
            .oauth2ResourceServer(recurso -> recurso.jwt(jwt -> jwt.jwtAuthenticationConverter(conversorJwt())))
            .build();
    }

    @Bean
    public SecretKey chaveJwt(SegurancaProperties propriedades) {
        String segredo = propriedades.jwt() == null ? null : propriedades.jwt().segredo();
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("Defina JWT_SECRET com pelo menos 32 bytes.");
        }
        return new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey chaveJwt) {
        return NimbusJwtEncoder.withSecretKey(chaveJwt).algorithm(MacAlgorithm.HS256).build();
    }

    /** Aceita somente access tokens; refresh tokens não autorizam chamadas à API. */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey chaveJwt) { return decoder(chaveJwt, "access"); }

    static JwtDecoder decoder(SecretKey chave, String tipo) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefaultWithIssuer(EMISSOR),
            new JwtClaimValidator<String>(CLAIM_TIPO, tipo::equals)));
        return decoder;
    }

    private static JwtAuthenticationConverter conversorJwt() {
        JwtGrantedAuthoritiesConverter permissoes = new JwtGrantedAuthoritiesConverter();
        permissoes.setAuthoritiesClaimName(CLAIM_AUTHORITIES);
        permissoes.setAuthorityPrefix("");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(permissoes);
        return conversor;
    }
}
