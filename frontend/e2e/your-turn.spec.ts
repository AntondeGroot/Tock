import { test, expect, Page } from '@playwright/test';
import { openBoard } from './support/steps';

// Rounds start with player 0, who is the one looking here. With the large board on (Settings, for
// weaker eyes) their turn is announced on the whole screen: a gold edge round it that flashes twice
// and then fades away, and one short buzz on a phone that can vibrate. Once they have played —
// here, forfeited — the turn has passed and the edge is gone.

interface BuzzLog {
  buzzes: number[];
}

/**
 * Records the page's buzzes instead of vibrating: the test browser has no motor to drive. It also
 * plays a player who has tapped the page before: a browser only lets a page vibrate after a tap,
 * and the turn here starts as the page opens.
 */
async function recordBuzzes(page: Page): Promise<void> {
  await page.context().addInitScript(() => {
    const log = window as unknown as BuzzLog;
    log.buzzes = [];
    navigator.vibrate = (pattern: VibratePattern) => log.buzzes.push(Number(pattern)) > 0;
    Object.defineProperty(navigator, 'userActivation', { value: { hasBeenActive: true } });
  });
}

const buzzes = (page: Page) => page.evaluate(() => (window as unknown as BuzzLog).buzzes);

test('the large board marks your turn with two flashes of a gold screen edge and one buzz', async ({
  browser,
}) => {
  const { page } = await openBoard(browser, { players: 5, viewport: { width: 390, height: 844 } });
  await recordBuzzes(page);
  await page.context().addCookies([{ name: 'largeBoard', value: '1', url: page.url() }]);
  await page.reload();
  const edge = page.getByTestId('your-turn-edge');

  await expect(edge).toBeVisible();
  await expect.poll(() => buzzes(page)).toEqual([150]);

  // Two flashes, and then nothing: not a border that keeps pulsing while you think. The test
  // skips to the end of the flashes rather than waiting them out.
  const flashes = await edge.evaluate((el) =>
    el.getAnimations().map((a) => a.effect!.getComputedTiming().iterations),
  );
  expect(flashes).toEqual([2]);
  await edge.evaluate((el) => el.getAnimations().forEach((a) => a.finish()));
  await expect(edge).toHaveCSS('border-top-color', 'rgba(0, 0, 0, 0)');

  await page.locator('.forfeit-button').click();
  await expect(edge).toBeHidden();

  await page.context().close();
});
