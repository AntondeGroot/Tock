import { Directive, ElementRef, inject, input } from '@angular/core';
import { Step, stepIndex } from './step';

/** Left and right move the focus along the buttons inside that match the selector. */
@Directive({
  selector: '[appArrowRow]',
  host: { '(keydown.arrowLeft)': 'step($event, -1)', '(keydown.arrowRight)': 'step($event, 1)' },
})
export class ArrowRow {
  readonly buttons = input.required<string>({ alias: 'appArrowRow' });

  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  protected step(event: Event, step: Step): void {
    const buttons = [...this.host.querySelectorAll<HTMLElement>(this.buttons())];
    if (buttons.length === 0) return;
    event.preventDefault();
    const current = buttons.findIndex((button) => button === document.activeElement);
    buttons[stepIndex(current, step, buttons.length)].focus();
  }
}
