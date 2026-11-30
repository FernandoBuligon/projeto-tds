package br.edu.utfpr.borafazer;

import br.edu.utfpr.borafazer.model.Categoria;
import br.edu.utfpr.borafazer.model.Prioridade;
import br.edu.utfpr.borafazer.model.StatusTarefa;
import br.edu.utfpr.borafazer.model.TipoAtividade;
import br.edu.utfpr.borafazer.model.Tarefa;
import br.edu.utfpr.borafazer.model.Usuario;
import br.edu.utfpr.borafazer.repository.CategoriaRepository;
import br.edu.utfpr.borafazer.repository.TarefaRepository;
import br.edu.utfpr.borafazer.repository.UsuarioRepository;
import br.edu.utfpr.borafazer.security.Permissoes;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("mysql-it")
@Transactional
class ApiIT {
    private static final String CLIENTE = "Basic " + Base64.getEncoder()
        .encodeToString("borafazer-web:segredo-cliente-teste".getBytes());

    @Autowired WebApplicationContext contexto;
    /** Requisições autenticadas como administrador, que acessa dados de qualquer usuário. */
    MockMvc api;
    /** Requisições sem credenciais, para exercitar o fluxo real de cadastro e login. */
    MockMvc anonimo;
    @Autowired JsonMapper json;
    @Autowired UsuarioRepository usuarios;
    @Autowired CategoriaRepository categorias;
    @Autowired TarefaRepository tarefas;
    @Autowired EntityManager entityManager;

    @BeforeEach
    void configurar() {
        List<String> todas = new ArrayList<>(Permissoes.PADRAO);
        todas.add(Permissoes.ADMINISTRAR);
        api = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity())
            .defaultRequest(get("/").with(jwt().authorities(todas.stream().map(SimpleGrantedAuthority::new).toArray(SimpleGrantedAuthority[]::new))))
            .build();
        anonimo = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    private Usuario usuario() {
        return usuarios.saveAndFlush(new Usuario("Ana", UUID.randomUUID() + "@example.com", "hash-teste"));
    }

    private String categoria(Long usuarioId, String nome) {
        return "{\"nome\":\"" + nome + "\",\"usuarioId\":" + usuarioId + "}";
    }

    private String tarefa(Long usuarioId, Long categoriaId) {
        return """
            {"titulo":"Estudar Java","descricao":"Revisar exercícios","tipo":"TAREFA",
             "dataPrazo":"2026-11-10","horario":"14:30:00","prioridade":"ALTA","status":"PENDENTE",
             "usuarioId":%d,"categoriaId":%s}
            """.formatted(usuarioId, categoriaId);
    }

    private long id(MvcResult resultado) throws Exception {
        return json.readTree(resultado.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void cicloDeVidaDeUsuarioSemExporHash() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String corpo = "{\"nome\":\"Ana\",\"email\":\"" + email + "\",\"senha\":\"senha-confidencial\"}";
        long id = id(api.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated()).andExpect(header().string("Location", matchesPattern("http://localhost/api/usuarios/\\d+")))
            .andExpect(jsonPath("$.ativo").value(true)).andExpect(content().string(not(containsString("senha-confidencial"))))
            .andReturn());
        api.perform(get("/api/usuarios/{id}", id)).andExpect(status().isOk()).andExpect(jsonPath("$.senhaHash").doesNotExist());
        api.perform(get("/api/usuarios")).andExpect(status().isOk());
        api.perform(put("/api/usuarios/{id}", id).contentType(MediaType.APPLICATION_JSON).content(corpo.replace("Ana", "Ana Maria")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Ana Maria"));
        api.perform(patch("/api/usuarios/{id}/ativo", id).contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":false}"))
            .andExpect(status().isNoContent());
        api.perform(get("/api/usuarios/{id}", id)).andExpect(jsonPath("$.ativo").value(false));
        api.perform(delete("/api/usuarios/{id}", id)).andExpect(status().isNoContent());
        api.perform(get("/api/usuarios/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void cicloDeVidaDeCategoria() throws Exception {
        Long usuarioId = usuario().getId();
        long id = id(api.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON).content(categoria(usuarioId, "Estudos")))
            .andExpect(status().isCreated()).andExpect(header().exists("Location")).andReturn());
        api.perform(get("/api/categorias").param("usuarioId", usuarioId.toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].nome").value("Estudos"));
        api.perform(put("/api/categorias/{id}", id).contentType(MediaType.APPLICATION_JSON).content(categoria(usuarioId, "Faculdade")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Faculdade"));
        api.perform(get("/api/categorias/{id}", id)).andExpect(status().isOk());
        api.perform(delete("/api/categorias/{id}", id)).andExpect(status().isNoContent());
        api.perform(get("/api/categorias/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void cicloDeVidaDeTarefaComRelacionamentosEDatas() throws Exception {
        Usuario usuario = usuario();
        Categoria categoria = categorias.saveAndFlush(new Categoria("Estudos", usuario));
        String corpo = tarefa(usuario.getId(), categoria.getId());
        long id = id(api.perform(post("/api/tarefas").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.dataPrazo").value("2026-11-10"))
            .andExpect(jsonPath("$.usuario.nome").value("Ana"))
            .andExpect(jsonPath("$.categoria.nome").value("Estudos")).andReturn());
        entityManager.clear();
        api.perform(get("/api/tarefas/{id}", id)).andExpect(status().isOk()).andExpect(jsonPath("$.categoria.nome").value("Estudos"));
        api.perform(put("/api/tarefas/{id}", id).contentType(MediaType.APPLICATION_JSON).content(corpo.replace("Estudar Java", "Estudar JPA")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("Estudar JPA"));
        api.perform(patch("/api/tarefas/{id}/status", id).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONCLUIDA\"}"))
            .andExpect(status().isNoContent());
        api.perform(get("/api/tarefas/{id}", id)).andExpect(jsonPath("$.status").value("CONCLUIDA"))
            .andExpect(jsonPath("$.titulo").value("Estudar JPA"));
        api.perform(delete("/api/tarefas/{id}", id)).andExpect(status().isNoContent());
        api.perform(get("/api/tarefas/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void rejeitaAtributosDesconhecidosETiposInvalidos() throws Exception {
        Long usuarioId = usuario().getId();
        String corpo = tarefa(usuarioId, null);
        for (String invalido : new String[] {
                corpo.replace("\"titulo\"", "\"atributoDesconhecido\""),
                corpo.replace("TAREFA", "INVALIDO"), corpo.replace("2026-11-10", "10/11/2026"),
                corpo.replace("2026-11-10", "2026-02-30"), "{", "[]"}) {
            api.perform(post("/api/tarefas").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
    }

    @Test
    void validaTodosOsContratosDeEntrada() throws Exception {
        for (String recurso : new String[] {"usuarios", "categorias", "tarefas"}) {
            api.perform(post("/api/" + recurso).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros").isArray());
        }
        api.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\" \",\"email\":\"invalido\",\"senha\":\"senha-forte-123\"}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros", hasSize(2)));
        api.perform(patch("/api/usuarios/1/ativo").contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":null}"))
            .andExpect(status().isBadRequest());
        api.perform(patch("/api/tarefas/1/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":null}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaReferenciasInexistentes() throws Exception {
        Long usuarioId = usuario().getId();
        api.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON).content(categoria(Long.MAX_VALUE, "Estudos")))
            .andExpect(status().isNotFound());
        api.perform(post("/api/tarefas").contentType(MediaType.APPLICATION_JSON).content(tarefa(usuarioId, Long.MAX_VALUE)))
            .andExpect(status().isNotFound());
        for (String recurso : new String[] {"usuarios", "categorias", "tarefas"}) {
            api.perform(delete("/api/" + recurso + "/" + Long.MAX_VALUE)).andExpect(status().isNotFound());
        }
    }

    @Test
    void rejeitaCategoriaDeOutroUsuarioETransferencias() throws Exception {
        Usuario dono = usuario();
        Usuario outro = usuario();
        Categoria categoria = categorias.saveAndFlush(new Categoria("Privada", outro));
        api.perform(post("/api/tarefas").contentType(MediaType.APPLICATION_JSON).content(tarefa(dono.getId(), categoria.getId())))
            .andExpect(status().isBadRequest());
        api.perform(put("/api/categorias/{id}", categoria.getId()).contentType(MediaType.APPLICATION_JSON)
            .content(categoria(dono.getId(), "Privada"))).andExpect(status().isBadRequest());
    }

    @Test
    void usuarioInativoNaoPodeSalvarTarefaMasPodeConsultarEExcluir() throws Exception {
        Usuario dono = usuario();
        Tarefa existente = tarefas.saveAndFlush(new Tarefa("Antiga", dono));
        api.perform(patch("/api/usuarios/{id}/ativo", dono.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":false}"))
            .andExpect(status().isNoContent());
        api.perform(post("/api/tarefas").contentType(MediaType.APPLICATION_JSON).content(tarefa(dono.getId(), null)))
            .andExpect(status().isBadRequest());
        api.perform(put("/api/tarefas/{id}", existente.getId()).contentType(MediaType.APPLICATION_JSON).content(tarefa(dono.getId(), null)))
            .andExpect(status().isBadRequest());
        api.perform(patch("/api/tarefas/{id}/status", existente.getId()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"CONCLUIDA\"}")).andExpect(status().isBadRequest());
        api.perform(get("/api/tarefas/{id}", existente.getId())).andExpect(status().isOk());
        api.perform(delete("/api/tarefas/{id}", existente.getId())).andExpect(status().isNoContent());
    }

    @Test
    void combinaFiltrosEPaginacaoSemMisturarUsuarios() throws Exception {
        Usuario dono = usuario();
        Categoria categoria = categorias.saveAndFlush(new Categoria("Estudos", dono));
        for (int i = 0; i < 3; i++) {
            api.perform(post("/api/tarefas").contentType(MediaType.APPLICATION_JSON).content(tarefa(dono.getId(), categoria.getId())))
                .andExpect(status().isCreated());
        }
        api.perform(post("/api/tarefas").contentType(MediaType.APPLICATION_JSON).content(tarefa(usuario().getId(), null)))
            .andExpect(status().isCreated());
        api.perform(get("/api/tarefas").param("usuarioId", dono.getId().toString()).param("titulo", "java")
                .param("status", "PENDENTE").param("prioridade", "ALTA").param("tipo", "TAREFA")
                .param("categoriaId", categoria.getId().toString()).param("dataPrazoDe", "2026-11-10")
                .param("dataPrazoAte", "2026-11-10").param("page", "1").param("size", "2"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].categoria.nome").value("Estudos"));
        api.perform(get("/api/tarefas").param("usuarioId", dono.getId().toString()).param("status", "CONCLUIDA"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        api.perform(get("/api/tarefas").param("usuarioId", dono.getId().toString()).param("page", "99"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void rejeitaParametrosDePesquisaInvalidos() throws Exception {
        String usuarioId = usuario().getId().toString();
        api.perform(get("/api/tarefas")).andExpect(status().isBadRequest());
        for (String[] parametro : new String[][] {{"status", "INVALIDO"}, {"dataPrazoDe", "ontem"},
                {"page", "-1"}, {"size", "0"}, {"size", "101"}, {"page", "abc"}}) {
            api.perform(get("/api/tarefas").param("usuarioId", usuarioId).param(parametro[0], parametro[1]))
                .andExpect(status().isBadRequest());
        }
        api.perform(get("/api/tarefas").param("usuarioId", "0")).andExpect(status().isBadRequest());
        api.perform(get("/api/tarefas").param("usuarioId", usuarioId)
            .param("dataPrazoDe", "2026-11-20").param("dataPrazoAte", "2026-11-10"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void emailDuplicadoRetorna409SemExporSqlOuHash() throws Exception {
        Usuario existente = usuario();
        String corpo = "{\"nome\":\"Outro\",\"email\":\"" + existente.getEmail() + "\",\"senha\":\"segredo-forte\"}";
        api.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isConflict()).andExpect(header().doesNotExist("Location"))
            .andExpect(content().string(not(containsString("INSERT"))))
            .andExpect(content().string(not(containsString("segredo"))));
    }

    @Test
    void categoriaDuplicadaParaMesmoUsuarioRetorna409() throws Exception {
        Usuario dono = usuario();
        categorias.saveAndFlush(new Categoria("Estudos", dono));
        api.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON).content(categoria(dono.getId(), "Estudos")))
            .andExpect(status().isConflict()).andExpect(header().doesNotExist("Location"));
    }

    @Test
    void exclusaoDeCategoriaReferenciadaRetorna409() throws Exception {
        Usuario dono = usuario();
        Categoria categoria = categorias.saveAndFlush(new Categoria("Estudos", dono));
        Tarefa tarefa = new Tarefa("Estudar", dono);
        tarefa.setCategoria(categoria);
        tarefas.saveAndFlush(tarefa);
        entityManager.clear();
        api.perform(delete("/api/categorias/{id}", categoria.getId())).andExpect(status().isConflict());
    }

    @Test
    void exclusaoDeUsuarioReferenciadoRetorna409() throws Exception {
        Usuario dono = usuario();
        tarefas.saveAndFlush(new Tarefa("Estudar", dono));
        entityManager.clear();
        api.perform(delete("/api/usuarios/{id}", dono.getId())).andExpect(status().isConflict());
    }

    @Test
    void tituloDaPesquisaTrataCuringasComoTextoLiteral() throws Exception {
        Usuario dono = usuario();
        tarefas.saveAndFlush(new Tarefa("100% concluído", dono));
        tarefas.saveAndFlush(new Tarefa("Outro título", dono));
        api.perform(get("/api/tarefas").param("usuarioId", dono.getId().toString()).param("titulo", "%"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void cadaFiltroSelecionaSomenteOsRegistrosCorrespondentes() throws Exception {
        Usuario dono = usuario();
        Categoria primeira = categorias.saveAndFlush(new Categoria("Primeira", dono));
        Categoria segunda = categorias.saveAndFlush(new Categoria("Segunda", dono));
        Tarefa estudo = new Tarefa("Estudar Java", dono);
        estudo.setCategoria(primeira);
        estudo.setDataPrazo(java.time.LocalDate.of(2026, 11, 10));
        estudo.setPrioridade(Prioridade.ALTA);
        tarefas.saveAndFlush(estudo);
        Tarefa consulta = new Tarefa("Consulta", dono);
        consulta.setCategoria(segunda);
        consulta.setDataPrazo(java.time.LocalDate.of(2026, 11, 20));
        consulta.setPrioridade(Prioridade.BAIXA);
        consulta.setStatus(StatusTarefa.CONCLUIDA);
        consulta.setTipo(TipoAtividade.COMPROMISSO);
        tarefas.saveAndFlush(consulta);
        tarefas.saveAndFlush(new Tarefa("Sem prazo", dono));
        for (String[] filtro : new String[][] {{"titulo", "java", "Estudar Java"},
                {"prioridade", "ALTA", "Estudar Java"}, {"status", "CONCLUIDA", "Consulta"},
                {"tipo", "COMPROMISSO", "Consulta"}, {"categoriaId", segunda.getId().toString(), "Consulta"},
                {"dataPrazoDe", "2026-11-11", "Consulta"}, {"dataPrazoAte", "2026-11-19", "Estudar Java"}}) {
            api.perform(get("/api/tarefas").param("usuarioId", dono.getId().toString()).param(filtro[0], filtro[1]))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].titulo").value(filtro[2]));
        }
    }

    @Test
    void categoriasSaoOrdenadasESeparadasPorUsuario() throws Exception {
        Usuario dono = usuario();
        categorias.saveAndFlush(new Categoria("Zebra", dono));
        categorias.saveAndFlush(new Categoria("Abelha", dono));
        categorias.saveAndFlush(new Categoria("Alheia", usuario()));
        api.perform(get("/api/categorias").param("usuarioId", dono.getId().toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].nome").value("Abelha")).andExpect(jsonPath("$[1].nome").value("Zebra"));
    }

    private String cadastrarELogar(String email) throws Exception {
        anonimo.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Bia\",\"email\":\"" + email + "\",\"senha\":\"senha-forte-123\"}"))
            .andExpect(status().isCreated());
        MvcResult login = anonimo.perform(post("/oauth/token").header(HttpHeaders.AUTHORIZATION, CLIENTE)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("grant_type", "password").param("username", email).param("password", "senha-forte-123"))
            .andExpect(status().isOk()).andExpect(cookie().httpOnly("refreshToken", true)).andReturn();
        return "Bearer " + json.readTree(login.getResponse().getContentAsString()).get("access_token").asString();
    }

    @Test
    void cadastroPublicoGravaHashBCryptELoginLiberaSomenteOsPropriosDados() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String token = cadastrarELogar(email);
        Usuario bia = usuarios.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(bia.getSenhaHash()).startsWith("$2").doesNotContain("senha-forte-123");

        anonimo.perform(post("/api/categorias").header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON).content(categoria(bia.getId(), "Minha")))
            .andExpect(status().isCreated());
        anonimo.perform(get("/api/usuarios/{id}", bia.getId()).header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isOk());

        Usuario outro = usuario();
        Categoria alheia = categorias.saveAndFlush(new Categoria("Alheia", outro));
        Tarefa tarefaAlheia = tarefas.saveAndFlush(new Tarefa("Alheia", outro));
        anonimo.perform(get("/api/categorias/{id}", alheia.getId()).header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isNotFound());
        anonimo.perform(delete("/api/tarefas/{id}", tarefaAlheia.getId()).header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isNotFound());
        anonimo.perform(get("/api/tarefas").param("usuarioId", outro.getId().toString()).header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isForbidden());
        anonimo.perform(post("/api/categorias").header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON).content(categoria(outro.getId(), "Invasao")))
            .andExpect(status().isForbidden());
        anonimo.perform(get("/api/usuarios/{id}", outro.getId()).header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isNotFound());
        anonimo.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isForbidden());
        anonimo.perform(patch("/api/usuarios/{id}/ativo", bia.getId()).header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":false}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void recursosExigemAutenticacao() throws Exception {
        anonimo.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        anonimo.perform(get("/api/tarefas").param("usuarioId", "1")).andExpect(status().isUnauthorized());
        anonimo.perform(post("/oauth/token").header(HttpHeaders.AUTHORIZATION, CLIENTE)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("grant_type", "password").param("username", "nao@existe.com").param("password", "qualquer-senha"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    @Test
    void statusDoCheckpoint1ContinuaDisponivel() throws Exception {
        anonimo.perform(get("/api/status")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }
}
