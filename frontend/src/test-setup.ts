// Global test setup, executed before every spec file.
//
// jsdom does not implement HTMLMediaElement playback, so any code that calls
// audio.play()/pause()/load() (e.g. SoundService) floods the test output with
// "Error: Not implemented: HTMLMediaElement.prototype.play" noise. Stub the
// playback methods so the tests exercise the surrounding logic quietly.
const noop = (): void => {
  /* jsdom media stub */
};
Object.defineProperties(HTMLMediaElement.prototype, {
  play: { configurable: true, value: () => Promise.resolve() },
  pause: { configurable: true, value: noop },
  load: { configurable: true, value: noop },
});

// jsdom has no matchMedia either, so any component that watches a layout breakpoint (the board
// picks where to put the 7-split controls that way) would fail to construct. Report "no match" —
// the desktop layout — and accept listeners, so specs render the same layout every run. The
// deprecated addListener/removeListener are left out, hence the cast through unknown.
if (!window.matchMedia) {
  window.matchMedia = (query: string): MediaQueryList =>
    ({
      matches: false,
      media: query,
      onchange: null,
      addEventListener: noop,
      removeEventListener: noop,
      dispatchEvent: () => false,
    }) as unknown as MediaQueryList;
}

// jsdom has no canvas either: getContext() logs "Not implemented" and returns null. Return null
// quietly instead, as a browser without 2D canvas would — the colour wheel then skips painting,
// while its picking (which only reads the pointer position) still works under test.
Object.defineProperty(HTMLCanvasElement.prototype, 'getContext', {
  configurable: true,
  value: () => null,
});

// Nor does jsdom open a modal dialog: showModal() and close() are missing. Keep only what they do
// to the element itself, the `open` attribute; focus and the backdrop are the browser's.
Object.defineProperties(HTMLDialogElement.prototype, {
  showModal: {
    configurable: true,
    value(this: HTMLDialogElement): void {
      this.open = true;
    },
  },
  close: {
    configurable: true,
    value(this: HTMLDialogElement): void {
      this.open = false;
    },
  },
});
