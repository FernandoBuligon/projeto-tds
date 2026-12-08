import { StatusTarefa } from './modelos';
import { situacaoPrazo, somarDias } from './prazo';

describe('situacaoPrazo', () => {
  const agora = new Date(2026, 11, 30, 15, 0);
  const situacao = (
    dataPrazo: string | null,
    horario: string | null = null,
    status: StatusTarefa = 'PENDENTE',
  ) => situacaoPrazo({ dataPrazo, horario, status }, agora);

  it('marca como atrasada a atividade vencida', () => {
    expect(situacao('2026-12-29')).toBe('atrasada');
    expect(situacao('2026-12-30', '14:59:00')).toBe('atrasada');
  });

  it('considera o dia inteiro quando não há horário', () => {
    expect(situacao('2026-12-30')).toBe('proxima');
  });

  it('marca como próxima até o limite de dias, inclusive na virada do ano', () => {
    expect(somarDias(agora, 3)).toBe('2027-01-02');
    expect(situacao('2027-01-02')).toBe('proxima');
    expect(situacao('2027-01-03')).toBeNull();
  });

  it('ignora concluídas e sem prazo', () => {
    expect(situacao('2026-12-01', null, 'CONCLUIDA')).toBeNull();
    expect(situacao(null)).toBeNull();
  });
});
