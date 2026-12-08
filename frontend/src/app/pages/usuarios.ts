import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService } from '../core/auth.service';
import { mensagemErro } from '../core/erros';
import { Usuario } from '../core/modelos';
import { UsuarioService } from '../core/usuario.service';

@Component({
  selector: 'app-usuarios',
  template: `
    <h1>Usuários</h1>
    <p class="discreto">Usuários inativos não conseguem entrar no sistema.</p>
    @if (erro()) {
      <p class="erro" role="alert">{{ erro() }}</p>
    }
    <ul class="lista">
      @for (usuario of usuarios(); track usuario.id) {
        <li>
          <div class="conteudo">
            <strong>{{ usuario.nome }}</strong>
            <span class="discreto">{{ usuario.email }}</span>
          </div>
          <span class="etiqueta">{{ usuario.ativo ? 'Ativo' : 'Inativo' }}</span>
          @if (usuario.id !== meuId) {
            <button type="button" class="secundario" (click)="alternar(usuario)">
              {{ usuario.ativo ? 'Desativar' : 'Ativar' }}
            </button>
          }
        </li>
      }
    </ul>
  `,
})
export class Usuarios {
  private readonly service = inject(UsuarioService);
  protected readonly meuId = inject(AuthService).usuarioId;
  protected readonly usuarios = signal<Usuario[]>([]);
  protected readonly erro = signal('');

  constructor() {
    this.service
      .listar()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (lista) => this.usuarios.set(lista),
        error: (e) => this.erro.set(mensagemErro(e)),
      });
  }

  protected alternar(usuario: Usuario): void {
    const ativo = !usuario.ativo;
    this.erro.set('');
    this.service.atualizarAtivo(usuario.id, ativo).subscribe({
      next: () =>
        this.usuarios.update((lista) =>
          lista.map((u) => (u.id === usuario.id ? { ...u, ativo } : u)),
        ),
      error: (e) => this.erro.set(mensagemErro(e)),
    });
  }
}
