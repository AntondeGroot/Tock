import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { onTestFinished, vi } from 'vitest';

import { Board } from './board';
import { provideApi } from '../../api';
import { Translations } from '../../i18n/translations.service';
import { TeamHandoff } from '../team-handoff/team-handoff.service';
import { SoundService } from '../../sound.service';
import { seatColor } from '../../player-colors';
import { PawnTrails } from './pawn/trail/pawn-trails';

/** A pawn of `playerId` standing on `tileNr` (≥ 16 is a finish tile, i.e. home). */
const pawnOn = (playerId: string, pawnNr: number, tileNr: number) => ({
  playerId,
  pawnId: { playerId, pawnNr },
  currentTileId: { playerId, tileNr },
  nestTileId: { playerId, tileNr: -pawnNr - 1 },
});

/** Both players of one team: '1' is the viewer, '2' their teammate. */
const teamPlayers = [
  { id: '1', name: 'me', playerInt: 0, teamId: 0 },
  { id: '2', name: 'mate', playerInt: 1, teamId: 0 },
];

/**
 * A state where the viewer is on turn and the server already permits a forfeit — the hand is the
 * only thing that varies, so the deal-in is the sole reason the button's state can differ.
 */
const forfeitablePush = (playerCards: { uuid: number; suit: number; value: number }[]) => ({
  players: teamPlayers,
  pawns: [pawnOn('1', 0, 5)],
  winners: [],
  playerCards,
  // As the server sends it, the viewer's own hand included: a count going up is what reads as a deal.
  nrOfCardsPerPlayer: { '1': playerCards.length },
  currentPlayerId: '1',
  canForfeit: true,
});

describe('Board', () => {
  let component: Board;
  let fixture: ComponentFixture<Board>;

  beforeEach(async () => {
    // The board reads who is watching from the session cookie at construction, so it has to be
    // there before the component exists — the viewer identity feeds computeds that run on the
    // first change detection. No `sessionid`, so ngOnInit opens no stream.
    document.cookie = 'playerid=1';
    await TestBed.configureTestingModule({
      imports: [Board],
      // Selecting a pawn asks the server to preview the move; capture those instead of firing them.
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi('')],
    }).compileComponents();

    fixture = TestBed.createComponent(Board);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  afterEach(() => {
    document.cookie = 'playerid=; max-age=0';
    vi.useRealTimers(); // no-op unless a test installed a fake clock
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  // An Angular effect runs once before any push arrives, so the medal baseline used to be taken
  // from an empty player list. Reloading into a game somebody had already won then read as a jump
  // from zero and blew the fanfare for a medal awarded before the viewer got there. The sounds are
  // fed straight from handleGameState now, so the first push is the baseline.
  it('does not fanfare for a medal awarded before the viewer arrived', async () => {
    const c = component as unknown as { handleGameState: (push: unknown) => void };
    const play = vi.spyOn(TestBed.inject(SoundService), 'play');
    const fanfares = () => play.mock.calls.filter(([name]) => name === 'medalAwarded').length;
    const push = (mine: number, theirs: number) => ({
      players: [
        { id: '1', name: 'me', playerInt: 0, place: mine },
        { id: '2', name: 'other', playerInt: 1, place: theirs },
      ],
      pawns: [],
      winners: [],
      playerCards: [],
      currentPlayerId: '1',
    });

    // GIVEN the viewer lands in a game player 1 has already finished
    c.handleGameState(push(1, -1));
    await fixture.whenStable();

    // THEN the medal they missed is not sounded
    expect(fanfares()).toBe(0);

    // WHEN player 2 finishes with the viewer watching, the fanfare still plays
    c.handleGameState(push(1, 2));
    await fixture.whenStable();
    expect(fanfares()).toBe(1);
  });

  // Every push repeats the last move, and a (re)connect's snapshot carries one the viewer never saw
  // being played (GameStateStream's onOpen clears the baseline, the same state as a first push).
  // A trail shows a pawn moving NOW, so only a move that is new to this viewer may leave one.
  it('starts a trail only for a move the viewer has not seen yet', async () => {
    const c = component as unknown as { handleGameState: (push: unknown) => void };
    const add = vi.spyOn(PawnTrails.prototype, 'add');
    onTestFinished(() => add.mockRestore());
    const tile = (tileNr: number) => ({ playerId: '1', tileNr });
    const pushAfter = (pawnNr: number, landedOn: number) => ({
      players: teamPlayers,
      pawns: [pawnOn('1', pawnNr, landedOn)],
      winners: [],
      playerCards: [],
      currentPlayerId: '1',
      lastMoveResponse: {
        pawn1: pawnOn('1', pawnNr, landedOn),
        movePawn1: [tile(3), tile(landedOn)],
        moveType: 'move',
      },
    });

    // GIVEN the viewer connects to a game that already has a last move
    c.handleGameState(pushAfter(0, 5));
    await fixture.whenStable();
    expect(add).not.toHaveBeenCalled();

    // WHEN the next push merely repeats that move
    c.handleGameState(pushAfter(0, 5));
    await fixture.whenStable();
    expect(add).not.toHaveBeenCalled();

    // WHEN another pawn then really moves
    c.handleGameState(pushAfter(1, 6));
    await fixture.whenStable();

    // THEN one trail starts, in the colour of the player who moved
    expect(add).toHaveBeenCalledTimes(1);
    expect(add.mock.calls[0][0].map((trail) => trail.color)).toEqual([seatColor(0)]);
  });

  // Only a move that is new to this viewer may sound — the last step proves the sound is wired at all.
  it('plays the pawn-home sound only for a move the viewer has not seen yet', async () => {
    const c = component as unknown as { handleGameState: (push: unknown) => void };
    const play = vi.spyOn(TestBed.inject(SoundService), 'play').mockImplementation(() => undefined);
    const pawnHomes = () => play.mock.calls.filter(([name]) => name === 'pawnHome').length;
    const tile = (tileNr: number) => ({ playerId: '1', tileNr });
    const pushAfter = (pawnNr: number, landedOn: number) => ({
      players: teamPlayers,
      pawns: [pawnOn('1', pawnNr, landedOn), pawnOn('1', 3, 5)], // one still out: nobody finishes
      winners: [],
      playerCards: [],
      currentPlayerId: '1',
      lastMoveResponse: {
        pawn1: pawnOn('1', pawnNr, landedOn),
        movePawn1: [tile(14), tile(landedOn)],
      },
    });

    // GIVEN the viewer connects to a game whose last move brought a pawn home
    c.handleGameState(pushAfter(0, 16));
    await fixture.whenStable();
    expect(pawnHomes()).toBe(0);

    // WHEN the next push merely repeats that move
    c.handleGameState(pushAfter(0, 16));
    await fixture.whenStable();
    expect(pawnHomes()).toBe(0);

    // WHEN another pawn then really comes home
    c.handleGameState(pushAfter(1, 17));
    await fixture.whenStable();

    // THEN that one is heard
    expect(pawnHomes()).toBe(1);
  });

  // Coming home LAST of your team ends the game for that team: the winner banner pops, and there
  // is no teammate left to play for — announcing the hand-off on top of it is nonsense.
  it('does not announce the team hand-off when the teammate is already home too', async () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
    };
    const push = (viewerTileNr: number) => ({
      players: teamPlayers,
      pawns: [pawnOn('1', 0, viewerTileNr), pawnOn('2', 0, 17)], // the teammate is already home
      winners: [],
      playerCards: [],
    });

    c.handleGameState(push(5)); // viewer still has a pawn out on the board
    await fixture.whenStable();
    c.handleGameState(push(16)); // …and now it comes home: the team has finished
    await fixture.whenStable();

    expect(TestBed.inject(TeamHandoff).notice()).toBeNull();
  });

  // The other side of the same check: coming home FIRST does hand you your teammate's pawns, so
  // the announcement must still fire — the guard above must not silence it altogether.
  it('announces the team hand-off while the teammate still has a pawn out', async () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
    };
    const push = (viewerTileNr: number) => ({
      players: teamPlayers,
      pawns: [pawnOn('1', 0, viewerTileNr), pawnOn('2', 0, 5)], // the teammate is still on the board
      winners: [],
      playerCards: [],
    });

    c.handleGameState(push(12)); // viewer still has a pawn out on the board
    await fixture.whenStable();
    c.handleGameState(push(16)); // …and now it comes home, first of the team
    await fixture.whenStable();

    expect(TestBed.inject(TeamHandoff).notice()?.title).toBe(
      TestBed.inject(Translations).t('teamHandoffTitle'),
    );
  });

  // The selection side of the same rule: while the teammate is still out their pawns are yours to
  // move, but the moment they come home the offer is withdrawn — there is nothing left to play,
  // and the pawns must not stay clickable after the team has finished.
  it('stops offering the teammate pawns once the teammate is home', async () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      controllablePlayerIds: () => string[];
    };
    const push = (mateTileNr: number) => ({
      players: teamPlayers,
      pawns: [pawnOn('1', 0, 16), pawnOn('2', 0, mateTileNr)], // the viewer is home throughout
      winners: [],
      playerCards: [],
    });

    c.handleGameState(push(5)); // teammate still on the board → their pawns are the viewer's to play
    await fixture.whenStable();
    expect(c.controllablePlayerIds()).toEqual(['1', '2']);

    c.handleGameState(push(17)); // teammate home → nothing left to play for them
    await fixture.whenStable();
    expect(c.controllablePlayerIds()).toEqual(['1']);
  });

  // The play button is the one that would otherwise be live off-turn: a full, valid selection
  // survives the turn passing to someone else, so only the turn check can disable it.
  it('disables the play button off-turn even with a card and a pawn selected', async () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      selection: {
        selectCard: (uuid: number) => void;
        selectPawn: (id: string) => void;
      };
      turnActions: { canPlay: () => boolean };
    };
    const push = (currentPlayerId: string) => ({
      players: teamPlayers,
      pawns: [pawnOn('1', 0, 5)],
      winners: [],
      playerCards: [{ uuid: 7, suit: 0, value: 5 }],
      currentPlayerId,
    });

    c.handleGameState(push('1')); // the viewer's own turn
    await fixture.whenStable();
    c.selection.selectCard(7);
    c.selection.selectPawn('1:0'); // a complete move — and a move preview, captured below
    expect(c.turnActions.canPlay()).toBe(true);

    c.handleGameState(push('2')); // …and the turn moves on, selection untouched
    await fixture.whenStable();
    expect(c.turnActions.canPlay()).toBe(false);
  });

  // Playing straight away, a player can pick a pawn before seeing where the last move left it — one
  // just switched by a Jack or sent home, say — so the play button waits for the pawns to settle.
  // Synchronous on purpose: `whenStable()` awaits promises, which a fake clock can stall.
  it('disables the play button until the pawns of the last move have settled', () => {
    vi.useFakeTimers();
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      selection: {
        selectCard: (uuid: number) => void;
        selectPawn: (id: string) => void;
      };
      turnActions: { canPlay: () => boolean };
    };
    const tile = (tileNr: number) => ({ playerId: '2', tileNr });
    const push = (lastMoveResponse?: unknown) => ({
      players: teamPlayers,
      pawns: [pawnOn('1', 0, 5), pawnOn('2', 0, 6)],
      winners: [],
      playerCards: [{ uuid: 7, suit: 0, value: 5 }],
      currentPlayerId: '1',
      lastMoveResponse,
    });

    // GIVEN the viewer on turn with a complete move selected
    c.handleGameState(push());
    fixture.detectChanges(); // runs the effect that hands the pushed state to the selection
    c.selection.selectCard(7);
    c.selection.selectPawn('1:0');
    expect(c.turnActions.canPlay()).toBe(true);

    // WHEN the teammate's pawn walks in from an earlier move
    c.handleGameState(
      push({ pawn1: pawnOn('2', 0, 6), movePawn1: [tile(3), tile(6)], moveType: 'move' }),
    );

    // THEN play waits for it to arrive
    expect(c.turnActions.canPlay()).toBe(false);
    vi.advanceTimersByTime(10_000);
    expect(c.turnActions.canPlay()).toBe(true);
  });

  // Forfeit has its own server-sent permission (`canForfeit`), and it stays true for a player who
  // has no legal move — so the turn check has to be an extra gate on top of it, not a substitute.
  it('disables the forfeit button off-turn even when the server allows a forfeit', async () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      turnActions: { canForfeit: () => boolean };
    };
    const push = (currentPlayerId: string) => ({
      players: teamPlayers,
      pawns: [pawnOn('1', 0, 5)],
      winners: [],
      playerCards: [],
      currentPlayerId,
      canForfeit: true,
    });

    c.handleGameState(push('1')); // the viewer's own turn
    await fixture.whenStable();
    expect(c.turnActions.canForfeit()).toBe(true);

    c.handleGameState(push('2')); // …and the turn moves on
    await fixture.whenStable();
    expect(c.turnActions.canForfeit()).toBe(false);
  });

  // The server computes `canForfeit` from the complete new hand and pushes it before a single card
  // has landed, so an enabled Forfeit button would tell the player their whole incoming hand is
  // unplayable while it is still flying in. The deal is the reveal; the button must not spoil it.
  it('keeps forfeit disabled while the new hand is still dealing in', async () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      turnActions: { canForfeit: () => boolean };
      cardTable: { dealing: () => boolean };
    };
    c.handleGameState(forfeitablePush([])); // baseline: hand empty, round over — nothing animating
    await fixture.whenStable();
    expect(c.turnActions.canForfeit()).toBe(true);

    c.handleGameState(forfeitablePush([{ uuid: 7, suit: 0, value: 5 }])); // a fresh card → deal-in starts
    await fixture.whenStable();
    expect(c.cardTable.dealing()).toBe(true);
    expect(c.turnActions.canForfeit()).toBe(false);
  });

  // The other half of the gate: it is a delay, not a mute. Once the last card has landed the
  // player has seen their hand, so the button must come back — a gate that never reopens would
  // leave a player with no legal move unable to end their turn at all.
  // Synchronous on purpose: `whenStable()` awaits promises, which a fake clock can stall.
  it('enables forfeit again once the deal-in has finished', () => {
    vi.useFakeTimers();
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      turnActions: { canForfeit: () => boolean };
      cardTable: { dealing: () => boolean };
    };
    c.handleGameState(forfeitablePush([])); // baseline, so the next push reads as a deal
    c.handleGameState(forfeitablePush([{ uuid: 7, suit: 0, value: 5 }]));
    expect(c.turnActions.canForfeit()).toBe(false); // still in flight

    vi.advanceTimersByTime(3000); // past the one card's 700ms stagger + the 2s clear buffer
    expect(c.cardTable.dealing()).toBe(false);
    expect(c.turnActions.canForfeit()).toBe(true);
  });

  // A trade flies a card into the hand exactly like a deal does, so the naive "something is
  // animating" gate would catch it too — but you ASKED for that King, you already know what it is.
  // Nothing to spoil, and disabling forfeit mid-swap would just look broken.
  it('leaves forfeit enabled while a single traded-in card animates', async () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      turnActions: { canForfeit: () => boolean };
      cardTable: { dealing: () => boolean };
    };
    const king = { uuid: 7, suit: 0, value: 13 };
    const ace = { uuid: 9, suit: 1, value: 1 };

    c.handleGameState(forfeitablePush([king])); // baseline: a settled one-card hand
    await fixture.whenStable();

    c.handleGameState(forfeitablePush([ace])); // the trade: king out, ace in — the hand never grows
    await fixture.whenStable();
    expect(c.cardTable.dealing()).toBe(true); // the incoming card IS animating…
    expect(c.turnActions.canForfeit()).toBe(true); // …but it is not a round deal, so the button stays live
  });

  // Card uuids are reused across rounds; the client pile must be cleared on a new deal or a
  // redealt card (whose uuid lingered in the pile) gets filtered out of the hand and vanishes.
  it('clears the pile on a new round so a redealt card is not filtered out of the hand', () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      cardTable: {
        pile: { set: (v: { uuid: number; suit: number; value: number }[]) => void };
        cards: () => { uuid: number; inPile: boolean }[];
      };
    };
    const card = (uuid: number, suit: number, value: number) => ({ uuid, suit, value });
    const push = (cards: { uuid: number; suit: number; value: number }[]) => ({
      playerCards: cards,
      nrOfCardsPerPlayer: { '1': cards.length },
      players: [],
      pawns: [],
      winners: [],
    });

    // Round 1: three cards dealt, then played one by one (each lands in the pile as it flies).
    c.handleGameState(push([card(1, 0, 5), card(2, 0, 6), card(3, 0, 7)]));
    c.cardTable.pile.set([card(1, 0, 5)]);
    c.handleGameState(push([card(2, 0, 6), card(3, 0, 7)]));
    c.cardTable.pile.set([card(1, 0, 5), card(2, 0, 6)]);
    c.handleGameState(push([card(3, 0, 7)]));
    c.cardTable.pile.set([card(1, 0, 5), card(2, 0, 6), card(3, 0, 7)]);
    c.handleGameState(push([])); // hand empty — round over

    // New round: the deck reuses uuids, so cards 1 and 2 return in a fresh hand.
    c.handleGameState(push([card(1, 1, 9), card(2, 1, 10)]));

    const shown = c.cardTable
      .cards()
      .filter((x) => !x.inPile)
      .map((x) => x.uuid)
      .sort();
    expect(shown).toEqual([1, 2]); // both visible — pile was cleared on the new deal
  });

  // The pile only builds up from plays seen live, so a refresh showed it empty. The first push
  // carries a hand, which reads as a round deal and clears the pile — the restore must survive it.
  it('restores the pile from the played cards on the first push after a refresh', () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      cardTable: { pile: () => { suit: number; value: number }[] };
    };

    c.handleGameState({
      playerCards: [{ uuid: 7, suit: 2, value: 4 }],
      playedCards: ['0_5', '3_12'],
      players: [],
      pawns: [],
      winners: [],
    });

    expect(c.cardTable.pile().map(({ suit, value }) => ({ suit, value }))).toEqual([
      { suit: 0, value: 5 },
      { suit: 3, value: 12 },
    ]);
  });

  // Only the first push restores: after that the pile is built by the plays themselves, and a
  // rebuild would swap the card that just flew there for a copy — or show it twice.
  it('leaves the pile to the live plays after the first push', () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      cardTable: {
        pile: { (): { uuid: number }[]; update: (fn: (p: { uuid: number }[]) => unknown) => void };
      };
    };
    const push = (playerCards: unknown[], playedCards: string[]) => ({
      playerCards,
      playedCards,
      players: [],
      pawns: [],
      winners: [],
    });
    const played = { uuid: 8, suit: 2, value: 6 };

    c.handleGameState(push([{ uuid: 7, suit: 2, value: 4 }, played], ['0_5']));
    c.cardTable.pile.update((pile) => [...pile, played]); // the viewer's play lands on the pile
    const pileAfterPlay = c.cardTable.pile();
    c.handleGameState(push([{ uuid: 7, suit: 2, value: 4 }], ['0_5', '2_6']));

    expect(c.cardTable.pile()).toBe(pileAfterPlay);
  });

  // Only the server knows whether a pawn in the finish can still move: that depends on the options
  // of the game. The arrow keys have to go by its list.
  it('steps past the pawns the server calls stuck', async () => {
    const c = component as unknown as {
      handleGameState: (push: unknown) => void;
      selection: { pawn1Id: () => string | null };
    };
    c.handleGameState({
      players: teamPlayers,
      pawns: [pawnOn('1', 0, 19), pawnOn('1', 1, 5)],
      stuckPawns: [{ playerId: '1', pawnNr: 0 }],
      winners: [],
      playerCards: [],
    });
    await fixture.whenStable();

    document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }));

    expect(c.selection.pawn1Id()).toBe('1:1');
  });
});
