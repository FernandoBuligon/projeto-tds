package br.edu.utfpr.borafazer.security;

import br.edu.utfpr.borafazer.repository.UsuarioRepository;
import br.edu.utfpr.borafazer.service.UsuarioService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Cria o primeiro administrador a partir de ADMIN_EMAIL e ADMIN_SENHA, se ainda não existir. */
@Component
public class AdministradorInicial implements ApplicationRunner {
    private final SegurancaProperties.Admin admin;
    private final UsuarioRepository usuarios;
    private final UsuarioService service;

    public AdministradorInicial(SegurancaProperties propriedades, UsuarioRepository usuarios, UsuarioService service) {
        this.admin = propriedades.admin();
        this.usuarios = usuarios;
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        if (admin == null || vazio(admin.email()) || vazio(admin.senha()) || usuarios.existsByEmailIgnoreCase(admin.email())) {
            return;
        }
        service.criarAdministrador(vazio(admin.nome()) ? "Administrador" : admin.nome(), admin.email(), admin.senha());
    }

    private static boolean vazio(String valor) { return valor == null || valor.isBlank(); }
}
