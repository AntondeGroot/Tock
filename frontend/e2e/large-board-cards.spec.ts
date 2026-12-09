import { test, expect } from '@playwright/test';
import { openBoard } from './support/steps';

// With the large board on (Settings, for weaker eyes) the hand shows compact cards: only what the
// card does, large — its number of steps, or an icon for the Jack and the King — instead of the
// full card picture. The pile lies left of the hand in a slot,
// dashed while empty; once a card is played there, its frame takes the colour of the player who
// played it — here the viewer, player 0, forfeiting their hand onto it.

test('the large board shows compact cards and frames the pile in the colour of who played', async ({
  browser,
}) => {
  const { page } = await openBoard(browser, { players: 6, viewport: { width: 390, height: 844 } });
  await page.context().addCookies([{ name: 'largeBoard', value: '1', url: page.url() }]);
  await page.reload();
  const faces = page.locator('ct-card:not(.face-down) .compact-card');
  const slot = page.getByTestId('pile-slot');

  await expect(faces).toHaveCount(5);
  for (const face of await faces.evaluateAll((els) => els.map((el) => el.dataset['face']))) {
    expect(face).toMatch(/^([235689]|\u22124|10|12|split|swap|star|starOrOne)$/);
  }
  await expect(slot).not.toHaveClass(/pile-slot--played/);

  await page.locator('.forfeit-button').click();
  await expect(slot).toHaveClass(/pile-slot--played/);
  const playerColor = await page
    .getByTestId('chip-player0')
    .evaluate((chip) => getComputedStyle(chip).getPropertyValue('--player-color'));
  await expect(slot).toHaveCSS('border-top-color', hexToRgb(playerColor.trim()));

  await page.context().close();
});

// An opponent's card count lies over the small face-down stack their hand is drawn as, so the
// number shows. A pawn on a tile next to it can come to stand partly over it; the pawn is what you
// tap and play, so it is drawn over the count, not under it. Which pawn does not matter: the test
// moves the count right under a pawn (its layer and stacking stay as they are) and asks what lies
// on top there. Counts and face-down cards ignore taps, so for the question they are made
// tappable; that changes what is hit, not what is drawn on top.
test('the large board draws a card count over its stack, and a pawn over the count', async ({
  browser,
}) => {
  const { page } = await openBoard(browser, { players: 4, viewport: { width: 390, height: 844 } });
  await page.context().addCookies([{ name: 'largeBoard', value: 'round', url: page.url() }]);
  await page.reload();
  const badge = page.getByTestId('count-badge-player1');
  await badge.waitFor();
  await page.waitForTimeout(1000); // the cards fly to their stacks
  const centre = async (testId: string) => {
    const box = (await page.getByTestId(testId).boundingBox())!;
    return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
  };
  const onTopAt = (spot: { x: number; y: number }) =>
    page.evaluate(({ x, y }) => {
      for (const el of document.querySelectorAll<HTMLElement>('.count-badge, ct-card.face-down')) {
        el.style.pointerEvents = 'auto';
      }
      return document.elementFromPoint(x, y)?.closest('[data-testid]')?.getAttribute('data-testid');
    }, spot);

  expect(await onTopAt(await centre('count-badge-player1'))).toBe('count-badge-player1');

  const pawn = await centre('pawn-player0:0');
  await badge.evaluate((el, { x, y }) => {
    const layer = el.parentElement!.getBoundingClientRect();
    el.style.left = `${x - layer.left}px`;
    el.style.top = `${y - layer.top}px`;
  }, pawn);
  expect(await onTopAt(pawn)).toMatch(/^pawn-/);

  await page.context().close();
});

/** A #rrggbb colour as the browser reports it in computed styles. */
function hexToRgb(hex: string): string {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16));
  return `rgb(${r}, ${g}, ${b})`;
}
