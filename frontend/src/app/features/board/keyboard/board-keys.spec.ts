import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MoveSelection } from '../selection/move-selection';
import { BoardKeys } from './board-keys';

const FIVE = { uuid: 5, suit: 0, value: 5 };

/** A board that only records what the keys ask of it. */
@Component({
  imports: [BoardKeys],
  template: `<div
    [appBoardKeys]="selection"
    (playKey)="play()"
    (forfeitKey)="forfeit()"
    (tradeKey)="trade()"
  ></div>`,
})
class BoardStub {
  readonly play = vi.fn();
  readonly forfeit = vi.fn();
  readonly trade = vi.fn();
  readonly chooseCard = vi.fn();
  readonly clear = vi.fn();
  readonly selection = {
    playableCards: () => [FIVE],
    cardUuid: () => undefined,
    cardValue: () => null,
    pawn1Id: () => null,
    chooseCard: this.chooseCard,
    clear: this.clear,
  } as unknown as MoveSelection;
}

describe('BoardKeys', () => {
  let fixture: ComponentFixture<BoardStub>;
  let board: BoardStub;
  let elsewhere: HTMLElement;

  beforeEach(() => {
    fixture = TestBed.createComponent(BoardStub);
    board = fixture.componentInstance;
    fixture.detectChanges();
    elsewhere = document.createElement('div');
    document.body.append(elsewhere);
  });

  afterEach(() => elsewhere.remove());

  /** An arrow, Enter, Escape, X and T: one key for each thing the board does with them. */
  const pressKeysOn = (target: Element): void => {
    for (const key of ['ArrowRight', 'Enter', 'Escape', 'x', 't']) {
      target.dispatchEvent(new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true }));
    }
  };
  const timesBoardReacted = (): number[] =>
    [board.chooseCard, board.play, board.clear, board.forfeit, board.trade].map(
      (action) => action.mock.calls.length,
    );

  // The keys listen on the whole page, so they also hear what is meant for the chat or a dialog.
  // An x in a chat message would otherwise throw your cards away.
  // Pressing them on the bare page afterwards shows it was that element which kept them away.
  it.each([
    { situation: 'typing in a text field', html: '<input />', pressOn: 'input' },
    { situation: 'a dialog is open', html: '<div role="dialog"></div>', pressOn: 'body' },
  ])('leaves the board alone while $situation', ({ html, pressOn }) => {
    elsewhere.innerHTML = html;
    pressKeysOn(document.querySelector(pressOn)!);
    expect(timesBoardReacted()).toEqual([0, 0, 0, 0, 0]);

    elsewhere.innerHTML = '';
    pressKeysOn(document.body);
    expect(timesBoardReacted()).toEqual([1, 1, 1, 1, 1]);
  });
});
