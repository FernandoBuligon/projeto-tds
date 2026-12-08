export type TipoAtividade = 'TAREFA' | 'COMPROMISSO';
export type Prioridade = 'BAIXA' | 'MEDIA' | 'ALTA';
export type StatusTarefa = 'PENDENTE' | 'EM_ANDAMENTO' | 'CONCLUIDA';

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  ativo: boolean;
}

export interface UsuarioEntrada {
  nome: string;
  email: string;
  senha: string;
}

export interface Categoria {
  id: number;
  nome: string;
  usuario: Usuario;
}

export interface Tarefa {
  id: number;
  titulo: string;
  descricao: string | null;
  tipo: TipoAtividade;
  dataPrazo: string | null;
  horario: string | null;
  prioridade: Prioridade;
  status: StatusTarefa;
  usuario: Usuario;
  categoria: Categoria | null;
}

export interface TarefaEntrada {
  titulo: string;
  descricao: string | null;
  tipo: TipoAtividade;
  dataPrazo: string | null;
  horario: string | null;
  prioridade: Prioridade;
  status: StatusTarefa;
  categoriaId: number | null;
}

export interface TarefaFiltro {
  titulo?: string;
  status?: StatusTarefa | '';
  prioridade?: Prioridade | '';
  tipo?: TipoAtividade | '';
  categoriaId?: number | '';
  dataPrazoDe?: string;
  dataPrazoAte?: string;
}

export interface Pagina<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TokenResposta {
  access_token: string;
  token_type: string;
  expires_in: number;
  usuario_id: number;
  nome: string;
}

export const ROTULO_TIPO: Record<TipoAtividade, string> = {
  TAREFA: 'Tarefa',
  COMPROMISSO: 'Compromisso',
};
export const ROTULO_PRIORIDADE: Record<Prioridade, string> = {
  BAIXA: 'Baixa',
  MEDIA: 'Média',
  ALTA: 'Alta',
};
export const ROTULO_STATUS: Record<StatusTarefa, string> = {
  PENDENTE: 'Pendente',
  EM_ANDAMENTO: 'Em andamento',
  CONCLUIDA: 'Concluída',
};
