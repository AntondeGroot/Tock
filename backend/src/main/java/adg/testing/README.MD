# Test games

`Application` starts without any game. To have a game "123" with three players ready to play,
start it with the profile `realCardDeck` (`TestGameInitializer_RealCards`):

`java -jar backend/target/tock-exec.war --spring.profiles.active=realCardDeck`

The API tests start it that way too: before each test, `/test/reset` resets that game.

The Playwright tests and the Lighthouse audit use the `test` profile instead, which enables the
`/test` hooks they seed their own games with.
