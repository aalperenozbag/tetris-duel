package duel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

final class PlayerPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color EMPTY_CELL = new Color(0x182234);

    private final BoardView board = new BoardView();
    private final PiecePreview hold = new PiecePreview("Hold");
    private final PiecePreview[] previews = new PiecePreview[Game.PREVIEW_COUNT];
    private final JLabel score = DuelApp.label("Score  0", 19, DuelApp.TEXT);
    private final JLabel lines = DuelApp.label("Lines  0", 15, DuelApp.MUTED);
    private final JLabel status = DuelApp.label("Playing", 15, DuelApp.ACCENT);
    private final JLabel level = DuelApp.label("Level 1", 13, DuelApp.MUTED);
    private final JLabel incoming = DuelApp.label("Incoming  0", 14, DuelApp.GOLD);
    private final JLabel attack = DuelApp.label("Sent 0 | Blocked 0", 11, DuelApp.MUTED);
    private final JLabel combo = DuelApp.label("Combo 0", 12, DuelApp.ACCENT);
    private final JLabel notice = DuelApp.label(" ", 13, DuelApp.GOLD);
    private Game game;
    private String overlay = "";
    private Color overlayColor = DuelApp.TEXT;
    private int pending;

    PlayerPanel(String name, String moveKeys, String dropKeys, Color accent) {
        super(new BorderLayout(10, 8));
        setBackground(DuelApp.BACKGROUND);
        add(DuelApp.label(name, 21, accent), BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);
        add(sidebar(), BorderLayout.EAST);

        Box controls = Box.createVerticalBox();
        controls.add(DuelApp.label(moveKeys, 13, DuelApp.MUTED));
        controls.add(DuelApp.label(dropKeys, 13, DuelApp.MUTED));
        controls.add(notice);
        add(controls, BorderLayout.SOUTH);
    }

    private JPanel sidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(DuelApp.PANEL);
        sidebar.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        sidebar.setPreferredSize(new Dimension(152, 0));
        sidebar.add(score);
        sidebar.add(lines);
        sidebar.add(level);
        sidebar.add(incoming);
        sidebar.add(attack);
        sidebar.add(combo);
        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(DuelApp.label("Hold", 15, DuelApp.TEXT));
        sidebar.add(hold);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(DuelApp.label("Next", 15, DuelApp.TEXT));
        for (int i = 0; i < previews.length; i++) {
            previews[i] = new PiecePreview("Next " + (i + 1));
            sidebar.add(previews[i]);
        }
        sidebar.add(Box.createVerticalGlue());
        status.setPreferredSize(new Dimension(132, 20));
        status.setMinimumSize(new Dimension(132, 20));
        status.setMaximumSize(new Dimension(132, 20));
        sidebar.add(status);
        return sidebar;
    }

    void start(Game game) {
        this.game = game;
        incoming.setVisible(game.mode().attacks);
        attack.setVisible(game.mode().attacks);
        combo.setVisible(game.mode().combo);
        level.setVisible(game.mode() != GameMode.BATTLE);
        overlay = "";
        refresh(0);
    }

    void clear() {
        game = null;
        overlay = "";
        pending = 0;
        board.repaint();
    }

    void setRoundState(boolean ready, boolean paused, DuelMatch.Result result, int player) {
        overlayColor = DuelApp.TEXT;
        if (ready) {
            overlay = "READY";
            status.setText("Ready");
        } else if (paused) {
            overlay = "PAUSED";
            status.setText("Paused");
        } else if (result != DuelMatch.Result.PLAYING) {
            boolean win = player == 1 ? result == DuelMatch.Result.PLAYER_ONE : result == DuelMatch.Result.PLAYER_TWO;
            overlay = result == DuelMatch.Result.DRAW ? "DRAW" : win ? "WINNER" : "ROUND OVER";
            overlayColor = win ? DuelApp.ACCENT : result == DuelMatch.Result.DRAW ? DuelApp.GOLD : DuelApp.RED;
            status.setText(result == DuelMatch.Result.DRAW ? "Draw" : win ? "Winner!" : "Round over");
        } else {
            overlay = "";
            status.setText("Playing");
        }
        board.repaint();
    }
    void refresh(int pending) {
        if (game == null) return;
        this.pending = pending;
        level.setText("Level  " + game.level());
        incoming.setText("Incoming  " + pending);
        incoming.setForeground(pending > 0 ? DuelApp.GOLD : DuelApp.MUTED);
        attack.setText("Sent " + game.sent() + " | Blocked " + game.cancelled());
        combo.setText("Combo  " + game.combo() + (game.combo() >= 2 ? "  +1" : ""));
        notice.setText(game.notice().isEmpty() ? " " : game.notice());
        score.setText("Score  " + game.score());
        lines.setText("Lines  " + game.clearedRows());
        status.setText(game.isOver() ? "Game over" : "Playing");
        hold.setBorder(BorderFactory.createLineBorder(game.holdAvailable() ? DuelApp.ACCENT : DuelApp.PANEL));
        hold.showPiece(game.heldPiece());
        int index = 0;
        for (Piece piece : game.nextPieces()) {
            previews[index++].showPiece(piece);
        }
        board.repaint();
    }

    private final class BoardView extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int CELL = 19;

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
            if (game != null && game.flashMs() > 0) {
                int alpha = Math.min(180, game.flashMs() * 180 / 1100);
                graphics.setColor(new Color(114, 226, 202, alpha));
                graphics.drawRect(0, 0, Board.WIDTH * CELL - 1, Board.HEIGHT * CELL - 1);
                graphics.drawRect(1, 1, Board.WIDTH * CELL - 3, Board.HEIGHT * CELL - 3);
            }
            if (pending > 0) {
                graphics.setColor(DuelApp.GOLD);
                int height = Math.min(Board.HEIGHT, pending) * CELL;
                graphics.fillRect(0, Board.HEIGHT * CELL - height, 3, height);
            }
            if (!overlay.isEmpty()) {
                graphics.setColor(new Color(0, 0, 0, 165));
                graphics.fillRect(0, 0, getWidth(), getHeight());
                graphics.setColor(overlayColor);
                graphics.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 20));
                int w = graphics.getFontMetrics().stringWidth(overlay);
                graphics.drawString(overlay, (getWidth() - w) / 2, getHeight() / 2);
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
            Dimension size = new Dimension(116, 38);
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
