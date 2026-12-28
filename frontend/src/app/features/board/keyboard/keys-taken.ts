/** Where the keys belong to what is being typed or adjusted, not to the game. */
const EDITABLE = 'input, textarea, select, [contenteditable]';
/** A window that was put aside (inert) is not in the way. */
const OPEN_DIALOG = '[role="dialog"]:not([inert] *), dialog[open]';

/** Whether the key press is inside an element that matches the selector. */
export function isPressedIn(event: KeyboardEvent, selector: string): boolean {
  return event.target instanceof Element && event.target.closest(selector) != null;
}

/** Whether a key press is not for the game: a browser shortcut, or typed into a text field. */
export function isTypingOrShortcut(event: KeyboardEvent): boolean {
  if (event.defaultPrevented || event.ctrlKey || event.altKey || event.metaKey) return true;
  return isPressedIn(event, EDITABLE);
}

export const isDialogOpen = (): boolean => document.querySelector(OPEN_DIALOG) != null;
