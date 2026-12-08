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

/** A #rrggbb colour as the browser reports it in computed styles. */
function hexToRgb(hex: string): string {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16));
  return `rgb(${r}, ${g}, ${b})`;
}
