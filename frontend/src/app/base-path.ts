/**
 * The path prefix the app is mounted under, read from <base href> at runtime:
 * '' when served at the root (local dev / default build), '/tock' when the deploy
 * build sets base-href=/tock/. Prepend it to every root-absolute API / SSE / asset URL
 * so the app works under a sub-path — a bare '/foo' from a page mounted at /tock/ would
 * escape the prefix and 404. Assets referenced relatively in templates (e.g.
 * src="study-icon.svg") resolve against <base href> automatically and don't need this.
 */
export function basePath(): string {
  let href = document.querySelector('base')?.getAttribute('href') ?? '/';
  while (href.endsWith('/')) href = href.slice(0, -1); // '/tock/' -> '/tock', '/' -> ''
  return href;
}
