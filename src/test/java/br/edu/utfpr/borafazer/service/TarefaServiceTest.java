package br.edu.utfpr.borafazer.service;

import br.edu.utfpr.borafazer.dto.TarefaFiltro;
import br.edu.utfpr.borafazer.dto.TarefaInput;
import br.edu.utfpr.borafazer.dto.TarefaResponse;
import br.edu.utfpr.borafazer.exception.RecursoNaoEncontradoException;
import br.edu.utfpr.borafazer.exception.RegraNegocioException;
import br.edu.utfpr.borafazer.model.Categoria;
import br.edu.utfpr.borafazer.model.Prioridade;
import br.edu.utfpr.borafazer.model.StatusTarefa;
import br.edu.utfpr.borafazer.model.Tarefa;
import br.edu.utfpr.borafazer.model.TipoAtividade;
import br.edu.utfpr.borafazer.model.Usuario;
import br.edu.utfpr.borafazer.repository.TarefaRepository;
import br.edu.utfpr.borafazer.security.Acesso;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TarefaServiceTest {
    @Mock TarefaRepository tarefas;
    @Mock UsuarioService usuarios;
    @Mock CategoriaService categorias;
    @Mock Acesso acesso;
    TarefaService service;
    Usuario usuario;

    @BeforeEach
    void preparar() {
        service = new TarefaService(tarefas, usuarios, categorias, acesso);
        lenient().when(acesso.podeAcessar(any())).thenReturn(true);
        usuario = new Usuario("Ana", "ana@example.com", "hash");
        ReflectionTestUtils.setField(usuario, "id", 1L);
    }

    private TarefaInput entrada(Long categoriaId) {
        return new TarefaInput("Estudar", null, TipoAtividade.TAREFA, null, null,
            Prioridade.MEDIA, StatusTarefa.PENDENTE, 1L, categoriaId);
    }

    @Test
    void impedeCriacaoParaUsuarioInativo() {
        usuario.setAtivo(false);
        when(usuarios.buscar(1L)).thenReturn(usuario);
        assertThatThrownBy(() -> service.criar(entrada(null)))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("inativo");
        verifyNoInteractions(tarefas, categorias);
    }

    @Test
    void impedeCategoriaDeOutroUsuario() {
        Usuario outro = new Usuario("Bia", "bia@example.com", "hash");
        ReflectionTestUtils.setField(outro, "id", 2L);
        when(usuarios.buscar(1L)).thenReturn(usuario);
        when(categorias.buscar(3L)).thenReturn(new Categoria("Pessoal", outro));
        assertThatThrownBy(() -> service.criar(entrada(3L))).isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(tarefas);
    }

    @Test
    void permiteTarefaSemCategoria() {
        when(usuarios.buscar(1L)).thenReturn(usuario);
        when(tarefas.saveAndFlush(any(Tarefa.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        TarefaResponse resposta = service.criar(entrada(null));
        assertThat(resposta.titulo()).isEqualTo("Estudar");
        assertThat(resposta.categoria()).isNull();
        verifyNoInteractions(categorias);
    }

    @Test
    void recursoInexistenteRetornaExcecaoEspecifica() {
        when(tarefas.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.consultar(9L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void atualizacaoParcialPreservaDemaisCampos() {
        Tarefa tarefa = new Tarefa("Título original", usuario);
        tarefa.setDescricao("Descrição original");
        when(tarefas.findById(3L)).thenReturn(Optional.of(tarefa));
        service.atualizarStatus(3L, StatusTarefa.CONCLUIDA);
        assertThat(tarefa.getStatus()).isEqualTo(StatusTarefa.CONCLUIDA);
        assertThat(tarefa.getTitulo()).isEqualTo("Título original");
        assertThat(tarefa.getDescricao()).isEqualTo("Descrição original");
        verify(tarefas).flush();
    }

    @Test
    void impedeAtualizacaoParcialParaUsuarioInativo() {
        usuario.setAtivo(false);
        when(tarefas.findById(3L)).thenReturn(Optional.of(new Tarefa("Estudar", usuario)));
        assertThatThrownBy(() -> service.atualizarStatus(3L, StatusTarefa.CONCLUIDA))
            .isInstanceOf(RegraNegocioException.class);
        verify(tarefas, never()).flush();
    }

    @Test
    void impedeTransferenciaDeTarefa() {
        Usuario outro = new Usuario("Outro", "outro@example.com", "hash");
        ReflectionTestUtils.setField(outro, "id", 2L);
        when(tarefas.findById(3L)).thenReturn(Optional.of(new Tarefa("Original", outro)));
        assertThatThrownBy(() -> service.atualizar(3L, entrada(null)))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("transferir");
        verify(tarefas, never()).saveAndFlush(any());
    }

    @Test
    void tarefaDeOutroUsuarioEhTratadaComoInexistente() {
        when(tarefas.findById(3L)).thenReturn(Optional.of(new Tarefa("Alheia", usuario)));
        when(acesso.podeAcessar(1L)).thenReturn(false);
        assertThatThrownBy(() -> service.consultar(3L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.excluir(3L)).isInstanceOf(RecursoNaoEncontradoException.class);
        verify(tarefas, never()).delete(any(Tarefa.class));
    }

    @Test
    void naoCriaTarefaParaOutroUsuario() {
        doThrow(new org.springframework.security.access.AccessDeniedException("negado")).when(acesso).verificarUsuario(1L);
        assertThatThrownBy(() -> service.criar(entrada(null)))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verifyNoInteractions(tarefas, usuarios, categorias);
    }

    @Test
    void rejeitaIntervaloDeDatasInvertido() {
        when(usuarios.buscar(1L)).thenReturn(usuario);
        var filtro = new TarefaFiltro(1L, null, null, null, null, null,
            java.time.LocalDate.of(2026, 11, 20), java.time.LocalDate.of(2026, 11, 10));
        assertThatThrownBy(() -> service.pesquisar(filtro, 0, 20)).isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(tarefas);
    }

    @Test
    void rejeitaPaginacaoForaDosLimites() {
        when(usuarios.buscar(1L)).thenReturn(usuario);
        var filtro = new TarefaFiltro(1L, null, null, null, null, null, null, null);
        for (int[] pagina : new int[][] {{-1, 20}, {0, 0}, {0, 101}}) {
            assertThatThrownBy(() -> service.pesquisar(filtro, pagina[0], pagina[1]))
                .isInstanceOf(RegraNegocioException.class);
        }
        verifyNoInteractions(tarefas);
    }
}
