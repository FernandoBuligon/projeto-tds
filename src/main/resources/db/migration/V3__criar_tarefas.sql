-- Tarefas e compromissos compartilham os mesmos campos; tipo diferencia os registros.
CREATE TABLE tarefas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT NOT NULL,
    categoria_id BIGINT NULL,
    titulo VARCHAR(160) NOT NULL,
    descricao TEXT NULL,
    tipo VARCHAR(20) NOT NULL DEFAULT 'TAREFA',
    data_prazo DATE NULL,
    horario TIME(6) NULL,
    prioridade VARCHAR(10) NOT NULL DEFAULT 'MEDIA',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    criado_em DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    atualizado_em DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_tarefas_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios (id) ON DELETE RESTRICT,
    -- Impede associar uma tarefa à categoria de outro usuário.
    CONSTRAINT fk_tarefas_categoria_usuario FOREIGN KEY (categoria_id, usuario_id)
        REFERENCES categorias (id, usuario_id) ON DELETE RESTRICT,
    CONSTRAINT ck_tarefas_tipo CHECK (tipo IN ('TAREFA', 'COMPROMISSO')),
    CONSTRAINT ck_tarefas_prioridade CHECK (prioridade IN ('BAIXA', 'MEDIA', 'ALTA')),
    CONSTRAINT ck_tarefas_status CHECK (status IN ('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDA')),
    INDEX idx_tarefas_usuario_status (usuario_id, status),
    INDEX idx_tarefas_usuario_prioridade (usuario_id, prioridade),
    INDEX idx_tarefas_usuario_data (usuario_id, data_prazo),
    INDEX idx_tarefas_categoria_usuario (categoria_id, usuario_id)
) ENGINE=InnoDB;
