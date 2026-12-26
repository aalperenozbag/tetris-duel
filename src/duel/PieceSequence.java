package duel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

final class PieceSequence {
    private final List<Piece> pieces = new ArrayList<>();

    Supplier<Piece> playerPieces() {
        return new Supplier<>() {
            private int index;

            @Override
            public Piece get() {
                if (index == pieces.size()) {
                    List<Piece> bag = new ArrayList<>(Arrays.asList(Piece.playable()));
                    Collections.shuffle(bag);
                    pieces.addAll(bag);
                }
                return pieces.get(index++);
            }
        };
    }
}
