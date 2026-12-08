import { Component, input, output } from '@angular/core';
import { Modal } from './modal';

@Component({
  selector: 'app-confirmacao',
  imports: [Modal],
  template: `
    <app-modal [titulo]="titulo()" (fechar)="cancelar.emit()">
      <p>{{ mensagem() }}</p>
      <div class="acoes">
        <button type="button" class="secundario" (click)="cancelar.emit()">Cancelar</button>
        <button type="button" class="perigo" (click)="confirmar.emit()">Excluir</button>
      </div>
    </app-modal>
  `,
})
export class Confirmacao {
  readonly titulo = input.required<string>();
  readonly mensagem = input.required<string>();
  readonly confirmar = output<void>();
  readonly cancelar = output<void>();
}
