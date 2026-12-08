import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { CategoriaService } from '../core/categoria.service';
import { mensagemErro } from '../core/erros';
import { Categoria } from '../core/modelos';
import { Confirmacao } from '../shared/confirmacao';
import { naoEmBranco } from '../shared/validadores';

@Component({
  selector: 'app-categorias',
  imports: [ReactiveFormsModule, Confirmacao],
  template: `
    <h1>Categorias</h1>
    <form class="cartao em-linha" [formGroup]="form" (ngSubmit)="salvar()">
      <label>
        {{ editando() ? 'Novo nome de "' + editando()!.nome + '"' : 'Nova categoria' }}
        <input formControlName="nome" maxlength="80" />
      </label>
      @if (editando()) {
        <button type="button" class="secundario" (click)="limpar()">Cancelar</button>
      }
      <button type="submit" [disabled]="form.invalid || enviando()">
        {{ editando() ? 'Salvar' : 'Adicionar' }}
      </button>
    </form>
    @if (erro()) {
      <p class="erro" role="alert">{{ erro() }}</p>
    }
    <ul class="lista">
      @for (categoria of categorias(); track categoria.id) {
        <li>
          <strong class="conteudo">{{ categoria.nome }}</strong>
          <button type="button" class="secundario" (click)="editar(categoria)">Editar</button>
          <button type="button" class="perigo-texto" (click)="excluindo.set(categoria)">
            Excluir
          </button>
        </li>
      } @empty {
        @if (carregado()) {
          <li class="vazio">Nenhuma categoria. Crie a primeira para organizar suas tarefas.</li>
        }
      }
    </ul>
    @if (excluindo(); as categoria) {
      <app-confirmacao
        titulo="Excluir categoria"
        [mensagem]="'A categoria &quot;' + categoria.nome + '&quot; será apagada.'"
        (confirmar)="excluir(categoria)"
        (cancelar)="excluindo.set(null)"
      />
    }
  `,
})
export class Categorias {
  private readonly service = inject(CategoriaService);
  protected readonly categorias = signal<Categoria[]>([]);
  protected readonly carregado = signal(false);
  protected readonly editando = signal<Categoria | null>(null);
  protected readonly excluindo = signal<Categoria | null>(null);
  protected readonly erro = signal('');
  protected readonly enviando = signal(false);
  protected readonly form = inject(NonNullableFormBuilder).group({ nome: ['', naoEmBranco] });

  constructor() {
    this.carregar();
  }

  protected editar(categoria: Categoria): void {
    this.erro.set('');
    this.editando.set(categoria);
    this.form.setValue({ nome: categoria.nome });
  }

  protected limpar(): void {
    this.editando.set(null);
    this.form.reset();
  }

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) return;
    this.erro.set('');
    this.enviando.set(true);
    this.service.salvar(this.form.getRawValue().nome.trim(), this.editando()?.id).subscribe({
      next: () => {
        this.enviando.set(false);
        this.limpar();
        this.carregar();
      },
      error: (e) => {
        this.enviando.set(false);
        this.erro.set(mensagemErro(e, { 409: 'Você já tem uma categoria com este nome.' }));
      },
    });
  }

  protected excluir(categoria: Categoria): void {
    this.excluindo.set(null);
    this.erro.set('');
    this.service.excluir(categoria.id).subscribe({
      next: () => {
        if (this.editando()?.id === categoria.id) this.limpar();
        this.carregar();
      },
      error: (e) =>
        this.erro.set(
          mensagemErro(e, {
            409: `"${categoria.nome}" está em uso por tarefas e não pode ser excluída.`,
          }),
        ),
    });
  }

  private carregar(): void {
    this.service.listar().subscribe({
      next: (lista) => {
        this.categorias.set(lista);
        this.carregado.set(true);
      },
      error: (e) => this.erro.set(mensagemErro(e)),
    });
  }
}
