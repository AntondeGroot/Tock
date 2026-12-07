import { test, expect, Page } from '@playwright/test';
import { openBoard } from './support/steps';

// The large board (Settings, for weaker eyes) drops the title bar and grows the board to the full
// width, sliding up between the corner buttons (leave, rules, settings). It must still leave
// everything usable: the board, the action buttons and the roster all on screen and apart, and no
// tile or pawn under a corner button, which a tap meant for it would hit instead.

const COUNTS = [4, 5, 6, 7, 8];
const PHONES = [
  { label: 'short phone', width: 375, height: 667 },
  { label: 'tall phone', width: 390, height: 844 },
];
/** The two large boards, by the value the setting is saved as. */
const LAYOUTS = [
  { label: 'round', cookie: 'round' },
  { label: 'blocks', cookie: '1' },
];
/** Slack for sub-pixel rounding, in px. */
const T = 1;

/** The board as seen with a large board chosen: `cookie` is the setting's saved value. */
async function openLargeBoard(page: Page, cookie: string): Promise<void> {
  await page.context().addCookies([{ name: 'largeBoard', value: cookie, url: page.url() }]);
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
      tilesAndPawns: [...document.querySelectorAll('.board .tile, .board app-pawn')].map(
        (el) => el.getBoundingClientRect().toJSON() as DOMRect,
      ),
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
  for (const layout of LAYOUTS) {
    for (const n of COUNTS) {
      for (const phone of PHONES) {
        test(`${layout.label}, ${n} players on a ${phone.label}: everything on screen, no tile under the corner buttons`, async ({
          browser,
        }) => {
          const { page } = await openBoard(browser, { players: n, viewport: phone });
          await openLargeBoard(page, layout.cookie);

          const g = await measure(page);
          const onScreen = (r: DOMRect | null) =>
            !!r && r.top >= -T && r.left >= -T && r.right <= g.vw + T && r.bottom <= g.vh + T;

          expect(onScreen(g.board), 'board on screen').toBe(true);
          expect(onScreen(g.buttons), 'buttons on screen').toBe(true);
          expect(onScreen(g.roster), 'roster on screen').toBe(true);
          expect(overlap(g.board!, g.buttons!), 'board vs buttons').toBe(false);
          expect(overlap(g.board!, g.roster!), 'board vs roster').toBe(false);
          expect(g.tilesAndPawns.length, 'tiles and pawns drawn').toBeGreaterThan(0);
          for (const corner of g.corners) {
            const under = g.tilesAndPawns.filter((r) => overlap(r, corner!));
            expect(under, 'tiles or pawns under a corner button').toEqual([]);
          }

          await page.context().close();
        });
      }
    }
  }
});
