import { Directive, inject, input, OnInit, output } from '@angular/core';
import { MoveRejection } from '../feedback/move-rejected/move-rejection.service';
import { MoveSelection } from '../selection/move-selection';
import { isDialogOpen, isPressedIn, isTypingOrShortcut } from './keys-taken';
import { SelectionBrowser } from './selection-browser';
import { SplitBrowser } from './split-browser';
import { Step } from './step';
import { SwitchBrowser } from './switch-browser';

/** What Enter and Escape already act on when it has the focus: a button, or a popup. */
const HANDLES_OWN_KEYS = 'button, a[href], [tabindex]';
const SPLIT_STEPS = /^[0-7]$/;

type KeyActions = Partial<Record<string, () => void>>;

const isEnterOrEscape = ({ key }: KeyboardEvent): boolean => key === 'Enter' || key === 'Escape';

/**
 * Plays the board from the keyboard: left and right step through the cards, up and down through
 * the viewer's own pawns, Enter plays and Escape clears the selection. X forfeits, and T is for
 * the team trade.
 *
 * With Shift the arrows are about the second pawn. For a Seven, up and down pick it and left and
 * right divide the steps, which a number key sets at once. For a Jack, left and right pick the
 * player to switch with and up and down which of their pawns.
 *
 * The keys work without focusing the board first, so they stay out of the way of text fields,
 * buttons and dialogs.
 */
@Directive({
  selector: '[appBoardKeys]',
  host: { '(document:keydown)': 'onKey($event)' },
})
export class BoardKeys implements OnInit {
  readonly selection = input.required<MoveSelection>({ alias: 'appBoardKeys' });
  /** Enter was pressed: play the selected move. */
  readonly playKey = output();
  /** X was pressed: forfeit the turn. */
  readonly forfeitKey = output();
  /** T was pressed: ask for a trade, or go back to the one that is open. */
  readonly tradeKey = output();

  private readonly rejection = inject(MoveRejection);
  private browser!: SelectionBrowser;
  private split!: SplitBrowser;
  private switch!: SwitchBrowser;

  private readonly actions: KeyActions = {
    ArrowLeft: () => this.browser.stepCard(-1),
    ArrowRight: () => this.browser.stepCard(1),
    ArrowUp: () => this.browser.stepPawn(-1),
    ArrowDown: () => this.browser.stepPawn(1),
    Enter: () => this.playKey.emit(),
    Escape: () => this.selection().clear(),
    x: () => this.forfeitKey.emit(),
    t: () => this.tradeKey.emit(),
  };
  private readonly shiftActions: KeyActions = {
    ArrowLeft: () => this.acrossSecondPawn(-1),
    ArrowRight: () => this.acrossSecondPawn(1),
    ArrowUp: () => this.stepSecondPawn(-1),
    ArrowDown: () => this.stepSecondPawn(1),
    Enter: this.actions['Enter'], // Shift may still be down from choosing the second pawn
  };

  ngOnInit(): void {
    this.browser = new SelectionBrowser(this.selection());
    this.split = new SplitBrowser(this.selection());
    this.switch = new SwitchBrowser(this.selection());
  }

  // Both are asked; each only acts on its own card, the split on a Seven and the switch on a Jack.
  private stepSecondPawn(step: Step): void {
    this.split.stepSecondPawn(step);
    this.switch.stepPawn(step);
  }

  private acrossSecondPawn(step: Step): void {
    this.split.shiftSteps(step);
    this.switch.stepPlayer(step);
  }

  protected onKey(event: KeyboardEvent): void {
    const action = this.actionFor(event);
    if (!action || this.belongsElsewhere(event)) return;
    event.preventDefault(); // an arrow would scroll the page
    if (event.repeat) return; // one step or play per press, however long the key is held
    if (this.closesRejection(event)) return;
    action();
  }

  /** The number keys count with or without Shift: a French keyboard needs it to type a digit. */
  private actionFor({ key, shiftKey }: KeyboardEvent): (() => void) | undefined {
    if (SPLIT_STEPS.test(key)) return () => this.split.giveFirstPawn(Number(key));
    // Caps Lock turns a letter into a capital.
    const name = key.length === 1 ? key.toLowerCase() : key;
    return (shiftKey ? this.shiftActions : this.actions)[name];
  }

  private belongsElsewhere(event: KeyboardEvent): boolean {
    if (isTypingOrShortcut(event) || isDialogOpen()) return true;
    return isEnterOrEscape(event) && isPressedIn(event, HANDLES_OWN_KEYS);
  }

  /**
   * Any of the keys closes the "you can't make that move" popup; all but Enter and Escape then
   * still do their work.
   */
  private closesRejection(event: KeyboardEvent): boolean {
    if (this.rejection.message() == null) return false;
    this.rejection.close();
    return isEnterOrEscape(event);
  }
}
