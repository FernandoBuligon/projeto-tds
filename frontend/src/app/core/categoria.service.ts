import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';
import { configuracao } from './configuracao';
import { Categoria } from './modelos';

@Injectable({ providedIn: 'root' })
export class CategoriaService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly url = `${configuracao.apiUrl}/api/categorias`;

  listar(): Observable<Categoria[]> {
    return this.http.get<Categoria[]>(this.url, { params: { usuarioId: this.auth.usuarioId } });
  }

  /** Cria quando não há ID; caso contrário, atualiza. */
  salvar(nome: string, id?: number): Observable<Categoria> {
    const corpo = { nome, usuarioId: this.auth.usuarioId };
    return id
      ? this.http.put<Categoria>(`${this.url}/${id}`, corpo)
      : this.http.post<Categoria>(this.url, corpo);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
