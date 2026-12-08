import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { configuracao } from './configuracao';

/** Envia o access token à API e, quando ele expira, renova e repete a requisição uma vez. */
export const authInterceptor: HttpInterceptorFn = (requisicao, proximo) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const daApi = requisicao.url.startsWith(`${configuracao.apiUrl}/`);
  const emissaoDeToken = requisicao.url === `${configuracao.apiUrl}/oauth/token`;

  if (!daApi || emissaoDeToken || !auth.accessToken) return proximo(requisicao);

  return proximo(comToken(requisicao, auth.accessToken)).pipe(
    catchError((erro: HttpErrorResponse) => {
      if (erro.status !== 401) return throwError(() => erro);
      return auth.renovar().pipe(
        catchError((falha: HttpErrorResponse) => {
          if (falha.status === 400 || falha.status === 401) {
            auth.encerrar();
            router.navigate(['/login'], { queryParams: { expirada: 1 } });
          }
          return throwError(() => falha);
        }),
        switchMap(() => proximo(comToken(requisicao, auth.accessToken!))),
      );
    }),
  );
};

function comToken(requisicao: HttpRequest<unknown>, token: string): HttpRequest<unknown> {
  return requisicao.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
}
