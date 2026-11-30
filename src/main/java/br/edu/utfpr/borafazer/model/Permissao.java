package br.edu.utfpr.borafazer.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "permissoes")
public class Permissao {

    @Id
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String descricao;

    protected Permissao() { }

    public Permissao(Long id, String descricao) {
        this.id = id;
        this.descricao = descricao;
    }

    public Long getId() { return id; }
    public String getDescricao() { return descricao; }
}
