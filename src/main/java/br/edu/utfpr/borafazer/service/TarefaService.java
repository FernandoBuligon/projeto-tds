package br.edu.utfpr.borafazer.service;

import br.edu.utfpr.borafazer.dto.TarefaFiltro;
import br.edu.utfpr.borafazer.dto.TarefaInput;
import br.edu.utfpr.borafazer.dto.TarefaResponse;
import br.edu.utfpr.borafazer.exception.RecursoNaoEncontradoException;
import br.edu.utfpr.borafazer.exception.RegraNegocioException;
import br.edu.utfpr.borafazer.model.Categoria;
import br.edu.utfpr.borafazer.model.StatusTarefa;
import br.edu.utfpr.borafazer.model.Tarefa;
import br.edu.utfpr.borafazer.model.Usuario;
import br.edu.utfpr.borafazer.repository.TarefaRepository;
import br.edu.utfpr.borafazer.security.Acesso;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TarefaService {
    private final TarefaRepository tarefas;
    private final UsuarioService usuarios;
    private final CategoriaService categorias;
    private final Acesso acesso;

    public TarefaService(TarefaRepository tarefas, UsuarioService usuarios, CategoriaService categorias, Acesso acesso) {
        this.tarefas = tarefas;
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public Page<TarefaResponse> pesquisar(TarefaFiltro filtro, int pagina, int tamanho) {
        acesso.verificarUsuario(filtro.usuarioId());
        usuarios.buscar(filtro.usuarioId());
        if (pagina < 0 || tamanho < 1 || tamanho > 100) {
            throw new RegraNegocioException("page deve ser >= 0 e size deve estar entre 1 e 100.");
        }
        if (filtro.dataPrazoDe() != null && filtro.dataPrazoAte() != null
                && filtro.dataPrazoDe().isAfter(filtro.dataPrazoAte())) {
            throw new RegraNegocioException("A data inicial não pode ser posterior à data final.");
        }
        Specification<Tarefa> especificacao = (raiz, consulta, cb) -> {
            var condicoes = new ArrayList<Predicate>();
            condicoes.add(cb.equal(raiz.get("usuario").get("id"), filtro.usuarioId()));
            if (filtro.titulo() != null && !filtro.titulo().isBlank()) {
                String titulo = filtro.titulo().toLowerCase(java.util.Locale.ROOT)
                    .replace("!", "!!").replace("%", "!%").replace("_", "!_");
                condicoes.add(cb.like(cb.lower(raiz.get("titulo")), "%" + titulo + "%", '!'));
            }
            if (filtro.status() != null) condicoes.add(cb.equal(raiz.get("status"), filtro.status()));
            if (filtro.prioridade() != null) condicoes.add(cb.equal(raiz.get("prioridade"), filtro.prioridade()));
            if (filtro.tipo() != null) condicoes.add(cb.equal(raiz.get("tipo"), filtro.tipo()));
            if (filtro.categoriaId() != null) condicoes.add(cb.equal(raiz.get("categoria").get("id"), filtro.categoriaId()));
            if (filtro.dataPrazoDe() != null) condicoes.add(cb.greaterThanOrEqualTo(raiz.get("dataPrazo"), filtro.dataPrazoDe()));
            if (filtro.dataPrazoAte() != null) condicoes.add(cb.lessThanOrEqualTo(raiz.get("dataPrazo"), filtro.dataPrazoAte()));
            return cb.and(condicoes.toArray(Predicate[]::new));
        };
        return tarefas.findAll(especificacao, PageRequest.of(pagina, tamanho, Sort.by("id"))).map(TarefaResponse::de);
    }

    /** Tarefas de outros usuários são tratadas como inexistentes, exceto para administradores. */
    private Tarefa buscar(Long id) {
        Tarefa tarefa = tarefas.findById(id).orElseThrow(RecursoNaoEncontradoException::new);
        if (!acesso.podeAcessar(tarefa.getUsuario().getId())) {
            throw new RecursoNaoEncontradoException();
        }
        return tarefa;
    }

    @Transactional(readOnly = true)
    public TarefaResponse consultar(Long id) { return TarefaResponse.de(buscar(id)); }

    public TarefaResponse criar(TarefaInput entrada) {
        acesso.verificarUsuario(entrada.usuarioId());
        Usuario usuario = usuarios.buscar(entrada.usuarioId());
        validarAtivo(usuario);
        Tarefa tarefa = new Tarefa(entrada.titulo(), usuario);
        preencher(tarefa, entrada);
        return TarefaResponse.de(tarefas.saveAndFlush(tarefa));
    }

    public TarefaResponse atualizar(Long id, TarefaInput entrada) {
        Tarefa tarefa = buscar(id);
        if (!tarefa.getUsuario().getId().equals(entrada.usuarioId())) {
            throw new RegraNegocioException("Não é permitido transferir a tarefa para outro usuário.");
        }
        validarAtivo(tarefa.getUsuario());
        preencher(tarefa, entrada);
        return TarefaResponse.de(tarefas.saveAndFlush(tarefa));
    }

    private void preencher(Tarefa tarefa, TarefaInput entrada) {
        Categoria categoria = entrada.categoriaId() == null ? null : categorias.buscar(entrada.categoriaId());
        if (categoria != null && !categoria.getUsuario().getId().equals(tarefa.getUsuario().getId())) {
            throw new RegraNegocioException("A categoria deve pertencer ao usuário da tarefa.");
        }
        tarefa.setTitulo(entrada.titulo());
        tarefa.setDescricao(entrada.descricao());
        tarefa.setTipo(entrada.tipo());
        tarefa.setDataPrazo(entrada.dataPrazo());
        tarefa.setHorario(entrada.horario());
        tarefa.setPrioridade(entrada.prioridade());
        tarefa.setStatus(entrada.status());
        tarefa.setCategoria(categoria);
    }

    private void validarAtivo(Usuario usuario) {
        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new RegraNegocioException("Não é permitido salvar tarefa para usuário inativo.");
        }
    }

    public void atualizarStatus(Long id, StatusTarefa status) {
        Tarefa tarefa = buscar(id);
        validarAtivo(tarefa.getUsuario());
        tarefa.setStatus(status);
        tarefas.flush();
    }

    public void excluir(Long id) { tarefas.delete(buscar(id)); tarefas.flush(); }
}
