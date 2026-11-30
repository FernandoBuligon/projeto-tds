package br.edu.utfpr.borafazer.repository;

import br.edu.utfpr.borafazer.model.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "permissoes")
    Optional<Usuario> findWithPermissoesByEmailIgnoreCase(String email);
}
