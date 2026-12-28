import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TradePanel } from './trade-panel';
import { Card, Trade, provideApi } from '../../../../api';

const KING: Card = { uuid: 13, suit: 0, value: 13 };
const FIVE: Card = { uuid: 5, suit: 0, value: 5 };

describe('TradePanel', () => {
  let fixture: ComponentFixture<TradePanel>;
  const showTrade = (trade: Trade | null) => {
    fixture.componentRef.setInput('trade', trade);
    fixture.detectChanges();
  };

  const element = <T extends HTMLElement>(selector: string): T =>
    (fixture.nativeElement as HTMLElement).querySelector<T>(selector)!;
  const viewBoard = () => {
    element('.trade-view-board').click();
    fixture.detectChanges();
  };

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      imports: [TradePanel],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideApi('')],
    });
    fixture = TestBed.createComponent(TradePanel);
    fixture.componentRef.setInput('viewerId', 'me');
    fixture.componentRef.setInput('sessionId', 's1');
    fixture.componentRef.setInput('hand', [FIVE]);
  });
  afterEach(() => vi.useRealTimers());

  // Minimizing is for looking, not for stalling: a teammate who gave their King still gets an
  // answer in time. And the next trade must not start out hidden, or its request goes unseen.
  it('keeps the clock running while minimized, and opens the next trade in full', () => {
    const asked: Trade = { requesterId: 'me', teammateId: 'mate' };
    showTrade(asked);
    viewBoard();
    showTrade({ ...asked, answeredCard: KING });
    const secondsAtStart = fixture.componentInstance.secondsLeft()!;

    vi.advanceTimersByTime(3000);

    expect(fixture.componentInstance.minimized()).toBe(true);
    expect(fixture.componentInstance.secondsLeft()).toBeLessThan(secondsAtStart);

    showTrade(null);
    showTrade({ requesterId: 'mate', teammateId: 'me' });

    expect(fixture.componentInstance.minimized()).toBe(false);
  });

  // The teammate has given up a King and waits: looking at the board must not hold them up forever.
  it('still picks and sends a card when the time runs out while minimized', () => {
    showTrade({ requesterId: 'me', teammateId: 'mate' });
    viewBoard();
    showTrade({ requesterId: 'me', teammateId: 'mate', answeredCard: KING });

    vi.advanceTimersByTime(15_000);

    const sent = TestBed.inject(HttpTestingController).expectOne('/trade/s1');
    expect(sent.request.body).toMatchObject({ action: 'OFFER', playerId: 'me', card: FIVE });
    expect(fixture.componentInstance.minimized()).toBe(true);
  });

  // You look at the board to check a choice you are about to make; it must be there on return.
  it('keeps the King you selected, not yet given, through a look at the board', () => {
    fixture.componentRef.setInput('hand', [FIVE, KING]);
    showTrade({ requesterId: 'mate', teammateId: 'me' });
    element('[data-testid="trade-card-13"]').click();
    viewBoard();
    fixture.componentInstance.minimized.set(false);
    fixture.detectChanges();

    expect(element('.trade-card.selected').dataset['testid']).toBe('trade-card-13');
    expect(element<HTMLButtonElement>('.trade-btn.primary').disabled).toBe(false);
  });

  // Y and N do what the two buttons do. Without a King or Ace chosen there is nothing to give yet,
  // so Y must not answer for you.
  it('gives the chosen card with Y, not before one is chosen, and declines with N', () => {
    const press = (key: string) =>
      element('.trade-dialog').dispatchEvent(new KeyboardEvent('keydown', { key, bubbles: true }));
    const http = TestBed.inject(HttpTestingController);
    fixture.componentRef.setInput('hand', [FIVE, KING]);
    showTrade({ requesterId: 'mate', teammateId: 'me' });

    press('y');
    http.expectNone('/trade/s1');

    element('[data-testid="trade-card-13"]').click();
    press('y');
    expect(http.expectOne('/trade/s1').request.body).toMatchObject({
      action: 'ACCEPT',
      card: KING,
    });

    press('n');
    expect(http.expectOne('/trade/s1').request.body).toMatchObject({ action: 'REJECT' });
  });

  // N is "no" on both sides of a trade: for the player who asked, it takes the request back.
  it('cancels your own request with N', () => {
    showTrade({ requesterId: 'me', teammateId: 'mate' });

    element('.trade-dialog').dispatchEvent(new KeyboardEvent('keydown', { key: 'n' }));

    const sent = TestBed.inject(HttpTestingController).expectOne('/trade/s1');
    expect(sent.request.body).toMatchObject({ action: 'CANCEL', playerId: 'me' });
  });

  // T opens this window, and the press that did so may still be held down when it appears. Only a
  // new press puts the window aside again.
  it('stays open while the T that opened it is held down', () => {
    const pressT = (repeat: boolean) =>
      element('.trade-dialog').dispatchEvent(new KeyboardEvent('keydown', { key: 't', repeat }));
    showTrade({ requesterId: 'me', teammateId: 'mate' });

    pressT(true);
    expect(fixture.componentInstance.minimized()).toBe(false);

    pressT(false);
    expect(fixture.componentInstance.minimized()).toBe(true);
  });
});
