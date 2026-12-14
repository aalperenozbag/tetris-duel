package duel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

final class PlayerPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int PREVIEW_COUNT = 3;
    private static final Color EMPTY_CELL = new Color(0x182234);

    private final Deque<Piece> next = new ArrayDeque<>();
    private final BoardView board = new BoardView();
    private final PiecePreview hold = new PiecePreview("Hold");
    private final PiecePreview[] previews = new PiecePreview[PREVIEW_COUNT];
    private final JLabel score = DuelApp.label("Score  0", 19, DuelApp.TEXT);
    private final JLabel lines = DuelApp.label("Lines  0", 15, DuelApp.MUTED);
    private final JLabel status = DuelApp.label("Playing", 15, DuelApp.ACCENT);
    private Game game;

    PlayerPanel(String name, String moveKeys, String dropKeys) {
        super(new BorderLayout(10, 8));
        setBackground(DuelApp.BACKGROUND);
        add(DuelApp.label(name, 19, DuelApp.ACCENT), BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);
        add(sidebar(), BorderLayout.EAST);

        Box controls = Box.createVerticalBox();
        controls.add(DuelApp.label(moveKeys, 13, DuelApp.MUTED));
        controls.add(DuelApp.label(dropKeys, 13, DuelApp.MUTED));
        add(controls, BorderLayout.SOUTH);
    }

    private JPanel sidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(DuelApp.PANEL);
        sidebar.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        sidebar.setPreferredSize(new Dimension(106, 0));
        sidebar.add(score);
        sidebar.add(lines);
        sidebar.add(Box.createVerticalStrut(15));
        sidebar.add(DuelApp.label("Hold", 15, DuelApp.TEXT));
        sidebar.add(hold);
        sidebar.add(Box.createVerticalStrut(12));
        sidebar.add(DuelApp.label("Next", 15, DuelApp.TEXT));
        for (int i = 0; i < previews.length; i++) {
            previews[i] = new PiecePreview("Next " + (i + 1));
            sidebar.add(previews[i]);
        }
        sidebar.add(Box.createVerticalGlue());
        sidebar.add(status);
        return sidebar;
    }

    void start() {
        next.clear();
        for (int i = 0; i < PREVIEW_COUNT; i++) {
            next.addLast(Game.randomPiece());
        }
        game = new Game(this::takeNextPiece);
        refresh();
    }

    private Piece takeNextPiece() {
        Piece piece = next.removeFirst();
        next.addLast(Game.randomPiece());
        return piece;
    }

    void clear() {
        game = null;
        next.clear();
    }

    boolean isPlaying() {
        return game != null && !game.isOver();
    }

    void play(Consumer<Game> action) {
        if (isPlaying()) {
            action.accept(game);
            refresh();
        }
    }

    private void refresh() {
        score.setText("Score  " + game.score());
        lines.setText("Lines  " + game.clearedRows());
        status.setText(game.isOver() ? "Game over" : "Playing");
        hold.showPiece(game.heldPiece());
        int index = 0;
        for (Piece piece : next) {
            previews[index++].showPiece(piece);
        }
        board.repaint();
    }

    private final class BoardView extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int CELL = 22;

        BoardView() {
            setBackground(DuelApp.BACKGROUND);
            setPreferredSize(new Dimension(Board.WIDTH * CELL, Board.HEIGHT * CELL));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Game.Ghost ghost = game == null ? null : game.ghost();
            for (int y = 0; y < Board.HEIGHT; y++) {
                for (int x = 0; x < Board.WIDTH; x++) {
                    Piece piece = game == null ? null : game.at(x, y);
                    graphics.setColor(piece == null ? EMPTY_CELL : piece.color);
                    graphics.fillRoundRect(x * CELL + 1, y * CELL + 1, CELL - 2, CELL - 2, 5, 5);
                    if (piece == null && ghost != null && ghost.covers(x, y)) {
                        graphics.setColor(ghost.piece().color);
                        graphics.drawRoundRect(x * CELL + 4, y * CELL + 4, CELL - 9, CELL - 9, 4, 4);
                    }
                }
            }
        }
    }

    private static final class PiecePreview extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int CELL = 11;
        private final String name;
        private Piece piece;

        PiecePreview(String name) {
            this.name = name;
            setBackground(DuelApp.BACKGROUND);
            Dimension size = new Dimension(86, 48);
            setPreferredSize(size);
            setMaximumSize(size);
            setAlignmentX(LEFT_ALIGNMENT);
            showPiece(null);
        }

        void showPiece(Piece piece) {
            this.piece = piece;
            String description = name + ": " + (piece == null ? "empty" : piece.name());
            setToolTipText(description);
            getAccessibleContext().setAccessibleName(description);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (piece == null) {
                return;
            }

            int left = (getWidth() - piece.size * CELL) / 2;
            int top = (getHeight() - piece.size * CELL) / 2;
            graphics.setColor(piece.color);
            for (int y = 0; y < piece.size; y++) {
                for (int x = 0; x < piece.size; x++) {
                    if (piece.occupies(0, x, y)) {
                        graphics.fillRoundRect(left + x * CELL, top + y * CELL, CELL - 1, CELL - 1, 3, 3);
                    }
                }
            }
        }
    }
}
