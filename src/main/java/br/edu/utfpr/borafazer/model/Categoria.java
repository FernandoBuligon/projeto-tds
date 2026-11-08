package br.edu.utfpr.borafazer.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "categorias", uniqueConstraints = {
    @UniqueConstraint(name = "uk_categorias_usuario_nome", columnNames = {"usuario_id", "nome"}),
    @UniqueConstraint(name = "uk_categorias_id_usuario", columnNames = {"id", "usuario_id"})
})
public class Categoria extends EntidadeBase {

    @NotBlank
    @Size(max = 80)
    @Column(nullable = false, length = 80)
    private String nome;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    protected Categoria() { }

    public Categoria(String nome, Usuario usuario) {
        this.nome = nome;
        this.usuario = usuario;
    }

    public void setNome(String nome) { this.nome = nome; }

    public String getNome() { return nome; }
    public Usuario getUsuario() { return usuario; }
}
