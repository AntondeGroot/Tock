import { Component, computed, inject, signal } from '@angular/core';
import { GameStore } from '../../../game-store';
import { Translations } from '../../../i18n/translations.service';
import { TranslationKey } from '../../../i18n/translations';
import { RulePicture } from './rule-picture/rule-picture';
import { RuleScene } from './rule-scene';
import { RULE_SCENES } from './rule-scenes';
import { WindowFocus } from '../../window-focus/window-focus';

interface RulesChip {
  label: string; // A, K, 4, 7, J, Q
  red?: boolean; // red chip vs black
}
interface RulesRow {
  cards?: RulesChip[]; // the cards the rule is about, if any
  scene?: RuleScene; // left out where the words say it all
  caption: TranslationKey;
}
interface RulesSection {
  titleKey: TranslationKey;
  rows: RulesRow[];
}

const RED = true;

const CARDS: RulesSection = {
  titleKey: 'rulesCards',
  rows: [
    {
      cards: [
        { label: 'K', red: RED },
        { label: 'A', red: RED },
      ],
      scene: RULE_SCENES.enterBoard,
      caption: 'rulesKingAce',
    },
    { cards: [{ label: '4' }], scene: RULE_SCENES.four, caption: 'rulesFour' },
    { cards: [{ label: '7' }], scene: RULE_SCENES.seven, caption: 'rulesSeven' },
    { cards: [{ label: 'J', red: RED }], scene: RULE_SCENES.jack, caption: 'rulesJack' },
    { cards: [{ label: 'Q', red: RED }], caption: 'rulesQueen' },
  ],
};

/**
 * Game Rules button + modal, ported from the GWT GameRulesWidget. Clicking the
 * button opens a modal; clicking the dark backdrop closes it (clicks inside the
 * content don't). A rule is a pictogram with a short caption. All text comes from the i18n service, so it follows the
 * current language.
 */
@Component({
  selector: 'app-game-rules',
  imports: [RulePicture, WindowFocus],
  templateUrl: './game-rules.html',
  styleUrl: './game-rules.scss',
})
export class GameRules {
  protected readonly i18n = inject(Translations);
  private readonly store = inject(GameStore);
  protected readonly open = signal(false);

  // The last rule follows the game's exact-move option: by default a blocked pawn turns around,
  // with the option the move is refused.
  private readonly movingSection = computed<RulesSection>(() => ({
    titleKey: 'rulesMoving',
    rows: [
      { scene: RULE_SCENES.startBlocks, caption: 'rulesStartBlocks' },
      { scene: RULE_SCENES.finishNoPassing, caption: 'rulesFinishNoPassing' },
      this.store.exactMoveRequired()
        ? { scene: RULE_SCENES.exactMoves, caption: 'rulesExactMoves' }
        : { scene: RULE_SCENES.bounceBack, caption: 'rulesBounceBack' },
    ],
  }));

  protected readonly sections = computed(() => [CARDS, this.movingSection()]);
}
