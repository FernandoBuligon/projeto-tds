import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { configuracao } from './configuracao';
import { Usuario, UsuarioEntrada } from './modelos';

@Injectable({ providedIn: 'root' })
export class UsuarioService {
  private readonly http = inject(HttpClient);
  private readonly url = `${configuracao.apiUrl}/api/usuarios`;

  listar(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(this.url);
  }

  consultar(id: number): Observable<Usuario> {
    return this.http.get<Usuario>(`${this.url}/${id}`);
  }

  criar(entrada: UsuarioEntrada): Observable<Usuario> {
    return this.http.post<Usuario>(this.url, entrada);
  }

  atualizar(id: number, entrada: UsuarioEntrada): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/${id}`, entrada);
  }

  atualizarAtivo(id: number, ativo: boolean): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/ativo`, { ativo });
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
