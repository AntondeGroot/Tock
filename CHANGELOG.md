# Changelog

## [3.6.0](https://github.com/AntondeGroot/Tock/compare/v3.5.0...v3.6.0) (2027-01-02)


### Features

* always show the Seven's capture tip, also with card hints off ([#974](https://github.com/AntondeGroot/Tock/issues/974)) ([1b31337](https://github.com/AntondeGroot/Tock/commit/1b313378754d29d1fc0a985ac28f6914ca58fa24))

## [3.5.0](https://github.com/AntondeGroot/Tock/compare/v3.4.0...v3.5.0) (2026-12-31)


### Features

* show a tip that tapping a pawn sets the Seven's steps ([#973](https://github.com/AntondeGroot/Tock/issues/973)) ([43af0c1](https://github.com/AntondeGroot/Tock/commit/43af0c1d32e08f6aeb8600eb2ecfb80b02cdf1df))
* skip pawns that can't move when choosing one by keyboard ([#970](https://github.com/AntondeGroot/Tock/issues/970)) ([d48c565](https://github.com/AntondeGroot/Tock/commit/d48c56543b466ec9006a4e1f1a4cbfc5f8977789))
* split a Seven to capture the enemy pawn you click ([#972](https://github.com/AntondeGroot/Tock/issues/972)) ([baa5f83](https://github.com/AntondeGroot/Tock/commit/baa5f83c3b159670f4b311a21a1932e635fcb6f0))

## [3.4.0](https://github.com/AntondeGroot/Tock/compare/v3.3.0...v3.4.0) (2026-12-28)


### Features

* show the keys on the buttons and make every window work by keyboard ([#968](https://github.com/AntondeGroot/Tock/issues/968)) ([166d1c5](https://github.com/AntondeGroot/Tock/commit/166d1c5e6a6d4ea4839e7da506d63a526db03b38))

## [3.3.0](https://github.com/AntondeGroot/Tock/compare/v3.2.2...v3.3.0) (2026-12-28)


### Features

* explain the game rules with pictograms ([eeaa10c](https://github.com/AntondeGroot/Tock/commit/eeaa10ce18e1449bbd70ddcc85e7e88abd825b85))
* explain the game rules with pictograms ([67620a7](https://github.com/AntondeGroot/Tock/commit/67620a74647f4e6a7c86dcc3bd86eb242f16414f))
* let players minimize the trade window to look at the board ([86e803d](https://github.com/AntondeGroot/Tock/commit/86e803dfe33b2b8568d4397a70c6ea27a5e75cd0))
* let players minimize the trade window to look at the board ([c35bc46](https://github.com/AntondeGroot/Tock/commit/c35bc46b6bdb8320eb9a11b66059c3e6981022f2))


### Bug Fixes

* don't offer a King/Ace trade when the teammate has no cards left ([a20fcd1](https://github.com/AntondeGroot/Tock/commit/a20fcd1c8b639ef6373928c4b727f7ad3261b7fa))
* don't offer a King/Ace trade when the teammate has no cards left ([4794f57](https://github.com/AntondeGroot/Tock/commit/4794f57ac8c291dee760767b3745ae43054860d9))
* stop browsers from translating the page and player names ([6e5b497](https://github.com/AntondeGroot/Tock/commit/6e5b4977d711b0672de5ea907e404b2ece88a630))
* stop browsers from translating the page and player names ([e7ed0ed](https://github.com/AntondeGroot/Tock/commit/e7ed0ed1b60d8207ad97b6b88cb68c0baa2f6922))
* widen your own turn bar so a raised card no longer hides it ([f7be429](https://github.com/AntondeGroot/Tock/commit/f7be429a3e84dbfa719e8da9e504cfc86edb268d))
* widen your own turn bar so a raised card no longer hides it ([c6015fa](https://github.com/AntondeGroot/Tock/commit/c6015fab0b2ea0a11821b95fb0f988c7b5ea8dcb))

## [3.2.2](https://github.com/AntondeGroot/Tock/compare/v3.2.1...v3.2.2) (2026-12-25)


### Bug Fixes

* **ci:** call PIT by its full name so Maven doesn't look it up on Cen… ([98537d8](https://github.com/AntondeGroot/Tock/commit/98537d8481731eba604f9ef7c3db7dfd972b0d4d))
* **ci:** call PIT by its full name so Maven doesn't look it up on Central ([c7f5424](https://github.com/AntondeGroot/Tock/commit/c7f542404953a6c94181af06e0dddb023693cd18))

## [3.2.1](https://github.com/AntondeGroot/Tock/compare/v3.2.0...v3.2.1) (2026-12-24)


### Bug Fixes

* **ci:** open release PRs with a personal token so CI runs on them ([18f74e6](https://github.com/AntondeGroot/Tock/commit/18f74e67d9d6bcab02d250d07ca82a929a9b1891))
* **ci:** open release PRs with a personal token so CI runs on them ([f947d5e](https://github.com/AntondeGroot/Tock/commit/f947d5ecd5c5e72aa6a4f6c67e7fdd8852199b21))
* **deps:** update spring boot to v4.2.1 ([#943](https://github.com/AntondeGroot/Tock/issues/943)) ([51431e9](https://github.com/AntondeGroot/Tock/commit/51431e9f6ada75bbf2d178a5207c2dbcac0a4444))

## [3.2.0](https://github.com/AntondeGroot/Tock/compare/v3.1.0...v3.2.0) (2026-12-18)


### Features

* **board:** keep the pawn selected after playing a card. ([ac97e7f](https://github.com/AntondeGroot/Tock/commit/ac97e7ff2afbea742b9799bc41f8b414467ae811))
* **board:** keep the pawn selected after playing a card. ([3a117b4](https://github.com/AntondeGroot/Tock/commit/3a117b4ce163a7c46f81e5ebf0354da5d36024b3))
* **board:** play with the keyboard, with a window that lists the keys ([5665fc6](https://github.com/AntondeGroot/Tock/commit/5665fc635b6bcf5ccd7886d787fccef758273277))
* **deploy:** deploy Tock as a native image when the Pi runs its game… ([536c207](https://github.com/AntondeGroot/Tock/commit/536c207cea10208a445149258f38754a804e3961))
* **deploy:** deploy Tock as a native image when the Pi runs its games natively ([1b1753c](https://github.com/AntondeGroot/Tock/commit/1b1753cc95473277826c15311a8a37939ed0a110))


### Bug Fixes

* **roster:** show medals larger on a PC and at full brightness ([aec0870](https://github.com/AntondeGroot/Tock/commit/aec08700c9b10311893c461b66752afb87e5b104))
* **roster:** show medals larger on a PC and at full brightness ([de31cd6](https://github.com/AntondeGroot/Tock/commit/de31cd671e76a7aafccc7bb771d8267d67abfc2b))

## [3.1.0](https://github.com/AntondeGroot/Tock/compare/v3.0.1...v3.1.0) (2026-12-16)


### Features

* **deploy:** install Keezen's nginx route in app-routes instead of r… ([fd2be91](https://github.com/AntondeGroot/Tock/commit/fd2be917f2e416d28105c0a08b29c260f635c398))
* **deploy:** install Keezen's nginx route in app-routes instead of relying on GameRoom's site ([bcf0ead](https://github.com/AntondeGroot/Tock/commit/bcf0ead0f1c2451c17f6eaa9033e28ef4f169f04))
* **deploy:** list the game in the game room through /opt/gameroom/ga… ([604f670](https://github.com/AntondeGroot/Tock/commit/604f67067ff6c617d95fc0dadd794db552c22256))
* **deploy:** list the game in the game room through /opt/gameroom/games.d ([6fd2d75](https://github.com/AntondeGroot/Tock/commit/6fd2d756c2dbd6abbb32a833b82b35f299281b58))
* **deploy:** serve the game as Tock at /tock, and redirect old /keez… ([4978070](https://github.com/AntondeGroot/Tock/commit/49780705d9605dab2e413e5da78bebc84caabb33))
* **deploy:** serve the game as Tock at /tock, and redirect old /keezen links there ([56964b0](https://github.com/AntondeGroot/Tock/commit/56964b00275fc67433e8add93b01811cacb69a01))


### Bug Fixes

* ship the WAR without Gatling's Netty (33 → 22 MB), and run the A… ([89ec578](https://github.com/AntondeGroot/Tock/commit/89ec578c21b556ecb3ae52f7d0c96bb3a7b88e0e))
* ship the WAR without Gatling's Netty (33 → 22 MB), and run the API tests on a free port instead of 4200 ([51c42bd](https://github.com/AntondeGroot/Tock/commit/51c42bd25166f30bd82bcef2b515a17d2b4a0f57))

## [3.0.1](https://github.com/AntondeGroot/Tock/compare/v3.0.0...v3.0.1) (2026-12-13)


### Bug Fixes

* the roster shows a finisher's medal only once the banner announc… ([77f25f8](https://github.com/AntondeGroot/Tock/commit/77f25f808f608b8b431c5853fae839fa2d1821a6))
* the roster shows a finisher's medal only once the banner announces them ([da47844](https://github.com/AntondeGroot/Tock/commit/da478447855b9c26257c668b1679877ceb6aed86))

## [3.0.0](https://github.com/AntondeGroot/Tock/compare/v2.0.0...v3.0.0) (2026-12-13)


### Features

* add CardTable.restorePile to lay out a pile the table never saw played ([3af2cac](https://github.com/AntondeGroot/Tock/commit/3af2cac80db2ceb676abaa548e04f32d462fbab9))
* add CardTable.restorePile to lay out a pile the table never saw… ([c8b9fce](https://github.com/AntondeGroot/Tock/commit/c8b9fcea5ed40ea6f66846da8311cca5e16e6477))
* add gameoption prohibiting moving out of finish ([a9f1dab](https://github.com/AntondeGroot/Tock/commit/a9f1dabb8420cd6dcbced9d09e3ae3a003ae380d))
* add gameoption prohibiting moving out of finish ([d86bb33](https://github.com/AntondeGroot/Tock/commit/d86bb33004a089485162a18f148c64e08d2031cb))
* add Italian localization ([0c85e32](https://github.com/AntondeGroot/Tock/commit/0c85e327bc1f7b0c9c21aab32f2d4515714e0a0e))
* add Italian localization ([e17af38](https://github.com/AntondeGroot/Tock/commit/e17af3877a490572174cd53aee8fbe22f7b005bf))
* **board:** compact cards and a pile framed in the colour of who played ([d8f75c3](https://github.com/AntondeGroot/Tock/commit/d8f75c3d7e254b43b1316ea9878691dab79274af))
* **board:** count dealt cards onto the badges as they land, and trad… ([7e68f95](https://github.com/AntondeGroot/Tock/commit/7e68f95fb5fd8ffd215510418124a9b83aa91bbb))
* **board:** count dealt cards onto the badges as they land, and trade via the badge ([bab178b](https://github.com/AntondeGroot/Tock/commit/bab178ba0802c7427d65606b3763847e83d34206))
* **board:** enable Play only once the last move's pawns have settled ([b69ca46](https://github.com/AntondeGroot/Tock/commit/b69ca46518eb4d088f43a79480dffcbc8c48f92b))
* **board:** enable Play only once the last move's pawns have settled ([19bff18](https://github.com/AntondeGroot/Tock/commit/19bff18327681bb0cc857a3a7f5b42fe13e00ca7))
* **board:** geometry for the large board layouts, 4 to 8 players ([d34170d](https://github.com/AntondeGroot/Tock/commit/d34170dc765a86578327147fce26a88254b5a343))
* **board:** geometry for the large board layouts, 4 to 8 players ([f4caceb](https://github.com/AntondeGroot/Tock/commit/f4caceb4c16b9f466200518d3be517581fb59dc7))
* **board:** gold screen edge and buzz when it's your turn ([51b4e86](https://github.com/AntondeGroot/Tock/commit/51b4e8656aa3c97e84cab9fcaef60137602cd784))
* **board:** gold screen edge and buzz when it's your turn ([6bac5ad](https://github.com/AntondeGroot/Tock/commit/6bac5adaa36a15a9ee0d47410476e81b975b3614))
* **board:** large board fills the phone, with card counts instead of fans ([b268be9](https://github.com/AntondeGroot/Tock/commit/b268be994e85ce65aa1148a68b871dd620d3251e))
* **board:** large board fills the phone, with card counts instead of… ([7bd9ed3](https://github.com/AntondeGroot/Tock/commit/7bd9ed3c1bc4f217edf39637e99a4165b67c3ccd))
* **board:** mark the tile that blocks a refused move in red ([bbb01e1](https://github.com/AntondeGroot/Tock/commit/bbb01e1442715be2ff39f25e36c77711f0618019))
* **board:** say when the host has ended the game, then go back to the game room ([5b38da7](https://github.com/AntondeGroot/Tock/commit/5b38da787326db3a8e08aceba9ece3126ce5e79f))
* **board:** show the large layouts, with round nests and the pile be… ([2568059](https://github.com/AntondeGroot/Tock/commit/25680596eaa6c47d581a42428588eb2ba1c57f69))
* **board:** show the large layouts, with round nests and the pile beside the hand ([50b0d04](https://github.com/AntondeGroot/Tock/commit/50b0d042a9473ed568d8b7d0331f6f14e9074e7d))
* **board:** show whose turn it is with a gold streak along their edge ([9871d27](https://github.com/AntondeGroot/Tock/commit/9871d276278beb655c1700dff1102c0beef1f691))
* **board:** show whose turn it is with a gold streak along their edge ([9383952](https://github.com/AntondeGroot/Tock/commit/93839527060bcbca3bcf0af99cd69c69ed011478))
* **bots:** a challenger must back up a quick win before it takes over ([f1ada25](https://github.com/AntondeGroot/Tock/commit/f1ada2578f5246ab7f3ba3be7fb52dad45ec1b60))
* **bots:** a challenger must back up a quick win before it takes over ([d49a00f](https://github.com/AntondeGroot/Tock/commit/d49a00f8171158d6392b8adfe8c278af9aadbeba))
* **bots:** answer and ask for a King or Ace like a teammate would ([f379484](https://github.com/AntondeGroot/Tock/commit/f37948478e784cf15620227b6668958d7914c889))
* **bots:** list every legal move for a hand ([9716480](https://github.com/AntondeGroot/Tock/commit/9716480cdc1e8ad70a541956d6241c3e2364b628))
* **bots:** plan the order of a hand, and forfeit when nothing helps ([feb8f65](https://github.com/AntondeGroot/Tock/commit/feb8f65d05bc2c3f522eeb337e2d5050eb634710))
* **bots:** play the bots' turns on a background driver ([99df84e](https://github.com/AntondeGroot/Tock/commit/99df84eb8eab36899cd20b661485017d7f9a0104))
* **bots:** play the bots' turns, from every endpoint that hands one the turn ([1f4bda5](https://github.com/AntondeGroot/Tock/commit/1f4bda55d523f4f7f7c0368c1c8458bef9debc60))
* **bots:** play with the best trained weights while training goes on ([e34fdcc](https://github.com/AntondeGroot/Tock/commit/e34fdccda514c1359c3e3b6ef22489cdd9298887))
* **bots:** score positions and choose the best move ([6769d18](https://github.com/AntondeGroot/Tock/commit/6769d18b7f98cd55d9ef170c90326601ae68a3f5))
* **bots:** seat bots from the botCount option, wearing the robot faces the room hands out ([d842536](https://github.com/AntondeGroot/Tock/commit/d84253633fbf3757f793ba2697930546cf925eb9))
* **bots:** show the training run's progress at /preview/training ([641600f](https://github.com/AntondeGroot/Tock/commit/641600f365f4f1bbddf26b3d6d8cb786caafd5a1))
* **bots:** show the training run's progress at /preview/training ([1f5f412](https://github.com/AntondeGroot/Tock/commit/1f5f41213abc4ccc6292ca3d47854b7040e6e036))
* **bots:** simulate games between bots, and train their weights by matches ([ca0d294](https://github.com/AntondeGroot/Tock/commit/ca0d294889cefea91c20ec87aa325f23c8340388))
* **bots:** train the bots on the Pi for a set time, and graph how they improve ([be4fc20](https://github.com/AntondeGroot/Tock/commit/be4fc20da1b7cbbf3a79dd17f6e0149ecaa130cf))
* **cards:** show the large board's cards by what they do, and let th… ([8191bb9](https://github.com/AntondeGroot/Tock/commit/8191bb98e63205127e8c9ef7f5dd40fe517d5195))
* **cards:** show the large board's cards by what they do, and let the King pick a nest pawn ([d75b55f](https://github.com/AntondeGroot/Tock/commit/d75b55fc65a6faff30260936e03a50e1d810e936))
* **cards:** show the large board's cards by what they do, and let the King pick a nest pawn ([b0b8c6c](https://github.com/AntondeGroot/Tock/commit/b0b8c6c2e82ccc66e1390c7c8c9ac1742eb985b1))
* deal cards from any zone into any zone ([1c5753e](https://github.com/AntondeGroot/Tock/commit/1c5753e4cf672ed022cbcc378a8691b8d7d7dc07))
* deal cards from any zone into any zone ([62dbc34](https://github.com/AntondeGroot/Tock/commit/62dbc34bf2f9ee5bf41cd36d7cd4ad2b41488887))
* deploy game as WAR on Tomcat server ([74731bf](https://github.com/AntondeGroot/Tock/commit/74731bf4496795dc2c495f3876e512daccdfef74))
* deploy game as WAR on Tomcat server ([b297564](https://github.com/AntondeGroot/Tock/commit/b2975646a221b084be1c8e367f59cfec255697c1))
* **game:** end the game when everyone has finished, with a game-over panel ([486128f](https://github.com/AntondeGroot/Tock/commit/486128ff80ff72f047110c79b74328c934e11b1d))
* **game:** end the game when everyone has finished, with a game-over… ([b540dba](https://github.com/AntondeGroot/Tock/commit/b540dba40ef9c0cadefa1b9aabe734f01c2e3516))
* **hints:** let players turn off the card hints ([376809c](https://github.com/AntondeGroot/Tock/commit/376809c80e9247237572d93bb3ecbff16a5332ad))
* **hints:** let players turn off the card hints ([fc54328](https://github.com/AntondeGroot/Tock/commit/fc54328f7837c06b3f5c938a1f42e672ae4df7ea))
* improve card trading, auto select card after 10 seconds ([a3709f7](https://github.com/AntondeGroot/Tock/commit/a3709f7058b6d3b7f8e121a79fea48e061e2f907))
* improve card trading, auto select card after 10 seconds ([e8e9bfa](https://github.com/AntondeGroot/Tock/commit/e8e9bfab6f3120dce3a133021c320ed032a93908))
* keep face-down cards inert: no gleam, no mouse, no turn-over while dealt ([7699321](https://github.com/AntondeGroot/Tock/commit/76993210f4d9a22deff8ee9f4f03f9b3ca89f5ea))
* **large-board:** a round large board, chosen in Settings beside the block layouts ([31fa49e](https://github.com/AntondeGroot/Tock/commit/31fa49ea1a34860ae2d7275e00f63f659a1265da))
* **large-board:** a round large board, chosen in Settings beside the… ([d3f587f](https://github.com/AntondeGroot/Tock/commit/d3f587f27d69a0ee16655ab90fdc7bc59422b525))
* **large-board:** lay the played pile in the middle of the large round table, as large as fits ([ea6e637](https://github.com/AntondeGroot/Tock/commit/ea6e6372df800d505ea3bd506d15c3c1aa410afb))
* let 2 players choose to play on a 4 player board ([00878a4](https://github.com/AntondeGroot/Tock/commit/00878a416af2a3b44e53ba62e780e2f3ace30c50))
* let 2 players choose to play on a 4 player board ([4cc7d0d](https://github.com/AntondeGroot/Tock/commit/4cc7d0d79198428d5f16ff06b19ac0cd834157c4))
* let a card-table deal start later by a delay ([e1987d5](https://github.com/AntondeGroot/Tock/commit/e1987d5d287056e3a7637a3e575040973f0b8aeb))
* let a card-table deal start later by a delay ([f8c7fbb](https://github.com/AntondeGroot/Tock/commit/f8c7fbb3aa681c8e328732b8b487b38bb0e06c6b))
* let a card-table zone lie face down ([98f7992](https://github.com/AntondeGroot/Tock/commit/98f799278a1a0b2ba5a72ac0b22ec2da370816b5))
* let a card-table zone lie face down ([f867647](https://github.com/AntondeGroot/Tock/commit/f86764769410ac83f006902a7eac5fe4774952cb))
* let a game draw its own card faces and set their shape ([9024e3c](https://github.com/AntondeGroot/Tock/commit/9024e3cf1778f9966ac4b27f17ae0312a4ca685b))
* let a game draw its own card faces and set their shape ([bd28d39](https://github.com/AntondeGroot/Tock/commit/bd28d393616a63f871215ef0275aabc9cd378f02))
* let card-table deals overlap without interfering ([bdd4aec](https://github.com/AntondeGroot/Tock/commit/bdd4aec8dad9cbf4406d24349ab1e7aa8b9ced38))
* let card-table deals overlap without interfering ([11e760a](https://github.com/AntondeGroot/Tock/commit/11e760a438f3766346e670f6f68f68589893d105))
* let games configure card-table zones and place cards in them ([3770cbc](https://github.com/AntondeGroot/Tock/commit/3770cbc5ed824438a590494cd6a15f4c58912376))
* let games configure card-table zones and place cards in them ([5541b42](https://github.com/AntondeGroot/Tock/commit/5541b42dcc0e457369fa47283a0a3287a5b7e904))
* **mobile:** compact roster and full-width board for 6+ players ([38b7c93](https://github.com/AntondeGroot/Tock/commit/38b7c93404dd36da0b96a414cf88d40dbcd81947))
* **mobile:** compact roster and full-width board for 6+ players ([c474865](https://github.com/AntondeGroot/Tock/commit/c4748654ed63cc987cdda1e70e039926c7a93237))
* **mobile:** play/forfeit in one row, roster full width below ([7abcc19](https://github.com/AntondeGroot/Tock/commit/7abcc196a27a2fc77df764b5907957bad167522f))
* **mobile:** play/forfeit in one row, roster full width below ([3c73344](https://github.com/AntondeGroot/Tock/commit/3c73344bc53f24b428e509c973caaab227b6bf43))
* move the card-table library to NPM and use that as a dependency ([340bc2b](https://github.com/AntondeGroot/Tock/commit/340bc2bb6d67602c4064b200df7f58dd77d00ef4))
* move the card-table library to NPM and use that as a dependency ([dcac21e](https://github.com/AntondeGroot/Tock/commit/dcac21e456b03b7aeeff0da6f37b901ba4f31ab8))
* play a sound when a pawn enters the finish lane ([6b23274](https://github.com/AntondeGroot/Tock/commit/6b232748db3fe18195f161ea0b0461736318da2c))
* play a sound when a pawn enters the finish lane ([d13d1a0](https://github.com/AntondeGroot/Tock/commit/d13d1a0e4f67914e12912954db68a8a93f5b0c88))
* play a sound when another player sends a chat message ([b8f8e30](https://github.com/AntondeGroot/Tock/commit/b8f8e30a46ba21186dbfaaaa1b21569e21614f20))
* play a sound when another player sends a chat message ([04a8214](https://github.com/AntondeGroot/Tock/commit/04a8214a4fa67b62a72d57cb1a46164caec38ff6))
* **preview:** add an 8-player team scenario with the card trade on ([6b3434c](https://github.com/AntondeGroot/Tock/commit/6b3434c1a9af2605d8c5851b2a20a573a54510b3))
* **preview:** add an 8-player team scenario with the card trade on ([d58a715](https://github.com/AntondeGroot/Tock/commit/d58a71561925fe0e7c593c7ff76df6742f95f7ac))
* **roster:** show teams as coloured rows under a 'Teams'  heading ([43b6697](https://github.com/AntondeGroot/Tock/commit/43b669735e37f96a30b5a7b2dff8261e33d1e259))
* **roster:** show teams as coloured rows under a 'Teams'  heading ([bfa7c53](https://github.com/AntondeGroot/Tock/commit/bfa7c53815468379b7ac81332aa713b3d2754f78))
* **settings:** add a "Large board" switch for players with weaker eyes ([7be6c1b](https://github.com/AntondeGroot/Tock/commit/7be6c1b4c8e37679bd9aa11c3d75396a571a8226))
* **settings:** add a "Large board" switch for players with weaker eyes ([a2f94d2](https://github.com/AntondeGroot/Tock/commit/a2f94d2bb45550d07846c4f4bd3c8fb2f33dd595))
* **settings:** let players pick their own pawn colours ([4f5e395](https://github.com/AntondeGroot/Tock/commit/4f5e3955d42d154674bcc1f473cb18ac55ca6339))
* **settings:** let players pick their own pawn colours ([feb9bac](https://github.com/AntondeGroot/Tock/commit/feb9bacc2300184bb4fbbc7e709dea59c73b693b))
* **settings:** move volume and language into a settings dialog ([007f861](https://github.com/AntondeGroot/Tock/commit/007f861f78b01d71fd06c56297929c48a343a67c))
* **settings:** move volume and language into a settings dialog ([86d35a4](https://github.com/AntondeGroot/Tock/commit/86d35a4936d201d91dc31f118933cb4b43a31293))
* show a trail behind moving pawns ([2b9eca4](https://github.com/AntondeGroot/Tock/commit/2b9eca4f49a5c70e244b94ba90af65e5afff956c))
* show a trail behind moving pawns ([e67ce4b](https://github.com/AntondeGroot/Tock/commit/e67ce4b9deac899b85596996484624d0849b55e0))
* show opponents' hands as face-down fans on the card table ([ca2f543](https://github.com/AntondeGroot/Tock/commit/ca2f543a9249dc55280e44f56e16a6ab572512cc))
* show opponents' hands as face-down fans on the card table ([2e8e500](https://github.com/AntondeGroot/Tock/commit/2e8e5007d7d6e92d8d5aa8990d0bafb64880e440))
* treat queen as normal card - draw pawn over card counter ([20d65d4](https://github.com/AntondeGroot/Tock/commit/20d65d49ec0df964f96c3342b08419fffe42e393))
* turn cards over as they move between face-down and face-up zones ([7cc18d0](https://github.com/AntondeGroot/Tock/commit/7cc18d043a19be7381d5d03712e64baa334d02e1))
* turn cards over as they move between face-down and face-up zones ([85cb7ec](https://github.com/AntondeGroot/Tock/commit/85cb7ecb7df104be65108781e335ac0e5f349c8c))


### Bug Fixes

* **a11y:** wrap the board in a main landmark; raise the Lighthouse accessibility floor to 1 ([1b4ed62](https://github.com/AntondeGroot/Tock/commit/1b4ed629745c4056ec655897f565f9e7e8a12f62))
* **backend:** start under an external Tomcat on Spring Boot 4 ([da86b28](https://github.com/AntondeGroot/Tock/commit/da86b281a72835194cb0bb0a508c041047ebcb2b))
* **board:** animate a Jack switch that swaps the same pawns straight … ([5976208](https://github.com/AntondeGroot/Tock/commit/5976208b37e8e9bbedfb9fc82fb6f897446d4111))
* **board:** animate a Jack switch that swaps the same pawns straight back ([5c2649f](https://github.com/AntondeGroot/Tock/commit/5c2649fa20483b4f744b45ceda616cd32e2cbeea))
* **board:** pawns follow the large board's own corners instead of cut… ([da884ca](https://github.com/AntondeGroot/Tock/commit/da884ca1454fd1c30970e701a9d048186e33c8f2))
* **board:** pawns follow the large board's own corners instead of cutting across ([a4a7d43](https://github.com/AntondeGroot/Tock/commit/a4a7d438eec3f049769ee0f748591880786037df))
* **board:** regular-size pawns in the large board's round nests ([cac7cb2](https://github.com/AntondeGroot/Tock/commit/cac7cb2ae2600700fa5db583a3f35aec40b7c2d6))
* **bots:** a bot whose ask for a King or Ace is declined plays on ins… ([f04caf5](https://github.com/AntondeGroot/Tock/commit/f04caf50adfc2035d13be28595f439088f0125e3))
* **bots:** a bot whose ask for a King or Ace is declined plays on instead of asking again ([6674adc](https://github.com/AntondeGroot/Tock/commit/6674adcd88188f3753174d04f4dd4f47196041d6))
* **bots:** let a person alone start a game with bots from the game room ([cf954ec](https://github.com/AntondeGroot/Tock/commit/cf954ec2e8c7f61432436c259f49c918545c8d83))
* **bots:** let a person alone start a game with bots from the game room ([19f48f4](https://github.com/AntondeGroot/Tock/commit/19f48f4213ba0d330ed7b92bd972e84a39a8a2f6))
* bugs moving team mate's pawns ([636c985](https://github.com/AntondeGroot/Tock/commit/636c98536a0ff58662d335f35e9cca0a48f88d42))
* bugs moving team mate's pawns ([9e18a50](https://github.com/AntondeGroot/Tock/commit/9e18a507643ba3887214c8cf426f96c85270debf))
* **chat:** answer the chat stream with 503 while the chat server is down ([fde2cc0](https://github.com/AntondeGroot/Tock/commit/fde2cc0c6e808a53e66a0e4803a6c9b0abebb195))
* **chat:** answer the chat stream with 503 while the chat server is down ([6776b44](https://github.com/AntondeGroot/Tock/commit/6776b44ddc5bb4333c168747f9404546bf8d5356))
* check a 7-split without moving a pawn ([a4cfa24](https://github.com/AntondeGroot/Tock/commit/a4cfa2443c178137b55e3862bc67eecd6469e883))
* check a 7-split without moving a pawn ([a7b4994](https://github.com/AntondeGroot/Tock/commit/a7b499424b4a7ee3812ecafc497a87a6d4e53dab))
* **deploy:** deploy to Tomcat 11, the version GameRoom now installs ([425c7f5](https://github.com/AntondeGroot/Tock/commit/425c7f54c3cd257f580e1d8243bceaac0d83c6f4))
* **deps:** sync package-lock with ng-card-table 0.4.0 ([b0745ae](https://github.com/AntondeGroot/Tock/commit/b0745ae3a114c3176b1ba3cd0f66280f9cb40aa5))
* **deps:** update dependency io.netty:netty-bom to v4.2.20.final ([#804](https://github.com/AntondeGroot/Tock/issues/804)) ([29225fe](https://github.com/AntondeGroot/Tock/commit/29225fede90fde77502f0bf76c3dc79399c30f74))
* **deps:** update dependency io.netty:netty-bom to v4.2.21.final ([#819](https://github.com/AntondeGroot/Tock/issues/819)) ([dfda243](https://github.com/AntondeGroot/Tock/commit/dfda2434537bf6f84623b924615111e3fe1bb6e0))
* **deps:** update dependency io.swagger.core.v3:swagger-annotations to v2.2.54 ([#623](https://github.com/AntondeGroot/Tock/issues/623)) ([cb6e5ae](https://github.com/AntondeGroot/Tock/commit/cb6e5ae89bbb14032f72c98a8d8c15b063d55927))
* **deps:** update dependency io.swagger.core.v3:swagger-annotations to v2.2.55 ([#645](https://github.com/AntondeGroot/Tock/issues/645)) ([2c7d2a1](https://github.com/AntondeGroot/Tock/commit/2c7d2a1417101d444e338e90fdfedc3739a393da))
* **deps:** update dependency io.swagger.core.v3:swagger-annotations to v3 ([85e31e6](https://github.com/AntondeGroot/Tock/commit/85e31e62fee48908c4ca94dfb0dc998b4bffeb50))
* **deps:** update dependency io.swagger.core.v3:swagger-annotations to v3 ([33c5472](https://github.com/AntondeGroot/Tock/commit/33c5472d17c7f90beb958dc9c566a563c4c767b9))
* **deps:** update dependency ng-card-table to ^0.3.0 ([#738](https://github.com/AntondeGroot/Tock/issues/738)) ([534e59b](https://github.com/AntondeGroot/Tock/commit/534e59b8c3f40adef23679c3bea15191fa871c55))
* **deps:** update dependency ng-card-table to ^0.4.0 ([#748](https://github.com/AntondeGroot/Tock/issues/748)) ([64014e8](https://github.com/AntondeGroot/Tock/commit/64014e8be021ee6132130dd8948353ef4b220cd1))
* **deps:** update dependency org.openapitools:jackson-databind-nullable to v0.2.12 ([#685](https://github.com/AntondeGroot/Tock/issues/685)) ([aff1eef](https://github.com/AntondeGroot/Tock/commit/aff1eefcb9824f76ae5c39a0b8eca5e5d97575c0))
* **deps:** update dependency org.openapitools:jackson-databind-nullable to v0.2.13 ([#754](https://github.com/AntondeGroot/Tock/issues/754)) ([5cb03ab](https://github.com/AntondeGroot/Tock/commit/5cb03abae7267785f8e0c3db4f7c80154a4cc47b))
* **deps:** update dependency org.springframework.data:spring-data-jpa to v4.1.1 ([#628](https://github.com/AntondeGroot/Tock/issues/628)) ([b47dff9](https://github.com/AntondeGroot/Tock/commit/b47dff90bcc85dad5215b4531a488e10d48f5797))
* **deps:** update dependency org.yaml:snakeyaml to v2.7 ([#644](https://github.com/AntondeGroot/Tock/issues/644)) ([2c9fe44](https://github.com/AntondeGroot/Tock/commit/2c9fe44ada019c15de3413a3b3caad3adf168ece))
* disable play and forfeit buttons when it is not your turn ([82038ef](https://github.com/AntondeGroot/Tock/commit/82038ef55e3206e1069acfc9ab4b42dde95b2059))
* disable play and forfeit buttons when it is not your turn ([bb00cc6](https://github.com/AntondeGroot/Tock/commit/bb00cc602b5c5b53a84f9bd11eb7cebc259d9d69))
* fly a forfeited card to the pile once, not twice ([fad6acb](https://github.com/AntondeGroot/Tock/commit/fad6acb1261ba454c54c57cef6d30fff1ce3774c))
* fly a forfeited card to the pile once, not twice ([6087777](https://github.com/AntondeGroot/Tock/commit/608777758e5bcdc24c5249d42bc9137f5138a208))
* fly the card given in a trade out from its own place in the hand ([e4b6de9](https://github.com/AntondeGroot/Tock/commit/e4b6de905059eb2bdf3d51010dd4f879640f2349))
* fly the card given in a trade out from its own place in the hand ([3039f07](https://github.com/AntondeGroot/Tock/commit/3039f07a7b18e10e6f997c81a7114a3dfb4c033b))
* handle double-clicked requests once, and refuse a duplicate join or room name ([ec85c39](https://github.com/AntondeGroot/Tock/commit/ec85c396c7f742f6b081eab423aa788339437c53))
* handle double-clicked requests once, and refuse a duplicate join… ([a1ecfda](https://github.com/AntondeGroot/Tock/commit/a1ecfda14b32c8b73de543e5492f46e39c34efe0))
* handle one request per game at a time ([92aa62c](https://github.com/AntondeGroot/Tock/commit/92aa62cb027678ae5accfdfd872132b66b436afe))
* handle one request per game at a time ([5a0d9f7](https://github.com/AntondeGroot/Tock/commit/5a0d9f7eb03a45a76e00f33cba0b6da553f20632))
* in-game chat ([836a23c](https://github.com/AntondeGroot/Tock/commit/836a23c475d53b730732932d038b2b944b2fa707))
* in-game chat ([b3b90f3](https://github.com/AntondeGroot/Tock/commit/b3b90f3c90e0f22a7b72300ed71ae8e3534c570f))
* keep dealt cards squared up on the deck until they leave ([fb16cd0](https://github.com/AntondeGroot/Tock/commit/fb16cd01bb0e197b22d780c95386012349dcad10))
* keep the chat visible while its stream reconnects ([804732f](https://github.com/AntondeGroot/Tock/commit/804732f556a16f6111ee9f71b350ca4505e7e13f))
* keep the chat visible while its stream reconnects ([ed7cd01](https://github.com/AntondeGroot/Tock/commit/ed7cd01d924506d075ae187f7717cab7447e7cae))
* keep the round's last card on the pile through a reshuffle ([37cf462](https://github.com/AntondeGroot/Tock/commit/37cf462d71b6896b7570cbc4c10d9a86fda5290b))
* keep the round's last card on the pile through a reshuffle ([d8029df](https://github.com/AntondeGroot/Tock/commit/d8029df6bfc725a8ac13241858db117305f1b961))
* **large-board:** flash the your-turn edge twice, then let it go ([d4392c7](https://github.com/AntondeGroot/Tock/commit/d4392c7a0dd3418a8cd3ef8406c955c880a1f680))
* **large-board:** flash the your-turn edge twice, then let it go ([15f3978](https://github.com/AntondeGroot/Tock/commit/15f3978e8f40deb10cb1701b99938877bea149b3))
* lighthouse failing audit, buzz after interaction ([9f5d8b6](https://github.com/AntondeGroot/Tock/commit/9f5d8b65dcec21ec8f5db023c6aa7e69f9028712))
* **mobile:** 44px touch targets for header icons and 7-split steppers ([0d96d46](https://github.com/AntondeGroot/Tock/commit/0d96d4623f743c89a923aafeb178f5b0c656f555))
* **mobile:** 44px touch targets for header icons and 7-split steppers ([0a34770](https://github.com/AntondeGroot/Tock/commit/0a3477062414b1b1ca35e14e183ae36c260a665e))
* **mobile:** keep the forfeit label inside its button, scaling the bu… ([bec38ba](https://github.com/AntondeGroot/Tock/commit/bec38bacd3ea074dc018af27ee7b2dcfff536803))
* **mobile:** keep the forfeit label inside its button, scaling the button row on narrow screens ([5c8c702](https://github.com/AntondeGroot/Tock/commit/5c8c702435fcedd0e26c2da4b264227e019edec3))
* no team hand-off banner when you are the last of the team home ([3f64f74](https://github.com/AntondeGroot/Tock/commit/3f64f745ebb7b9f4e805ad12a8127a5ab43703e2))
* no team hand-off banner when you are the last of the team home ([55427a1](https://github.com/AntondeGroot/Tock/commit/55427a1c3073ce311527fa93f2d2aab599baf4a9))
* only animate new cards being dealt after other animations ([2187fdc](https://github.com/AntondeGroot/Tock/commit/2187fdc1492faf1bfa0430656d76811beeaf0128))
* only animate new cards being dealt after other animations ([13f0a95](https://github.com/AntondeGroot/Tock/commit/13f0a95f4ab12ef3f27333117d0d2a42929e6bcb))
* only show 'forfeit' button after dealing cards is done ([fcda5d7](https://github.com/AntondeGroot/Tock/commit/fcda5d72c4cb334488cedbd831694d44111d1bd9))
* only show 'forfeit' button after dealing cards is done ([c15abf2](https://github.com/AntondeGroot/Tock/commit/c15abf2bdfa403fface8a499646fe11e53c73af0))
* open the chat at the newest message ([af98a71](https://github.com/AntondeGroot/Tock/commit/af98a71241895ccd5965fb0636c639e608599188))
* open the chat at the newest message ([20fa76c](https://github.com/AntondeGroot/Tock/commit/20fa76c95d4beacf0e7d7e54501c076fd3135d3b))
* readme images being generated consistently ([afa8841](https://github.com/AntondeGroot/Tock/commit/afa8841e6cae8e3b82eac2d3818e3c85f7c6b647))
* reject bouncing moves in the finish when exact moves are required ([c5bb296](https://github.com/AntondeGroot/Tock/commit/c5bb296f41af952899dfb4e36c5bdd1445096186))
* reject bouncing moves in the finish when exact moves are required ([9340f9b](https://github.com/AntondeGroot/Tock/commit/9340f9b307fbde3b94b4ce7b1f5b06142140d10b))
* **rules:** refuse a backward move that bounces off a blocked start t… ([a356c66](https://github.com/AntondeGroot/Tock/commit/a356c66dedc534e9f974983b2a5d064bfe8b5c3a))
* **rules:** refuse a backward move that bounces off a blocked start tile it lands on, when exact moves are required ([9353b75](https://github.com/AntondeGroot/Tock/commit/9353b75689c6fe388201412b4a99c42eb947b0a4))
* **rules:** refuse a move whose steps do not match the card ([2094c11](https://github.com/AntondeGroot/Tock/commit/2094c11becd167ef775952fc0c6b6c2824958221))
* **rules:** refuse moves whose steps do not match the card ([3dd4baa](https://github.com/AntondeGroot/Tock/commit/3dd4baab31b10caa12ddbcd960fd7aaf722e3e04))
* scripts fallback to my-pi-ext when my-pi not reachable ([9e45852](https://github.com/AntondeGroot/Tock/commit/9e45852250c910d9e9f1bc564bb17be8700ed362))
* scripts fallback to my-pi-ext when my-pi not reachable ([9905145](https://github.com/AntondeGroot/Tock/commit/990514597d4f2c5bafe4631d0d2d0c968838ec67))
* show chat times in the viewer's time zone ([f320f0c](https://github.com/AntondeGroot/Tock/commit/f320f0cc5503743dbaab2533398ecf53c7a6ad97))
* show chat times in the viewer's time zone ([7643df5](https://github.com/AntondeGroot/Tock/commit/7643df5abef29b9dc3bd449841eda4d6edede78f))
* **sound:** balance the effect volumes so the finish fanfare no longe… ([16a56e6](https://github.com/AntondeGroot/Tock/commit/16a56e6ddaa2640436a39044deb0de86a1289666))
* **sound:** balance the effect volumes so the finish fanfare no longer stands out ([b25aaf5](https://github.com/AntondeGroot/Tock/commit/b25aaf5523875453869e39a24fc2571afbbb1936))
* **split:** check a split's steps before trying either half, and refuse rather than crash on bad ones ([973cef4](https://github.com/AntondeGroot/Tock/commit/973cef413220e1ea02cf74a08c809bcc5f258ab6))
* **sse:** close a game's streams when it ends, and send a heartbeat ([7b1d554](https://github.com/AntondeGroot/Tock/commit/7b1d5546b75fcf9a05e0ad3482cf3f1bc62d3526))
* **sse:** tell the board its game has ended, so it stops reconnecting ([64966e0](https://github.com/AntondeGroot/Tock/commit/64966e0938df7ff5c94db523ffb7d22feac9fc64))
* **sse:** tell the board its game has ended, so it stops reconnecting ([061d3d5](https://github.com/AntondeGroot/Tock/commit/061d3d5b2e6accf91d6fb50f7757be4cab1be14b))
* start the card layer at the top of its box when the game sets no --hand-top ([447ce20](https://github.com/AntondeGroot/Tock/commit/447ce20df7eff0d24588bf102b9ed549b23ba4ff))
* start the card layer at the top of its box when the game sets no… ([31b98ce](https://github.com/AntondeGroot/Tock/commit/31b98ce2e7186cd479f349a2b279e7426cbb9767))
* sticky hovers for mobile devices ([4d662cc](https://github.com/AntondeGroot/Tock/commit/4d662cc2dac3295ff25dee05458be999f9c35fd4))
* sticky hovers for mobile devices ([2f5c59f](https://github.com/AntondeGroot/Tock/commit/2f5c59fb8a078649b10b8a6670f336f82b35be19))
* suggest a 7-split where pawn2 lands on the tile pawn1 leaves ([5e3a4eb](https://github.com/AntondeGroot/Tock/commit/5e3a4eb882efe5ced2883ba47f8444ad4f9cc079))
* suggest a 7-split where pawn2 lands on the tile pawn1 leaves ([c7997f6](https://github.com/AntondeGroot/Tock/commit/c7997f69e30a92de5692f91c3328b88ec3b92a08))
* tell the game room when a game is over ([30741ad](https://github.com/AntondeGroot/Tock/commit/30741ad24fd607c595bd5d2ff5e26da1d16edf1b))
* tell the game room when a game is over ([aab0b7f](https://github.com/AntondeGroot/Tock/commit/aab0b7f4d373fd18bd12bb9e240b2c88c762b4f4))
* **turn-alert:** announce your turn once the board has settled, not a… ([2b30f30](https://github.com/AntondeGroot/Tock/commit/2b30f30f69f6b7f52b6aef4a4f73f4cbe424db14))
* **turn-alert:** announce your turn once the board has settled, not as the turn passes ([83c8b77](https://github.com/AntondeGroot/Tock/commit/83c8b77430eaadb1f592db20f5e19a6e0cd805e9))
* winner banners for teams ([b73b578](https://github.com/AntondeGroot/Tock/commit/b73b578eb53316d54871aad4b6741e77a3b0cf3d))
* winner banners for teams ([6ef0622](https://github.com/AntondeGroot/Tock/commit/6ef0622622ff3db768229cd993819960a12ad0f9))


### Performance Improvements

* **board:** start a move's walk on its first frame, and size the tra… ([cf39f4e](https://github.com/AntondeGroot/Tock/commit/cf39f4eb173c1631a7991c253c36e83d4f658186))
* **board:** start a move's walk on its first frame, and size the trail canvas without forced layout ([d2be5d4](https://github.com/AntondeGroot/Tock/commit/d2be5d48ef9f01aca10c7a4684df9e2ab0463dae))


### Miscellaneous Chores

* release 3.0.0 ([6266497](https://github.com/AntondeGroot/Tock/commit/62664979c514511a98782de88babadc4840b92cb))
