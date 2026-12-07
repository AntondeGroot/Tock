import { afterRenderEffect, ElementRef, inject, signal, Signal } from '@angular/core';
import { BOARD_SIZE, BoardGeometry } from '../board/geometry/board-geometry';
import { LargeBoard } from './large-board.service';

/**
 * How high the large board may start. On a phone the leave, rules and settings buttons stay fixed
 * in the top corners, and the board slides up between them: as high as it can without a tile (or
 * the pawn on it) coming to lie under a button. The higher it starts, the more of the screen's
 * height it has, and as the height is what holds a large board back, the wider it grows — which in
 * turn moves its tiles out toward the buttons. So where it may start and how wide it then is are
 * worked out together.
 */

/** The corner buttons (fixed on a phone): leave, rules and settings. */
const CORNER_BUTTONS = '.leaveGameButton, .rulesButton, .settingsButton';
/** Where the board starts with nothing measured: below the corner buttons (board.scss). */
export const BELOW_THE_BUTTONS = 56;
/** The board starts at least this far below the top of the screen, in px. */
const HIGHEST = 8;
/** Room between a corner button and the pawn below it, in px. */
const CLEARANCE = 4;
/** How far a pawn reaches round the middle of its tile, in cells (fitToTiles leaves the same). */
const PAWN_REACH = 0.75;
/** Enough rounds for the start and the width to settle on each other, to well under a pixel. */
const ROUNDS = 12;

/** A box on the screen, in px. */
export interface Box {
  left: number;
  right: number;
  top: number;
  bottom: number;
}

/**
 * Where, in px from the top of the screen, the board in `stage` (the board and the hand strip below
 * it, now at the place and size `stage` gives) may start without a tile under one of `buttons`.
 * It keeps the stage's bottom where it is: the room below it is the controls'.
 */
export function boardTop(
  g: Pick<BoardGeometry, 'tiles' | 'cellDistance'>,
  stage: Box,
  buttons: Box[],
  screenWidth: number,
): number {
  const stageAspect = (stage.bottom - stage.top) / (stage.right - stage.left);
  const widest = Math.min(BOARD_SIZE, screenWidth);
  const widthFrom = (top: number) => Math.min(widest, (stage.bottom - top) / stageAspect);
  const topFor = (width: number) => {
    const scale = width / BOARD_SIZE;
    const left = (screenWidth - width) / 2;
    const reach = PAWN_REACH * g.cellDistance * scale;
    const below = g.tiles.flatMap((t) => {
      const x = left + t.x * scale;
      return buttons
        .filter((b) => x + reach > b.left && x - reach < b.right)
        .map((b) => b.bottom + CLEARANCE - (t.y * scale - reach));
    });
    return Math.max(HIGHEST, ...below);
  };
  let top = BELOW_THE_BUTTONS;
  for (let round = 0; round < ROUNDS; round++) {
    top = Math.min(BELOW_THE_BUTTONS, topFor(widthFrom(top)));
  }
  return Math.ceil(top);
}

/**
 * The large board's start, in px from the top of the screen, kept up to date as the board or the
 * screen changes size: BELOW_THE_BUTTONS until a large board's `tiles` are drawn to measure. Call in the
 * board component's injection context: it finds the board's stage in the component's own view.
 */
export function largeBoardTop(
  geometry: () => BoardGeometry | undefined,
  tiles: () => readonly unknown[],
): Signal<number> {
  const host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  const largeBoard = inject(LargeBoard);
  const top = signal(BELOW_THE_BUTTONS);
  afterRenderEffect((onCleanup) => {
    const g = geometry();
    const stage = host.querySelector<HTMLElement>('.stage');
    if (
      !largeBoard.active() ||
      !tiles().length ||
      !g ||
      !stage ||
      typeof ResizeObserver === 'undefined'
    ) {
      top.set(BELOW_THE_BUTTONS);
      return;
    }
    const observer = new ResizeObserver(() => {
      const now = stage.getBoundingClientRect();
      const buttons = [...document.querySelectorAll(CORNER_BUTTONS)].map((b) =>
        b.getBoundingClientRect(),
      );
      const wanted = boardTop(g, now, buttons, document.documentElement.clientWidth);
      top.update((current) => current + wanted - now.top);
    });
    observer.observe(stage);
    onCleanup(() => observer.disconnect());
  });
  return top.asReadonly();
}
