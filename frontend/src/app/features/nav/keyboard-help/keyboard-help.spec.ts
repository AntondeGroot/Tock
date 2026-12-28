import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { KeyboardHelp } from './keyboard-help';
import { Player } from '../../../api';
import { GameStore } from '../../../game-store';

const VIEWER = 'player0';

describe('KeyboardHelp', () => {
  let fixture: ComponentFixture<KeyboardHelp>;
  const isOpen = () => (fixture.nativeElement as HTMLElement).querySelector('dialog')!.open;
  const pressHelpKey = (target: EventTarget = document.body) =>
    target.dispatchEvent(new KeyboardEvent('keydown', { key: '?', shiftKey: true, bubbles: true }));

  beforeEach(() => {
    history.replaceState(null, '', `?sessionid=s1&playerid=${VIEWER}`);
    fixture = TestBed.createComponent(KeyboardHelp);
    TestBed.inject(GameStore).players.set([{ id: VIEWER, name: 'Ann' } as Player]);
    fixture.detectChanges();
  });

  afterEach(() => history.replaceState(null, '', location.pathname));

  // The chat is on the same page: a question mark typed there is part of the message.
  it('opens and closes with the ? key, but not while you type one', () => {
    const chat = document.body.appendChild(document.createElement('input'));
    pressHelpKey(chat);
    chat.remove();
    expect(isOpen()).toBe(false);

    pressHelpKey();
    expect(isOpen()).toBe(true);

    pressHelpKey();
    expect(isOpen()).toBe(false);
  });

  // On many keyboards ? is Shift with the slash; nobody should have to hold Shift for help.
  it('opens with the slash as well, without Shift', () => {
    document.body.dispatchEvent(new KeyboardEvent('keydown', { key: '/', bubbles: true }));
    expect(isOpen()).toBe(true);
  });

  // The rules, the settings and a trade are windows too: a second one would cover what you are reading.
  it('does not open over another window', () => {
    const rules = document.body.appendChild(document.createElement('div'));
    rules.setAttribute('role', 'dialog');
    pressHelpKey();
    rules.remove();
    expect(isOpen()).toBe(false);

    pressHelpKey();
    expect(isOpen()).toBe(true);
  });

  // A spectator has no cards or pawns to play, so there are no keys to explain.
  it('offers a spectator nothing: no button, and no window on the ? key', () => {
    TestBed.inject(GameStore).players.set([{ id: 'player1', name: 'Bob' } as Player]);
    fixture.detectChanges();

    pressHelpKey();
    fixture.detectChanges();

    const help = fixture.nativeElement as HTMLElement;
    expect(help.querySelector('button')).toBeNull();
    expect(help.querySelector('dialog')).toBeNull();
  });

  // T asks a teammate for a King or Ace; without that game option there is nothing to ask.
  it('lists the trade key only in a game where teammates can trade', () => {
    const keys = () =>
      [...(fixture.nativeElement as HTMLElement).querySelectorAll('kbd')].map((k) => k.textContent);
    expect(keys()).toContain('X');
    expect(keys()).not.toContain('T');

    TestBed.inject(GameStore).teamCardTrade.set(true);
    fixture.detectChanges();
    expect(keys()).toContain('T');
  });
});
