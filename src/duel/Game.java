package duel;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

final class Game {
    private static final int[] CLEAR_POINTS = {0, 100, 300, 500, 800};
    private static final Piece[] PIECES = Piece.values();

    private final Supplier<Piece> nextPiece;
    private final Board board = new Board();

    private Piece active;
    private int turn;
    private int left;
    private int top;
    private int score;
    private int clearedRows;
    private boolean over;

    Game() {
        this(() -> PIECES[ThreadLocalRandom.current().nextInt(PIECES.length)]);
    }

    Game(Supplier<Piece> nextPiece) {
        this.nextPiece = nextPiece;
        spawn();
    }

    void move(int distance) {
        int nextLeft = left + distance;
        if (!over && board.fits(active, turn, nextLeft, top)) {
            left = nextLeft;
        }
    }

    void rotate() {
        int nextTurn = (turn + 1) % 4;
        if (!over && board.fits(active, nextTurn, left, top)) {
            turn = nextTurn;
        }
    }

    void fall() {
        if (over) {
            return;
        }

        if (board.fits(active, turn, left, top + 1)) {
            top++;
            return;
        }

        board.lock(active, turn, left, top);
        int cleared = board.clearFullRows();
        clearedRows += cleared;
        score += CLEAR_POINTS[cleared];
        spawn();
    }

    Piece at(int x, int y) {
        int localX = x - left;
        int localY = y - top;

        if (!over && localX >= 0 && localX < active.size
                && localY >= 0 && localY < active.size
                && active.occupies(turn, localX, localY)) {
            return active;
        }

        return board.at(x, y);
    }

    int score() {
        return score;
    }

    int clearedRows() {
        return clearedRows;
    }

    boolean isOver() {
        return over;
    }

    private void spawn() {
        active = nextPiece.get();
        turn = 0;
        left = (Board.WIDTH - active.size) / 2;
        top = 0;
        over = !board.fits(active, turn, left, top);
    }
}