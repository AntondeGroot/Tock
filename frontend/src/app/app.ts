import { Component, effect, inject } from '@angular/core';
import { Board } from './features/board/board';
import { Settings } from './features/nav/settings/settings';
import { KeyboardHelp } from './features/nav/keyboard-help/keyboard-help';
import { GameRules } from './features/nav/game-rules/game-rules';
import { LeaveGame } from './features/nav/leave-game/leave-game';
import { MoveRejected } from './features/board/feedback/move-rejected/move-rejected';
import { TeamHandoffPopup } from './features/team-handoff/team-handoff';
import { WinnerBanner } from './features/winner-banner/winner-banner';
import { GameOver } from './features/game-over/game-over';
import { HintsQuestion } from './features/card-hints/hints-question/hints-question';
import { ChatPanel } from './features/chat/chat';
import { Translations } from './i18n/translations.service';
import { basePath } from './base-path';
import { LargeBoard } from './features/large-board/large-board.service';

@Component({
  selector: 'app-root',
  imports: [
    Board,
    KeyboardHelp,
    GameRules,
    Settings,
    LeaveGame,
    MoveRejected,
    TeamHandoffPopup,
    WinnerBanner,
    GameOver,
    HintsQuestion,
    ChatPanel,
  ],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly i18n = inject(Translations);
  protected readonly largeBoard = inject(LargeBoard);

  constructor() {
    // SCSS background images can't read <base href> (CSS url() resolves against the
    // stylesheet, not the base href), so publish the mount-prefixed URLs as CSS vars the
    // stylesheets consume — keeps them working under a /tock deploy and at the root.
    // (The card sprite is a bundler-resolved component asset, so it doesn't need this.)
    const b = basePath();
    const root = document.documentElement.style;
    root.setProperty('--globe-language-image', `url('${b}/globe-language.svg')`);

    // Keep the browser tab title in sync with the localized game name; t() reads
    // the language signal, so this re-runs whenever the language changes.
    effect(() => (document.title = this.i18n.t('gameName')));
  }
}
