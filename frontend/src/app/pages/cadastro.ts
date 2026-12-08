import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { mensagemErro } from '../core/erros';
import { UsuarioService } from '../core/usuario.service';
import { naoEmBranco } from '../shared/validadores';

@Component({
  selector: 'app-cadastro',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <main class="acesso">
      <p class="marca">BoraFazer</p>
      <form class="cartao" [formGroup]="form" (ngSubmit)="cadastrar()">
        <h1>Criar conta</h1>
        <label>Nome <input formControlName="nome" maxlength="120" autocomplete="name" /></label>
        <label>
          Email
          <input type="email" formControlName="email" maxlength="254" autocomplete="username" />
        </label>
        <label>
          Senha
          <input
            type="password"
            formControlName="senha"
            maxlength="72"
            autocomplete="new-password"
          />
          <small>De 8 a 72 caracteres.</small>
        </label>
        @if (erro()) {
          <p class="erro" role="alert">{{ erro() }}</p>
        }
        <button type="submit" [disabled]="form.invalid || enviando()">Criar conta</button>
        <p>Já tem conta? <a routerLink="/login">Entrar</a></p>
      </form>
    </main>
  `,
})
export class Cadastro {
  private readonly usuarios = inject(UsuarioService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly erro = signal('');
  protected readonly enviando = signal(false);
  protected readonly form = inject(NonNullableFormBuilder).group({
    nome: ['', naoEmBranco],
    email: ['', [Validators.required, Validators.email]],
    senha: ['', [naoEmBranco, Validators.minLength(8)]],
  });

  protected cadastrar(): void {
    if (this.form.invalid || this.enviando()) return;
    const entrada = this.form.getRawValue();
    this.erro.set('');
    this.enviando.set(true);
    this.usuarios
      .criar(entrada)
      .pipe(switchMap(() => this.auth.login(entrada.email, entrada.senha)))
      .subscribe({
        next: () => this.router.navigate(['/tarefas']),
        error: (e) => {
          this.erro.set(mensagemErro(e, { 409: 'Já existe uma conta com este email.' }));
          this.enviando.set(false);
        },
      });
  }
}
