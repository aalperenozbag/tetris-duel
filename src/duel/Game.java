package duel;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Supplier;

final class Game {
    static final int PREVIEW_COUNT = 3;
    static final int LOCK_DELAY = 350;
    private static final int[] CLEAR_POINTS = {0, 100, 300, 500, 800};
    private static final int[] ATTACK_ROWS = {0, 0, 1, 2, 4};
    private final Supplier<Piece> nextPiece;
    private final GameMode mode;
    private final Deque<Piece> upcoming = new ArrayDeque<>();
    private final Board board = new Board();
    private Piece active, held;
    private boolean holdUsed, over, awaitingSpawn;
    private int turn, left, top, score, clearedRows, combo, gravityMs, groundedMs;
    private int attack, lastClear, sent, cancelled, received;
    private int flashMs;
    private String notice = "";

    Game() { this(new PieceSequence().playerPieces(), GameMode.SOLO); }
    Game(Supplier<Piece> nextPiece) { this(nextPiece, GameMode.CLASSIC); }
    Game(Supplier<Piece> nextPiece, GameMode mode) {
        this.nextPiece = nextPiece;
        this.mode = mode;
        spawn(nextPiece.get());
    }

    boolean active() { return !over && !awaitingSpawn; }
    void move(int distance) {
        if (active() && board.fits(active, turn, left + distance, top)) left += distance;
    }
    void rotate() {
        if (!active()) return;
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
        if (active() && board.fits(active, turn, left, top + 1)) {
            top++;
            gravityMs = 0;
            groundedMs = 0;
        }
    }
    void advance(int elapsed) {
        flashMs = Math.max(0, flashMs - elapsed);
        if (!active()) return;
        gravityMs += elapsed;
        if (gravityMs >= gravityDelay()) {
            gravityMs -= gravityDelay();
            if (board.fits(active, turn, left, top + 1)) top++;
        }
        if (board.fits(active, turn, left, top + 1)) groundedMs = 0;
        else if ((groundedMs += elapsed) >= LOCK_DELAY) lock();
    }
    void hardDrop() {
        if (active()) {
            top = landingRow();
            lock();
        }
    }
    void hold() {
        if (!active() || holdUsed) return;
        Piece replacement = held == null ? takeNextPiece() : held;
        held = active;
        holdUsed = true;
        spawn(replacement);
    }
    Piece heldPiece() { return held; }
    boolean holdAvailable() { return active() && !holdUsed; }
    List<Piece> nextPieces() {
        while (upcoming.size() < PREVIEW_COUNT) upcoming.addLast(nextPiece.get());
        return List.copyOf(upcoming);
    }
    private Piece takeNextPiece() { return upcoming.isEmpty() ? nextPiece.get() : upcoming.removeFirst(); }
    Ghost ghost() { return active() ? new Ghost(active, turn, left, landingRow()) : null; }
    private int landingRow() {
        int row = top;
        while (board.fits(active, turn, left, row + 1)) row++;
        return row;
    }
    private void lock() {
        board.lock(active, turn, left, top);
        lastClear = board.clearFullRows();
        clearedRows += lastClear;
        score += CLEAR_POINTS[lastClear];
        combo = lastClear == 0 ? 0 : combo + 1;
        attack = mode.attacks ? ATTACK_ROWS[lastClear] + (mode.combo && combo >= 2 ? 1 : 0) : 0;
        if (lastClear > 0) announce("+" + lastClear + " lines");
        awaitingSpawn = true;
    }
    boolean locked() { return awaitingSpawn; }
    int attack() { return attack; }
    void finishLock() {
        if (!awaitingSpawn) return;
        awaitingSpawn = false;
        attack = 0;
        holdUsed = false;
        if (!over) spawn(takeNextPiece());
    }
    boolean addGarbage(int hole) {
        if (!awaitingSpawn || over) return false;
        if (!board.addGarbage(hole)) { over = true; return false; }
        received++;
        return true;
    }
    void attackFeedback(int sentNow, int cancelledNow, int receivedNow) {
        sent += sentNow;
        cancelled += cancelledNow;
        if (sentNow + cancelledNow + receivedNow > 0) {
            announce((sentNow > 0 ? "Sent +" + sentNow + "  " : "")
                    + (cancelledNow > 0 ? "Blocked " + cancelledNow + "  " : "")
                    + (receivedNow > 0 ? "Received " + receivedNow : ""));
        }
    }
    private void announce(String text) { notice = text.trim(); flashMs = 1100; }
    Piece at(int x, int y) {
        int lx = x - left, ly = y - top;
        if (active() && lx >= 0 && lx < active.size && ly >= 0 && ly < active.size
                && active.occupies(turn, lx, ly)) return active;
        return board.at(x, y);
    }
    int score() { return score; }
    int clearedRows() { return clearedRows; }
    int combo() { return combo; }
    int sent() { return sent; }
    int cancelled() { return cancelled; }
    int received() { return received; }
    int level() { return mode.level(clearedRows); }
    int gravityDelay() { return mode.gravityDelay(clearedRows); }
    String notice() { return flashMs > 0 ? notice : ""; }
    int flashMs() { return flashMs; }
    boolean isOver() { return over; }
    private void spawn(Piece piece) {
        active = piece;
        turn = 0;
        left = (Board.WIDTH - active.size) / 2;
        top = 0;
        gravityMs = groundedMs = 0;
        over = !board.fits(active, turn, left, top);
    }
    record Ghost(Piece piece, int turn, int left, int row) {
        boolean covers(int x, int y) {
            int lx = x - left, ly = y - row;
            return lx >= 0 && lx < piece.size && ly >= 0 && ly < piece.size
                    && piece.occupies(turn, lx, ly);
        }
    }
}
