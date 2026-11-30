package br.edu.utfpr.borafazer.security;

import java.util.List;

/** Authorities gravadas na tabela permissoes. */
public final class Permissoes {
    public static final String ADMINISTRAR = "ROLE_ADMINISTRAR";
    public static final String PESQUISAR_CATEGORIA = "ROLE_PESQUISAR_CATEGORIA";
    public static final String CADASTRAR_CATEGORIA = "ROLE_CADASTRAR_CATEGORIA";
    public static final String REMOVER_CATEGORIA = "ROLE_REMOVER_CATEGORIA";
    public static final String PESQUISAR_TAREFA = "ROLE_PESQUISAR_TAREFA";
    public static final String CADASTRAR_TAREFA = "ROLE_CADASTRAR_TAREFA";
    public static final String REMOVER_TAREFA = "ROLE_REMOVER_TAREFA";

    /** Concedidas a todo usuário cadastrado. */
    public static final List<String> PADRAO = List.of(PESQUISAR_CATEGORIA, CADASTRAR_CATEGORIA, REMOVER_CATEGORIA,
        PESQUISAR_TAREFA, CADASTRAR_TAREFA, REMOVER_TAREFA);

    private Permissoes() { }
}
