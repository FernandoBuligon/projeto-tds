package br.edu.utfpr.borafazer.security;

import br.edu.utfpr.borafazer.controller.TarefaController;
import br.edu.utfpr.borafazer.service.TarefaService;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Com o profile basic-security a API aceita HTTP Basic e não usa tokens. */
@WebMvcTest(controllers = TarefaController.class)
@ActiveProfiles("basic-security")
@Import({SegurancaConfig.class, BasicSecurityConfig.class, Acesso.class})
class BasicSecurityTest {
    private static final String EMAIL = "ana@example.com";

    @Autowired MockMvc api;
    @MockitoBean AppUserDetailsService usuarios;
    @MockitoBean TarefaService tarefas;

    @BeforeEach
    void preparar() {
        when(usuarios.loadUserByUsername(EMAIL)).thenAnswer(i -> UsuariosDeTeste.usuario(1L, EMAIL, true, Permissoes.PADRAO));
        when(tarefas.pesquisar(any(), anyInt(), anyInt())).thenReturn(Page.empty());
    }

    private static String basic(String senha) {
        return "Basic " + Base64.getEncoder().encodeToString((EMAIL + ":" + senha).getBytes());
    }

    @Test
    void autenticaComEmailESenhaDoBanco() throws Exception {
        api.perform(get("/api/tarefas").param("usuarioId", "1").header(HttpHeaders.AUTHORIZATION, basic(UsuariosDeTeste.SENHA)))
            .andExpect(status().isOk());
    }

    @Test
    void rejeitaSenhaIncorretaEAusenciaDeCredenciais() throws Exception {
        api.perform(get("/api/tarefas").param("usuarioId", "1").header(HttpHeaders.AUTHORIZATION, basic("senha-errada")))
            .andExpect(status().isUnauthorized());
        api.perform(get("/api/tarefas").param("usuarioId", "1")).andExpect(status().isUnauthorized());
    }
}
