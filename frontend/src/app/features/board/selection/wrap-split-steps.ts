/** The steps typed for one pawn of a split: past 7 wraps to 0, below 0 to 7; no number: no change. */
export function wrapSplitSteps(input: string, current: number): number {
  const typed = parseInt(input, 10);
  const steps = Number.isNaN(typed) ? current : typed;
  if (steps > 7) return 0;
  return steps < 0 ? 7 : steps;
}
