import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { TurnStreak } from './turn-streak';

describe('TurnStreak', () => {
  // The streak is drawn in board units over the whole board. A large layout is taller than it is
  // wide, so the drawing must take the board's own height: with a square drawing area stretched
  // over a tall board, the streak would land above the player it belongs to.
  it("draws over a taller board in that board's own units", () => {
    const fixture = TestBed.createComponent(TurnStreak);
    fixture.componentRef.setInput('boardHeight', 780);
    fixture.detectChanges();

    const svg = (fixture.nativeElement as HTMLElement).querySelector('svg')!;
    expect(svg.getAttribute('viewBox')).toBe('0 0 600 780');
  });
});
