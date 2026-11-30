package br.edu.utfpr.borafazer.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Autentica o cliente OAuth 2 pelo cabeçalho Authorization: Basic base64(id:segredo). */
@Component
@Profile("!basic-security")
public class ClienteOAuth {
    private final byte[] credencial;

    public ClienteOAuth(SegurancaProperties propriedades) {
        SegurancaProperties.Cliente cliente = propriedades.cliente();
        if (cliente == null || vazio(cliente.id()) || vazio(cliente.segredo())) {
            throw new IllegalStateException("Defina OAUTH_CLIENT_ID e OAUTH_CLIENT_SECRET.");
        }
        this.credencial = (cliente.id() + ":" + cliente.segredo()).getBytes(StandardCharsets.UTF_8);
    }

    public boolean autenticado(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Basic ", 0, 6)) {
            return false;
        }
        try {
            byte[] recebido = Base64.getDecoder().decode(authorization.substring(6).trim());
            return MessageDigest.isEqual(credencial, recebido);
        } catch (IllegalArgumentException base64Invalido) {
            return false;
        }
    }

    private static boolean vazio(String valor) { return valor == null || valor.isBlank(); }
}
