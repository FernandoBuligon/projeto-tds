package br.edu.utfpr.borafazer.security;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("borafazer.seguranca")
public record SegurancaProperties(Jwt jwt, Cliente cliente, List<String> origensPermitidas,
                                  boolean cookieSeguro, Admin admin) {

    public record Jwt(String segredo, Duration validadeAccessToken, Duration validadeRefreshToken) {
        public Jwt {
            validadeAccessToken = validadeAccessToken == null ? Duration.ofMinutes(30) : validadeAccessToken;
            validadeRefreshToken = validadeRefreshToken == null ? Duration.ofHours(24) : validadeRefreshToken;
        }
    }

    /** Cliente OAuth 2 (aplicação front-end) autorizado a usar o password flow. */
    public record Cliente(String id, String segredo) { }

    /** Administrador criado na inicialização quando email e senha são informados. */
    public record Admin(String nome, String email, String senha) { }
}
