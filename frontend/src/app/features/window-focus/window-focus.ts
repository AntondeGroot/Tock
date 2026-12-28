import {
  afterEveryRender,
  afterRenderEffect,
  booleanAttribute,
  Directive,
  ElementRef,
  inject,
  input,
} from '@angular/core';

const TAB_STOPS =
  'button:not(:disabled), input:not(:disabled), select:not(:disabled), a[href], [tabindex="0"]';

const nothingHasFocus = (): boolean =>
  document.activeElement === null || document.activeElement === document.body;

/**
 * Makes a window over the board usable from the keyboard: it takes the focus when it opens, so
 * Escape reaches it, keeps Tab inside, and gives the focus back when it closes.
 *
 * The window itself gets the focus rather than its first button: a player busy pressing Enter to
 * play must not answer a question that just appeared.
 */
@Directive({
  selector: '[appWindowFocus]',
  host: {
    tabindex: '-1',
    '[style.outline]': "'none'",
    '(keydown)': 'keepTabInside($event)',
    '(document:click)': 'reclaimFocus()',
  },
})
export class WindowFocus {
  /** Bind it for a window that can be put aside without closing; otherwise it is simply open. */
  readonly open = input(true, { alias: 'appWindowFocus', transform: booleanAttribute });

  private readonly window = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  constructor() {
    afterRenderEffect((onCleanup) => {
      if (!this.open()) return;
      const opener = this.keyboardOpener();
      this.window.focus();
      onCleanup(() => this.giveBackTo(opener));
    });
    // The focused button can disappear, by going to another page of the window for example.
    afterEveryRender(() => this.reclaimFocus());
  }

  protected reclaimFocus(): void {
    if (this.open() && nothingHasFocus()) this.window.focus();
  }

  protected keepTabInside(event: KeyboardEvent): void {
    if (event.key !== 'Tab') return;
    const stops = [...this.window.querySelectorAll<HTMLElement>(TAB_STOPS)];
    // -1 when the window itself has the focus, which comes before its first button.
    const current = stops.indexOf(document.activeElement as HTMLElement);
    const leaves = event.shiftKey ? current <= 0 : current === stops.length - 1;
    if (!leaves) return;
    event.preventDefault();
    stops.at(event.shiftKey ? -1 : 0)?.focus();
  }

  /**
   * What had the focus, if it was used from the keyboard. A button clicked with the mouse doesn't
   * get it back: the next Enter would open this window again instead of playing the card.
   */
  private keyboardOpener(): HTMLElement | null {
    const active = document.activeElement;
    return active instanceof HTMLElement && active.matches(':focus-visible') ? active : null;
  }

  private giveBackTo(opener: HTMLElement | null): void {
    const active = document.activeElement;
    const inThisWindow = active instanceof HTMLElement && this.window.contains(active);
    // Put aside, the window would hold the focus until the browser's next frame, and catch the
    // first key meant for the board.
    if (inThisWindow) active.blur();
    if (nothingHasFocus()) opener?.focus();
  }
}
