import { AbstractControl, ValidationErrors } from '@angular/forms';

export function naoEmBranco(controle: AbstractControl<string>): ValidationErrors | null {
  return controle.value.trim() ? null : { naoEmBranco: true };
}
