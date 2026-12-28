import { MoveSelection } from '../selection/move-selection';
import { isInNest, SelPawn } from '../selection/pawn-and-card-selection';
import { Step, stepIndex } from './step';

const KING = 13;

/**
 * Walks through the viewer's cards and pawns one at a time, for playing without a mouse. Unlike a
 * click, a step always selects what it lands on: it never deselects, nor picks a card by itself.
 */
export class SelectionBrowser {
  /**
   * While a King is selected: the pawn that was selected before it. A King picks a pawn in the
   * nest, so without this, stepping past a King would lose the player's own choice of pawn.
   */
  private beforeKing: { pawnId: string | null } | null = null;

  constructor(private readonly selection: MoveSelection) {}

  stepCard(step: Step): void {
    const cards = this.selection.playableCards();
    if (cards.length === 0) return;
    const current = cards.findIndex((c) => c.uuid === this.selection.cardUuid());
    const next = cards[stepIndex(current, step, cards.length)];
    const pawnId = this.pawnChosenByPlayer();
    this.beforeKing = next.value === KING ? { pawnId } : null;
    this.selection.chooseCard(next.uuid, pawnId);
  }

  stepPawn(step: Step): void {
    const pawns = this.pawnStops();
    if (pawns.length === 0) return;
    const current = pawns.findIndex((p) => p.id === this.selection.pawn1Id());
    this.beforeKing = null;
    this.selection.choosePawn(pawns[stepIndex(current, step, pawns.length)].id);
  }

  private pawnChosenByPlayer(): string | null {
    const kingPickedThePawn = this.selection.cardValue() === KING && this.beforeKing != null;
    return kingPickedThePawn ? this.beforeKing!.pawnId : this.selection.pawn1Id();
  }

  /**
   * The pawns to step through, in their fixed order. Pawns in the nest are interchangeable, so
   * together they are one stop: the selected one, else the first. A pawn no card can move is none.
   */
  private pawnStops(): SelPawn[] {
    const pawns = this.selection.pawnsInPlay().filter((p) => !p.stuck);
    const nest = pawns.filter(isInNest);
    const nestStop = nest.find((p) => p.id === this.selection.pawn1Id()) ?? nest.at(0);
    return pawns.filter((p) => !isInNest(p) || p === nestStop);
  }
}
