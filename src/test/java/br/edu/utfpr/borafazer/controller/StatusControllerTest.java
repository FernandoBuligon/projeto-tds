package br.edu.utfpr.borafazer.controller;

import br.edu.utfpr.borafazer.service.StatusService;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StatusControllerTest {

    @Test
    void retorna200QuandoBancoResponde() throws Exception {
        api(() -> 1).perform(get("/api/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.aplicacao").value("BoraFazer"))
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.banco").value("MySQL"));
    }

    @Test
    void retorna503SemExporDetalhesDaConexao() throws Exception {
        api(() -> { throw new DataAccessResourceFailureException("credencial-secreta"); })
            .perform(get("/api/status"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.status").value("DOWN"))
            .andExpect(content().string(not(containsString("credencial-secreta"))));
    }

    @Test
    void naoConfirmaSaudeComRespostaInesperada() throws Exception {
        api(() -> null).perform(get("/api/status"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.status").value("DOWN"));
    }

    @Test
    void endpointAceitaApenasConsulta() throws Exception {
        api(() -> 1).perform(post("/api/status"))
            .andExpect(status().isMethodNotAllowed());
    }

    private MockMvc api(Supplier<Integer> consulta) {
        JdbcTemplate jdbc = new JdbcTemplate() {
            @Override
            public <T> T queryForObject(String sql, Class<T> tipo) {
                return tipo.cast(consulta.get());
            }
        };
        return MockMvcBuilders.standaloneSetup(new StatusController(new StatusService(jdbc))).build();
    }
}
