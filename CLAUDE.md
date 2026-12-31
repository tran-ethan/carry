# Carry

Android app for mental arithmetic, inspired by Zetamac. "Carry" is a working name.

**Main feature:** find the kinds of problem (patterns) that slow the player down, let them choose which to train, and show whether they got faster. Everything else supports this.

**Status:** the app is built. What is left is the Play Store release. New personal developer accounts need 12 testers opted in for 14 days in a row.

Not in version 1: AI coaching, leaderboards, accounts, sync, widgets. The app stays offline, with no backend, ads or analytics.

## Working rules

- Never commit, push, or add yourself as co-author. Ethan handles all git operations.
- Keep comments to a minimum. Only explain why code exists when reading it is not enough. Never describe what it does.
- Do not use em dashes in messages, UI text or docs.
- Finish one piece of work at a time, then stop so Ethan can review.
- Run the unit tests and a debug build before saying something is done.

## Build and test

```
./gradlew :engine:test :app:testDebugUnitTest :app:assembleDebug
```

If Java is not found, set `JAVA_HOME` to Android Studio's `jbr` folder.

`adb` is in the `platform-tools` folder of the Android SDK.

**Never run `connectedAndroidTest`.** It uninstalls the app and deletes the games saved on the device. Run the UI tests in place instead:

```
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w dev.tranethan.carry.test/dev.tranethan.carry.CarryTestRunner
adb uninstall dev.tranethan.carry.test
```

The UI tests use an in-memory database, so they never touch saved games.

## Code

Kotlin and Jetpack Compose, min SDK 26, target SDK 37, package `dev.tranethan.carry`.

- `engine`: pure Kotlin with no Android dependencies. Questions, patterns, ranking, calibration and training. Tested with simulated players who have planted weaknesses (`SimulatedPlayer`).
- `app`: one package per screen, plus `data` (Room for games and attempts, DataStore for settings) and `ui` (shared parts and the theme). `GameViewModel` runs every kind of game.

Changing a Room table needs a new database version and a migration, or saved games are lost. The schemas in `app/schemas` belong in git.

Exported history is a JSON file, written and read by `HistoryFile`. Anything new the app stores, in Room or in the settings, must go in it too, or it is lost when moving phones. That means raising `FORMAT` and still reading the older ones: keep every `history-format-N.json` in the tests as it is.

The app is in English only and portrait only.

## Game rules

Quick play matches Zetamac:

- Addition: 2 to 100 plus 2 to 100
- Subtraction: addition in reverse, so answers are positive
- Multiplication: 2 to 12 times 2 to 100
- Division: multiplication in reverse, so answers are whole
- 120 seconds, one point per correct answer
- A correct answer is accepted as soon as it is typed. There is no Enter key. A wrong answer stays until corrected.

Time comes from a monotonic clock and stands still while paused. Leaving the app pauses the game. A question that was paused still scores, but its time is not used.

If time runs out on a question, it is kept as unsolved with the time spent on it. It does not score or count towards averages.

A game with nothing solved is not saved.

### Modes

- **Quick play:** fully random, and the only mode in the score chart and best score. For three games after training, one question in ten checks the trained patterns, to see that the improvement lasts.
- **Calibration:** 2 minute rounds that ask about patterns that cannot be ranked yet, a few numbers at a time starting with 7, 8 and 9. In simulation, 7 rounds rank all 31 patterns. Quick play ranks them too, only more slowly. Old calibrations of 210 questions have no duration. They still count, but cannot be continued.
- **Training:** 40% of questions match the patterns the player picked. The rest are random.
- **Custom game:** the player's own operations, numbers, length and share from their slowest patterns.

## Ranking patterns

There are 31 patterns, listed in `Pattern.kt`, and one problem can match several. The ranking is in `PatternRanker.kt`.

Never rank by raw time, because large numbers would always come first. Compare each attempt with the player's own usual time for the same operation and problem size:

$$w = \frac{\sum_{i=1}^{n} \ln\left(t_i / t_{\text{expected},i}\right)}{n + 5}, \qquad \text{slowdown} = e^{w} - 1$$

- Size groups must stay broad (operation plus digit counts). If they are as narrow as a pattern, they hide the slowness being measured.
- A pattern is left out of its own usual time, for the same reason.
- A pattern is ranked only after 8 solved attempts, and only if there are other problems of that size to compare with.
- Recent attempts weigh more, and extreme outliers are dropped.
- A pattern is called slow only if it is at least 5% slower and the difference is more than chance.
- An unsolved question only shows that the answer takes longer than the time spent. It can make a pattern slower, never faster, up to 3 times the player's middle time for it. It is not one of the 8 attempts and never part of the usual time.
- Overlapping patterns can blame each other. That is accepted in version 1.

After changing the ranking, check with simulated players that planted weaknesses are still found and that an evenly paced player is rarely given one.

## Screens

Bottom tabs: Play, Calibrate, Patterns, History. Calibrate is hidden once every pattern is ranked.

- **Play:** the three slowest patterns as rods, "Train these 3", Quick play and Custom game. Until every pattern is ranked, how many are so far. Settings opens from here. When it does not all fit, the whole page scrolls, so the patterns stay first.
- **Calibrate:** how many patterns are ranked, which are left, and "Start a round"
- **Patterns:** every slow pattern, slowest first, with tick boxes and "Train these N". Each opens its detail.
- **Pattern detail:** time against usual pace, what makes it slow, the problems behind it, "Train only this"
- **History:** Quick play score chart and past games. Each opens its past game. Swiping one either way deletes it, after a warning.
- **Past game:** day, score, average, and every question slowest first, with paused ones last. It can be deleted from here too.
- **Game:** timer, score, question, answer and keypad only. The time left can be hidden in Settings. A game with no limit always shows the time played. A correct answer swaps the question at once, with no animation.
- **Results:** before and after for each trained pattern, score, average, and every question slowest first with the top 5 larger
- **Custom game:** operations, exact numbers or ranges, length, share from slowest patterns, presets
- **Settings:** 1 2 3 or 7 8 9 on top, vibration, showing the time left, moving history to another phone, and deleting it all. Export writes games, settings and presets to one file. Import adds the games that are missing and never deletes any, takes the settings over, and asks first. Deleting needs a tick in the warning, and settings and presets stay.

## Design

Minimal and quiet: white, grey and near-black, with one colour. The muted blue only ever means extra time. Never add a second colour, and leave dynamic colour off.

Colours, text styles and shapes are in `app/src/main/java/dev/tranethan/carry/ui/theme`. Use those instead of new values.

- **App icon:** a C drawn like a timer ring, with a blue end for the extra time. `app/src/main/ic_launcher-playstore.png` is the same drawing for the Play Store, so change both together.
- **Font:** Gabarito, bundled. Never use a font with a slashed zero.
- **Layout:** side margin 20dp, spacing 4, 8, 12, 16, 20, 28 or 40. No shadows.
- **Sizes:** buttons 56dp high, nothing tappable under 48dp. Every screen must work at 360 x 640 dp with text at 200%.
- **Emphasis:** one title and one primary button per screen. Hairlines divide things and are never the edge of a control.
- **Pace rod:** the signature element. Length is time, on one scale for a whole list (44dp per second where it fits). Grey is usual pace, blue is extra time, an outline is time won back. Always print the number beside it, and give it a spoken label.
- **Keypad:** built into the app, never the system keyboard. Keys react on touch down, not release.

## Words

Plain verbs, sentence case, and pattern names a person would say: "7 times two digits", "Subtracting with a borrow". Write "49% slower", not a score. Times take one decimal and a unit: 6.1 s. Use × and ÷. Slow is information, not failure, so no scolding.
