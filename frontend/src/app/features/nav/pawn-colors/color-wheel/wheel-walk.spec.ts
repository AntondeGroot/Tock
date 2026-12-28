import { describe, expect, it } from 'vitest';
import { wheelColor } from './wheel-color';
import { WheelWalk } from './wheel-walk';

describe('WheelWalk', () => {
  // Without a mouse the arrows have to reach what a tap can: every hue, and light to dark. Holding
  // a key stops at the edge, as there is no colour past the rim.
  it('goes round the hues sideways, and from light to dark up and down', () => {
    const walk = new WheelWalk();
    const press = (key: string, times: number) =>
      Array.from({ length: times }, () => walk.step(key)).at(-1);

    expect(press('ArrowRight', 18)).toBe(wheelColor(-0.55, 0)); // half way round: cyan
    expect(press('ArrowLeft', 18)).toBe(wheelColor(0.55, 0)); // and back: red
    expect(press('ArrowUp', 20)).toBe(wheelColor(0, 0)); // the centre: nearly white
    expect(press('ArrowDown', 20)).toBe(wheelColor(0.99, 0)); // the rim: dark red
    expect(walk.step('Enter')).toBeNull();
  });
});
