package br.edu.utfpr.borafazer;

import br.edu.utfpr.borafazer.model.Categoria;
import br.edu.utfpr.borafazer.model.Prioridade;
import br.edu.utfpr.borafazer.model.StatusTarefa;
import br.edu.utfpr.borafazer.model.Tarefa;
import br.edu.utfpr.borafazer.model.TipoAtividade;
import br.edu.utfpr.borafazer.model.Usuario;
import br.edu.utfpr.borafazer.repository.CategoriaRepository;
import br.edu.utfpr.borafazer.repository.TarefaRepository;
import br.edu.utfpr.borafazer.repository.UsuarioRepository;
import br.edu.utfpr.borafazer.service.StatusService;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("mysql-it")
@Transactional
class DatabaseIT {

    @Autowired private UsuarioRepository usuarios;
    @Autowired private CategoriaRepository categorias;
    @Autowired private TarefaRepository tarefas;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private Flyway flyway;
    @Autowired private StatusService status;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void migrationsSaoValidasEReexecucaoNaoAlteraBanco() {
        flyway.validate();
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(jdbc.queryForList(
            "SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank", String.class))
            .containsExactly("1", "2", "3", "4", "5");
        assertThat(status.consultar().status()).isEqualTo("UP");
    }

    @Test
    void persisteCompromissoComCategoriaEConsultaPorProprietario() {
        Usuario usuario = novoUsuario();
        Categoria categoria = categorias.saveAndFlush(new Categoria("Estudos", usuario));
        Tarefa compromisso = new Tarefa("Apresentação do projeto", usuario);
        compromisso.setDescricao("Revisar a integração com MySQL");
        compromisso.setTipo(TipoAtividade.COMPROMISSO);
        compromisso.setCategoria(categoria);
        compromisso.setDataPrazo(LocalDate.of(2026, 11, 10));
        compromisso.setHorario(LocalTime.of(14, 30));
        compromisso.setPrioridade(Prioridade.ALTA);
        compromisso.setStatus(StatusTarefa.EM_ANDAMENTO);
        Long id = tarefas.saveAndFlush(compromisso).getId();
        entityManager.clear();

        Tarefa carregada = tarefas.findByIdAndUsuarioId(id, usuario.getId()).orElseThrow();
        assertThat(carregada.getTipo()).isEqualTo(TipoAtividade.COMPROMISSO);
        assertThat(carregada.getCategoria().getNome()).isEqualTo("Estudos");
        assertThat(carregada.getDataPrazo()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(carregada.getHorario()).isEqualTo(LocalTime.of(14, 30));
        assertThat(carregada.getPrioridade()).isEqualTo(Prioridade.ALTA);
        assertThat(carregada.getStatus()).isEqualTo(StatusTarefa.EM_ANDAMENTO);
        assertThat(carregada.getCriadoEm()).isNotNull();
        assertThat(carregada.getAtualizadoEm()).isNotNull();
        assertThat(tarefas.findByIdAndUsuarioId(id, novoUsuario().getId())).isEmpty();
    }

    @Test
    void impedeEmailDuplicado() {
        Usuario usuario = novoUsuario();
        assertThatThrownBy(() -> usuarios.saveAndFlush(new Usuario("Outro", usuario.getEmail(), "hash-teste")))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void categoriaPodeRepetirEntreUsuariosMasNaoParaMesmoUsuario() {
        Usuario usuario = novoUsuario();
        categorias.saveAndFlush(new Categoria("Pessoal", usuario));
        categorias.saveAndFlush(new Categoria("Pessoal", novoUsuario()));
        assertThatThrownBy(() -> categorias.saveAndFlush(new Categoria("Pessoal", usuario)))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void bancoRejeitaCategoriaDeOutroUsuario() {
        Usuario proprietario = novoUsuario();
        Categoria categoriaAlheia = categorias.saveAndFlush(new Categoria("Privada", novoUsuario()));
        Tarefa tarefa = new Tarefa("Minha tarefa", proprietario);
        tarefa.setCategoria(categoriaAlheia);
        assertThatThrownBy(() -> tarefas.saveAndFlush(tarefa))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void bancoRejeitaStatusInvalidoMesmoForaDoJpa() {
        Usuario usuario = novoUsuario();
        // MySQL reporta CHECK com SQLState HY000; o tradutor JDBC o classifica como não categorizado.
        assertThatThrownBy(() -> jdbc.update(
            "INSERT INTO tarefas (usuario_id, titulo, status) VALUES (?, ?, ?)",
            usuario.getId(), "Teste da restrição", "INVALIDO"))
            .isInstanceOf(UncategorizedSQLException.class)
            .satisfies(erro -> assertThat(((UncategorizedSQLException) erro).getSQLException().getErrorCode())
                .isEqualTo(3819));
    }

    @Test
    void insercaoLegadaSemAtivoMantemUsuarioAtivo() {
        String email = UUID.randomUUID() + "@example.com";
        jdbc.update("INSERT INTO usuarios (nome, email, senha_hash) VALUES (?, ?, ?)", "Legado", email, "hash-teste");
        assertThat(usuarios.findByEmailIgnoreCase(email).orElseThrow().getAtivo()).isTrue();
    }

    @Test
    void permissoesSaoCadastradasPelaMigration() {
        assertThat(jdbc.queryForList("SELECT descricao FROM permissoes ORDER BY id", String.class))
            .containsExactly("ROLE_ADMINISTRAR", "ROLE_PESQUISAR_CATEGORIA", "ROLE_CADASTRAR_CATEGORIA",
                "ROLE_REMOVER_CATEGORIA", "ROLE_PESQUISAR_TAREFA", "ROLE_CADASTRAR_TAREFA", "ROLE_REMOVER_TAREFA");
    }

    private Usuario novoUsuario() {
        return usuarios.saveAndFlush(new Usuario("Usuário de teste", UUID.randomUUID() + "@example.com", "hash-teste"));
    }
}
