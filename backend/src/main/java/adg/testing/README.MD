# Test games

`Application` starts without any game. To have a game "123" with three players ready to play,
start it with one of these profiles:

- `realCardDeck`: a normal game (`TestGameInitializer_RealCards`).
- `mockedCardDeck`: every player always holds all 13 cards, which can be played any number of
  times (`TestGameInitializer_MockedCards`).

For example: `java -jar backend/target/tock-exec.war --spring.profiles.active=mockedCardDeck`

The Playwright tests and the Lighthouse audit use the `test` profile instead, which enables the
`/test` hooks they seed their own games with.
