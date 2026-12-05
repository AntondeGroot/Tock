import { Component, effect, ElementRef, input, OnDestroy, viewChild } from '@angular/core';
import { BOARD_SIZE } from '../../geometry/board-geometry';
import { FirstFrameStart } from '../first-frame-start';
import { PawnTrail, postponeTrailsFrom } from './pawn-trail';
import { paintTrail } from './trail-painter';
import { isTrailOver } from './trail-timeline';

const MAX_PIXEL_RATIO = 2; // sharper than this is not visible, and costs every frame

/**
 * The layer between the tiles and the pawns that moving pawns leave their trails on. It is a canvas
 * rather than elements because a streak is redrawn every frame, and it only runs while a trail is
 * still visible. Players who asked for less motion see the pawns walk without a trail.
 */
@Component({
  selector: 'app-pawn-trails',
  template: '<canvas #canvas></canvas>',
  styles: `
    :host {
      position: absolute;
      inset: 0;
      pointer-events: none;
    }
    canvas {
      display: block;
      width: 100%;
      height: 100%;
    }
  `,
})
export class PawnTrails implements OnDestroy {
  /** The board's tile spacing, in board pixels. */
  readonly cell = input.required<number>();

  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');
  private readonly reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  private trails: PawnTrail[] = [];
  private frameId: number | undefined;
  private readonly firstFrame = new FirstFrameStart();

  /**
   * The canvas's size in CSS px, kept up to date by a ResizeObserver: reading it off the canvas in
   * every frame would make the browser lay out the page first, just after a move changed it.
   */
  private size = { width: 0, height: 0 };

  constructor() {
    effect((onCleanup) => {
      const canvas = this.canvas().nativeElement;
      if (typeof ResizeObserver === 'undefined') return; // jsdom: nothing is laid out anyway
      const observer = new ResizeObserver(([entry]) => {
        this.size = { width: entry.contentRect.width, height: entry.contentRect.height };
      });
      observer.observe(canvas);
      onCleanup(() => observer.disconnect());
    });
  }

  add(trails: PawnTrail[]): void {
    if (this.reducedMotion.matches || trails.length === 0) return;
    const now = performance.now();
    for (const trail of trails) this.firstFrame.queued(trail.startMs, now);
    this.trails.push(...trails);
    this.frameId ??= requestAnimationFrame(this.onFrame);
  }

  ngOnDestroy(): void {
    if (this.frameId !== undefined) cancelAnimationFrame(this.frameId);
  }

  /** Uses the frame's own timestamp, as the pawn animator does, so a trail stays under its pawn. */
  private readonly onFrame = (now: number): void => {
    this.postponeHeldTrails(now);
    this.trails = this.trails.filter((trail) => !isTrailOver(trail, now));
    this.paint(now);
    this.frameId = this.trails.length > 0 ? requestAnimationFrame(this.onFrame) : undefined;
  };

  /** On the first frame after a move that starts straight away: its trails start now instead. */
  private postponeHeldTrails(frameMs: number): void {
    const held = this.firstFrame.release(frameMs);
    if (held) this.trails = postponeTrailsFrom(this.trails, held);
  }

  private paint(nowMs: number): void {
    const canvas = this.canvas().nativeElement;
    if (this.size.width === 0) return; // not laid out: nothing to see, and no size to draw at
    // A board may be taller than wide; board units are the same size along both axes.
    const ratio = Math.min(devicePixelRatio, MAX_PIXEL_RATIO);
    const width = Math.round(this.size.width * ratio);
    const height = Math.round(this.size.height * ratio);
    if (canvas.width !== width) canvas.width = width;
    if (canvas.height !== height) canvas.height = height;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.clearRect(0, 0, width, height);
    ctx.setTransform(width / BOARD_SIZE, 0, 0, width / BOARD_SIZE, 0, 0);
    for (const trail of this.trails) paintTrail(ctx, trail, nowMs, this.cell());
  }
}
