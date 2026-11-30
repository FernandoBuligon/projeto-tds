package br.edu.utfpr.borafazer.security;

import br.edu.utfpr.borafazer.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Carrega do banco o usuário e suas permissões para a autenticação. */
@Service
public class AppUserDetailsService implements UserDetailsService {
    private final UsuarioRepository usuarios;

    public AppUserDetailsService(UsuarioRepository usuarios) { this.usuarios = usuarios; }

    @Override
    @Transactional(readOnly = true)
    public UsuarioSistema loadUserByUsername(String email) {
        return usuarios.findWithPermissoesByEmailIgnoreCase(email).map(UsuarioSistema::new)
            .orElseThrow(() -> new UsernameNotFoundException("Usuário e/ou senha incorretos."));
    }
}
