package duel;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

final class DuelMatch {
    enum Result { PLAYING, PLAYER_ONE, PLAYER_TWO, DRAW }
    private final GameMode mode;
    private final Random random;
    private final Deque<Integer> firstQueue = new ArrayDeque<>(), secondQueue = new ArrayDeque<>();
    private Game first, second;
    private int round, firstWins, secondWins;
    private Result result = Result.PLAYING;

    DuelMatch() { this(GameMode.CLASSIC); }
    DuelMatch(GameMode mode) { this(mode, new Random()); }
    DuelMatch(GameMode mode, Random random) {
        this.mode = mode;
        this.random = random;
        startRound();
    }
    void nextRound() {
        if (result != Result.PLAYING && !matchOver()) startRound();
    }
    private void startRound() {
        PieceSequence sequence = new PieceSequence();
        first = new Game(sequence.playerPieces(), mode);
        second = new Game(sequence.playerPieces(), mode);
        firstQueue.clear();
        secondQueue.clear();
        round++;
        result = Result.PLAYING;
    }
    void advance(int elapsed) {
        if (result != Result.PLAYING) return;
        first.advance(elapsed);
        second.advance(elapsed);
        resolveLocks();
        checkRound();
    }
    // Both players' actions and gravity run before this method. Cancel only
    // previously queued rows; then enqueue both outgoing attacks before applying.
    void resolveLocks() {
        int a = first.locked() ? first.attack() : 0;
        int b = second.locked() ? second.attack() : 0;
        int cancelA = cancel(firstQueue, a), cancelB = cancel(secondQueue, b);
        int sendA = a - cancelA, sendB = b - cancelB;
        enqueue(secondQueue, sendA);
        enqueue(firstQueue, sendB);
        if (first.locked()) {
            int received = apply(first, firstQueue);
            first.attackFeedback(sendA, cancelA, received);
            first.finishLock();
        }
        if (second.locked()) {
            int received = apply(second, secondQueue);
            second.attackFeedback(sendB, cancelB, received);
            second.finishLock();
        }
    }
    private int cancel(Deque<Integer> queue, int attack) {
        int count = Math.min(queue.size(), attack);
        for (int i = 0; i < count; i++) queue.removeFirst();
        return count;
    }
    private void enqueue(Deque<Integer> queue, int count) {
        for (int i = 0; i < count; i++) queue.addLast(random.nextInt(Board.WIDTH));
    }
    private int apply(Game game, Deque<Integer> queue) {
        int count = 0;
        while (!queue.isEmpty()) {
            if (!game.addGarbage(queue.removeFirst())) { queue.clear(); break; }
            count++;
        }
        return count;
    }
    void checkRound() {
        if (result != Result.PLAYING) return;
        if (first.isOver() && second.isOver()) result = Result.DRAW;
        else if (first.isOver()) { result = Result.PLAYER_TWO; secondWins++; }
        else if (second.isOver()) { result = Result.PLAYER_ONE; firstWins++; }
    }
    boolean matchOver() {
        return result != Result.PLAYING && (mode != GameMode.MASTER || firstWins == 2 || secondWins == 2 || round >= 3);
    }
    Result matchResult() {
        if (!matchOver()) return Result.PLAYING;
        if (mode != GameMode.MASTER) return result;
        return firstWins == 2 ? Result.PLAYER_ONE : secondWins == 2 ? Result.PLAYER_TWO : Result.DRAW;
    }
    Game first() { return first; }
    Game second() { return second; }
    int pendingFirst() { return firstQueue.size(); }
    int pendingSecond() { return secondQueue.size(); }
    int round() { return round; }
    int firstWins() { return firstWins; }
    int secondWins() { return secondWins; }
    Result result() { return result; }
}
