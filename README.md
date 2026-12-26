# Tetris Duel

A local competitive block puzzle built in Java Swing for the Visual Programming course.
Team: Amine Açar (1031510020) and Ali Alperen Özbağ (1031510015).

## Run

Install JDK 17 or newer. In NetBeans, choose **File → Open Project**, select this
directory (the one containing `pom.xml`), then right-click the project and choose
**Run**. The entry point remains `duel.DuelApp`.

No external runtime libraries are required. Alternatively, from the repository root
with a JDK on PATH:

```sh
mkdir out
javac -encoding UTF-8 -d out src/duel/*.java
java -cp out duel.DuelApp
```

With Maven: `mvn clean package`, then `java -jar target/tetris-duel-1.0-SNAPSHOT.jar`.

## Play

The home screen has three navigation actions: Play, How to play, and Exit. Play opens the three-mode chooser. All modes are local two-player
duels. Select a mode, then click Start round when both players are ready.
The timer and movement are disabled until then.

| Action | Player 1 | Player 2 |
| --- | --- | --- |
| Move | A / D | Left / Right |
| Rotate | W | Up |
| Soft drop | S | Down |
| Hard drop | F | Enter |
| Hold | Q | Shift |
| Pause / resume | P | P |
| Return to menu | Esc | Esc |

Both players receive the same shuffled seven-piece sequence using independent
cursors. The boards, scores, Hold slots and preview queues remain independent.
The ghost shows the landing position. Hold is limited to once per active piece.
Wall kicks try offsets 0, -1, +1, -2, +2. A grounded piece locks after 350 ms
unless it becomes airborne; hard drop locks immediately.

| Mode | Rules |
| --- | --- |
| Easy | No attacks; speed increases each ten cleared lines |
| Battle | Garbage attacks and cancellation; last player standing wins |
| Master Battle | Battle with a faster start, increasing speed, combo bonus; first to two wins, up to three rounds |

Each player clears 1/2/3/4 rows for 100/300/500/800 points and (in attack modes)
sends 0/1/2/4 rows. Master adds one attack for consecutive clearing locks after
the first. A non-clearing lock resets the combo. Incoming rows first cancel
against the player's outgoing attack; the surplus is sent to the opponent.
Uncancelled rows are applied after the receiving player locks a piece, before
the next piece spawns. Each gray row has one randomly chosen hole. Overflow or
a blocked spawn loses the round.

A common 20 ms Swing timer updates both players. It collects both players'
inputs, advances gravity, calculates each attack, cancels prior queued rows,
then sends and applies remaining garbage before checking round results.
Two losses in the same tick are a draw. In Master Battle, two wins end the
match early; if neither reaches two wins after three rounds, the match is a draw.
Restart resets the match; Next round preserves Master win totals. Pause stops
the shared clock. Losing window focus automatically pauses active play.
Only Battle and Master show incoming attacks; only Master shows combos and
round wins. Easy shows the level and no attack indicators.
Scores, cleared lines and round wins are kept only during the current match.
There is no player account or persistent match history.

## Structure

- `Piece` / `PieceSequence`: shapes, rotations and shared seven-piece bags
- `Board`: collision checks, row clearing, obstacle-row insertion and overflow
- `Game`: independent player state, movement, scoring, holds, gravity, lock delay
- `GameMode`: attack, combo and speed policies
- `DuelMatch`: attack queues, simultaneous resolution, rounds and results
- `DuelApp`: screen navigation, shared timer and key bindings
- `PlayerPanel`: drawing, previews, score, attack indicators and visual feedback

## Tests

Run the standalone regression checks with JDK 17+ (no test library required):

```sh
mkdir out
javac -encoding UTF-8 -d out src/duel/*.java tests/duel/EngineTests.java
java -Djava.awt.headless=true -cp out duel.EngineTests
```

On PowerShell, if wildcards are not expanded by your JDK, use:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 -d out (Get-ChildItem src/duel/*.java).FullName tests/duel/EngineTests.java
java -Djava.awt.headless=true -cp out duel.EngineTests
```

See `tests/MANUAL_TESTS.md` for the final NetBeans and physical keyboard checks.
