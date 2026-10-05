package br.edu.utfpr.borafazer.repository;

import br.edu.utfpr.borafazer.model.Tarefa;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TarefaRepository extends JpaRepository<Tarefa, Long>, JpaSpecificationExecutor<Tarefa> {
    Page<Tarefa> findByUsuarioId(Long usuarioId, Pageable pageable);
    Optional<Tarefa> findByIdAndUsuarioId(Long id, Long usuarioId);
}
