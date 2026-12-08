import { HttpErrorResponse } from '@angular/common/http';

/** Converte os erros da API (problem+json e OAuth) em texto; `porStatus` permite mensagens do contexto. */
export function mensagemErro(erro: unknown, porStatus: Record<number, string> = {}): string {
  if (!(erro instanceof HttpErrorResponse)) return 'Ocorreu um erro inesperado.';
  if (erro.status === 0)
    return 'Não foi possível conectar à API. Verifique se ela está em execução.';
  if (porStatus[erro.status]) return porStatus[erro.status];
  const campos: { campo: string; mensagem: string }[] | undefined = erro.error?.erros;
  if (campos?.length) return campos.map((c) => `${c.campo}: ${c.mensagem}`).join('; ');
  return (
    erro.error?.detail ?? erro.error?.error_description ?? 'Não foi possível concluir a operação.'
  );
}
