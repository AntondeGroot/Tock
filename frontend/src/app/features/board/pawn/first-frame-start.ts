/** From when the held-back motion is pushed back, and by how much. */
export interface Postponement {
  fromMs: number;
  byMs: number;
}

/**
 * Holds back motion that would start the moment it is queued until the first frame that draws it.
 *
 * A move arrives with a push the browser has work to do for — the new state, the cards, the roster
 * — so the first frame after it can take several frames' time. Motion timed from the push would
 * jump forward by that much as it appears; timed from that first frame it sets off smoothly. The
 * pawns and their trails each keep one of these, and since all frame callbacks of a frame share
 * its timestamp, both are pushed back by the same amount and the trail stays under its pawn.
 */
export class FirstFrameStart {
  private heldFromMs: number | undefined;

  /** Note motion queued at `nowMs` that starts at `startMs`: one starting straight away is held. */
  queued(startMs: number, nowMs: number): void {
    if (startMs <= nowMs) this.heldFromMs = Math.min(this.heldFromMs ?? startMs, startMs);
  }

  /**
   * At the frame `frameMs`: everything starting at or after `fromMs` is to be pushed back `byMs`.
   * Undefined when nothing was held; each hold is released once.
   */
  release(frameMs: number): Postponement | undefined {
    if (this.heldFromMs === undefined) return undefined;
    const postponement = { fromMs: this.heldFromMs, byMs: Math.max(0, frameMs - this.heldFromMs) };
    this.heldFromMs = undefined;
    return postponement;
  }
}
