import {
  Component,
  signal,
  inject,
  computed,
  effect,
  ElementRef,
  untracked,
  viewChild,
  OnInit,
  OnDestroy,
} from '@angular/core';
import {
  GameStatePush,
  MovesService,
  CardsService,
  Card as CardModel,
  MoveRequest,
  MoveResponse,
  TradeAction,
  TradeService,
} from '../../api';
import { finalize } from 'rxjs';
import { BoardChoice } from './board-choice';
import { tableLayout } from './cards/table-layout';
import { PileSlot } from './cards/pile-slot';
import { measuredHeight } from './geometry/measured-height';
import { TurnStreak } from './turn/turn-streak';
import { turnEdge } from './turn/turn-edge';
import { resolveGameSession } from '../../session';
import { basePath } from '../../base-path';
import { SoundService } from '../../sound.service';
import { Pawn } from './pawn/pawn';
import { CardLayer, CardTable } from 'ng-card-table';
import { PlayerList } from '../player-list/player-list';
import { TradePanel } from './trade/trade-panel/trade-panel';
import { highlightForPawn1, highlightForPawn2, stepBoxColor } from './pawn/pawn-highlight';
import { BoardCardFly } from './cards/board-card-fly';
import { OpponentFans } from './cards/opponent-fans';
import { projectPawns, projectTiles } from './board-view';
import { TeamTradeController } from './trade/team-trade-controller';
import { GameStateStream } from './game-state-stream';
import { PawnAnimator } from './pawn/pawn-animator';
import { SplitSteps } from './selection/split-steps/split-steps';
import { moveAnimation } from './pawn/move-animation';
import { moveKeyOf } from './pawn/move-key';
import { moveTrails } from './pawn/trail/pawn-trail';
import { PawnTrails } from './pawn/trail/pawn-trails';
import { seatColor } from '../../player-colors';
import { postTradeAction } from './trade/trade-actions';
import { MoveSelection } from './selection/move-selection';
import { BoardKeys } from './keyboard/board-keys';
import { teammateCaptureTiles } from './selection/teammate-capture';
import { pawnKey } from './pawn/pawn-key';
import { inSeatOrder, isOnOwnStart } from './selection/switch-rules';
import { SpecialCards } from './cards/face/special-cards';
import { Translations } from '../../i18n/translations.service';
import { GameStore } from '../../game-store';
import { CardHints } from '../card-hints/card-hints.service';
import { LargeBoard } from '../large-board/large-board.service';
import { TurnAlert } from '../turn-alert/turn-alert';
import { largeBoardTop } from '../large-board/board-top';
import { MoveRejection } from './feedback/move-rejected/move-rejection.service';
import { TeamHandoff } from '../team-handoff/team-handoff.service';
import { localRejectionKey, rejectionMessageKey } from './feedback/rejection-message';
import { allPawnsHome, teammateOf } from './selection/team-control';
import { TransitionSounds } from './feedback/transition-sounds';
import { RoundCardsAnimator } from './cards/round/round-cards-animator';
import { parseCard } from './cards/face/played-card';
import { compactFace } from './cards/face/compact-face';

@Component({
  selector: 'app-board',
  imports: [Pawn, PawnTrails, CardLayer, PlayerList, TradePanel, SplitSteps, TurnStreak, BoardKeys],
  templateUrl: './board.html',
  styleUrl: './board.scss',
})
export class Board implements OnInit, OnDestroy {
  private stream?: GameStateStream;

  ngOnInit(): void {
    if (!this.sessionId) return;
    this.stream = new GameStateStream(this.streamUrl, (push) => this.handleGameState(push), {
      // Each (re)connect gets a fresh baseline snapshot — clear the animation baselines so it
      // isn't mistaken for a new move/deal, and rebuild the locally-accumulated discard pile from
      // that snapshot: after a refresh or drop it's empty or stale, and the snapshot is authoritative.
      onReconnect: () => {
        this.prevMoveKey = undefined;
        this.roundCards.reset();
        this.pileStale = true;
      },
      onEnded: () => this.gameStore.gameEnded.set(true),
    });
    this.stream.start();
    this.phoneLayout.addEventListener('change', this.onLayoutChange);
  }

  ngOnDestroy(): void {
    this.stream?.stop();
    this.phoneLayout.removeEventListener('change', this.onLayoutChange);
  }

  private handleGameState(next: GameStatePush): void {
    // Animate the pawns of the last move. Detect a NEW move and set it up BEFORE state.set, so
    // pawns hold their start tiles instead of snapping to the server's already-final positions.
    // Skipped on the first push.
    const mr = next.lastMoveResponse;
    const moveKey = moveKeyOf(mr);
    const isNewMove = this.prevMoveKey !== undefined && moveKey && moveKey !== this.prevMoveKey;
    const finishLandingsMs = isNewMove ? this.animateMove(mr!) : [];
    this.prevMoveKey = moveKey;
    this.moveSettlesInMs = isNewMove ? this.pawnAnimator.remainingMs() : undefined;

    // Hand the card fields to the animator: it deals in anything new and decides what may be
    // rendered yet — a fresh round waits for the last play/forfeit to finish first. First note
    // where the cards lie now: a card this push takes away (one given in a trade) flies from there.
    this.cardFly.noteHand();
    this.roundCards.accept(
      next.playerCards ?? [],
      next.nrOfCardsPerPlayer ?? {},
      this.moveSettlesInMs,
    );
    // After accept: with its baseline reset, the first push reads as a round deal and clears the pile.
    if (this.pileStale) {
      this.cardTable.restorePile((next.playedCards ?? []).map(parseCard));
      this.pileStale = false;
    }
    this.gameStore.players.set(next.players ?? []);
    // Before the winners: the banner reads it to wait for the move animated above.
    this.gameStore.pawnsSettleMs.set(this.pawnAnimator.remainingMs());
    this.gameStore.winners.set(next.winners ?? []);
    this.gameStore.exactMoveRequired.set(next.exactMoveRequired ?? false);
    this.gameStore.gameOver.set(next.gameOver ?? false);
    this.state.set(next);
    // Last: the fanfare for a player who just finished is delayed by the pawn animation queued
    // above, so this has to run after animateMove — an ordering an effect would leave implicit.
    this.transitionSounds.react(next, finishLandingsMs);
  }
  private readonly movesService = inject(MovesService);
  private readonly cardsService = inject(CardsService);
  private readonly tradeService = inject(TradeService);
  protected readonly i18n = inject(Translations);
  protected readonly cardHints = inject(CardHints);
  private readonly rejection = inject(MoveRejection);
  private readonly teamHandoff = inject(TeamHandoff);
  private readonly sound = inject(SoundService);
  private readonly gameStore = inject(GameStore);
  /** The "Large board" setting: on a phone, a bigger board with card counts instead of fans. */
  protected readonly largeBoard = inject(LargeBoard);
  private readonly session = resolveGameSession();
  protected readonly sessionId = this.session.sessionId;
  protected readonly viewerId = this.session.playerId;
  private readonly streamUrl = `${basePath()}/gamestates/${this.sessionId}/${this.viewerId}/stream`;
  protected readonly state = signal<GameStatePush | undefined>(undefined);
  /** Which board to draw — the cross, or a large layout — and what follows from it. */
  private readonly boardChoice = new BoardChoice(this.state, this.viewerId, this.largeBoard.layout);
  protected readonly geometry = this.boardChoice.geometry;
  protected readonly nestDiscs = this.boardChoice.nestDiscs;
  protected readonly tiles = computed(() => {
    const g = this.geometry();
    const s = this.state();
    return g && s?.players ? projectTiles(g, s.players) : [];
  });
  protected readonly pawns = computed(() => {
    const g = this.geometry();
    const s = this.state();
    return g && s?.pawns
      ? projectPawns(g, s.pawns, s.players ?? [], this.pawnAnimator.positions())
      : [];
  });
  protected readonly cell = this.boardChoice.cell;
  protected readonly boardHeight = this.boardChoice.height;
  /** On the large board, each opponent's card count beside their nest, where their fan would be. */
  protected readonly countBadges = computed(() =>
    this.opponentFans.badges(this.roundCards.counts(), this.state()?.players ?? []),
  );
  /** Six or more players: on a phone the board may then use nearly the full width (board.scss). */
  protected readonly bigTable = this.gameStore.bigTable;
  /** Who is on turn — nobody once the game is over, though the server still names the last mover. */
  private readonly playerOnTurn = computed(() => {
    const state = this.state();
    return state?.gameOver ? undefined : state?.currentPlayerId;
  });
  /** The edge of the player on turn, where the gold turn streak lies (beside the roster's chip). */
  protected readonly turnEdge = computed(() => {
    const g = this.geometry();
    const current = this.playerOnTurn();
    const largeLayout = this.boardChoice.largeTable() !== undefined;
    return g && current ? turnEdge(g, current, this.viewerId, largeLayout) : undefined;
  });
  /**
   * The buttons + roster height. On a phone they sit below the hand, and the board is sized to
   * leave them exactly that room (board.scss) — however many players, team lines or wrapped
   * button labels there are — so it grows as large as it can without pushing them under the footer.
   */
  private readonly controls = viewChild<ElementRef<HTMLElement>>('controls');
  protected readonly controlsHeight = measuredHeight(this.controls);
  /** Where the large board starts: slid up between the corner buttons as far as its tiles allow. */
  protected readonly boardTop = largeBoardTop(this.geometry, this.tiles);

  // Pawn move animation: a small engine that walks pawns along pixel waypoints and exposes their
  // live positions; the `pawns` computed reads those to place a pawn mid-move (see below).
  private readonly pawnAnimator = new PawnAnimator();
  // The trails those moving pawns leave behind, on a layer between the tiles and the pawns.
  private readonly pawnTrails = viewChild(PawnTrails);
  // The reusable card table (the ng-card-table library): it holds the zones cards lie in — the pile,
  // the deck and each opponent's face-down fan — and works out where every card is drawn. It asks
  // for the viewer's hand rather than being given it, and lays it all out with the default layout.
  // The helpers below drive it: roundCards deals, cardFly plays and trades, opponentFans moves the
  // other players' cards. Explicitly typed: the hand it reads comes from roundCards, which takes
  // the table back as a constructor argument — without the annotation that cycle infers as `any`.
  protected readonly cardTable: CardTable = new CardTable({
    hand: () => this.hand(),
    layout: tableLayout(() => this.boardChoice.largeTable()),
  });
  // Owns the hand and counts the board renders: it diffs each push into deal-in animations and
  // holds a new round back until the play or forfeit that ended the previous one has settled.
  // A winner's leftover cards are flown off the hand the same way a forfeit flies the whole hand.
  private readonly roundCards = new RoundCardsAnimator(this.cardTable, this.pawnAnimator, () =>
    this.cardFly.ownForfeit(),
  );
  /** The hand as SHOWN — the animator's, which holds a new round back until the table settles. */
  protected readonly hand = this.roundCards.hand;
  // Every other player's hand, as a face-down fan on the card table: dealt, played and forfeited.
  private readonly opponentFans = new OpponentFans(
    () => this.geometry(),
    this.cardTable,
    this.viewerId,
    () => this.largeBoard.active(),
  );
  // Bridges Keezen board geometry to the card table for the viewer's own plays and team trades.
  private readonly cardFly = new BoardCardFly(
    () => this.geometry(),
    this.cardTable,
    () => this.largeBoard.active(),
  );
  // Which cards get the gold "special" highlight and a hint (Ace/Four/Seven/Jack/Queen/King; not
  // the Queen on the large board, where it shows as a plain 12).
  protected readonly specialCards = new SpecialCards(this.largeBoard.active);
  protected readonly compactFace = compactFace;
  /** The large layout's pile slot, in the colour of whoever played the top card. */
  protected readonly pileSlot = new PileSlot(
    () => this.boardChoice.largeTable(),
    (playerId) => seatColor(this.playerInt(playerId)),
  );

  // Turn-change / medal sounds: fed every push from handleGameState, fires on the transition.
  private readonly transitionSounds = new TransitionSounds(this.sound, this.pawnAnimator);

  // The phone layout, matching the 699px breakpoint the SCSS uses. The 7-split control needs a
  // different PARENT on each layout — the button column on a desktop, a band under the hand on a
  // phone — and no stylesheet can move a node between parents, so the template branches on this.
  private readonly phoneLayout = window.matchMedia('(max-width: 699px)');
  protected readonly isPhone = signal(this.phoneLayout.matches);
  private readonly onLayoutChange = (e: MediaQueryListEvent) => this.isPhone.set(e.matches);
  private prevMoveKey: string | undefined;
  /** Set on each (re)connect: the next push's played cards are laid out as the pile. */
  private pileStale = true;

  // The move being composed: card, pawn(s), the 7-split and the server-side landing preview.
  // See selection/move-selection.ts — the template drives it directly.
  protected readonly selection = new MoveSelection(
    this.movesService,
    this.session,
    (id) => this.findPawn(id),
    (message) => this.rejection.show(this.i18n.t(message)),
  );

  constructor() {
    // Reactions to each server push. Each effect dynamically tracks whatever signals its
    // method reads, so the split is purely for readability.
    effect(() => this.syncSelection());
    effect(() => this.reactToOpponentCounts());
    effect(() => this.announceTeamHandoff());
    effect(() => this.turnAlert.buzzWhenReady());
    effect(() => this.pileSlot.react(this.roundCards.counts()));
    effect(() => this.teamTrade.reactToOutcome());
  }

  /**
   * Show what the other players did with their cards, read from the counts the server shares —
   * a deal, a play, a forfeit. Only the counts, the played cards and the geometry are tracked:
   * moving cards on the table writes to it, and must not run this again.
   */
  private reactToOpponentCounts(): void {
    const counts = this.roundCards.counts();
    const played = this.state()?.playedCards ?? [];
    this.geometry();
    untracked(() => this.opponentFans.reactToCounts(counts, played, this.moveSettlesInMs));
  }

  /**
   * For the latest push: in how many ms the pawns of the move it brought stop, or undefined when it
   * brought none (a forfeit, a deal). A hand that loses several cards WITH a move is a win, whose
   * leftovers wait for that moment. A plain field: the count reactions read it, never track it.
   */
  private moveSettlesInMs?: number;

  /**
   * Feed the selection state machine the current player, pawns (with live positions) and hand
   * from every server push, so it can validate moves and auto-select cards.
   */
  private syncSelection(): void {
    const s = this.state();
    this.selection.sync({
      viewerId: this.viewerId,
      // In team play you may also move your teammate's pawns once all your own are home.
      controllablePlayerIds: this.controllablePlayerIds(),
      seatedPlayerIds: inSeatOrder(s?.players ?? []).map((p) => p.id),
      pawns: (s?.pawns ?? []).map((p) => ({
        id: pawnKey(p.pawnId),
        playerId: p.pawnId.playerId,
        tileNr: p.currentTileId.tileNr,
        onOwnStart: isOnOwnStart(p),
      })),
      hand: this.hand(),
      version: s?.version,
      // A played card can linger in the server's hand for a beat after flying to the pile; the
      // display hand does the same, so it can never be (auto-)selected.
      pileUuids: new Set(this.cardTable.pile().map((c) => c.uuid)),
    });
  }

  /**
   * Announce the hand-off once: the moment your own pawns are all home in a team game, you may
   * start playing your teammate's pawns. Fires on the transition.
   */
  private announceTeamHandoff(): void {
    const mayPlay = this.mayPlayTeammatePawns();
    if (mayPlay && !this.prevMayPlayTeammatePawns) {
      this.teamHandoff.show(this.i18n.t('teamHandoffTitle'), this.i18n.t('teamHandoffMessage'));
    }
    this.prevMayPlayTeammatePawns = mayPlay;
  }

  private prevMayPlayTeammatePawns = false;

  // ── Team card trade (step 5) — its own controller (state, view state, outcome reaction). ──
  protected readonly teamTrade = new TeamTradeController(
    () => this.state(),
    () => this.hand(),
    this.viewerId,
    (otherId, received, given) => this.cardFly.tradeSwap(otherId, received, given),
    // The ask goes out the moment the button is pressed; the picker then opens off the pending
    // trade that comes back over SSE.
    () =>
      postTradeAction(
        this.tradeService,
        this.sessionId,
        this.viewerId,
        TradeAction.ActionEnum.Request,
      ),
    (title, message) => this.teamHandoff.show(title, message),
    (key, ...args) => this.i18n.t(key, ...args),
  );

  // The players whose pawns the viewer may move: themselves, plus their teammate once all the
  // viewer's own pawns are home (team play phase-2). Fed to the selection so a teammate's pawns
  // become selectable — the backend enforces the same rule.
  private readonly controllablePlayerIds = computed(() => {
    const me = this.viewerId;
    if (!me) return [];
    const mate = this.teammate();
    return this.mayPlayTeammatePawns() && mate ? [me, mate.id] : [me];
  });

  private readonly teammate = computed(() => teammateOf(this.state()?.players, this.viewerId));

  /**
   * Team play: may the viewer play their teammate's pawns? Only once all of the viewer's own pawns
   * are home AND the teammate still has a pawn to move — see team-control.ts. Drives both the
   * hand-off announcement and the selection, so neither fires when the team has just finished.
   */
  private readonly mayPlayTeammatePawns = computed(() => {
    const mate = this.teammate();
    const pawns = this.state()?.pawns;
    return !!mate && allPawnsHome(pawns, this.viewerId) && !allPawnsHome(pawns, mate.id);
  });

  // --- Pawn move animation (drives the reusable PawnAnimator engine) -------

  /**
   * Queue a move's pawns as ONE group, so they move together. The animator plays queued groups
   * strictly in order — this move waits for any still-running one instead of cutting it short —
   * so the sounds are offset by that wait too.
   *
   * @return in how many ms each pawn coming in off the board lands in its finish lane.
   */
  private animateMove(mr: MoveResponse): number[] {
    const g = this.geometry();
    if (!g) return [];
    const { walks, killDelay1, killDelay2, finishLandingsMs } = moveAnimation(g, mr);
    const wait = this.pawnAnimator.enqueue(walks);
    const colorOf = (playerId: string) => seatColor(this.playerInt(playerId));
    this.pawnTrails()?.add(moveTrails(g, mr, walks, colorOf, performance.now() + wait));
    if (mr.moveType === 'onBoard') this.sound.play('pawnOnBoard', wait);
    // A captured pawn "dies" as it's flung home — play the kill sound as that begins.
    if (mr.pawnKilledByPawn1) this.sound.play('pawnKilled', wait + killDelay1);
    if (mr.pawnKilledByPawn2) this.sound.play('pawnKilled', wait + killDelay2);
    return finishLandingsMs.map((landingMs) => wait + landingMs);
  }

  private playerInt(playerId: string): number | undefined {
    return this.state()?.players?.find((p) => p.id === playerId)?.playerInt;
  }

  private findPawn(id: string) {
    return this.state()?.pawns?.find((p) => pawnKey(p.pawnId) === id);
  }

  /** Both action buttons are dead outside your own turn — the server refuses those moves anyway. */
  protected readonly isMyTurn = computed(
    () => this.viewerId != null && this.playerOnTurn() === this.viewerId,
  );
  /** Your turn, once the board has settled: a buzz, and the large board's gold screen edge. */
  protected readonly turnAlert = new TurnAlert(this.isMyTurn, this.pawnAnimator, this.roundCards);

  // Set while a play waits for the server's answer. A second click in that window used to send the
  // same move again, and the two ran side by side on the server and broke the player's hand.
  private readonly moveInFlight = signal(false);

  // A trade is settled before you play on, also while its window is minimized to look at the board:
  // a hand that changes halfway would leave the trade waiting for a card that is gone.
  private readonly mayAct = computed(() => this.isMyTurn() && this.teamTrade.pending() === null);

  // Held shut while pawns are still moving: a player who plays straight away has not yet seen where
  // the last move left the pawns — a pawn that was just switched or sent home, say.
  protected readonly canPlay = computed(
    () =>
      this.mayAct() &&
      this.selection.isComplete() &&
      !this.moveInFlight() &&
      !this.pawnAnimator.moving(),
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
  protected readonly canForfeit = computed(
    () => this.mayAct() && !this.roundCards.dealingNewRound() && (this.state()?.canForfeit ?? true),
  );

  /** The card value currently hovered in the hand (drives the hint), or null. */
  private readonly hoveredCardValue = signal<number | null>(null);
  protected hoverCard(value: number | null): void {
    this.hoveredCardValue.set(value);
  }

  /**
   * Hint/suggestion for the special card the player is eyeing: the hovered card,
   * falling back to the selected card when nothing is hovered. Empty for a regular
   * card — only Ace/Four/Seven/Jack/Queen/King have a hint (mirrors the GWT
   * updateCardHint), and on the large board not the Queen.
   */
  protected readonly hint = computed(() => {
    const key = this.specialCards.hintKey(this.hoveredCardValue() ?? this.selection.cardValue());
    return key ? this.i18n.t(key) : '';
  });

  protected isPreview(playerId: string, tileNr: number): boolean {
    return this.selection.isPreview(playerId, tileNr);
  }

  // Of those, the ones that would land on a teammate's pawn (team play only) — the board warns on
  // these in red instead of the usual gold.
  protected readonly teammateCaptureTiles = computed(() =>
    teammateCaptureTiles(
      this.selection.previewTiles(),
      this.state()?.pawns ?? [],
      this.state()?.players ?? [],
      this.viewerId,
      this.selection.cardValue(),
    ),
  );
  protected isTeammateCapture(playerId: string, tileNr: number): boolean {
    return this.teammateCaptureTiles().has(`${playerId}:${tileNr}`);
  }

  /**
   * Whether this tile gets the red warning: the move would send a teammate home, or it would land
   * on another of the mover's own pawns, which isn't allowed at all.
   */
  protected isLandingWarning(playerId: string, tileNr: number): boolean {
    return this.isTeammateCapture(playerId, tileNr) || this.selection.isBlocked(playerId, tileNr);
  }

  // Step-box label + input-border colours match each pawn's board highlight colour
  // (which depends on the pawn's own colour), like the GWT updateStepBoxColors.
  protected readonly pawn1Highlight = computed(() =>
    stepBoxColor(this.selection.pawn1Id(), this.state()?.players ?? [], 1),
  );
  protected readonly pawn2Highlight = computed(() =>
    stepBoxColor(this.selection.pawn2Id(), this.state()?.players ?? [], 2),
  );

  protected readonly highlightForPawn1 = highlightForPawn1;
  protected readonly highlightForPawn2 = highlightForPawn2;

  // Submit the current selection (the green "play card" button). The server
  // re-derives the move type from the card + pawns, so we just send the pieces.
  protected playCard(): void {
    const card = this.selection.card();
    const pawn1 = this.selection.pawn1();
    if (!card || !pawn1 || !this.sessionId || !this.viewerId) return;
    this.sound.play('buttonClick');

    // Explain selections the server would reject with a bare 400 (no reason),
    // instead of misreporting them as "not your turn".
    const localKey = localRejectionKey(pawn1.tileNr, card.value);
    if (localKey) {
      this.rejection.show(this.i18n.t(localKey));
      return;
    }

    const move = this.selection.moveRequest('MAKE_MOVE');
    if (!move) return;
    const handCard = this.hand().find((c) => c.uuid === card.id);
    this.send(handCard, move);
  }

  private send(card: CardModel | undefined, move: MoveRequest): void {
    if (!this.sessionId || !this.viewerId || this.moveInFlight()) return;
    this.moveInFlight.set(true);
    this.selection.clearPreview(); // stop the move preview while submitting
    const from = this.cardFly.handSlotOf(card); // the hand slot the card flies from, if accepted
    this.movesService
      .makeMove(this.sessionId, this.viewerId, move)
      .pipe(finalize(() => this.moveInFlight.set(false)))
      .subscribe({
        next: (response) => {
          if (response.result === 'CAN_MAKE_MOVE') {
            this.selection.resetAfterMove(); // accepted → only the first pawn stays selected
            this.cardFly.ownPlay(from, card);
          } else {
            // Rejected by the rules (still a 200): explain why, and keep the
            // selection so the player can adjust it.
            this.rejection.show(
              this.i18n.t(
                rejectionMessageKey(response.rejectionReason),
                response.rejectionDetail ?? '',
              ),
            );
          }
        },
        error: () => {
          // 400 — typically not your turn (or a stale double-submit).
          this.rejection.show(this.i18n.t('moveRejectedNotYourTurn'));
        },
      });
  }

  // Forfeit the turn (the amber forfeit button) — DELETE /cards/{session}/{player}.
  protected forfeit(): void {
    if (!this.sessionId || !this.viewerId) return;
    this.sound.play('buttonClick');
    this.cardsService.playerForfeits(this.sessionId, this.viewerId).subscribe({
      error: () => {
        /* fire-and-forget: errors are non-critical here */
      },
    });
    this.selection.clear();
    this.cardFly.ownForfeit(); // the hand empties onto the pile, one card at a time
  }
}
