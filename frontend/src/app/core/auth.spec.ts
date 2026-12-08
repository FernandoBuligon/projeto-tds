import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { configuracao } from './configuracao';

const URL_TOKEN = `${configuracao.apiUrl}/oauth/token`;
const URL_TAREFAS = `${configuracao.apiUrl}/api/tarefas`;

function resposta(id: string, authorities = ['ROLE_PESQUISAR_TAREFA']) {
  const token = `${id}.${btoa(JSON.stringify({ authorities }))}.assinatura`;
  return {
    access_token: token,
    token_type: 'bearer',
    expires_in: 1800,
    usuario_id: 7,
    nome: 'Ana',
  };
}

describe('Autenticação', () => {
  let auth: AuthService;
  let http: HttpClient;
  let api: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpClient);
    api = TestBed.inject(HttpTestingController);
  });

  afterEach(() => api.verify());

  function entrar(authorities?: string[]) {
    auth.login('ana@example.com', 'senha+forte').subscribe();
    const requisicao = api.expectOne(URL_TOKEN);
    expect(requisicao.request.body).toContain('password=senha%2Bforte');
    expect(requisicao.request.headers.get('Content-Type')).toBe(
      'application/x-www-form-urlencoded',
    );
    expect(requisicao.request.withCredentials).toBe(true);
    requisicao.flush(resposta('a', authorities));
  }

  it('guarda a sessão e reconhece o administrador', () => {
    entrar(['ROLE_ADMINISTRAR']);
    expect(auth.usuarioId).toBe(7);
    expect(auth.administrador()).toBe(true);
    expect(JSON.stringify({ ...localStorage })).not.toContain('assinatura');
  });

  it('renova uma única vez e repete as requisições que receberam 401', () => {
    entrar();
    let respostas = 0;
    http.get(URL_TAREFAS).subscribe(() => respostas++);
    http.get(URL_TAREFAS).subscribe(() => respostas++);
    api
      .match(URL_TAREFAS)
      .forEach((r) => r.flush(null, { status: 401, statusText: 'Unauthorized' }));
    api.expectOne(URL_TOKEN).flush(resposta('b'));
    const repetidas = api.match(URL_TAREFAS);
    expect(repetidas.length).toBe(2);
    repetidas.forEach((r) => {
      expect(r.request.headers.get('Authorization')).toMatch(/^Bearer b\./);
      r.flush({});
    });
    expect(respostas).toBe(2);
  });

  it('volta ao login quando o refresh token não é mais válido', () => {
    entrar();
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    http.get(URL_TAREFAS).subscribe({ error: () => undefined });
    api.expectOne(URL_TAREFAS).flush(null, { status: 401, statusText: 'Unauthorized' });
    api
      .expectOne(URL_TOKEN)
      .flush({ error: 'invalid_grant' }, { status: 400, statusText: 'Bad Request' });
    expect(auth.autenticado()).toBe(false);
    expect(navegar).toHaveBeenCalledWith(['/login'], { queryParams: { expirada: 1 } });
  });

  it('não envia o token para outros endereços', () => {
    entrar();
    http.get('https://example.com/dados').subscribe();
    const requisicao = api.expectOne('https://example.com/dados');
    expect(requisicao.request.headers.has('Authorization')).toBe(false);
    requisicao.flush({});
  });
});
