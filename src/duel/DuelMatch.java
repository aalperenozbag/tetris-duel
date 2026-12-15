package duel;

final class DuelMatch {
    enum Result { PLAYING, PLAYER_ONE, PLAYER_TWO, DRAW }

    private Game first;
    private Game second;
    private int round;
    private int firstWins;
    private int secondWins;
    private Result result = Result.PLAYING;

    DuelMatch() {
        startRound();
    }

    void nextRound() {
        if (result != Result.PLAYING) {
            startRound();
        }
    }

    private void startRound() {
        PieceSequence sequence = new PieceSequence();
        first = new Game(sequence.playerPieces());
        second = new Game(sequence.playerPieces());
        round++;
        result = Result.PLAYING;
    }

    void checkRound() {
        if (result != Result.PLAYING) {
            return;
        }
        if (first.isOver() && second.isOver()) {
            result = Result.DRAW;
        } else if (first.isOver()) {
            result = Result.PLAYER_TWO;
            secondWins++;
        } else if (second.isOver()) {
            result = Result.PLAYER_ONE;
            firstWins++;
        }
    }

    Game first() {
        return first;
    }

    Game second() {
        return second;
    }

    int round() {
        return round;
    }

    int firstWins() {
        return firstWins;
    }

    int secondWins() {
        return secondWins;
    }

    Result result() {
        return result;
    }
}
