package duel;

import java.awt.Color;

enum Piece {
    I(0x53DCCB, "....", "####", "....", "...."),
    J(0x7C9BFF, "#..", "###", "..."),
    L(0xFFAD67, "..#", "###", "..."),
    O(0xF5D46B, "##", "##"),
    S(0xA9E477, ".##", "##.", "..."),
    T(0xC499FF, ".#.", "###", "..."),
    Z(0xFF829A, "##.", ".##", "...");

    private final boolean[][][] rotations;
    final Color color;
    final int size;

    Piece(int rgb, String... rows) {
        color = new Color(rgb);
        size = rows.length;
        rotations = new boolean[4][size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                rotations[0][y][x] = rows[y].charAt(x) == '#';
            }
        }
        for (int turn = 1; turn < rotations.length; turn++) {
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    rotations[turn][y][x] = rotations[turn - 1][size - 1 - x][y];
                }
            }
        }
    }

    boolean occupies(int turn, int x, int y) {
        return rotations[turn][y][x];
    }
}
