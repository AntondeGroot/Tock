import { beforeEach, describe, expect, it, onTestFinished } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { Board } from './board';
import { Translations } from '../../i18n/translations.service';
import { CardHints } from '../card-hints/card-hints.service';
import { chooseSeatColor, resetSeatColors } from '../../player-colors';
import { provideApi, GameStatePush, Card as CardModel, Pawn as ApiPawn } from '../../api';

// Ports of the frontend-only parts of Board_IT and MobileLocale_IT (bucket C).
//
// Board_IT counts (tiles / pawns / cards) map directly to the rendered DOM.
// MobileLocale_IT's play-button i18n text maps to the Translations service.
//
// NOT ported here (need a real browser → bucket D / N/A, see TEST_MIGRATION_CHECKLIST.md):
//   - Board_IT.playingFieldIsCenteredVertically — layout geometry, jsdom has none.
//   - MobileLocale_IT.mobileRedirectsToMobileHtml — Angular is a responsive SPA with
//     no separate mobile.html; there is no redirect.
//   - the mobile viewport itself is irrelevant to the DOM-count / i18n assertions.

const card = (uuid: number, value: number): CardModel => ({ uuid, suit: 0, value });

// A pawn on one of its own nest tiles (-1..-4), which always exist, so it renders.
const nestPawn = (playerId: string, pawnNr: number): ApiPawn => ({
  playerId,
  pawnId: { playerId, pawnNr },
  currentTileId: { playerId, tileNr: -(pawnNr + 1) },
  nestTileId: { playerId, tileNr: -(pawnNr + 1) },
});

// A standard 3-player game: 12 pawns (4 each on the nest) and a 5-card hand.
const threePlayerState = (): GameStatePush => ({
  currentPlayerId: '0',
  players: [
    { id: '0', name: 'P0', playerInt: 0, color: '#A52A2A' },
    { id: '1', name: 'P1', playerInt: 1, color: '#0000A5' },
    { id: '2', name: 'P2', playerInt: 2, color: '#008000' },
  ],
  pawns: ['0', '1', '2'].flatMap((pid) => [0, 1, 2, 3].map((nr) => nestPawn(pid, nr))),
  winners: [],
  version: 1,
  playerCards: [card(1, 3), card(2, 5), card(3, 7), card(4, 9), card(5, 11)],
});

describe('Board rendering (Board_IT / MobileLocale_IT)', () => {
  let fixture: ComponentFixture<Board>;
  const q = (sel: string): number => fixture.nativeElement.querySelectorAll(sel).length;
  const playButtonText = (): string =>
    fixture.nativeElement.querySelector('.send-button').firstChild.textContent.trim();

  beforeEach(async () => {
    document.cookie = 'playerid=0';
    document.cookie = 'language=en'; // isolate from a prior test's setLanguage

    await TestBed.configureTestingModule({
      imports: [Board],
      providers: [provideHttpClient(), provideApi('')],
    }).compileComponents();

    fixture = TestBed.createComponent(Board);
    (
      fixture.componentInstance as unknown as { handleGameState(v: GameStatePush): void }
    ).handleGameState(threePlayerState());
    fixture.detectChanges();
  });

  it('verifyNumberOfTilesFor3Players', () => {
    expect(q('.tile')).toBe(24 * 3);
  });

  it('verifyNumberOfPawnsFor3Players', () => {
    expect(q('app-pawn.pawn')).toBe(12);
  });

  it('verifyNumberOfCardsForPlayer1', () => {
    expect(q('ct-card.card:not(.flyer)')).toBe(5);
  });

  it('playButtonIsVisibleWithEnglishText', () => {
    expect(playButtonText()).toBe('Play Card');
  });

  it('afterSwitchingToNlPlayButtonTextIsDutch', () => {
    TestBed.inject(Translations).setLanguage('nl');
    fixture.detectChanges();
    expect(playButtonText()).toBe('Kaart spelen');
  });

  // A player who knows the rules turns the hints off to win room for the board. The hint row must
  // then be gone altogether — not just empty, it would still take its height — and the play area
  // flagged so its size budget hands that height to the board (jsdom has no layout to measure it).
  it('drops the hint row and gives its room to the board when hints are turned off', () => {
    onTestFinished(() => {
      document.cookie = 'cardHints=; path=/; max-age=0';
      document.cookie = 'cardHintsDecided=; path=/; max-age=0';
    });
    expect(q('.card-hint')).toBe(1);

    TestBed.inject(CardHints).setVisible(false);
    fixture.detectChanges();

    expect(q('.card-hint')).toBe(0);
    expect(q('.play.play--no-hints')).toBe(1);
  });

  // The tip explains the steps boxes, not a card, so the card hints setting has no say in it.
  it('shows how to capture with a split Seven, also with card hints turned off', () => {
    onTestFinished(() => {
      document.cookie = 'cardHints=; path=/; max-age=0';
      document.cookie = 'cardHintsDecided=; path=/; max-age=0';
    });
    const click = (testId: string): void => {
      fixture.nativeElement.querySelector(`[data-testid="${testId}"]`).click();
      fixture.detectChanges();
    };
    TestBed.inject(CardHints).setVisible(false);

    click('card-7');
    click('pawn-0:0');
    click('pawn-0:1');

    const tip = fixture.nativeElement.querySelector('.pawn-steps__tip');
    expect(tip?.textContent).toBe('Capture a pawn? Tap it to set the steps.');
  });

  // A colour picked in Settings must show on the board at once — the player is looking at it to see
  // whether the new colour is easier to tell apart. Nothing new comes from the server for that, so
  // the board has to follow the pick by itself.
  it('repaints the pawns of a seat as soon as its colour is changed', () => {
    onTestFinished(() => {
      resetSeatColors();
      document.cookie = 'pawnColors=; path=/; max-age=0';
    });
    const pawnColorsOf = (playerId: string): string[] =>
      [...fixture.nativeElement.querySelectorAll(`app-pawn[data-testid^="pawn-${playerId}:"]`)].map(
        (pawn: HTMLElement) => pawn.style.getPropertyValue('--pawn-color'),
      );

    chooseSeatColor(1, '#ff00aa');
    fixture.detectChanges();

    expect(pawnColorsOf('1')).toEqual(Array(4).fill('#ff00aa'));
    expect(pawnColorsOf('0')).toEqual(Array(4).fill('#A52A2A')); // the other seats are untouched
  });
});
