package duel;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

final class Game {
    static final int PREVIEW_COUNT = 3;

    private static final int[] CLEAR_POINTS = {0, 100, 300, 500, 800};
    private static final Piece[] PIECES = Piece.playable();

    private final Supplier<Piece> nextPiece;
    private final Deque<Piece> upcoming = new ArrayDeque<>();
    private final Board board = new Board();

    private Piece active;
    private Piece held;
    private boolean holdUsed;
    private int turn;
    private int left;
    private int top;
    private int score;
    private int clearedRows;
    private boolean over;

    Game() {
        this(Game::randomPiece);
    }

    Game(Supplier<Piece> nextPiece) {
        this.nextPiece = nextPiece;
        spawn(nextPiece.get());
    }

    private static Piece randomPiece() {
        return PIECES[ThreadLocalRandom.current().nextInt(PIECES.length)];
    }

    void move(int distance) {
        int nextLeft = left + distance;
        if (!over && board.fits(active, turn, nextLeft, top)) {
            left = nextLeft;
        }
    }

    void rotate() {
        if (over) return;
        int nextTurn = (turn + 1) % 4;
        for (int offset : new int[]{0, -1, 1, -2, 2}) {
            if (board.fits(active, nextTurn, left + offset, top)) {
                turn = nextTurn;
                left += offset;
                return;
            }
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

        lockAndSpawn();
    }

    void hardDrop() {
        if (!over) {
            top = landingRow();
            lockAndSpawn();
        }
    }

    void hold() {
        if (over || holdUsed) {
            return;
        }

        Piece replacement = held == null ? takeNextPiece() : held;
        held = active;
        holdUsed = true;
        spawn(replacement);
    }

    Piece heldPiece() {
        return held;
    }

    List<Piece> nextPieces() {
        while (upcoming.size() < PREVIEW_COUNT) {
            upcoming.addLast(nextPiece.get());
        }
        return List.copyOf(upcoming);
    }

    private Piece takeNextPiece() {
        return upcoming.isEmpty() ? nextPiece.get() : upcoming.removeFirst();
    }

    Ghost ghost() {
        if (over) {
            return null;
        }
        return new Ghost(active, turn, left, landingRow());
    }

    private int landingRow() {
        int row = top;
        while (board.fits(active, turn, left, row + 1)) {
            row++;
        }
        return row;
    }

    private void lockAndSpawn() {
        board.lock(active, turn, left, top);
        int cleared = board.clearFullRows();
        clearedRows += cleared;
        score += CLEAR_POINTS[cleared];
        holdUsed = false;
        spawn(takeNextPiece());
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

    private void spawn(Piece piece) {
        active = piece;
        turn = 0;
        left = (Board.WIDTH - active.size) / 2;
        top = 0;
        over = !board.fits(active, turn, left, top);
    }

    record Ghost(Piece piece, int turn, int left, int row) {
        boolean covers(int x, int y) {
            int localX = x - left;
            int localY = y - row;
            return localX >= 0 && localX < piece.size && localY >= 0 && localY < piece.size
                    && piece.occupies(turn, localX, localY);
        }
    }
}
