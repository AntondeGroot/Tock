import { computed, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import {
  Card as CardModel,
  CardsService,
  GameStatePush,
  MoveRequest,
  MoveResponse,
  MovesService,
} from '../../../api';
import { Translations } from '../../../i18n/translations.service';
import { GameSessionRef } from '../../../session';
import { SoundService } from '../../../sound.service';
import { BoardCardFly } from '../cards/board-card-fly';
import { MoveRejection } from '../feedback/move-rejected/move-rejection.service';
import { localRejectionKey, rejectionMessageKey } from '../feedback/rejection-message';
import { MoveSelection } from '../selection/move-selection';

/** What the turn actions read from the board, and the parts of it they set in motion. */
interface TurnActionsBoard {
  session: GameSessionRef;
  state: () => GameStatePush | undefined;
  isMyTurn: () => boolean;
  hand: () => CardModel[];
  selection: MoveSelection;
  trade: { pending(): unknown };
  pawns: { moving(): boolean };
  cards: { dealingNewRound(): boolean };
  cardFly: BoardCardFly;
}

/**
 * The two ways to end your turn: play the selected card, or forfeit. Decides when each is allowed
 * (the state of the Play and Forfeit buttons), sends it to the server, and shows what came of it.
 */
export class TurnActions {
  private readonly movesService = inject(MovesService);
  private readonly cardsService = inject(CardsService);
  private readonly sound = inject(SoundService);
  private readonly rejection = inject(MoveRejection);
  private readonly i18n = inject(Translations);

  constructor(private readonly board: TurnActionsBoard) {}

  // Set while a play waits for the server's answer. Sending the same move again in that window
  // would run the two side by side on the server and break the player's hand.
  private readonly moveInFlight = signal(false);

  // A trade is settled before you play on, also while its window is minimized to look at the board:
  // a hand that changes halfway would leave the trade waiting for a card that is gone.
  private readonly mayAct = computed(
    () => this.board.isMyTurn() && this.board.trade.pending() === null,
  );

  // Shut when the server says no card in hand can be played: forfeiting is then the only way on.
  //
  // Held shut while pawns are still moving: a player who plays straight away has not yet seen where
  // the last move left the pawns — a pawn that was just switched or sent home, say.
  readonly canPlay = computed(
    () =>
      this.mayAct() &&
      (this.board.state()?.canPlayCard ?? true) &&
      this.board.selection.isComplete() &&
      !this.moveInFlight() &&
      !this.board.pawns.moving(),
  );

  // The backend allows a forfeit only when the player has no legal move; when they
  // do have one they must play it, so the Forfeit button is disabled. Defaults to
  // enabled until a state with the flag arrives (don't lock the player out).
  //
  // Held shut while a new ROUND is still dealing in. The server computes `canForfeit`
  // from the COMPLETE new hand and pushes it before the first card has landed, so an
  // enabled Forfeit button would announce "nothing you're about to be dealt is
  // playable" while the cards are still flying in — the reveal is the suspense.
  // A team trade also flies a card into the hand, but that one you asked for and already know
  // about — nothing to spoil there, so only a round deal holds the button shut.
  readonly canForfeit = computed(
    () =>
      this.mayAct() &&
      !this.board.cards.dealingNewRound() &&
      (this.board.state()?.canForfeit ?? true),
  );

  // Submit the current selection (the green "play card" button). The server
  // re-derives the move type from the card + pawns, so we just send the pieces.
  play(): void {
    const { selection, session } = this.board;
    const card = selection.card();
    const pawn1 = selection.pawn1();
    if (!card || !pawn1 || !session.sessionId || !session.playerId) return;
    this.sound.play('buttonClick');

    // Explain selections the server would reject with a bare 400 (no reason),
    // instead of misreporting them as "not your turn".
    const localKey = localRejectionKey(pawn1.tileNr, card.value);
    if (localKey) {
      this.rejection.show(this.i18n.t(localKey));
      return;
    }

    const move = selection.moveRequest('MAKE_MOVE');
    if (!move) return;
    const handCard = this.board.hand().find((c) => c.uuid === card.id);
    this.send(handCard, move);
  }

  private send(card: CardModel | undefined, move: MoveRequest): void {
    const { sessionId, playerId } = this.board.session;
    if (!sessionId || !playerId || this.moveInFlight()) return;
    this.moveInFlight.set(true);
    this.board.selection.clearPreview(); // stop the move preview while submitting
    const from = this.board.cardFly.handSlotOf(card); // the hand slot the card flies from, if accepted
    this.movesService
      .makeMove(sessionId, playerId, move)
      .pipe(finalize(() => this.moveInFlight.set(false)))
      .subscribe({
        next: (response) => {
          if (response.result === 'CAN_MAKE_MOVE') {
            this.board.selection.resetAfterMove(); // accepted → only the first pawn stays selected
            this.board.cardFly.ownPlay(from, card);
          } else {
            this.explainRejection(response);
          }
        },
        // 400 — typically not your turn (or a stale double-submit).
        error: () => this.rejection.show(this.i18n.t('moveRejectedNotYourTurn')),
      });
  }

  /** Rejected by the rules (still a 200): say why. The selection stays, so the player can adjust it. */
  private explainRejection(response: MoveResponse): void {
    const key = rejectionMessageKey(response.rejectionReason);
    this.rejection.show(this.i18n.t(key, response.rejectionDetail ?? ''));
  }

  // Forfeit the turn (the amber forfeit button) — DELETE /cards/{session}/{player}.
  forfeit(): void {
    const { sessionId, playerId } = this.board.session;
    if (!sessionId || !playerId) return;
    this.sound.play('buttonClick');
    this.cardsService.playerForfeits(sessionId, playerId).subscribe({
      error: () => {
        /* fire-and-forget: errors are non-critical here */
      },
    });
    this.board.selection.clear();
    this.board.cardFly.ownForfeit(); // the hand empties onto the pile, one card at a time
  }
}
