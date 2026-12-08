import { Component, inject, input, OnInit, output, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { mensagemErro } from '../../core/erros';
import {
  Categoria,
  Prioridade,
  ROTULO_PRIORIDADE,
  ROTULO_STATUS,
  ROTULO_TIPO,
  StatusTarefa,
  Tarefa,
  TipoAtividade,
} from '../../core/modelos';
import { TarefaService } from '../../core/tarefa.service';
import { Modal } from '../../shared/modal';
import { naoEmBranco } from '../../shared/validadores';

@Component({
  selector: 'app-tarefa-form',
  imports: [ReactiveFormsModule, Modal],
  templateUrl: './tarefa-form.html',
})
export class TarefaForm implements OnInit {
  readonly tarefa = input<Tarefa | null>(null);
  readonly categorias = input.required<Categoria[]>();
  readonly salva = output<void>();
  readonly fechar = output<void>();

  private readonly service = inject(TarefaService);
  protected readonly erro = signal('');
  protected readonly enviando = signal(false);
  protected readonly tipos = Object.entries(ROTULO_TIPO);
  protected readonly prioridades = Object.entries(ROTULO_PRIORIDADE);
  protected readonly status = Object.entries(ROTULO_STATUS);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly form = this.fb.group({
    titulo: ['', naoEmBranco],
    descricao: [''],
    tipo: this.fb.control<TipoAtividade>('TAREFA'),
    dataPrazo: [''],
    horario: [''],
    prioridade: this.fb.control<Prioridade>('MEDIA'),
    status: this.fb.control<StatusTarefa>('PENDENTE'),
    categoriaId: this.fb.control<number | null>(null),
  });

  ngOnInit(): void {
    const tarefa = this.tarefa();
    if (!tarefa) return;
    this.form.setValue({
      titulo: tarefa.titulo,
      descricao: tarefa.descricao ?? '',
      tipo: tarefa.tipo,
      dataPrazo: tarefa.dataPrazo ?? '',
      horario: tarefa.horario?.slice(0, 5) ?? '',
      prioridade: tarefa.prioridade,
      status: tarefa.status,
      categoriaId: tarefa.categoria?.id ?? null,
    });
  }

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) return;
    const valores = this.form.getRawValue();
    this.erro.set('');
    this.enviando.set(true);
    this.service
      .salvar(
        {
          ...valores,
          titulo: valores.titulo.trim(),
          descricao: valores.descricao.trim() || null,
          dataPrazo: valores.dataPrazo || null,
          horario: valores.horario ? `${valores.horario}:00` : null,
        },
        this.tarefa()?.id,
      )
      .subscribe({
        next: () => this.salva.emit(),
        error: (e) => {
          this.erro.set(mensagemErro(e));
          this.enviando.set(false);
        },
      });
  }
}
