import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { mensagemErro } from '../core/erros';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <main class="acesso">
      <p class="marca">BoraFazer</p>
      <form class="cartao" [formGroup]="form" (ngSubmit)="entrar()">
        <h1>Entrar</h1>
        @if (expirada) {
          <p class="aviso">Sua sessão expirou. Entre novamente.</p>
        }
        <label>Email <input type="email" formControlName="email" autocomplete="username" /></label>
        <label>
          Senha <input type="password" formControlName="senha" autocomplete="current-password" />
        </label>
        @if (erro()) {
          <p class="erro" role="alert">{{ erro() }}</p>
        }
        <button type="submit" [disabled]="form.invalid || enviando()">Entrar</button>
        <p>Ainda não tem conta? <a routerLink="/cadastro">Criar conta</a></p>
      </form>
    </main>
  `,
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly expirada = inject(ActivatedRoute).snapshot.queryParamMap.has('expirada');
  protected readonly erro = signal('');
  protected readonly enviando = signal(false);
  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    senha: ['', Validators.required],
  });

  protected entrar(): void {
    if (this.form.invalid || this.enviando()) return;
    const { email, senha } = this.form.getRawValue();
    this.erro.set('');
    this.enviando.set(true);
    this.auth.login(email, senha).subscribe({
      next: () => this.router.navigate(['/tarefas']),
      error: (e) => {
        this.erro.set(mensagemErro(e));
        this.enviando.set(false);
      },
    });
  }
}
