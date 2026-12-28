import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Board } from './board';
import { GameStatePush, provideApi } from '../../api';
import { Translations } from '../../i18n/translations.service';
import { MoveRejection } from './feedback/move-rejected/move-rejection.service';

// Tests for the board's TURN ACTIONS (turn/turn-actions.ts) — playing the selected card and
// forfeiting: the request sent, what it clears, where the card goes. They run on a real Board, so
// its wiring is covered too, but mostly call the actions directly rather than through the DOM: the
// subject here is the submit path, not the template.

const SESSION = 's1';
const VIEWER = '1';

// Unlike the other board specs this one needs a `sessionid` — play/forfeit early-return
// without one — so ngOnInit really does open the stream. jsdom has no EventSource; an inert stub
// lets the component initialise while the state is fed directly through handleGameState instead.
class InertEventSource {
  onerror: (() => void) | null = null;
  readyState = 0;
  addEventListener(): void {
    /* no events are delivered in these tests */
  }
  close(): void {
    /* nothing to close */
  }
}

/** The viewer's own pawn, standing on a normal board tile (not the nest, not the finish). */
const viewerPawn = {
  playerId: VIEWER,
  pawnId: { playerId: VIEWER, pawnNr: 0 },
  currentTileId: { playerId: VIEWER, tileNr: 5 },
  nestTileId: { playerId: VIEWER, tileNr: -1 },
};

const PAWN_KEY = `${VIEWER}:0`;
const CARD = { uuid: 7, suit: 0, value: 5 };
// A King only ever brings a pawn OUT of the nest, so playing it on a pawn already on the board
// is the selection the board refuses by itself, without asking the server.
const KING = { uuid: 9, suit: 0, value: 13 };
/** An opponent's public play, in the wire's "suit_value" form: the jack of the third suit. */
const OPPONENT_PLAY = '2_11';
/** Three cards leaving one hand at once: nobody plays three, so the board reads it as a forfeit. */
const OPPONENT_FORFEIT = ['0_2', '1_3', '2_4'];

/** The viewer on turn, one pawn on the board, holding a playable five and an unplayable King. */
const playableState = (): GameStatePush =>
  ({
    currentPlayerId: VIEWER,
    version: 1,
    players: [
      { id: VIEWER, name: 'me', playerInt: 0 },
      { id: '2', name: 'other', playerInt: 1 },
    ],
    pawns: [viewerPawn],
    winners: [],
    playerCards: [CARD, KING],
  }) as GameStatePush;

/** The same state, with the opponent holding `opponentCards` and `played` face-up on the pile. */
const stateWithCounts = (opponentCards: number, played: string[]): GameStatePush => ({
  ...playableState(),
  nrOfCardsPerPlayer: { [VIEWER]: 2, '2': opponentCards },
  playedCards: played,
});

/** The board members these tests drive; all `protected` on the component. */
interface BoardInternals {
  handleGameState(push: GameStatePush): void;
  selection: {
    selectCard(uuid: number): void;
    selectPawn(id: string): void;
    cardUuid(): number | undefined;
    pawn1Id(): string | null;
  };
  turnActions: { play(): void; forfeit(): void };
  cardTable: {
    flyers(): { suit: number; value: number }[];
    cards(): { zoneId: string; suit: number; value: number; flip: string | null }[];
    pile(): { suit: number; value: number }[];
  };
}

describe('Board turn actions', () => {
  let fixture: ComponentFixture<Board>;
  let board: BoardInternals;
  let http: HttpTestingController;
  let originalEventSource: unknown;

  const env = globalThis as Record<string, unknown>;

  beforeEach(async () => {
    originalEventSource = env['EventSource'];
    env['EventSource'] = InertEventSource;
    document.cookie = `playerid=${VIEWER}`;
    document.cookie = `sessionid=${SESSION}`;

    await TestBed.configureTestingModule({
      imports: [Board],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi('')],
    }).compileComponents();

    fixture = TestBed.createComponent(Board);
    http = TestBed.inject(HttpTestingController);
    board = fixture.componentInstance as unknown as BoardInternals;
    board.handleGameState(playableState());
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.useRealTimers(); // no-op unless a test installed a fake clock
    document.cookie = 'playerid=; max-age=0';
    document.cookie = 'sessionid=; max-age=0';
    env['EventSource'] = originalEventSource;
  });

  /** Select a card and the pawn, answering the move preview the pawn click sets off. */
  const selectMoveWith = (cardUuid: number = CARD.uuid): void => {
    board.selection.selectCard(cardUuid);
    board.selection.selectPawn(PAWN_KEY);
    http.expectOne(`/moves/${SESSION}/${VIEWER}/test`).flush({ tiles: [] });
    fixture.detectChanges();
  };

  it('sends the selected card and pawn, then keeps only the pawn selected and flies the card to the pile', () => {
    selectMoveWith();

    board.turnActions.play();

    const submitted = http.expectOne(`/moves/${SESSION}/${VIEWER}`);
    expect(submitted.request.body).toMatchObject({
      playerId: VIEWER,
      cardId: CARD.uuid,
      pawn1Id: { playerId: VIEWER, pawnNr: 0 },
      tempMessageType: 'MAKE_MOVE',
    });

    submitted.flush({ result: 'CAN_MAKE_MOVE' });
    fixture.detectChanges();

    // Accepted: the pawn stays selected for the next turn, while the card is dropped and leaves the
    // hand as a flyer heading for the pile (it lands there on a timer, which these tests
    // deliberately don't wait for).
    expect(board.selection.cardUuid()).toBeUndefined();
    expect(board.selection.pawn1Id()).toBe(PAWN_KEY);
    expect(board.cardTable.flyers().map((f) => f.value)).toEqual([CARD.value]);
  });

  // A quick second click on "play" used to send the same move again while the first was still on
  // its way. On the server both ran at once and broke the player's hand for the rest of the game.
  // While a play is waiting for its answer, further clicks send nothing.
  it('sends a move only once when play is clicked again before the server answers', () => {
    selectMoveWith();

    board.turnActions.play();
    board.turnActions.play();

    expect(http.match(`/moves/${SESSION}/${VIEWER}`)).toHaveLength(1);
  });

  // Enter does what the Play button does, without the board having the focus. It must be just as
  // safe against an impatient second press while the server has not answered yet.
  it('plays the selected move once when Enter is pressed twice', () => {
    const pressEnter = () =>
      document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
    selectMoveWith();

    pressEnter();
    pressEnter();

    const submitted = http.match(`/moves/${SESSION}/${VIEWER}`);
    expect(submitted).toHaveLength(1);
    expect(submitted[0].request.body).toMatchObject({
      cardId: CARD.uuid,
      pawn1Id: { playerId: VIEWER, pawnNr: 0 },
      tempMessageType: 'MAKE_MOVE',
    });
  });

  // X does what the Forfeit button does, so it must be shut whenever that button is: you may not
  // throw your cards away while you still have a move. Caps Lock makes it a capital X.
  it('forfeits with X, but only when the Forfeit button is open', () => {
    const pressX = () =>
      document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'X', bubbles: true }));

    board.handleGameState({ ...playableState(), version: 2, canForfeit: false });
    pressX();
    http.expectNone(`/cards/${SESSION}/${VIEWER}`);

    board.handleGameState({ ...playableState(), version: 3, canForfeit: true });
    pressX();
    expect(http.expectOne(`/cards/${SESSION}/${VIEWER}`).request.method).toBe('DELETE');
  });

  // The ask button is only there while you may ask, but the T key always is.
  it('asks for a trade with T, but only when the player may ask', () => {
    const pressT = () =>
      document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 't', bubbles: true }));

    board.handleGameState({ ...playableState(), version: 2, canRequestTrade: false });
    pressT();
    http.expectNone(`/trade/${SESSION}`);

    board.handleGameState({ ...playableState(), version: 3, canRequestTrade: true });
    pressT();
    expect(http.expectOne(`/trade/${SESSION}`).request.body).toMatchObject({
      action: 'REQUEST',
      playerId: VIEWER,
    });
  });

  // The trade window can be minimized to look at the board, which brings the buttons within reach.
  // Playing on halfway a trade would leave it waiting for a card that is gone, so both buttons —
  // and Enter, which does what Play does — wait until it is settled.
  it('holds Play and Forfeit shut while a trade is open, and frees them once it is settled', () => {
    const disabled = (selector: string): boolean =>
      (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>(selector)!.disabled;
    selectMoveWith();

    const trade = { requesterId: VIEWER, teammateId: '2' };
    board.handleGameState({ ...playableState(), version: 2, trade });
    fixture.detectChanges();

    expect(disabled('.send-button')).toBe(true);
    expect(disabled('.forfeit-button')).toBe(true);
    document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
    http.expectNone(`/moves/${SESSION}/${VIEWER}`);

    board.handleGameState({ ...playableState(), version: 3 });
    fixture.detectChanges();

    expect(disabled('.send-button')).toBe(false);
    expect(disabled('.forfeit-button')).toBe(false);
  });

  // With nothing playable in hand a card and pawn can still be selected, but offering to play them
  // would only lead to a refusal: Play stays shut, so Forfeit stands out as the way to end the turn.
  it('keeps Play shut when the player has no legal move, even with a card and pawn selected', () => {
    const playButton = (): HTMLButtonElement => fixture.nativeElement.querySelector('.send-button');
    selectMoveWith();
    expect(playButton().disabled).toBe(false);

    board.handleGameState({ ...playableState(), version: 2, canPlayCard: false });
    fixture.detectChanges();

    expect(playButton().disabled).toBe(true);
  });

  // The server can refuse a move with a 200 and a reason (the rules said no, nothing went wrong).
  // That path must NOT behave like an accepted play: the card stays in the hand and the selection
  // survives, so the player can adjust it — only the explanation is new.
  it('explains a rules rejection and keeps the selection so the move can be adjusted', () => {
    selectMoveWith();

    board.turnActions.play();
    http
      .expectOne(`/moves/${SESSION}/${VIEWER}`)
      .flush({ result: 'CANNOT_MAKE_MOVE', rejectionReason: 'DESTINATION_BLOCKED' });
    fixture.detectChanges();

    expect(TestBed.inject(MoveRejection).message()).toBe(
      TestBed.inject(Translations).t('moveRejectedDestinationBlocked'),
    );
    expect(board.selection.cardUuid()).toBe(CARD.uuid);
    expect(board.cardTable.flyers()).toEqual([]);
  });

  // Some selections the server answers with a bare 400 and no reason, which the error branch would
  // report as the misleading "not your turn". The board recognises those itself — and when it does,
  // it must explain the REAL problem and send nothing at all.
  it('explains a locally-rejected selection without contacting the server', () => {
    selectMoveWith(KING.uuid);

    board.turnActions.play();

    expect(TestBed.inject(MoveRejection).message()).toBe(
      TestBed.inject(Translations).t('moveRejectedPawnNotOnNest'),
    );
    http.expectNone(`/moves/${SESSION}/${VIEWER}`);
  });

  // A refusal must not cost the player anything: the card and pawn stay selected, and the Play
  // button comes back. If it stayed shut after a failed request, their turn could never end.
  it('explains a play the server refuses with an error, and lets the player try again', () => {
    selectMoveWith();

    board.turnActions.play();
    http
      .expectOne(`/moves/${SESSION}/${VIEWER}`)
      .flush(null, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(TestBed.inject(MoveRejection).message()).toBe(
      TestBed.inject(Translations).t('moveRejectedNotYourTurn'),
    );
    expect(board.selection.cardUuid()).toBe(CARD.uuid);
    expect(board.selection.pawn1Id()).toBe(PAWN_KEY);

    board.turnActions.play();
    http.expectOne(`/moves/${SESSION}/${VIEWER}`);
  });

  // Forfeiting discards the WHOLE hand. The cards leave one at a time rather than all at once —
  // the same 120ms stagger an opponent's forfeit gets — so the pile reads as a sequence of
  // discards. The selection goes with them: there is nothing left to play.
  // The server keeps naming the last mover as "current" after the final pawn comes home, but the
  // game is over: there is no turn left to play or forfeit.
  it('leaves nobody on turn once the game is over, so Forfeit is dead', () => {
    const forfeitButton = (): HTMLButtonElement =>
      fixture.nativeElement.querySelector('.forfeit-button');
    expect(forfeitButton().disabled).toBe(false);

    board.handleGameState({ ...playableState(), gameOver: true });
    fixture.detectChanges();

    expect(forfeitButton().disabled).toBe(true);
  });

  it('forfeits the turn, clearing the selection and discarding the hand one card at a time', () => {
    selectMoveWith();
    vi.useFakeTimers();

    board.turnActions.forfeit();

    expect(http.expectOne(`/cards/${SESSION}/${VIEWER}`).request.method).toBe('DELETE');
    expect(board.selection.cardUuid()).toBeUndefined();

    vi.advanceTimersByTime(119); // the first discard is away, the second still waiting
    expect(board.cardTable.flyers()).toHaveLength(1);
    vi.advanceTimersByTime(1);
    expect(board.cardTable.flyers()).toHaveLength(2);
  });

  // An opponent's hand is only ever known as a COUNT, so a play is inferred from that count
  // dropping by exactly one: the outermost card of their face-down fan moves to the pile and turns
  // over on the way. A bigger drop is a forfeit and gets its own staggered animation.
  it("moves an opponent's card to the pile when their count drops by one", async () => {
    board.handleGameState(stateWithCounts(4, [])); // the baseline the next push is compared against
    await fixture.whenStable();
    board.handleGameState(stateWithCounts(3, [OPPONENT_PLAY]));
    await fixture.whenStable();

    const onPile = board.cardTable.cards().filter((c) => c.zoneId === 'pile');
    expect(onPile).toEqual([expect.objectContaining({ suit: 2, value: 11, flip: 'in' })]);
  });

  // The same count diff, one card bigger, means something else entirely: a forfeit. Those cards
  // must NOT go out the single-play way (immediately, one card) but staggered, one per 120ms —
  // otherwise a discarded hand lands on the pile as a single card and the rest never appear.
  it('staggers an opponent forfeit when their count drops by more than one', () => {
    board.handleGameState(stateWithCounts(4, []));
    fixture.detectChanges();

    vi.useFakeTimers();
    board.handleGameState(stateWithCounts(1, OPPONENT_FORFEIT));
    fixture.detectChanges();

    // Nothing has left yet: unlike a single play, every forfeited card waits for its turn.
    const onPile = () => board.cardTable.cards().filter((c) => c.zoneId === 'pile');
    expect(onPile()).toEqual([]);
    vi.advanceTimersByTime(0);
    expect(onPile()).toHaveLength(1);
    vi.advanceTimersByTime(240);
    expect(onPile()).toHaveLength(3);
    // in the order the server discarded them — the pile's own order, as the cards stack on it
    expect(board.cardTable.pile().map((c) => `${c.suit}_${c.value}`)).toEqual(OPPONENT_FORFEIT);
  });

  // Not a turn action, but the move preview needs this spec's session to reach the server at all.
  // A refused move comes back with only the tile that stops it: that tile warns in red, and
  // nothing pulses gold, since there is nowhere the pawn may go.
  it('marks the tile that stops a refused move in red, without the gold landing pulse', () => {
    board.selection.selectCard(CARD.uuid);
    board.selection.selectPawn(PAWN_KEY);
    http
      .expectOne(`/moves/${SESSION}/${VIEWER}/test`)
      .flush({ blockedTiles: [{ playerId: VIEWER, tileNr: 10 }] });
    fixture.detectChanges();

    const tiles = (cls: string): number =>
      fixture.nativeElement.querySelectorAll(`.tile.${cls}`).length;
    expect(tiles('tile-capture-warning')).toBe(1);
    expect(tiles('tile-highlight-pulse')).toBe(0);
  });
});
