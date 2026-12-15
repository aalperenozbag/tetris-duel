# Tetris Duel

A local block puzzle game built with Java Swing. The second-week demo adds a two-player screen with a separate 10 × 20 board for each player. The original one-player option is still available.

## Running the game

Use JDK 17 or later. The game has no external runtime dependencies.

### NetBeans

Choose **File → Open Project** and select the repository folder that contains `pom.xml`. In the Projects panel, right-click **Tetris Duel** and choose **Run**. The project's `nbactions.xml` sets `duel.DuelApp` as the entry point for this action.

### Command line

Run these commands from the repository root.

```sh
mkdir out
javac -encoding UTF-8 -d out src/duel/Piece.java src/duel/Board.java src/duel/PieceSequence.java src/duel/Game.java src/duel/DuelMatch.java src/duel/PlayerPanel.java src/duel/DuelApp.java
java -cp out duel.DuelApp
```

Select **Two players** for the side-by-side demo or **One player** for solo play. In a duel, **Next round** opens fresh boards and keeps the win totals. **Restart** starts over from round one. **Menu** or **Esc** returns to the main menu.

| Action | Player 1 | Player 2 |
| --- | --- | --- |
| Move left / right | A / D | Left / Right |
| Rotate clockwise | W | Up |
| Soft drop | S | Down |
| Hard drop | F | Enter |
| Hold | Q | Shift |

Each player has a score, a line count, a **Hold** slot, and three **Next** previews. Hold stores or swaps one piece per active piece. The ghost outline shows where the active piece will land.

Pieces fall automatically every 650 ms. A piece locks in place when it can no longer move down. Full rows disappear and the rows above shift down. Clearing 1, 2, 3, or 4 lines at once awards 100, 300, 500, or 800 points, respectively. In a duel, the round ends when a player runs out of space for their next piece. If both run out of space on the same gravity tick, the round is a draw.

## Second-week demo

| Assigned to | Demo scope |
| --- | --- |
| Amine | Separate player states, a shared seven-piece sequence, and round management |
| Alperen | Side-by-side boards, simultaneous keyboard input, and the Hold, Ghost, and Next displays |

Each shuffled bag contains one of every piece. Both players draw from the same sequence at their own pace. Their boards, scores, and Hold slots are independent.

## First-week responsibilities

| Assigned to | Demo scope |
| --- | --- |
| Amine | Seven piece shapes, gravity, rotation, collision detection, and line clearing |
| Alperen | Main menu, single-board rendering, keyboard controls, and score panel |

`Piece` defines the shapes and their rotations. `Board` manages locked cells and clears full rows. `Game` tracks the active piece and the score. `DuelApp` connects the game engine to the interface using a Swing timer and key bindings.
