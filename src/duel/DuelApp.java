package duel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public final class DuelApp {
    private static final Color BACKGROUND = new Color(0x121827);
    private static final Color PANEL = new Color(0x1E293C);
    private static final Color TEXT = new Color(0xF5F7FC);
    private static final Color MUTED = new Color(0xBEC9DD);
    private static final Color ACCENT = new Color(0x72E2CA);
    private static final String MENU = "menu";
    private static final String PLAY = "play";
    private static final int GRAVITY_DELAY_MS = 650;

    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final BoardView boardView = new BoardView();
    private final JLabel score = label("0", 38, ACCENT);
    private final JLabel lines = label("0", 24, TEXT);
    private final JLabel status = label("Playing", 16, MUTED);
    private final Timer gravity = new Timer(GRAVITY_DELAY_MS, event -> fall());
    private Game game;

    private void show() {
        cards.add(menu(), MENU);
        cards.add(playScreen(), PLAY);
        JFrame frame = new JFrame("Tetris Duel");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(cards);
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel menu() {
        JPanel menu = new JPanel();
        menu.setBackground(BACKGROUND);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        JLabel title = label("Tetris Duel", 48, TEXT);
        JLabel subtitle = label("Single-player demo", 18, MUTED);
        JButton start = button("Start game", this::startGame);
        title.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        subtitle.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        start.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        menu.add(Box.createVerticalGlue());
        menu.add(title);
        menu.add(Box.createVerticalStrut(12));
        menu.add(subtitle);
        menu.add(Box.createVerticalStrut(36));
        menu.add(start);
        menu.add(Box.createVerticalGlue());
        return menu;
    }

    private JPanel playScreen() {
        JPanel play = new JPanel(new BorderLayout(22, 0));
        play.setBackground(BACKGROUND);
        play.setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 22));
        play.add(boardView, BorderLayout.CENTER);

        JPanel sidebar = new JPanel();
        sidebar.setBackground(PANEL);
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 18, 20, 18));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(222, 0));
        sidebar.add(label("PLAYER 1", 14, ACCENT));
        sidebar.add(Box.createVerticalStrut(22));
        sidebar.add(label("Score", 16, MUTED));
        sidebar.add(score);
        sidebar.add(Box.createVerticalStrut(12));
        sidebar.add(label("Lines cleared", 16, MUTED));
        sidebar.add(lines);
        sidebar.add(Box.createVerticalStrut(22));
        sidebar.add(label("Controls", 18, TEXT));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(label("A / D  Move left / right", 15, MUTED));
        sidebar.add(label("W  Rotate", 15, MUTED));
        sidebar.add(label("S  Soft drop", 15, MUTED));
        sidebar.add(label("Esc  Main menu", 15, MUTED));
        sidebar.add(Box.createVerticalGlue());
        sidebar.add(status);
        sidebar.add(Box.createVerticalStrut(12));

        Box actions = Box.createHorizontalBox();
        actions.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        actions.add(button("Restart", this::startGame));
        actions.add(Box.createHorizontalStrut(7));
        actions.add(button("Menu", this::returnToMenu));
        sidebar.add(actions);
        play.add(sidebar, BorderLayout.EAST);

        bind(play, KeyEvent.VK_A, "moveLeft", () -> move(-1));
        bind(play, KeyEvent.VK_D, "moveRight", () -> move(1));
        bind(play, KeyEvent.VK_W, "rotate", this::rotate);
        bind(play, KeyEvent.VK_S, "fall", this::fall);
        bind(play, KeyEvent.VK_ESCAPE, "menu", this::returnToMenu);
        return play;
    }

    private void startGame() {
        game = new Game();
        layout.show(cards, PLAY);
        refresh();
        gravity.restart();
    }

    private void returnToMenu() {
        gravity.stop();
        game = null;
        layout.show(cards, MENU);
    }

    private void move(int distance) {
        if (game != null) {
            game.move(distance);
            refresh();
        }
    }

    private void rotate() {
        if (game != null) {
            game.rotate();
            refresh();
        }
    }

    private void fall() {
        if (game != null) {
            game.fall();
            refresh();
        }
    }

    private void refresh() {
        score.setText(Integer.toString(game.score()));
        lines.setText(Integer.toString(game.clearedRows()));
        status.setText(game.isOver() ? "Game over" : "Playing");
        if (game.isOver()) {
            gravity.stop();
        }
        boardView.repaint();
    }

    private static void bind(JComponent component, int key, String action, Runnable run) {
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(key, 0), action);
        component.getActionMap().put(action, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                run.run();
            }
        });
    }

    private static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        return label;
    }

    private static JButton button(String text, Runnable run) {
        JButton button = new JButton(text);
        button.setBackground(ACCENT);
        button.setForeground(BACKGROUND);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setMargin(new Insets(8, 12, 8, 12));
        button.addActionListener(event -> run.run());
        return button;
    }

    private final class BoardView extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int CELL = 25;
        private static final Color EMPTY_CELL = new Color(0x182234);

        BoardView() {
            setBackground(BACKGROUND);
            setPreferredSize(new Dimension(Board.WIDTH * CELL, Board.HEIGHT * CELL));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            for (int y = 0; y < Board.HEIGHT; y++) {
                for (int x = 0; x < Board.WIDTH; x++) {
                    Piece piece = game == null ? null : game.at(x, y);
                    graphics.setColor(piece == null ? EMPTY_CELL : piece.color);
                    graphics.fillRoundRect(x * CELL + 1, y * CELL + 1, CELL - 2, CELL - 2, 5, 5);
                }
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DuelApp().show());
    }
}
