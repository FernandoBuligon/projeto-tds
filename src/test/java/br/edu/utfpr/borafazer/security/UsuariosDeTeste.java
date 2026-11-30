package br.edu.utfpr.borafazer.security;

import br.edu.utfpr.borafazer.model.Permissao;
import br.edu.utfpr.borafazer.model.Usuario;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

final class UsuariosDeTeste {
    static final String SENHA = "senha-forte-123";
    private static final String HASH = new BCryptPasswordEncoder().encode(SENHA);
    private static final AtomicLong IDS = new AtomicLong(100);

    static UsuarioSistema usuario(long id, String email, boolean ativo, List<String> permissoes) {
        Usuario usuario = new Usuario("Ana", email, HASH);
        ReflectionTestUtils.setField(usuario, "id", id);
        usuario.setAtivo(ativo);
        usuario.adicionarPermissoes(permissoes.stream().map(p -> new Permissao(IDS.incrementAndGet(), p)).toList());
        return new UsuarioSistema(usuario);
    }

    private UsuariosDeTeste() { }
}
