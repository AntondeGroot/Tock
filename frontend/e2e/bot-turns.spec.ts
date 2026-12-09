import { test, expect } from '@playwright/test';
import { setHand } from './support/seed';
import { openBoard } from './support/steps';

// One person and three bots at a table of four. The person sits first; when they have played,
// the bots take their turns one after the other, each a moment apart so it can be followed, and
// the turn comes back to the person. Each bot holds a King, so each brings a pawn out — a move
// that shows on the board. (After that the round goes on with whatever is dealt next.)

const BOTS = ['bot-1', 'bot-2', 'bot-3'];

test('after the person plays, the three bots take their turns in order and it is their turn again', async ({
  browser,
}) => {
  test.setTimeout(90_000);
  const { page } = await openBoard(browser, {
    players: 4,
    gameOptions: { botCount: 3 },
    setup: async (api, s) => {
      for (const bot of BOTS) await setHand(api, s, bot, [13]);
    },
  });
  const onTurn = (id: string) => page.getByTestId(`chip-${id}`);
  await expect(onTurn('player0')).toHaveClass(/chip--turn/);
  const nestsBefore = await pawnPlaces(page);

  await page.locator('.forfeit-button').click();
  // The turn leaves the person first; only then are the bots' turns to watch.
  await expect(onTurn('player0')).not.toHaveClass(/chip--turn/);

  // Watch the roster while the bots play: whose chip shows the turn, in the order it does.
  const turns: string[] = [];
  await expect
    .poll(
      async () => {
        for (const id of [...BOTS, 'player0']) {
          const playing = /chip--turn/.test((await onTurn(id).getAttribute('class')) ?? '');
          if (playing && turns.at(-1) !== id) turns.push(id);
        }
        return turns.includes('bot-3') && turns.at(-1) === 'player0';
      },
      { timeout: 60_000, intervals: [100] },
    )
    .toBe(true);

  expect(turns.slice(0, 3)).toEqual(BOTS);
  const after = await pawnPlaces(page);
  for (const bot of BOTS) {
    const moved = Object.keys(after).some(
      (pawn) => pawn.startsWith(`${bot}:`) && after[pawn] !== nestsBefore[pawn],
    );
    expect(moved, `a pawn of ${bot} came out`).toBe(true);
  }
  await page.context().close();
});

/** Where each pawn is drawn, by its id ("bot-1:0", …), as "x,y" rounded to whole pixels. */
async function pawnPlaces(page: import('@playwright/test').Page): Promise<Record<string, string>> {
  return page.locator('[data-testid^="pawn-"]').evaluateAll((pawns) =>
    Object.fromEntries(
      pawns.map((pawn) => {
        const box = pawn.getBoundingClientRect();
        return [
          pawn.getAttribute('data-testid')!.slice('pawn-'.length),
          `${Math.round(box.x)},${Math.round(box.y)}`,
        ];
      }),
    ),
  );
}
