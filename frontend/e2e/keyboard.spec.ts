import { test, expect, Browser, Page } from '@playwright/test';
import { setHand, setOnlyCard } from './support/seed';
import { clickPawn, handCard, openBoard, viewAs } from './support/steps';

// Playing without a mouse: the keys on the buttons, the trade window, and the windows of the nav.

const focusIsIn = (page: Page, selector: string) =>
  page.evaluate((s) => document.activeElement?.closest(s) != null, selector);

test('a whole trade by keyboard: ask, look at the board, and give a card', async ({ browser }) => {
  const { page: asker, sessionId } = await openBoard(browser, {
    players: 4,
    as: 'player0',
    gameOptions: { teamPlay: true, teamCardTrade: true },
    setup: async (api, s) => {
      await setHand(api, s, 'player0', [2, 4, 6]);
      await setHand(api, s, 'player2', [5, 13, 3]);
    },
  });
  const mate = await viewAs(browser, sessionId, 'player2');
  const askersWindow = asker.locator('.trade-dialog');

  await asker.keyboard.press('t');
  await expect(askersWindow).toBeVisible();

  // T goes to the board, where the arrows choose cards again, and T comes back.
  await asker.keyboard.press('t');
  await expect(askersWindow).toBeHidden();
  await asker.keyboard.press('ArrowRight');
  await expect(asker.locator('ct-card.card.selected')).toHaveCount(1);
  await asker.keyboard.press('t');
  await expect(askersWindow).toBeVisible();

  // Escape puts it aside too.
  await asker.keyboard.press('Escape');
  await expect(askersWindow).toBeHidden();
  await asker.keyboard.press('t');

  // The teammate's arrows skip the cards that can't be given: the first stop is the King.
  await expect(mate.locator('.trade-dialog')).toBeVisible();
  await mate.keyboard.press('ArrowRight');
  await expect(mate.locator('[data-testid="trade-card-13"]')).toBeFocused();
  await mate.keyboard.press('Enter');
  const give = mate.locator('.trade-btn.primary');
  await expect(give).toBeEnabled();
  await mate.keyboard.press('y');

  await asker.keyboard.press('ArrowRight');
  await asker.keyboard.press('ArrowRight');
  await expect(asker.locator('[data-testid="trade-card-4"]')).toBeFocused();
  await asker.keyboard.press('Enter');

  await expect(askersWindow).toHaveCount(0);
  await expect(handCard(asker, 13)).toBeVisible();
  await asker.context().close();
  await mate.context().close();
});

for (const { name, button, dialog } of [
  { name: 'settings', button: '.settingsButton', dialog: '.settings-dialog' },
  { name: 'rules', button: '.rulesButton', dialog: '.rules-content' },
  { name: 'leave game', button: '.leaveGameButton', dialog: '.leave-dialog' },
]) {
  test(`the ${name} window opens, holds Tab and closes by keyboard`, async ({ browser }) => {
    const { page } = await openBoard(browser);

    await page.locator(button).focus();
    await page.keyboard.press('Enter');
    await expect(page.locator(dialog)).toBeVisible();
    for (let i = 0; i < 12; i++) {
      await page.keyboard.press('Tab');
      expect(await focusIsIn(page, dialog), `Tab ${i + 1} left the window`).toBe(true);
    }

    await page.keyboard.press('Escape');
    await expect(page.locator(dialog)).toHaveCount(0);
    await expect(page.locator(button)).toBeFocused();
    await page.context().close();
  });
}

/** An Ace and a pawn are selected, ready to play; then the settings are opened with the mouse. */
async function openSettingsMidMove(browser: Browser): Promise<Page> {
  const { page } = await openBoard(browser, {
    setup: (api, s) => setOnlyCard(api, s, 'player0', 1),
  });
  await handCard(page, 1).dispatchEvent('click');
  await clickPawn(page, 'player0:0');
  await expect(page.locator('.send-button')).toBeEnabled();
  await page.click('.settingsButton');
  await expect(page.locator('.settings-dialog')).toBeVisible();
  return page;
}

// Escape also clears the selection on the board, but one press must not do both.
test('Escape closes a window and leaves the selected move alone', async ({ browser }) => {
  const page = await openSettingsMidMove(browser);

  await page.keyboard.press('Escape');
  await expect(page.locator('.settings-dialog')).toHaveCount(0);
  await expect(handCard(page, 1)).toHaveClass(/selected/);
  await expect(page.locator('.send-button')).toBeEnabled();

  await page.keyboard.press('Escape');
  await expect(page.locator('.send-button')).toBeDisabled();
  await page.context().close();
});

// A button keeps the focus after a click, and Enter presses the button that has it.
test('Enter plays the card after a window was used with the mouse', async ({ browser }) => {
  const page = await openSettingsMidMove(browser);
  await page.click('.settings-close');
  await expect(page.locator('.settings-dialog')).toHaveCount(0);

  await page.keyboard.press('Enter');

  await expect(handCard(page, 1)).toHaveCount(0);
  await expect(page.locator('.settings-dialog')).toHaveCount(0);
  await page.context().close();
});

// The hints are for whoever has a keyboard; on a phone they would only take room from the labels.
test('the buttons show their keys on a computer, not on a phone', async ({ browser }) => {
  const hints = '.button-container app-key-hint:visible';
  const { page, sessionId } = await openBoard(browser);
  await expect(page.locator(hints)).toHaveText(['↵', 'X']);

  const phone = await viewAs(browser, sessionId, 'player0', { width: 390, height: 844 });
  await expect(phone.locator(hints)).toHaveCount(0);
  await page.context().close();
  await phone.context().close();
});
