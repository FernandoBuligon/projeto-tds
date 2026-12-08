import { afterNextRender, Component, ElementRef, input, output, viewChild } from '@angular/core';

/** Janela sobre o <dialog> nativo, que já cuida do foco e da tecla Esc. */
@Component({
  selector: 'app-modal',
  template: `
    <dialog #dialogo aria-labelledby="titulo-modal" (close)="fechar.emit()">
      <h2 id="titulo-modal">{{ titulo() }}</h2>
      <ng-content />
    </dialog>
  `,
})
export class Modal {
  readonly titulo = input.required<string>();
  readonly fechar = output<void>();
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  constructor() {
    afterNextRender(() => this.dialogo().nativeElement.showModal());
  }
}
