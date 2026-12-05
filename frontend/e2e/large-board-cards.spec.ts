import { test, expect } from '@playwright/test';
import { openBoard } from './support/steps';

// With the large board on (Settings, for weaker eyes) the hand shows compact cards: a large rank
// and a suit symbol instead of the full card picture. The pile lies left of the hand in a slot,
// dashed while empty; once a card is played there, its frame takes the colour of the player who
// played it — here the viewer, player 0, forfeiting their hand onto it.

test('the large board shows compact cards and frames the pile in the colour of who played', async ({
  browser,
}) => {
  const { page } = await openBoard(browser, { players: 6, viewport: { width: 390, height: 844 } });
  await page.context().addCookies([{ name: 'largeBoard', value: '1', url: page.url() }]);
  await page.reload();
  const ranks = page.locator('ct-card:not(.face-down) .compact-card__rank');
  const slot = page.getByTestId('pile-slot');

  await expect(ranks).toHaveCount(5);
  for (const rank of await ranks.allTextContents()) expect(rank).toMatch(/^(A|[2-9]|10|J|Q|K)$/);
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
