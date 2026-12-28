import { wheelColor } from './wheel-color';

const HUE_STEP = Math.PI / 18; // ten degrees
const DISTANCE_STEP = 0.1;
/** Just inside the rim: past it there is no colour. */
const OUTERMOST = 0.99;
/** Where the walk starts: to the right of the centre, where the colours are at their purest. */
const START_DISTANCE = 0.55;

/** Walks over the colour wheel with the arrow keys: round it for the hue, in and out for the shade. */
export class WheelWalk {
  private angle = 0;
  private distance = START_DISTANCE;

  /** The colour one step further, or null for a key that isn't an arrow. */
  step(key: string): string | null {
    switch (key) {
      case 'ArrowLeft':
        this.angle -= HUE_STEP;
        break;
      case 'ArrowRight':
        this.angle += HUE_STEP;
        break;
      case 'ArrowUp':
        this.distance = Math.max(0, this.distance - DISTANCE_STEP);
        break;
      case 'ArrowDown':
        this.distance = Math.min(OUTERMOST, this.distance + DISTANCE_STEP);
        break;
      default:
        return null;
    }
    return wheelColor(this.distance * Math.cos(this.angle), this.distance * Math.sin(this.angle));
  }
}
