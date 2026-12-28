import { Component, inject, signal } from '@angular/core';
import { Translations } from '../../../i18n/translations.service';
import { VolumeSlider } from '../volume-slider/volume-slider';
import { LanguageSelector } from '../language-selector/language-selector';
import { CardHints } from '../../card-hints/card-hints.service';
import { PawnColors } from '../pawn-colors/pawn-colors';
import { LargeBoard, LargeBoardChoice } from '../../large-board/large-board.service';
import { TranslationKey } from '../../../i18n/keys';
import { TurnVibration } from '../../turn-alert/turn-vibration.service';
import { WindowFocus } from '../../window-focus/window-focus';

/**
 * Settings button + dialog: a cog in the top-right (with a "Settings" label on desktop, the icon
 * alone on mobile) that opens the volume, language, card-hint, vibration and large-board controls,
 * and the way into the pawn-colour screen. Like the rules modal, clicking the dark backdrop or
 * pressing Escape closes it; changes apply immediately, so there is nothing to save.
 */
@Component({
  selector: 'app-settings',
  imports: [VolumeSlider, LanguageSelector, PawnColors, WindowFocus],
  templateUrl: './settings.html',
  styleUrl: './settings.scss',
})
export class Settings {
  protected readonly i18n = inject(Translations);
  protected readonly hints = inject(CardHints);
  protected readonly largeBoard = inject(LargeBoard);
  protected readonly vibration = inject(TurnVibration);
  /** The boards to choose between, in the order Settings shows them. */
  protected readonly largeBoardOptions: { choice: LargeBoardChoice; label: TranslationKey }[] = [
    { choice: 'off', label: 'settingsLargeBoardOff' },
    { choice: 'round', label: 'settingsLargeBoardRound' },
    { choice: 'blocks', label: 'settingsLargeBoardBlocks' },
  ];
  protected readonly open = signal(false);
  /** Which screen the dialog shows: the settings themselves, or the pawn colours. */
  protected readonly page = signal<'main' | 'colors'>('main');

  /** Opens on the settings themselves, whichever screen it was closed on. */
  protected show(): void {
    this.page.set('main');
    this.open.set(true);
  }

  protected close(): void {
    this.open.set(false);
  }
}
