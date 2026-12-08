import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="topo">
      <a routerLink="/tarefas" class="marca">BoraFazer</a>
      <nav aria-label="Principal">
        <a routerLink="/tarefas" routerLinkActive="ativo">Tarefas</a>
        <a routerLink="/categorias" routerLinkActive="ativo">Categorias</a>
        @if (auth.administrador()) {
          <a routerLink="/usuarios" routerLinkActive="ativo">Usuários</a>
        }
      </nav>
      <div class="conta">
        <a routerLink="/perfil" routerLinkActive="ativo" title="Meu perfil">{{ auth.nome() }}</a>
        <button type="button" class="secundario" (click)="sair()">Sair</button>
      </div>
    </header>
    <main><router-outlet /></main>
  `,
})
export class Layout {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected sair(): void {
    this.auth.logout().subscribe(() => this.router.navigate(['/login']));
  }
}
