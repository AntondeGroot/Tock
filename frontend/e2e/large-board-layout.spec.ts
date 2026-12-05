import { test, expect, Page } from '@playwright/test';
import { openBoard } from './support/steps';

// The large board (Settings, for weaker eyes) drops the title bar and grows the board to the full
// width. It must still leave everything usable: the board, the action buttons and the roster all
// on screen and apart, and no part of the board under the corner buttons (leave, rules, settings),
// which a tap meant for a tile would hit instead.

const COUNTS = [4, 5, 6, 7, 8];
const PHONES = [
  { label: 'short phone', width: 375, height: 667 },
  { label: 'tall phone', width: 390, height: 844 },
];
/** Slack for sub-pixel rounding, in px. */
const T = 1;

/** The board as seen with the large board switched on. */
async function openLargeBoard(page: Page): Promise<void> {
  await page.context().addCookies([{ name: 'largeBoard', value: '1', url: page.url() }]);
  await page.reload();
  await page.locator('.play--large-board').waitFor();
}

/** Where the board, the controls and the corner buttons sit on screen. */
function measure(page: Page) {
  return page.evaluate(() => {
    const rect = (s: string) => {
      const el = document.querySelector(s);
      return el ? (el.getBoundingClientRect().toJSON() as DOMRect) : null;
    };
    return {
      board: rect('.board'),
      buttons: rect('.button-container'),
      roster: rect('app-player-list'),
      corners: [rect('.leaveGameButton'), rect('.rulesButton'), rect('.settingsButton')],
      vw: window.innerWidth,
      vh: window.innerHeight,
    };
  });
}

const overlap = (a: DOMRect, b: DOMRect) =>
  !(
    a.right <= b.left + T ||
    b.right <= a.left + T ||
    a.bottom <= b.top + T ||
    b.bottom <= a.top + T
  );

test.describe('large board layout', () => {
  for (const n of COUNTS) {
    for (const phone of PHONES) {
      test(`${n} players on a ${phone.label}: everything on screen, nothing under the corner buttons`, async ({
        browser,
      }) => {
        const { page } = await openBoard(browser, { players: n, viewport: phone });
        await openLargeBoard(page);

        const g = await measure(page);
        const onScreen = (r: DOMRect | null) =>
          !!r && r.top >= -T && r.left >= -T && r.right <= g.vw + T && r.bottom <= g.vh + T;

        expect(onScreen(g.board), 'board on screen').toBe(true);
        expect(onScreen(g.buttons), 'buttons on screen').toBe(true);
        expect(onScreen(g.roster), 'roster on screen').toBe(true);
        expect(overlap(g.board!, g.buttons!), 'board vs buttons').toBe(false);
        expect(overlap(g.board!, g.roster!), 'board vs roster').toBe(false);
        for (const corner of g.corners) {
          expect(overlap(g.board!, corner!), 'board vs a corner button').toBe(false);
        }

        await page.context().close();
      });
    }
  }
});
