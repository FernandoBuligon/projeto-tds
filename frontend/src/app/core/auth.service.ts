import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { catchError, finalize, map, Observable, of, shareReplay, tap } from 'rxjs';
import { configuracao } from './configuracao';
import { TokenResposta } from './modelos';

interface Sessao {
  accessToken: string;
  usuarioId: number;
  nome: string;
  permissoes: string[];
}

const CHAVE_SESSAO = 'borafazer.sessao';

/**
 * Mantém o access token somente em memória. Ao recarregar a página, a sessão é restaurada
 * com o refresh token, que fica em cookie HttpOnly e não é acessível por JavaScript.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly sessao = signal<Sessao | null>(null);
  private renovacao?: Observable<void>;

  readonly autenticado = computed(() => this.sessao() !== null);
  readonly nome = computed(() => this.sessao()?.nome ?? '');
  readonly administrador = computed(
    () => this.sessao()?.permissoes.includes('ROLE_ADMINISTRAR') ?? false,
  );

  get accessToken(): string | null {
    return this.sessao()?.accessToken ?? null;
  }

  get usuarioId(): number {
    const sessao = this.sessao();
    if (!sessao) throw new Error('Nenhum usuário autenticado.');
    return sessao.usuarioId;
  }

  login(email: string, senha: string): Observable<void> {
    return this.solicitarToken({ grant_type: 'password', username: email, password: senha });
  }

  /** Requisições simultâneas compartilham a mesma renovação. */
  renovar(): Observable<void> {
    this.renovacao ??= this.solicitarToken({ grant_type: 'refresh_token' }).pipe(
      finalize(() => (this.renovacao = undefined)),
      shareReplay(1),
    );
    return this.renovacao;
  }

  /** Executado antes da primeira rota; falhas apenas levam à tela de login. */
  restaurar(): Observable<void> {
    if (!localStorage.getItem(CHAVE_SESSAO)) return of(undefined);
    return this.renovar().pipe(
      catchError((erro: HttpErrorResponse) => {
        if (erro.status === 400) this.encerrar();
        return of(undefined);
      }),
    );
  }

  logout(): Observable<void> {
    return this.http
      .delete<void>(`${configuracao.apiUrl}/tokens/revoke`, { withCredentials: true })
      .pipe(
        catchError(() => of(undefined)),
        // Encerra antes de avisar quem chamou, para a rota de login já ver a sessão vazia.
        map(() => this.encerrar()),
      );
  }

  encerrar(): void {
    localStorage.removeItem(CHAVE_SESSAO);
    this.sessao.set(null);
  }

  private solicitarToken(parametros: Record<string, string>): Observable<void> {
    const cliente = btoa(`${configuracao.clienteId}:${configuracao.clienteSegredo}`);
    return this.http
      .post<TokenResposta>(
        `${configuracao.apiUrl}/oauth/token`,
        new URLSearchParams(parametros).toString(),
        {
          headers: {
            Authorization: `Basic ${cliente}`,
            'Content-Type': 'application/x-www-form-urlencoded',
          },
          withCredentials: true,
        },
      )
      .pipe(
        tap((resposta) => {
          localStorage.setItem(CHAVE_SESSAO, '1');
          this.sessao.set({
            accessToken: resposta.access_token,
            usuarioId: resposta.usuario_id,
            nome: resposta.nome,
            permissoes: lerPermissoes(resposta.access_token),
          });
        }),
        map(() => undefined),
      );
  }
}

/** Usado só para exibir ou ocultar telas; a autorização real é feita pela API. */
function lerPermissoes(token: string): string[] {
  const conteudo = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  return JSON.parse(atob(conteudo)).authorities ?? [];
}
