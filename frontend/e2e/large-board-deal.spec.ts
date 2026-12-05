import { test, expect, request } from '@playwright/test';
import { API_URL } from '../playwright.config';
import { createGame, getHand } from './support/seed';
import { viewAs } from './support/steps';

// With the large board on (Settings, for weaker eyes) the other players' hands show as a number on
// a badge, which a deal counts up card by card as the cards land. Once everyone has forfeited and
// the next round is dealt, every badge must end on the new hand size.

test('the large board counts the next round onto every badge', async ({ browser }) => {
  const api = await request.newContext({ baseURL: API_URL });
  const { sessionId, playerIds } = await createGame(api, 4);
  const page = await viewAs(browser, sessionId, 'player0', { width: 390, height: 844 });
  await page.context().addCookies([{ name: 'largeBoard', value: '1', url: page.url() }]);
  await page.reload();
  await page.waitForSelector('ct-card.card');
  const opponents = playerIds.slice(1);

  // Each forfeits on their own turn: the next only once the one before has gone through.
  await page.locator('.forfeit-button').click();
  await expect(page.getByTestId('chip-player1')).toHaveClass(/chip--turn/);
  for (const id of opponents) await api.delete(`/cards/${sessionId}/${id}`);

  // The server deals the next round once the last hand is forfeited.
  const handSize = async () => (await getHand(api, sessionId, 'player0')).length;
  await expect.poll(handSize, { timeout: 15_000 }).toBeGreaterThan(0);
  const newHand = String(await handSize());
  for (const id of opponents) {
    await expect(page.getByTestId(`count-badge-${id}`)).toHaveText(newHand, { timeout: 15_000 });
  }

  await page.context().close();
  await api.dispose();
});
