import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { catchError, debounceTime, EMPTY, forkJoin, Subject, switchMap } from 'rxjs';
import { CategoriaService } from '../../core/categoria.service';
import { mensagemErro } from '../../core/erros';
import {
  Categoria,
  Pagina,
  Prioridade,
  ROTULO_PRIORIDADE,
  ROTULO_STATUS,
  ROTULO_TIPO,
  StatusTarefa,
  Tarefa,
  TipoAtividade,
} from '../../core/modelos';
import { DIAS_PROXIMA, situacaoPrazo } from '../../core/prazo';
import { TarefaService } from '../../core/tarefa.service';
import { Confirmacao } from '../../shared/confirmacao';
import { TarefaForm } from './tarefa-form';

type Visao = 'todas' | 'atrasada' | 'proxima';

@Component({
  selector: 'app-tarefas',
  imports: [DatePipe, ReactiveFormsModule, Confirmacao, TarefaForm],
  templateUrl: './tarefas.html',
})
export class Tarefas {
  private readonly service = inject(TarefaService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly recarregar = new Subject<void>();
  private readonly numeroPagina = signal(0);
  private readonly prazoCurto = signal<Tarefa[]>([]);

  protected readonly rotuloTipo = ROTULO_TIPO;
  protected readonly rotuloPrioridade = ROTULO_PRIORIDADE;
  protected readonly rotuloStatus = ROTULO_STATUS;
  protected readonly tipos = Object.entries(ROTULO_TIPO);
  protected readonly prioridades = Object.entries(ROTULO_PRIORIDADE);
  protected readonly status = Object.entries(ROTULO_STATUS);
  protected readonly diasProxima = DIAS_PROXIMA;
  protected readonly situacao = (tarefa: Tarefa) => situacaoPrazo(tarefa);

  protected readonly visao = signal<Visao>('todas');
  protected readonly pagina = signal<Pagina<Tarefa> | null>(null);
  protected readonly categorias = signal<Categoria[]>([]);
  protected readonly erro = signal('');
  protected readonly formulario = signal<{ tarefa: Tarefa | null } | null>(null);
  protected readonly excluindo = signal<Tarefa | null>(null);

  protected readonly atrasadas = computed(() =>
    this.prazoCurto().filter((t) => situacaoPrazo(t) === 'atrasada'),
  );
  protected readonly proximas = computed(() =>
    this.prazoCurto().filter((t) => situacaoPrazo(t) === 'proxima'),
  );
  protected readonly exibidas = computed(() => {
    if (this.visao() === 'atrasada') return this.atrasadas();
    if (this.visao() === 'proxima') return this.proximas();
    return this.pagina()?.content ?? [];
  });

  protected readonly filtros = this.fb.group({
    titulo: [''],
    status: this.fb.control<StatusTarefa | ''>(''),
    prioridade: this.fb.control<Prioridade | ''>(''),
    tipo: this.fb.control<TipoAtividade | ''>(''),
    categoriaId: this.fb.control<number | ''>(''),
    dataPrazoDe: [''],
    dataPrazoAte: [''],
  });

  constructor() {
    // switchMap descarta respostas de pesquisas anteriores que cheguem atrasadas.
    this.recarregar
      .pipe(
        switchMap(() =>
          forkJoin({
            pagina: this.service.pesquisar(this.filtros.getRawValue(), this.numeroPagina()),
            prazoCurto: this.service.comPrazoCurto(),
          }).pipe(
            catchError((e) => {
              this.erro.set(mensagemErro(e));
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ pagina, prazoCurto }) => {
        // A última página deixa de existir quando seu único item é excluído.
        if (!pagina.content.length && pagina.number > 0) {
          this.irPara(Math.max(pagina.totalPages - 1, 0));
          return;
        }
        this.pagina.set(pagina);
        this.prazoCurto.set(prazoCurto);
      });

    this.filtros.valueChanges.pipe(debounceTime(300), takeUntilDestroyed()).subscribe(() => {
      this.erro.set('');
      this.irPara(0);
    });

    inject(CategoriaService)
      .listar()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (lista) => this.categorias.set(lista),
        error: (e) => this.erro.set(mensagemErro(e)),
      });

    this.recarregar.next();
  }

  protected irPara(pagina: number): void {
    this.numeroPagina.set(pagina);
    this.recarregar.next();
  }

  protected alternarConclusao(tarefa: Tarefa): void {
    const status = tarefa.status === 'CONCLUIDA' ? 'PENDENTE' : 'CONCLUIDA';
    this.erro.set('');
    this.service.atualizarStatus(tarefa.id, status).subscribe({
      next: () => this.recarregar.next(),
      error: (e) => this.erro.set(mensagemErro(e)),
    });
  }

  protected aoSalvar(): void {
    this.formulario.set(null);
    this.erro.set('');
    this.recarregar.next();
  }

  protected excluir(tarefa: Tarefa): void {
    this.excluindo.set(null);
    this.erro.set('');
    this.service.excluir(tarefa.id).subscribe({
      next: () => this.recarregar.next(),
      error: (e) => this.erro.set(mensagemErro(e)),
    });
  }
}
