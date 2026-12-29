import { Directive, effect, inject, input } from '@angular/core';
import { MatInput } from '@angular/material/input';

/**
 * Puts a Material field in error when its screen says so: Material only finds errors by itself on
 * the fields of an Angular form, and these screens check what is typed themselves.
 */
@Directive({ selector: '[matInput][appInvalid]' })
export class Invalid {
  readonly appInvalid = input.required<boolean>();

  constructor() {
    const field = inject(MatInput);
    effect(() => {
      field.errorState = this.appInvalid();
      field.stateChanges.next();
    });
  }
}
