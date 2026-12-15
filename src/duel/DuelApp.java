package duel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public final class DuelApp {
    static final Color BACKGROUND = new Color(0x121827);
    static final Color PANEL = new Color(0x1E293C);
    static final Color TEXT = new Color(0xF5F7FC);
    static final Color MUTED = new Color(0xBEC9DD);
    static final Color ACCENT = new Color(0x72E2CA);

    private static final String MENU = "menu";
    private static final String PLAY = "play";
    private static final int GRAVITY_DELAY_MS = 650;

    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final PlayerPanel playerOne = new PlayerPanel("Player 1",
            "A / D Move   W Rotate   S Soft drop", "F Hard drop   Q Hold");
    private final PlayerPanel playerTwo = new PlayerPanel("Player 2",
            "Left / Right Move   Up Rotate   Down Soft drop", "Enter Hard drop   Shift Hold");
    private final List<HeldKey> keys = new ArrayList<>();
    private final Timer gravity = new Timer(GRAVITY_DELAY_MS, event -> tick());
    private final JLabel roundStatus = label("Round 1", 16, TEXT);
    private final JButton nextRound = button("Next round", this::startNextRound);
    private DuelMatch match;

    private void show() {
        cards.add(menu(), MENU);
        cards.add(playScreen(), PLAY);

        JFrame frame = new JFrame("Tetris Duel");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(cards);
        frame.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent event) {
                releaseKeys();
            }
        });
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel menu() {
        JPanel menu = new JPanel(new BorderLayout());
        menu.setBackground(BACKGROUND);

        Box content = Box.createVerticalBox();
        JLabel title = label("Tetris Duel", 48, TEXT);
        title.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        content.add(Box.createVerticalGlue());
        content.add(title);
        content.add(Box.createVerticalStrut(24));

        Box buttons = Box.createHorizontalBox();
        buttons.add(button("Two players", () -> startGame(true)));
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(button("One player", () -> startGame(false)));
        content.add(buttons);
        content.add(Box.createVerticalGlue());
        menu.add(content, BorderLayout.CENTER);
        return menu;
    }

    private JPanel playScreen() {
        JPanel play = new JPanel(new BorderLayout(0, 12));
        play.setBackground(BACKGROUND);
        play.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        roundStatus.setHorizontalAlignment(JLabel.CENTER);
        play.add(roundStatus, BorderLayout.NORTH);

        JPanel boards = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        boards.setOpaque(false);
        boards.add(playerOne);
        boards.add(playerTwo);
        play.add(boards, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        actions.setOpaque(false);
        actions.add(nextRound);
        actions.add(button("Restart", () -> startGame(match != null)));
        actions.add(button("Menu", this::returnToMenu));
        actions.add(label("Esc  Main menu", 13, MUTED));
        play.add(actions, BorderLayout.SOUTH);

        bind(play, KeyEvent.VK_A, true, () -> play(playerOne, game -> game.move(-1)));
        bind(play, KeyEvent.VK_D, true, () -> play(playerOne, game -> game.move(1)));
        bind(play, KeyEvent.VK_W, false, () -> play(playerOne, Game::rotate));
        bind(play, KeyEvent.VK_S, true, () -> play(playerOne, Game::fall));
        bind(play, KeyEvent.VK_F, false, () -> play(playerOne, Game::hardDrop));
        bind(play, KeyEvent.VK_Q, false, () -> play(playerOne, Game::hold));

        bind(play, KeyEvent.VK_LEFT, true, () -> play(playerTwo, game -> game.move(-1)));
        bind(play, KeyEvent.VK_RIGHT, true, () -> play(playerTwo, game -> game.move(1)));
        bind(play, KeyEvent.VK_UP, false, () -> play(playerTwo, Game::rotate));
        bind(play, KeyEvent.VK_DOWN, true, () -> play(playerTwo, Game::fall));
        bind(play, KeyEvent.VK_ENTER, false, () -> play(playerTwo, Game::hardDrop));
        bind(play, KeyEvent.VK_SHIFT, false, () -> play(playerTwo, Game::hold));

        bind(play, KeyEvent.VK_ESCAPE, false, this::returnToMenu);
        return play;
    }

    private void startGame(boolean twoPlayers) {
        releaseKeys();
        match = twoPlayers ? new DuelMatch() : null;
        playerTwo.setVisible(twoPlayers);
        if (twoPlayers) {
            showRound();
        } else {
            playerOne.start(new Game());
            playerTwo.clear();
            roundStatus.setVisible(false);
            nextRound.setVisible(false);
        }

        layout.show(cards, PLAY);
        gravity.restart();
    }

    private void startNextRound() {
        if (match != null && match.result() != DuelMatch.Result.PLAYING) {
            releaseKeys();
            match.nextRound();
            showRound();
            gravity.restart();
        }
    }

    private void showRound() {
        playerOne.start(match.first());
        playerTwo.start(match.second());
        updateRoundStatus();
        roundStatus.setVisible(true);
    }

    private void updateRoundStatus() {
        String result = switch (match.result()) {
            case PLAYING -> "";
            case PLAYER_ONE -> "   |   Player 1 wins";
            case PLAYER_TWO -> "   |   Player 2 wins";
            case DRAW -> "   |   Draw";
        };
        roundStatus.setText("Round " + match.round() + "   |   Wins (P1–P2) "
                + match.firstWins() + "–" + match.secondWins() + result);
        nextRound.setVisible(match.result() != DuelMatch.Result.PLAYING);
    }

    private void play(PlayerPanel player, Consumer<Game> action) {
        if (match == null || match.result() == DuelMatch.Result.PLAYING) {
            player.play(action);
            checkRound();
        }
    }

    private void tick() {
        playerOne.play(Game::fall);
        playerTwo.play(Game::fall);
        checkRound();
    }

    private void checkRound() {
        if (match != null) {
            match.checkRound();
            if (match.result() != DuelMatch.Result.PLAYING) {
                gravity.stop();
                releaseKeys();
                updateRoundStatus();
            }
        } else if (!playerOne.isPlaying()) {
            gravity.stop();
            releaseKeys();
        }
    }

    private void returnToMenu() {
        gravity.stop();
        releaseKeys();
        playerOne.clear();
        playerTwo.clear();
        match = null;
        layout.show(cards, MENU);
    }

    private void bind(JComponent screen, int key, boolean repeat, Runnable action) {
        HeldKey control = new HeldKey(action, repeat);
        keys.add(control);
        // Shift can be held while the other player presses a key.
        for (int modifiers : new int[]{0, InputEvent.SHIFT_DOWN_MASK}) {
            addBinding(screen, KeyStroke.getKeyStroke(key, modifiers, false), control::press);
            addBinding(screen, KeyStroke.getKeyStroke(key, modifiers, true), control::release);
        }
    }

    private static void addBinding(JComponent screen, KeyStroke key, Runnable action) {
        screen.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, key);
        screen.getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    private void releaseKeys() {
        for (HeldKey key : keys) {
            key.release();
        }
    }

    static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        return label;
    }

    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setBackground(ACCENT);
        button.setForeground(BACKGROUND);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setMargin(new Insets(8, 12, 8, 12));
        button.addActionListener(event -> action.run());
        return button;
    }

    private static final class HeldKey {
        private final Runnable action;
        private final Timer repeat;
        private boolean pressed;

        HeldKey(Runnable action, boolean repeats) {
            this.action = action;
            repeat = repeats ? new Timer(65, event -> action.run()) : null;
            if (repeat != null) {
                repeat.setInitialDelay(150);
            }
        }

        void press() {
            if (!pressed) {
                pressed = true;
                action.run();
                if (pressed && repeat != null) {
                    repeat.start();
                }
            }
        }

        void release() {
            pressed = false;
            if (repeat != null) {
                repeat.stop();
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DuelApp().show());
    }
}
