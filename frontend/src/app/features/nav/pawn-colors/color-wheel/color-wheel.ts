import { afterNextRender, Component, ElementRef, inject, output, viewChild } from '@angular/core';
import { Translations } from '../../../../i18n/translations.service';
import { wheelColor, wheelRgb } from './wheel-color';
import { WheelWalk } from './wheel-walk';

/**
 * A big round colour picker. A tap picks the colour under the finger, and dragging keeps picking,
 * so the pawn changes along with the finger. The wheel is painted from the same function that
 * reads a tap (wheel-color.ts), so the colour picked is exactly the colour shown there. The arrow
 * keys pick as well: left and right go round the hues, up is lighter and down is darker.
 */
@Component({
  selector: 'app-color-wheel',
  templateUrl: './color-wheel.html',
  styleUrl: './color-wheel.scss',
})
export class ColorWheel {
  readonly picked = output<string>();

  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('wheel');
  protected readonly i18n = inject(Translations);
  private readonly keyboardWalk = new WheelWalk();
  private dragging = false;

  constructor() {
    afterNextRender(() => this.paint());
  }

  protected walk(event: KeyboardEvent): void {
    const color = this.keyboardWalk.step(event.key);
    if (!color) return;
    event.preventDefault(); // an arrow would scroll the window
    this.picked.emit(color);
  }

  protected press(event: PointerEvent): void {
    this.dragging = true;
    this.canvas().nativeElement.setPointerCapture?.(event.pointerId);
    this.pickAt(event);
  }

  protected drag(event: PointerEvent): void {
    if (this.dragging) this.pickAt(event);
  }

  protected release(): void {
    this.dragging = false;
  }

  private pickAt(event: PointerEvent): void {
    const box = this.canvas().nativeElement.getBoundingClientRect();
    const radius = box.width / 2;
    const color = wheelColor(
      (event.clientX - box.left - radius) / radius,
      (event.clientY - box.top - radius) / radius,
    );
    if (color) this.picked.emit(color);
  }

  /** Paints every pixel of the wheel; pixels outside it stay transparent. */
  private paint(): void {
    const canvas = this.canvas().nativeElement;
    const context = canvas.getContext('2d');
    if (!context) return;

    const size = Math.round(canvas.clientWidth * window.devicePixelRatio) || 1;
    canvas.width = canvas.height = size;
    const image = context.createImageData(size, size);
    const radius = size / 2;
    for (let y = 0; y < size; y++) {
      for (let x = 0; x < size; x++) {
        const rgb = wheelRgb((x + 0.5 - radius) / radius, (y + 0.5 - radius) / radius);
        if (!rgb) continue;
        image.data.set([...rgb, 255], (y * size + x) * 4);
      }
    }
    context.putImageData(image, 0, 0);
  }
}
