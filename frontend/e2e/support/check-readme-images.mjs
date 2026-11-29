// Compares the freshly generated README images with the committed ones, with a small tolerance.
//
// A rerun of the generator is not byte-for-byte identical: the blurred glow of the turn streak
// comes out a few pixels different from run to run. So an image only counts as changed when it
// differs by more than that noise. One that stays within it is restored to the committed version,
// so the working tree is clean again; one that differs for real is left in place to be committed.
//
// Usage: node check-readme-images.mjs <repo root> <png path relative to the repo>...
// Exit code 0 when every image is within the tolerance, 1 when any is not.
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import path from 'node:path';
import { PNG } from 'pngjs';

// The noise seen across reruns is about 80 pixels, each off by at most 13 of 255 per channel. A
// real change is far bigger: rewording one line of the social preview changed 5,000+ pixels by
// up to 227.
const MAX_CHANGED_PIXELS = 200;
const MAX_CHANNEL_DIFF = 32;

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
  let maxDiff = 0;
  for (let i = 0; i < current.data.length; i += 4) {
    let pixelDiff = 0;
    for (let channel = 0; channel < 4; channel++) {
      pixelDiff = Math.max(
        pixelDiff,
        Math.abs(current.data[i + channel] - committed.data[i + channel]),
      );
    }
    if (pixelDiff > 0) changedPixels++;
    maxDiff = Math.max(maxDiff, pixelDiff);
  }
  return { changedPixels, maxDiff };
}

function isWithinTolerance(result) {
  return (
    result.reason === undefined &&
    result.changedPixels <= MAX_CHANGED_PIXELS &&
    result.maxDiff <= MAX_CHANNEL_DIFF
  );
}

let changed = 0;
for (const image of images) {
  const result = compare(image);
  const detail = result.reason ?? `${result.changedPixels} pixels, max diff ${result.maxDiff}`;
  if (isWithinTolerance(result)) {
    console.log(`   ≈ ${image} (${detail}): rerun noise, restored`);
    git('checkout', '--', image);
  } else {
    console.log(`   ✗ ${image} (${detail})`);
    changed++;
  }
}
process.exit(changed > 0 ? 1 : 0);
