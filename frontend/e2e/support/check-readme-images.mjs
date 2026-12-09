// Compares the freshly generated README images with the committed ones, with a small tolerance.
//
// A rerun of the generator is not byte-for-byte identical. The blurred glow of the turn streak
// comes out a few pixels different from run to run, and Chrome draws the small playing cards in
// the trade dialog in one of two ways, chosen per page load: their edges then land a pixel apart,
// some 700 pixels in all, a few of them off by more than a third of the scale. Neither is a
// change. So a pixel only counts as changed for real when it is off by more than the noise AND
// the other image has nothing like it within one pixel: an edge drawn a pixel further along is
// explained by its neighbour, a reworded line or a recoloured pawn is not. An image within that
// tolerance is restored to the committed version, so the working tree is clean again; one that
// differs for real is left in place to be committed.
//
// Usage: node check-readme-images.mjs <repo root> <png path relative to the repo>...
// Exit code 0 when every image is within the tolerance, 1 when any is not.
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import path from 'node:path';
import { PNG } from 'pngjs';

// How far a channel may be off (of 255) and still be noise: the glow's noise stays within 13.
const MAX_CHANNEL_DIFF = 32;
// Pixels off by more than that, which no neighbour explains: the trade cards leave 3 to 5. A real
// change leaves hundreds: rewording one line of the social preview, thousands.
const MAX_UNEXPLAINED_PIXELS = 20;
// Pixels off at all: the noise touches about 700. Far more means a change spread thin, such as a
// slightly different colour over a large area, which stays under MAX_CHANNEL_DIFF everywhere.
const MAX_CHANGED_PIXELS = 2_000;

const [repoRoot, ...images] = process.argv.slice(2);
const git = (...args) => execFileSync('git', ['-C', repoRoot, ...args]);

/** How the new image differs from the committed one, or why they cannot be compared. */
function compare(image) {
  let committed;
  try {
    committed = PNG.sync.read(git('show', `HEAD:${image}`));
  } catch {
    return { reason: 'not committed yet' };
  }
  const current = PNG.sync.read(readFileSync(path.join(repoRoot, image)));
  if (current.width !== committed.width || current.height !== committed.height) {
    return {
      reason: `size ${committed.width}x${committed.height} → ${current.width}x${current.height}`,
    };
  }
  let changedPixels = 0;
  let unexplainedPixels = 0;
  for (let y = 0; y < current.height; y++) {
    for (let x = 0; x < current.width; x++) {
      const diff = channelDiff(current, x, y, committed, x, y);
      if (diff === 0) continue;
      changedPixels++;
      if (diff <= MAX_CHANNEL_DIFF) continue;
      if (!isNearby(current, x, y, committed) || !isNearby(committed, x, y, current)) {
        unexplainedPixels++;
      }
    }
  }
  return { changedPixels, unexplainedPixels };
}

/** The largest difference between one pixel of `a` and one of `b`, over the four channels. */
function channelDiff(a, ax, ay, b, bx, by) {
  const i = (ay * a.width + ax) * 4;
  const j = (by * b.width + bx) * 4;
  let diff = 0;
  for (let channel = 0; channel < 4; channel++) {
    diff = Math.max(diff, Math.abs(a.data[i + channel] - b.data[j + channel]));
  }
  return diff;
}

/** Whether `other` has a pixel within one pixel of (x, y) that looks like `image`'s pixel there. */
function isNearby(image, x, y, other) {
  for (let dy = -1; dy <= 1; dy++) {
    for (let dx = -1; dx <= 1; dx++) {
      const [nx, ny] = [x + dx, y + dy];
      const inside = nx >= 0 && ny >= 0 && nx < other.width && ny < other.height;
      if (inside && channelDiff(image, x, y, other, nx, ny) <= MAX_CHANNEL_DIFF) return true;
    }
  }
  return false;
}

function isWithinTolerance(result) {
  return (
    result.reason === undefined &&
    result.changedPixels <= MAX_CHANGED_PIXELS &&
    result.unexplainedPixels <= MAX_UNEXPLAINED_PIXELS
  );
}

let changed = 0;
for (const image of images) {
  const result = compare(image);
  const detail =
    result.reason ??
    `${result.changedPixels} pixels changed, ${result.unexplainedPixels} not explained by noise`;
  if (isWithinTolerance(result)) {
    console.log(`   ≈ ${image} (${detail}): rerun noise, restored`);
    git('checkout', '--', image);
  } else {
    console.log(`   ✗ ${image} (${detail})`);
    changed++;
  }
}
process.exit(changed > 0 ? 1 : 0);
