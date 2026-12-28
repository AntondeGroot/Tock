import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { WindowFocus } from './window-focus';

@Component({
  imports: [WindowFocus],
  template: `
    @if (open()) {
      <div class="window" [appWindowFocus]="!aside()">
        @if (firstShown()) {
          <button class="first">First</button>
        }
        <button class="last">Last</button>
      </div>
    }
  `,
})
class Page {
  readonly open = signal(false);
  readonly aside = signal(false);
  readonly firstShown = signal(true);
}

describe('WindowFocus', () => {
  let fixture: ComponentFixture<Page>;
  let chat: HTMLInputElement;
  const find = (selector: string) =>
    (fixture.nativeElement as HTMLElement).querySelector<HTMLElement>(selector)!;
  const setOpen = (open: boolean) => {
    fixture.componentInstance.open.set(open);
    fixture.detectChanges();
  };
  const pressTab = (shiftKey = false) =>
    document.activeElement!.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Tab', shiftKey, bubbles: true, cancelable: true }),
    );

  beforeEach(() => {
    fixture = TestBed.createComponent(Page);
    document.body.append(fixture.nativeElement);
    chat = document.body.appendChild(document.createElement('input'));
    fixture.detectChanges();
  });
  afterEach(() => chat.remove());

  // A window can appear while you are typing in the chat. Its own box gets the focus, not a button:
  // the Enter you were about to press must not answer it. Afterwards you type on where you were.
  it('takes the focus while it is open, without landing on a button, and gives it back', () => {
    chat.focus();
    setOpen(true);
    expect(document.activeElement).toBe(find('.window'));

    setOpen(false);
    expect(document.activeElement).toBe(chat);
  });

  // Behind the window is a board you can't see properly; Tab has to go round inside it.
  it('keeps Tab going round inside the window, in both directions', () => {
    setOpen(true);

    pressTab(true);
    expect(document.activeElement).toBe(find('.last'));
    pressTab();
    expect(document.activeElement).toBe(find('.first'));
    pressTab(true);
    expect(document.activeElement).toBe(find('.last'));
  });

  // Settings switches to its colour page: the button you pressed is gone, and without the focus
  // Escape would no longer close the window.
  it('takes the focus back when the focused button disappears', () => {
    setOpen(true);
    find('.first').focus();

    fixture.componentInstance.firstShown.set(false);
    fixture.detectChanges();

    expect(document.activeElement).toBe(find('.window'));
  });

  // The trade window steps aside for a look at the board. The next key is for the board, but goes to
  // whatever has the focus, and a browser takes a while to take that off a hidden window by itself.
  it('lets go of the focus at once when it is put aside', () => {
    setOpen(true);
    find('.last').focus();

    fixture.componentInstance.aside.set(true);
    fixture.detectChanges();

    expect(document.activeElement).toBe(document.body);
  });
});
