/**
 * Endereço da API e credenciais do cliente OAuth (OAUTH_CLIENT_ID e OAUTH_CLIENT_SECRET do .env).
 * Todo código do front-end é público: o segredo do cliente apenas identifica a aplicação,
 * quem protege os dados é a senha do usuário.
 */
export const configuracao = {
  apiUrl: 'http://localhost:8081',
  clienteId: 'borafazer-web',
  clienteSegredo: 'troque-este-segredo-do-cliente',
};
