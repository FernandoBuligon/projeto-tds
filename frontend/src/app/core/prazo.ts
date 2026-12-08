import { Tarefa } from './modelos';

export const DIAS_PROXIMA = 3;
export type SituacaoPrazo = 'atrasada' | 'proxima' | null;

type ComPrazo = Pick<Tarefa, 'dataPrazo' | 'horario' | 'status'>;

/** Data local no formato da API (yyyy-MM-dd). */
export function dataIso(data: Date): string {
  const doisDigitos = (n: number) => String(n).padStart(2, '0');
  return `${data.getFullYear()}-${doisDigitos(data.getMonth() + 1)}-${doisDigitos(data.getDate())}`;
}

export function somarDias(data: Date, dias: number): string {
  return dataIso(new Date(data.getFullYear(), data.getMonth(), data.getDate() + dias));
}

/** Sem horário, o prazo vale até o fim do dia. */
export function situacaoPrazo(tarefa: ComPrazo, agora = new Date()): SituacaoPrazo {
  if (tarefa.status === 'CONCLUIDA' || !tarefa.dataPrazo) return null;
  const limite = new Date(`${tarefa.dataPrazo}T${tarefa.horario ?? '23:59:59'}`);
  if (limite < agora) return 'atrasada';
  return tarefa.dataPrazo <= somarDias(agora, DIAS_PROXIMA) ? 'proxima' : null;
}

export function compararPrazo(a: ComPrazo, b: ComPrazo): number {
  const chave = (t: ComPrazo) => `${t.dataPrazo}T${t.horario ?? '23:59:59'}`;
  return chave(a).localeCompare(chave(b));
}
