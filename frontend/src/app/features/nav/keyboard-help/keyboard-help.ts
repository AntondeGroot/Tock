import { Component, computed, ElementRef, inject, viewChild } from '@angular/core';
import { GameStore } from '../../../game-store';
import { TranslationKey } from '../../../i18n/keys';
import { Translations } from '../../../i18n/translations.service';
import { resolveGameSession } from '../../../session';
import { isDialogOpen, isTypingOrShortcut } from '../../board/keyboard/keys-taken';

interface KeyRow {
  shift?: boolean; // hold Shift with the keys
  keys: string[];
  does: TranslationKey;
  forTrade?: boolean; // only in a game where teammates can trade
}
interface KeySection {
  card?: string; // the chip of the card these keys are for; the first section is for every card
  red?: boolean;
  rows: KeyRow[];
}

/** The slash is the same key without Shift on many keyboards. */
const HELP_KEYS = ['?', '/'];

/** The keys of BoardKeys (features/board/keyboard), plus the one that opens this window. */
const SECTIONS: KeySection[] = [
  {
    rows: [
      { keys: ['←', '→'], does: 'keyboardChooseCard' },
      { keys: ['↑', '↓'], does: 'keyboardChoosePawn' },
      { keys: ['Enter ↵'], does: 'playCard' },
      { keys: ['X'], does: 'forfeit' },
      { keys: ['T'], does: 'tradeAskButton', forTrade: true },
      { keys: ['Esc'], does: 'keyboardClear' },
      { keys: HELP_KEYS, does: 'keyboardThisWindow' },
    ],
  },
  {
    card: '7',
    rows: [
      { shift: true, keys: ['↑', '↓'], does: 'keyboardSecondPawn' },
      { shift: true, keys: ['←', '→'], does: 'keyboardMoveStep' },
      { keys: ['0 – 7'], does: 'keyboardSetSteps' },
    ],
  },
  {
    card: 'J',
    red: true,
    rows: [
      { shift: true, keys: ['←', '→'], does: 'keyboardChoosePlayer' },
      { shift: true, keys: ['↑', '↓'], does: 'keyboardChooseTheirPawn' },
    ],
  },
];

/**
 * Keyboard button + window listing the keys that play the board. Only for players: a spectator has
 * nothing to play. The button shows where there is a mouse, so most likely a keyboard too (see the
 * styles); the `?` and `/` keys open and close the window everywhere.
 */
@Component({
  selector: 'app-keyboard-help',
  templateUrl: './keyboard-help.html',
  styleUrl: './keyboard-help.scss',
  host: { '(document:keydown)': 'onKey($event)' },
})
export class KeyboardHelp {
  protected readonly i18n = inject(Translations);

  private readonly store = inject(GameStore);
  private readonly viewerId = resolveGameSession().playerId;
  private readonly dialog = viewChild<ElementRef<HTMLDialogElement>>('dialog');

  protected readonly isPlayer = computed(() =>
    this.store.players().some((p) => p.id === this.viewerId),
  );

  protected readonly sections = computed(() =>
    SECTIONS.map((section) => ({
      ...section,
      rows: section.rows.filter((row) => !row.forTrade || this.store.teamCardTrade()),
    })),
  );

  protected show(): void {
    this.dialog()?.nativeElement.showModal();
  }

  protected close(): void {
    this.dialog()?.nativeElement.close();
  }

  protected onKey(event: KeyboardEvent): void {
    if (!HELP_KEYS.includes(event.key) || isTypingOrShortcut(event)) return;
    event.preventDefault(); // a slash opens the search bar in Firefox
    if (event.repeat) return;
    if (this.dialog()?.nativeElement.open) this.close();
    else if (!isDialogOpen()) this.show();
  }
}
