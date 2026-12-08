# Tetris Duel

A local block puzzle game built with Java Swing. In the first-week demo (December 3–10), one player places falling pieces on a 10 × 20 board to clear lines.

## Running the game

Use JDK 17 or later. The game has no external runtime dependencies.

### NetBeans

Choose **File → Open Project** and select the repository folder that contains `pom.xml`. In the Projects panel, right-click **Tetris Duel** and choose **Run**. The project's `nbactions.xml` sets `duel.DuelApp` as the entry point for this action.

### Command line

Run these commands from the repository root.

```sh
mkdir out
javac -encoding UTF-8 -d out src/duel/Piece.java src/duel/Board.java src/duel/Game.java src/duel/DuelApp.java
java -cp out duel.DuelApp
```

Select **Start game** to begin. On the game screen, **Restart** starts a fresh game and **Menu** returns to the main menu.

| Key | Action |
| --- | --- |
| A / D | Move left / right |
| W | Rotate clockwise |
| S | Move down one cell |
| Esc | Return to the main menu |

Pieces fall automatically every 650 ms. A piece locks in place when it can no longer move down. Full rows disappear and the rows above shift down. Clearing 1, 2, 3, or 4 lines at once awards 100, 300, 500, or 800 points, respectively. The game ends when a new piece cannot fit on the board.

## First-week responsibilities

| Assigned to | Demo scope |
| --- | --- |
| Amine | Seven piece shapes, gravity, rotation, collision detection, and line clearing |
| Alperen | Main menu, single-board rendering, keyboard controls, and score panel |

`Piece` defines the shapes and their rotations. `Board` manages locked cells and clears full rows. `Game` tracks the active piece and the score. `DuelApp` connects the game engine to the interface using a Swing timer and key bindings.
