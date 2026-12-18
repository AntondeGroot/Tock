/** Which way an arrow key steps: to the previous or the next in a row. */
export type Step = -1 | 1;

/** The index one step further, wrapping around; with nothing selected yet (-1) an end of the row. */
export function stepIndex(current: number, step: Step, length: number): number {
  if (current === -1) return step === 1 ? 0 : length - 1;
  return (current + step + length) % length;
}
