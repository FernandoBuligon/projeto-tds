package br.edu.utfpr.borafazer.security;

import br.edu.utfpr.borafazer.controller.StatusController;
import br.edu.utfpr.borafazer.controller.TarefaController;
import br.edu.utfpr.borafazer.dto.StatusResponse;
import br.edu.utfpr.borafazer.service.StatusService;
import br.edu.utfpr.borafazer.service.TarefaService;
import jakarta.servlet.http.Cookie;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {TarefaController.class, StatusController.class, TokenController.class})
@Import({SegurancaConfig.class, OAuthSecurityConfig.class, TokenService.class, ClienteOAuth.class, Acesso.class})
@TestPropertySource(properties = {
    "borafazer.seguranca.jwt.segredo=segredo-de-teste-com-mais-de-32-bytes-0123456789",
    "borafazer.seguranca.cliente.id=borafazer-web",
    "borafazer.seguranca.cliente.segredo=segredo-cliente",
    "borafazer.seguranca.origens-permitidas=http://localhost:4200"})
class OAuthSecurityTest {
    private static final String EMAIL = "ana@example.com";
    private static final String CLIENTE = "Basic " + Base64.getEncoder().encodeToString("borafazer-web:segredo-cliente".getBytes());

    @Autowired MockMvc api;
    @Autowired JsonMapper json;
    @MockitoBean AppUserDetailsService usuarios;
    @MockitoBean TarefaService tarefas;
    @MockitoBean StatusService status;

    @BeforeEach
    void preparar() {
        when(usuarios.loadUserByUsername(EMAIL)).thenAnswer(i -> UsuariosDeTeste.usuario(1L, EMAIL, true, Permissoes.PADRAO));
        when(tarefas.pesquisar(any(), anyInt(), anyInt())).thenReturn(Page.empty());
        when(status.consultar()).thenReturn(new StatusResponse("BoraFazer", "UP", "MySQL"));
    }

    private MockHttpServletRequestBuilder token(String grantType) {
        return post("/oauth/token").header(HttpHeaders.AUTHORIZATION, CLIENTE)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("grant_type", grantType);
    }

    private MvcResult login() throws Exception {
        return api.perform(token("password").param("username", EMAIL).param("password", UsuariosDeTeste.SENHA))
            .andExpect(status().isOk()).andReturn();
    }

    private String accessToken(MvcResult resultado) throws Exception {
        return json.readTree(resultado.getResponse().getContentAsString()).get("access_token").asString();
    }

    @Test
    void recursosExigemTokenMasStatusECadastroSaoPublicos() throws Exception {
        api.perform(get("/api/tarefas").param("usuarioId", "1")).andExpect(status().isUnauthorized());
        api.perform(get("/api/tarefas").param("usuarioId", "1").header(HttpHeaders.AUTHORIZATION, "Bearer invalido"))
            .andExpect(status().isUnauthorized());
        api.perform(get("/api/status")).andExpect(status().isOk());
    }

    @Test
    void passwordFlowEmiteAccessTokenERefreshTokenEmCookieHttpOnly() throws Exception {
        MvcResult resultado = api.perform(token("password").param("username", EMAIL).param("password", UsuariosDeTeste.SENHA))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
            .andExpect(jsonPath("$.token_type").value("bearer"))
            .andExpect(jsonPath("$.expires_in").value(1800))
            .andExpect(jsonPath("$.usuario_id").value(1))
            .andExpect(jsonPath("$.refresh_token").doesNotExist())
            .andExpect(cookie().httpOnly("refreshToken", true))
            .andExpect(cookie().path("refreshToken", "/oauth/token"))
            .andExpect(cookie().sameSite("refreshToken", "Strict"))
            .andReturn();
        api.perform(get("/api/tarefas").param("usuarioId", "1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken(resultado)))
            .andExpect(status().isOk());
    }

    @Test
    void rejeitaClienteSenhaUsuarioInativoEGrantDesconhecido() throws Exception {
        api.perform(token("password").header(HttpHeaders.AUTHORIZATION, "Basic " + Base64.getEncoder()
                .encodeToString("borafazer-web:errado".getBytes())).param("username", EMAIL).param("password", UsuariosDeTeste.SENHA))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("invalid_client"));
        api.perform(token("password").param("username", EMAIL).param("password", "senha-errada"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_grant"));
        when(usuarios.loadUserByUsername("x@example.com")).thenThrow(new UsernameNotFoundException("x"));
        api.perform(token("password").param("username", "x@example.com").param("password", UsuariosDeTeste.SENHA))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_grant"));
        when(usuarios.loadUserByUsername("inativo@example.com"))
            .thenReturn(UsuariosDeTeste.usuario(2L, "inativo@example.com", false, Permissoes.PADRAO));
        api.perform(token("password").param("username", "inativo@example.com").param("password", UsuariosDeTeste.SENHA))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_grant"));
        api.perform(token("client_credentials")).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("unsupported_grant_type"));
    }

    @Test
    void refreshTokenDoCookieRenovaOAccessTokenMasNaoAcessaAApi() throws Exception {
        Cookie refresh = login().getResponse().getCookie("refreshToken");
        assertThat(refresh).isNotNull();
        MvcResult renovado = api.perform(token("refresh_token").cookie(refresh))
            .andExpect(status().isOk()).andExpect(jsonPath("$.access_token").isString())
            .andExpect(cookie().exists("refreshToken")).andReturn();
        api.perform(get("/api/tarefas").param("usuarioId", "1").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken(renovado)))
            .andExpect(status().isOk());
        api.perform(get("/api/tarefas").param("usuarioId", "1").header(HttpHeaders.AUTHORIZATION, "Bearer " + refresh.getValue()))
            .andExpect(status().isUnauthorized());
        api.perform(token("refresh_token")).andExpect(status().isBadRequest());
        api.perform(token("refresh_token").cookie(new Cookie("refreshToken", "adulterado")))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    @Test
    void accessTokenNaoServeComoRefreshEUsuarioDesativadoNaoRenova() throws Exception {
        MvcResult resultado = login();
        api.perform(token("refresh_token").cookie(new Cookie("refreshToken", accessToken(resultado))))
            .andExpect(status().isBadRequest());
        when(usuarios.loadUserByUsername(EMAIL)).thenReturn(UsuariosDeTeste.usuario(1L, EMAIL, false, Permissoes.PADRAO));
        api.perform(token("refresh_token").cookie(resultado.getResponse().getCookie("refreshToken")))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    @Test
    void semPermissaoRetorna403() throws Exception {
        when(usuarios.loadUserByUsername(EMAIL)).thenReturn(UsuariosDeTeste.usuario(1L, EMAIL, true, List.of()));
        api.perform(get("/api/tarefas").param("usuarioId", "1").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken(login())))
            .andExpect(status().isForbidden());
    }

    @Test
    void logoutRemoveOCookieDoRefreshToken() throws Exception {
        String access = accessToken(login());
        api.perform(delete("/tokens/revoke")).andExpect(status().isUnauthorized());
        api.perform(delete("/tokens/revoke").header(HttpHeaders.AUTHORIZATION, "Bearer " + access))
            .andExpect(status().isNoContent())
            .andExpect(cookie().maxAge("refreshToken", 0))
            .andExpect(cookie().path("refreshToken", "/oauth/token"));
    }

    @Test
    void corsPermiteSomenteOrigensConfiguradasComCredenciais() throws Exception {
        api.perform(options("/oauth/token").header(HttpHeaders.ORIGIN, "http://localhost:4200")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"))
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"))
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, containsString("authorization")));
        api.perform(options("/oauth/token").header(HttpHeaders.ORIGIN, "http://malicioso.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
            .andExpect(status().isForbidden());
    }
}
