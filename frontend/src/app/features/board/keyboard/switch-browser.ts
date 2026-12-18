import { MoveSelection } from '../selection/move-selection';
import { SelPawn } from '../selection/pawn-and-card-selection';
import { Step, stepIndex } from './step';

const JACK = 11;

/** Picks the pawn a Jack switches with from the keyboard: first whose it is, then which one. */
export class SwitchBrowser {
  constructor(private readonly selection: MoveSelection) {}

  /** Step to another player, in the order of the roster, and target their first pawn. */
  stepPlayer(step: Step): void {
    const targets = this.targets();
    const playerIds = [...new Set(targets.map((p) => p.playerId))];
    if (playerIds.length === 0) return;
    const current = playerIds.indexOf(this.currentTarget(targets)?.playerId ?? '');
    const next = playerIds[stepIndex(current, step, playerIds.length)];
    this.target(targets.find((p) => p.playerId === next));
  }

  /** Step through the pawns of the player targeted now, or of the first one. */
  stepPawn(step: Step): void {
    const targets = this.targets();
    const current = this.currentTarget(targets);
    const playerId = (current ?? targets.at(0))?.playerId;
    const pawns = targets.filter((p) => p.playerId === playerId);
    if (pawns.length === 0) return;
    const index = pawns.findIndex((p) => p === current);
    this.target(pawns[stepIndex(index, step, pawns.length)]);
  }

  private targets(): SelPawn[] {
    return this.selection.cardValue() === JACK ? this.selection.switchTargets() : [];
  }

  private currentTarget(targets: SelPawn[]): SelPawn | undefined {
    return targets.find((p) => p.id === this.selection.pawn2Id());
  }

  private target(pawn: SelPawn | undefined): void {
    if (pawn) this.selection.chooseSecondPawn(pawn.id);
  }
}
