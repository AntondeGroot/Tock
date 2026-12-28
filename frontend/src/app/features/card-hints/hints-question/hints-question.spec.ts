import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { CardHints } from '../card-hints.service';
import { HintsQuestion } from './hints-question';

describe('HintsQuestion', () => {
  beforeEach(() => {
    document.cookie = 'sessionid=s1';
    TestBed.overrideProvider(CardHints, { useValue: { enterGame: () => true } });
  });
  afterEach(() => (document.cookie = 'sessionid=; max-age=0'));

  // Either answer is final, so an Enter meant for the board must not give one: the focus goes to
  // the question itself, not to its first button.
  it('takes the focus when it asks, but not on one of the answers', () => {
    const fixture = TestBed.createComponent(HintsQuestion);
    fixture.detectChanges();

    const question = (fixture.nativeElement as HTMLElement).querySelector('.hints-dialog');
    expect(question).not.toBeNull();
    expect(document.activeElement).toBe(question);
  });
});
