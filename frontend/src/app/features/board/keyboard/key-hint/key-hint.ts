import { Component, input } from '@angular/core';

/**
 * The key that does the same as the button it is in, drawn as a key cap. Shown where there is a
 * mouse, so most likely a keyboard too. Screen readers get the key from the button's own
 * aria-keyshortcuts instead.
 */
@Component({
  selector: 'app-key-hint',
  template: `<kbd>{{ key() }}</kbd>`,
  styleUrl: './key-hint.scss',
  host: { 'aria-hidden': 'true' },
})
export class KeyHint {
  readonly key = input.required<string>();
}
