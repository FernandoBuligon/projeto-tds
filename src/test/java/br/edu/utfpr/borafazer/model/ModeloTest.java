package br.edu.utfpr.borafazer.model;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class ModeloTest {

    @Test
    void hashDeSenhaNaoApareceNaSerializacao() {
        Usuario usuario = new Usuario("Fernando", "fernando@example.com", "hash-confidencial");
        String json = JsonMapper.builder().build().writeValueAsString(usuario);
        assertThat(json).contains("Fernando").doesNotContain("senhaHash", "hash-confidencial");
    }

    @Test
    void rejeitaUsuarioSemNomeEComEmailInvalido() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(new Usuario("", "invalido", "hash")))
                .extracting(violacao -> violacao.getPropertyPath().toString())
                .contains("nome", "email");
        }
    }

    @Test
    void tarefaExigeTituloEProprietario() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(new Tarefa("", null)))
                .extracting(violacao -> violacao.getPropertyPath().toString())
                .contains("titulo", "usuario");
        }
    }
    @Test
    void categoriaExigeNomeEProprietario() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(new Categoria(" ", null)))
                .extracting(violacao -> violacao.getPropertyPath().toString())
                .contains("nome", "usuario");
        }
    }

    @Test
    void usuarioAtivoPorPadraoNaoAceitaEstadoNulo() {
        Usuario usuario = new Usuario("Ana", "ana@example.com", "hash");
        assertThat(usuario.getAtivo()).isTrue();
        usuario.setAtivo(null);
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(usuario))
                .extracting(violacao -> violacao.getPropertyPath().toString()).contains("ativo");
        }
    }

    @Test
    void tarefaExigeEnumsValidos() {
        Tarefa tarefa = new Tarefa("Estudar", new Usuario("Ana", "ana@example.com", "hash"));
        tarefa.setTipo(null);
        tarefa.setStatus(null);
        tarefa.setPrioridade(null);
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(tarefa))
                .extracting(violacao -> violacao.getPropertyPath().toString())
                .contains("tipo", "status", "prioridade");
        }
    }
}
