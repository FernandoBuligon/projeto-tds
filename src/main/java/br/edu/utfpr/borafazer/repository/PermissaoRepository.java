package br.edu.utfpr.borafazer.repository;

import br.edu.utfpr.borafazer.model.Permissao;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissaoRepository extends JpaRepository<Permissao, Long> {
    List<Permissao> findByDescricaoIn(Collection<String> descricoes);
}
