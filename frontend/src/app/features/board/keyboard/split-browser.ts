import { MoveSelection } from '../selection/move-selection';
import { isFinish, isInNest } from '../selection/pawn-and-card-selection';
import { Step, stepIndex } from './step';

const SEVEN = 7;

/** Splits a Seven over two pawns from the keyboard: picks the second pawn and divides the steps. */
export class SplitBrowser {
  constructor(private readonly selection: MoveSelection) {}

  /** Step through the pawns that can share the Seven. After the last comes none: no split. */
  stepSecondPawn(step: Step): void {
    if (this.selection.cardValue() !== SEVEN || !this.selection.pawn1Id()) return;
    const stops = [...this.partnerIds(), null];
    const current = stops.indexOf(this.selection.pawn2Id());
    this.selection.chooseSecondPawn(stops[stepIndex(current, step, stops.length)]);
  }

  /** Take one step from the second pawn for the first, or the other way round. */
  shiftSteps(step: Step): void {
    this.giveFirstPawn(this.selection.stepsPawn1() + step);
  }

  /** Let the first pawn take this many steps; the second gets the rest. */
  giveFirstPawn(steps: number): void {
    if (this.selection.splitVisible()) this.selection.setStepsPawn1(String(steps));
  }

  /**
   * A Seven can't move a pawn out of the nest, so those are no partners. Nor is a pawn stuck in the
   * finish, unless the first pawn is in there too: that one moves first, and may make room.
   */
  private partnerIds(): string[] {
    const firstMayMakeRoom = isFinish(this.selection.pawn1());
    return this.selection
      .pawnsInPlay()
      .filter((p) => !isInNest(p) && p.id !== this.selection.pawn1Id())
      .filter((p) => !p.stuck || firstMayMakeRoom)
      .map((p) => p.id);
  }
}
