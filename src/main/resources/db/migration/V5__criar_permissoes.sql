-- Permissões de acesso (authorities) concedidas aos usuários.
CREATE TABLE permissoes (
    id BIGINT NOT NULL,
    descricao VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_permissoes_descricao UNIQUE (descricao)
) ENGINE=InnoDB;

CREATE TABLE usuario_permissao (
    usuario_id BIGINT NOT NULL,
    permissao_id BIGINT NOT NULL,
    PRIMARY KEY (usuario_id, permissao_id),
    CONSTRAINT fk_usuario_permissao_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_usuario_permissao_permissao FOREIGN KEY (permissao_id)
        REFERENCES permissoes (id) ON DELETE RESTRICT
) ENGINE=InnoDB;

INSERT INTO permissoes (id, descricao) VALUES
    (1, 'ROLE_ADMINISTRAR'),
    (2, 'ROLE_PESQUISAR_CATEGORIA'),
    (3, 'ROLE_CADASTRAR_CATEGORIA'),
    (4, 'ROLE_REMOVER_CATEGORIA'),
    (5, 'ROLE_PESQUISAR_TAREFA'),
    (6, 'ROLE_CADASTRAR_TAREFA'),
    (7, 'ROLE_REMOVER_TAREFA');

-- Usuários já existentes recebem as permissões padrão (todas, exceto administrar).
INSERT INTO usuario_permissao (usuario_id, permissao_id)
SELECT u.id, p.id FROM usuarios u CROSS JOIN permissoes p WHERE p.descricao <> 'ROLE_ADMINISTRAR';
