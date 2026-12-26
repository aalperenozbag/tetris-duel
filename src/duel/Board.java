package duel;

import java.util.Arrays;

final class Board {
    static final int WIDTH = 10;
    static final int HEIGHT = 20;

    private final Piece[][] cells = new Piece[HEIGHT][WIDTH];

    Piece at(int x, int y) {
        return cells[y][x];
    }

    boolean fits(Piece piece, int turn, int left, int top) {
        for (int y = 0; y < piece.size; y++) {
            for (int x = 0; x < piece.size; x++) {
                if (!piece.occupies(turn, x, y)) {
                    continue;
                }

                int column = left + x;
                int row = top + y;
                if (column < 0 || column >= WIDTH || row < 0 || row >= HEIGHT
                        || cells[row][column] != null) {
                    return false;
                }
            }
        }
        return true;
    }

    void lock(Piece piece, int turn, int left, int top) {
        for (int y = 0; y < piece.size; y++) {
            for (int x = 0; x < piece.size; x++) {
                if (piece.occupies(turn, x, y)) {
                    cells[top + y][left + x] = piece;
                }
            }
        }
    }

    int clearFullRows() {
        int destination = HEIGHT - 1;

        for (int source = HEIGHT - 1; source >= 0; source--) {
            if (isFull(cells[source])) {
                continue;
            }

            if (source != destination) {
                System.arraycopy(cells[source], 0, cells[destination], 0, WIDTH);
            }
            destination--;
        }

        int cleared = destination + 1;
        for (int row = 0; row < cleared; row++) {
            Arrays.fill(cells[row], null);
        }
        return cleared;
    }

    // Return false if a locked cell would be pushed beyond the top edge.
    boolean addGarbage(int hole) {
        for (Piece cell : cells[0]) {
            if (cell != null) return false;
        }
        for (int y = 0; y < HEIGHT - 1; y++) {
            System.arraycopy(cells[y + 1], 0, cells[y], 0, WIDTH);
        }
        Arrays.fill(cells[HEIGHT - 1], Piece.GARBAGE);
        cells[HEIGHT - 1][hole] = null;
        return true;
    }

    private boolean isFull(Piece[] row) {
        for (Piece cell : row) {
            if (cell == null) {
                return false;
            }
        }
        return true;
    }
}