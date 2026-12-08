import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { switchMap } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { mensagemErro } from '../core/erros';
import { UsuarioService } from '../core/usuario.service';
import { Confirmacao } from '../shared/confirmacao';
import { naoEmBranco } from '../shared/validadores';

@Component({
  selector: 'app-perfil',
  imports: [ReactiveFormsModule, Confirmacao],
  template: `
    <h1>Meu perfil</h1>
    <form class="cartao estreito" [formGroup]="form" (ngSubmit)="salvar()">
      <label>Nome <input formControlName="nome" maxlength="120" autocomplete="name" /></label>
      <label>
        Email <input type="email" formControlName="email" maxlength="254" autocomplete="username" />
      </label>
      <label>
        Senha
        <input type="password" formControlName="senha" maxlength="72" autocomplete="new-password" />
        <small>A senha informada passa a ser a da conta. Para mantê-la, digite a atual.</small>
      </label>
      @if (erro()) {
        <p class="erro" role="alert">{{ erro() }}</p>
      }
      @if (salvo()) {
        <p class="sucesso" role="status">Dados atualizados.</p>
      }
      <div class="acoes">
        <button type="button" class="perigo-texto" (click)="excluindo.set(true)">
          Excluir conta
        </button>
        <button type="submit" [disabled]="form.invalid || enviando()">Salvar</button>
      </div>
    </form>
    @if (excluindo()) {
      <app-confirmacao
        titulo="Excluir conta"
        mensagem="Sua conta será apagada definitivamente."
        (confirmar)="excluir()"
        (cancelar)="excluindo.set(false)"
      />
    }
  `,
})
export class Perfil {
  private readonly usuarios = inject(UsuarioService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly erro = signal('');
  protected readonly salvo = signal(false);
  protected readonly enviando = signal(false);
  protected readonly excluindo = signal(false);
  protected readonly form = inject(NonNullableFormBuilder).group({
    nome: ['', naoEmBranco],
    email: ['', [Validators.required, Validators.email]],
    senha: ['', [naoEmBranco, Validators.minLength(8)]],
  });

  constructor() {
    this.usuarios
      .consultar(this.auth.usuarioId)
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: ({ nome, email }) => this.form.patchValue({ nome, email }),
        error: (e) => this.erro.set(mensagemErro(e)),
      });
  }

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) return;
    const entrada = this.form.getRawValue();
    this.erro.set('');
    this.salvo.set(false);
    this.enviando.set(true);
    this.usuarios
      .atualizar(this.auth.usuarioId, entrada)
      // Os tokens identificam o usuário pelo email; um novo login os mantém válidos após a troca.
      .pipe(switchMap(() => this.auth.login(entrada.email, entrada.senha)))
      .subscribe({
        next: () => {
          this.form.controls.senha.reset();
          this.salvo.set(true);
          this.enviando.set(false);
        },
        error: (e) => {
          this.erro.set(mensagemErro(e, { 409: 'Já existe uma conta com este email.' }));
          this.enviando.set(false);
        },
      });
  }

  protected excluir(): void {
    this.excluindo.set(false);
    this.salvo.set(false);
    this.usuarios
      .excluir(this.auth.usuarioId)
      .pipe(switchMap(() => this.auth.logout()))
      .subscribe({
        next: () => this.router.navigate(['/login']),
        error: (e) =>
          this.erro.set(
            mensagemErro(e, { 409: 'Exclua suas tarefas e categorias antes de excluir a conta.' }),
          ),
      });
  }
}
