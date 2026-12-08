import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { EMPTY, expand, forkJoin, map, Observable, reduce } from 'rxjs';
import { AuthService } from './auth.service';
import { configuracao } from './configuracao';
import { Pagina, StatusTarefa, Tarefa, TarefaEntrada, TarefaFiltro } from './modelos';
import { compararPrazo, DIAS_PROXIMA, somarDias } from './prazo';

@Injectable({ providedIn: 'root' })
export class TarefaService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly url = `${configuracao.apiUrl}/api/tarefas`;

  pesquisar(filtro: TarefaFiltro, page = 0, size = 10): Observable<Pagina<Tarefa>> {
    const preenchidos = Object.fromEntries(
      Object.entries(filtro).filter(([, valor]) => valor !== undefined && valor !== ''),
    );
    return this.http.get<Pagina<Tarefa>>(this.url, {
      params: { ...preenchidos, usuarioId: this.auth.usuarioId, page, size },
    });
  }

  /** Atividades não concluídas que já venceram ou vencem nos próximos dias, por prazo. */
  comPrazoCurto(): Observable<Tarefa[]> {
    const dataPrazoAte = somarDias(new Date(), DIAS_PROXIMA);
    return forkJoin([
      this.todas({ status: 'PENDENTE', dataPrazoAte }),
      this.todas({ status: 'EM_ANDAMENTO', dataPrazoAte }),
    ]).pipe(map((listas) => listas.flat().sort(compararPrazo)));
  }

  /** Cria quando não há ID; caso contrário, atualiza. */
  salvar(entrada: TarefaEntrada, id?: number): Observable<Tarefa> {
    const corpo = { ...entrada, usuarioId: this.auth.usuarioId };
    return id
      ? this.http.put<Tarefa>(`${this.url}/${id}`, corpo)
      : this.http.post<Tarefa>(this.url, corpo);
  }

  atualizarStatus(id: number, status: StatusTarefa): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/status`, { status });
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  /** Percorre todas as páginas; a API limita cada uma a 100 registros. */
  private todas(filtro: TarefaFiltro): Observable<Tarefa[]> {
    return this.pesquisar(filtro, 0, 100).pipe(
      expand((p) =>
        p.number + 1 < p.totalPages ? this.pesquisar(filtro, p.number + 1, 100) : EMPTY,
      ),
      reduce((lista, p) => lista.concat(p.content), [] as Tarefa[]),
    );
  }
}
