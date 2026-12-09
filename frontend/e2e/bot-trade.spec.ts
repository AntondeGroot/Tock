import { test, expect } from '@playwright/test';
import { setHand } from './support/seed';
import { handCard, openBoard } from './support/steps';

// In a team game a person can ask their bot teammate for a King or Ace, as they would ask a
// person — and the bot, with one to spare, hands it over without being prompted. Player 0 and
// player 1 sit with two bots; seated in join order, player 0's teammate is bot-1, opposite.
test('a person asks their bot teammate for a King, and gets one', async ({ browser }) => {
  test.setTimeout(60_000);
  const { page } = await openBoard(browser, {
    players: 4,
    gameOptions: { botCount: 2, teamPlay: true, teamCardTrade: true },
    // Player 0 holds no King or Ace — that is why they ask; their bot holds two, so it can spare one.
    setup: async (api, s) => {
      await setHand(api, s, 'player0', [2, 4, 6]);
      await setHand(api, s, 'bot-1', [1, 13, 5]);
    },
  });

  await page.click('.ask-trade-button');
  await expect(page.locator('.trade-dialog')).toBeVisible();
  await page.locator('[data-testid="trade-card-4"]').click();

  await expect(page.locator('.trade-dialog')).toHaveCount(0, { timeout: 20_000 });
  await expect(handCard(page, 13)).toBeVisible();
  await expect(handCard(page, 4)).toHaveCount(0);
  await page.context().close();
});
