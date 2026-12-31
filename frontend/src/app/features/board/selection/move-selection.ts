import { computed, signal } from '@angular/core';
import { Card as CardModel, MoveRequest, MovesService } from '../../../api';
import { GameSessionRef } from '../../../session';
import { MovePreview } from './move-preview';
import { isNormalBoard, PawnAndCardSelection, SelCard, SelPawn } from './pawn-and-card-selection';
import { buildMoveRequest, PawnLookup } from './move-request';
import { TranslationKey } from '../../../i18n/translations';

/** The King: picking it picks a pawn in the nest too (see PawnAndCardSelection.setCard). */
const KING = 13;
/** The Jack: it switches a pawn of the viewer's with someone else's. */
const JACK = 11;

const toSelCard = (card: CardModel): SelCard => ({ id: card.uuid, value: card.value });

/** What one server push says about the choices open to the viewer. */
export interface SelectableState {
  viewerId: string | null;
  /** Whose pawns the viewer may move: their own, plus their teammate's in team play phase-2. */
  controllablePlayerIds: string[];
  /** Everyone at the table, in the order of the roster. */
  seatedPlayerIds: string[];
  pawns: SelPawn[];
  /** The hand as rendered — what a click can pick up. */
  hand: CardModel[];
  /** Cards already flown to the pile. They linger in a push for a beat and must not be selected. */
  pileUuids: Set<number>;
  /** The push's game version. A new one means the board moved, so any preview is out of date. */
  version: number | undefined;
}

/**
 * The viewer's move-in-progress: the card and pawn(s) picked, the 7-split allocation, and the
 * server's preview of where that move would land.
 *
 * It wraps the ported {@link PawnAndCardSelection}, which is a plain mutable object rather than a
 * signal. Every mutation therefore bumps a revision signal that the selectors below read, so the
 * component and its template only ever see signals — that bookkeeping lives here and nowhere else.
 */
export class MoveSelection {
  private readonly selection = new PawnAndCardSelection();
  /** Bumped after every mutation; the selectors read it so they recompute. */
  private readonly revision = signal(0);
  private readonly preview: MovePreview;
  /** The hand as last rendered, so a click can be resolved to the card it picked up. */
  private hand: CardModel[] = [];
  private state: SelectableState | null = null;
  /** The game version the current preview was computed against. */
  private previewedVersion: number | undefined;

  /**
   * @param notify tells the viewer why a pick did nothing: a King with no pawn left in the nest.
   */
  constructor(
    moves: MovesService,
    session: GameSessionRef,
    private readonly findPawn: PawnLookup,
    private readonly notify: (message: TranslationKey) => void,
  ) {
    this.preview = new MovePreview(
      moves,
      session,
      this.selection,
      (type) => this.moveRequest(type),
      () => this.changed(),
    );
  }

  /**
   * Feed the state machine what the latest push allows; call on every push.
   *
   * A new game version means the board itself moved — an opponent's play may have switched the
   * selected pawn elsewhere or sent it home — which invalidates any preview computed against the
   * old positions. The selection survives that (its pawns are updated in place), so the preview is
   * recomputed rather than dropped. Re-runs of the same version cost nothing: the tiles still
   * describe the board as it stands.
   */
  sync(state: SelectableState): void {
    const boardMoved = state.version !== this.previewedVersion;
    this.previewedVersion = state.version;
    this.state = state;

    if (state.viewerId) this.selection.setPlayerId(state.viewerId);
    this.selection.setControllablePlayerIds(state.controllablePlayerIds);
    this.selection.updatePawns(state.pawns);
    this.hand = state.hand;
    this.selection.setHand(this.playableCards().map(toSelCard));
    this.changed();
    if (boardMoved) this.preview.refresh();
  }

  // ── What the view reads ────────────────────────────────────────────────────

  readonly card = computed<SelCard | null>(() => (this.revision(), this.selection.getCard()));
  readonly pawn1 = computed<SelPawn | null>(() => (this.revision(), this.selection.getPawn1()));
  readonly cardUuid = computed(() => this.card()?.id);
  /** The selected card's value, for the hint the board shows about it. */
  readonly cardValue = computed(() => this.card()?.value ?? null);
  readonly pawn1Id = computed(() => (this.revision(), this.selection.getPawnId1()));
  readonly pawn2Id = computed(() => (this.revision(), this.selection.getPawnId2()));
  readonly splitVisible = computed(() => (this.revision(), this.selection.isSplitBoxesVisible()));
  readonly stepsPawn1 = computed(() => (this.revision(), this.selection.getNrStepsPawn1()));
  readonly stepsPawn2 = computed(() => (this.revision(), this.selection.getNrStepsPawn2()));
  /** A card and a pawn: enough of a move to send. */
  readonly isComplete = computed(() => this.card() != null && this.pawn1() != null);

  /**
   * The previewed landing tiles, as "playerId:tileNr" keys. A method rather than a field, because
   * `preview` is built in the constructor and a field initializer would read it too early.
   */
  previewTiles(): Set<string> {
    return this.preview.tiles();
  }

  /** Whether the previewed move would land on this tile. */
  isPreview(playerId: string, tileNr: number): boolean {
    return this.preview.has(playerId, tileNr);
  }

  /** Whether the previewed move would land on this tile but may not: an own pawn stands there. */
  isBlocked(playerId: string, tileNr: number): boolean {
    return this.preview.isBlocked(playerId, tileNr);
  }

  /** The cards in hand that can still be played, in the order they lie there. */
  playableCards(): CardModel[] {
    return this.hand.filter((c) => !this.state?.pileUuids.has(c.uuid));
  }

  /**
   * The pawns the viewer is playing, by pawn number: their own, or their teammate's once their own
   * are all home.
   */
  pawnsInPlay(): SelPawn[] {
    const { controllablePlayerIds = [], viewerId = null } = this.state ?? {};
    const teammateId = controllablePlayerIds.find((id) => id !== viewerId);
    const playedId = teammateId ?? viewerId;
    return playedId ? this.pawnsOf(playedId) : [];
  }

  /**
   * The pawns a Jack may switch with, in a fixed order: anyone else's on the normal board, a
   * teammate's too, except one on its own start tile. The server refuses the others.
   */
  switchTargets(): SelPawn[] {
    const { seatedPlayerIds = [], controllablePlayerIds = [] } = this.state ?? {};
    return seatedPlayerIds
      .filter((id) => !controllablePlayerIds.includes(id))
      .flatMap((id) => this.pawnsOf(id))
      .filter((p) => isNormalBoard(p) && !p.onOwnStart);
  }

  /** One player's pawns, by pawn number. */
  private pawnsOf(playerId: string): SelPawn[] {
    return (this.state?.pawns ?? [])
      .filter((p) => p.playerId === playerId)
      .sort((a, b) => a.id.localeCompare(b.id, undefined, { numeric: true }));
  }

  // ── What the view does ─────────────────────────────────────────────────────

  selectCard(uuid: number): void {
    const handCard = this.hand.find((c) => c.uuid === uuid);
    if (!handCard) return;
    this.selection.setCard(toSelCard(handCard));
    this.changed();
    this.preview.refresh();
    if (this.card()?.value === KING && !this.pawn1()) this.notify('kingNoPawnInNest');
  }

  /**
   * A click on a pawn. With a Seven split over two pawns, clicking an opponent's pawn divides the
   * steps to capture it; when no split does, a Jack in hand is picked to switch with it instead.
   */
  selectPawn(id: string): void {
    const target = this.splitVisible() && !this.isControllable(id) ? this.findPawn(id) : undefined;
    if (target) this.preview.splitToCapture(target.pawnId, () => this.switchByJack(id));
    else this.addPawn(id);
  }

  /** Pick the Jack to switch with this pawn. Without one, the split keeps the steps it has. */
  private switchByJack(id: string): void {
    if (this.playableCards().some((c) => c.value === JACK)) this.addPawn(id);
    else this.preview.refresh();
  }

  private isControllable(pawnId: string): boolean {
    const owner = this.state?.pawns.find((p) => p.id === pawnId)?.playerId;
    return owner != null && (this.state?.controllablePlayerIds ?? []).includes(owner);
  }

  private addPawn(id: string): void {
    this.selection.addPawnById(id);
    this.changed();
    this.preview.refresh();
  }

  /** Select exactly this card and pawn, whatever was selected; a King still picks a nest pawn. */
  chooseCard(uuid: number, pawnId: string | null): void {
    const handCard = this.hand.find((c) => c.uuid === uuid);
    if (!handCard) return;
    this.selection.chooseCard(toSelCard(handCard), pawnId);
    this.changed();
    this.preview.refresh();
  }

  /** Select exactly this pawn as the second: to share a Seven, or for a Jack to switch with. */
  chooseSecondPawn(id: string | null): void {
    this.selection.chooseSecondPawn(id);
    this.changed();
    this.preview.refresh();
  }

  /** Select exactly this pawn, for the card the player picked. */
  choosePawn(id: string): void {
    this.selection.choosePawn(id);
    this.changed();
    this.preview.refresh();
  }

  /** The 7-split step inputs. setNr…ForSplit wraps 8→0 and −1→7, like the GWT. */
  setStepsPawn1(value: string): void {
    this.selection.setNrStepsPawn1ForSplit(value);
    this.changed();
    this.preview.refresh();
  }

  setStepsPawn2(value: string): void {
    this.selection.setNrStepsPawn2ForSplit(value);
    this.changed();
    this.preview.refresh();
  }

  // ── What playing the turn needs ────────────────────────────────────────────

  /** The current selection as a move request — see move-request.ts. */
  moveRequest(type: MoveRequest['tempMessageType']): MoveRequest | undefined {
    return buildMoveRequest(this.selection, this.selection.getPlayerId(), this.findPawn, type);
  }

  /** The move was accepted: drop the card and second pawn, keep the first for the next turn. */
  resetAfterMove(): void {
    this.selection.resetSuccessfulMove();
    this.changed();
  }

  /** Drop the whole selection, and its preview. */
  clear(): void {
    this.selection.reset();
    this.changed();
    this.clearPreview();
  }

  /** Stop previewing: the move is on its way to the server, or was given up on. */
  clearPreview(): void {
    this.preview.clear();
  }

  private changed(): void {
    this.revision.update((v) => v + 1);
  }
}
