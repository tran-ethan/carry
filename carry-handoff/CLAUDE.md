# Carry

Android app for mental arithmetic, inspired by Zetamac. "Carry" is a working name.

**Main feature:** find the kinds of problem (patterns) that slow the player down, let them choose which to train, and show whether they got faster. Everything else supports this.

## Working rules

- Never commit, push, or add yourself as co-author. Ethan handles all git operations.
- Keep comments to a minimum. Only explain why code exists when reading it is not enough. Never describe what it does.
- Do not use em dashes in messages, UI text or docs.
- Work one milestone at a time. Stop at the end of each one so Ethan can review.
- Run the unit tests and a debug build before saying something is done.

## Stack

- Kotlin, Jetpack Compose, min SDK 26, target SDK 36 or newer
- `engine`: a separate pure Kotlin module with no Android dependencies
- `app`: Compose UI, ViewModels, Room for games and attempts, DataStore for settings
- Offline only. No backend, accounts, ads or analytics.
- JUnit for the engine, Compose UI tests for the main game flow

Keep the package name the project already has.

## Game rules

Default "Quick play" matches Zetamac:

- Addition: 2 to 100 plus 2 to 100
- Subtraction: addition in reverse, so answers are positive
- Multiplication: 2 to 12 times 2 to 100
- Division: multiplication in reverse, so answers are whole
- 120 seconds, one point per correct answer
- A correct answer is accepted as soon as it is typed. There is no Enter key. A wrong answer stays until corrected.

If the app goes to the background, pause the game and exclude the current question from statistics.

If time runs out on a question, keep it as unsolved with the time spent on it. It does not score or count towards averages.

## Data to store

- **Game:** settings, mode (quick, training, custom, calibration), start time, duration, score
- **Attempt:** operands, operation, time to first digit, total time, number of corrections, whether it is excluded, whether it was solved

Log complete attempts from the first playable version. Use a monotonic clock for timing.

## Pattern engine

One problem can match several patterns.

- Addition: carry in the ones, crossing 100, adding a number ending in 7, 8 or 9
- Subtraction: borrowing, crossing a multiple of 10 or 100
- Multiplication: each small factor, two-digit second factor, carrying
- Division: each divisor, size of the answer

Never rank by raw time, because large numbers would always come first. Compare each attempt with the player's own usual time for the same operation and problem size:

$$w = \frac{\sum_{i=1}^{n} \ln\left(t_i / t_{\text{expected},i}\right)}{n + 5}, \qquad \text{slowdown} = e^{w} - 1$$

- The size groups behind the expected time must be broad (operation plus digit counts). If they are as narrow as a pattern, they hide the slowness being measured.
- Rank a pattern only after 8 attempts. Before that, list it as needing more questions.
- Give recent attempts more weight and drop extreme outliers.
- An unsolved question only shows that the answer takes longer than the time spent. It can make a pattern slower, never faster, up to 3 times the player's middle time for it. It is not one of the 8 attempts and never part of the usual time.
- Overlapping patterns can blame each other. Accept that in version 1. Regression can separate them later.

**Calibration:** optional 2 minute rounds on their own tab, which ask only about patterns that cannot be ranked yet. They look at every game played, take a few numbers at a time starting with 7, 8 and 9, and stay out of the Quick play scores. In simulation 7 rounds rank all 31 patterns, with about 12 ranked after 3. Quick play stays fully random and ranks patterns too, only more slowly. Calibrations of 210 questions saved by earlier versions still count.

**Training:** the player picks patterns, and the game generates new questions that match them, mixed with normal questions. Default share is 40% targeted. Keep these games out of the Quick play score trend. Later, mix a few of the same patterns into normal games to check that the improvement lasts.

## Milestones

1. **Pattern engine.** Question generation, tagging, ranking, calibration and training selection. Test with simulated players who have planted weaknesses. Done when it reliably ranks the planted weakness near the top and does not invent one for an evenly paced player.
2. **Playable game.** Theme, keypad, timer, Quick play. Done when it feels as quick as Zetamac on a real phone.
3. **Saving.** Room, results, history. Done when nothing is lost if the app closes.
4. **Main feature.** Calibration, Slowest patterns, pattern detail, training, before-and-after results.
5. **Custom game and polish.** Ranges, exact numbers, length, settings, empty states, accessibility.
6. **Play Store release.** New personal developer accounts need 12 testers opted in for 14 days in a row.

Not in version 1: AI coaching, leaderboards, accounts, sync, widgets.

## Design

Minimal and quiet: white, grey and near-black, with one colour. The muted blue only ever means extra time. Never add a second colour.

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| ground | #F7F8F9 | #15171A | Screen background |
| surface | #FFFFFF | #1F2226 | Sheets, fields, answer box |
| surfaceSunk | #E9EBEE | #2B2F35 | Keys, unselected chips, active tab, timer track |
| ink | #1D2126 | #ECEEF0 | Main text, timer |
| inkMuted | #5A626C | #A9B0B9 | Secondary text |
| line | #7E8792 | #7F8893 | Checkbox and field outlines |
| hairline | #E1E4E8 | #31363C | Dividers |
| action, pick | #1D2126 | #ECEEF0 | Primary button, chosen items |
| onAction, onPick | #FFFFFF | #15171A | Text on action and pick |
| pace | #C5CBD2 | #565E68 | Usual pace on a rod |
| slow | #4A6FA5 | #8FB0DE | Extra time on a rod |
| slowText | #3F6296 | #8FB0DE | Words saying how much slower |
| gain | #1D2126 | #ECEEF0 | Outline for time won back |

Turn dynamic colour off. Map the neutrals to the Material colour scheme and keep `pace`, `slow`, `slowText`, `gain` and `pick` in a custom `CarryColors` object.

**Font:** Gabarito, bundled with the app. Weights 400, 600, 700. Never use a font with a slashed zero.

| Style | Size / line | Weight |
| --- | --- | --- |
| question | 76 / 80 | 600 |
| answer | 56 / 64 | 600 |
| key | 32 / 40 | 600 |
| title | 30 / 34 | 700 |
| heading | 20 / 26 | 600 |
| body | 16 / 24 | 400, or 700 for emphasis |
| small | 14 / 20 | 400 |

**Layout:** side margin 20dp. Spacing 4, 8, 12, 16, 20, 28, 40. Corners 3dp for rods, 12dp for keys, buttons and chips, 24dp for the top of sheets. Buttons 56dp high, keys 72dp, nothing tappable under 48dp. No shadows.

**Pace rod:** the signature element. Length is time, on one scale for a whole list (44dp per second where it fits). Grey is usual pace, blue is extra time, an outline is time won back. Always print the number beside it, and give it a spoken label.

**Keypad:** built into the app, never the system keyboard. 1 2 3 on top by default, with a 7 8 9 option. React on touch down, not release. Optional light haptic.

**Game screen:** timer, score, question, answer and keypad only. A correct answer swaps the question at once, with no animation.

## Design files

- `design/*.png`: how each screen should look. Open the matching picture before building a screen, and compare the result with it. Each is 412 x 915, so 1 px is 1 dp.
- `design/source/*.html`: exact sizes, spacing and colours for each screen. Reference only. Rebuild in Compose, do not copy the HTML or use a WebView.
- `design/tokens.json`: every colour, text style, spacing and corner value, with usage notes.

All scores, times and patterns in the pictures are sample data. Never hard-code them.

## Screens

- **Home:** the three slowest patterns as rods, "Train these 3", then Quick play and Custom game. Until every pattern is ranked, how many are so far
- **Slowest patterns:** ranked list with tick boxes and "Train these N"
- **Pattern detail:** your time against usual pace, what makes it slow, the problems behind it, "Train only this"
- **Game**
- **Results:** before and after for each trained pattern, score, average, every question slowest first with the top 5 larger
- **Calibrate:** how many patterns are ranked, which are left, and "Start a round"
- **Custom game:** operations, exact numbers or ranges, length, share from slowest patterns, save as preset
- **History:** Quick play score chart and past games

Bottom tabs: Play, Calibrate, Patterns, History. Settings opens from Home.

## Words

Plain verbs, sentence case, and pattern names a person would say: "7 times two digits", "Subtracting with a borrow". Write "49% slower", not a score. Times take one decimal and a unit: 6.1 s. Use × and ÷. Slow is information, not failure, so no scolding.
