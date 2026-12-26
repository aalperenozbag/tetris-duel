package duel;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public final class DuelApp {
    static final Color BACKGROUND = new Color(0x121827);
    static final Color PANEL = new Color(0x1E293C);
    static final Color TEXT = new Color(0xF5F7FC);
    static final Color MUTED = new Color(0xBEC9DD);
    static final Color ACCENT = new Color(0x72E2CA);
    static final Color GOLD = new Color(0xF5D46B);
    private static final int STEP = 20;
    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final PlayerPanel playerOne = new PlayerPanel("PLAYER 1",
            "A / D Move  ·  W Rotate  ·  S Drop", "F Hard drop  ·  Q Hold");
    private final PlayerPanel playerTwo = new PlayerPanel("PLAYER 2",
            "← / → Move  ·  ↑ Rotate  ·  ↓ Drop", "Enter Hard drop  ·  Shift Hold");
    private final List<HeldKey> keys = new ArrayList<>();
    private final Timer clock = new Timer(STEP, e -> tick());
    private final JLabel roundStatus = label("", 17, TEXT);
    private final JLabel resultStatus = label("", 20, GOLD);
    private final JButton nextRound = button("Next round", this::startNextRound);
    private final JButton pause = button("Pause", this::togglePause);
    private DuelMatch match;
    private Game solo;
    private GameMode mode;
    private boolean paused;

    private void show() {
        cards.add(menu(), "menu");
        cards.add(playScreen(), "play");
        JFrame frame = new JFrame("Tetris Duel");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(cards);
        frame.addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent event) { releaseKeys(); }
        });
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
    private JPanel menu() {
        JPanel menu = new JPanel(new GridBagLayout());
        menu.setBackground(BACKGROUND);
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JLabel title = label("Tetris Duel", 46, TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        JLabel subtitle = label("Choose your challenge", 17, MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(subtitle);
        content.add(Box.createVerticalStrut(24));
        addMode(content, GameMode.CLASSIC, "Play side by side · speed increases every 10 lines");
        addMode(content, GameMode.BATTLE, "Clear multiple rows to send obstacles · defend by clearing");
        addMode(content, GameMode.MASTER, "Faster play · combos · first to two wins in up to three rounds");
        addMode(content, GameMode.SOLO, "Practice your moves without an opponent");
        JButton help = button("How to play", this::showHelp);
        help.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(help);
        menu.add(content);
        return menu;
    }
    private void showHelp() {
        JOptionPane.showMessageDialog(cards,
                "Move and rotate the colored blocks to fill a whole row.\n"
                + "A completed row disappears! Try to keep your board clear.\n\n"
                + "Classic: survive longer than your opponent.\n"
                + "Battle: clear 2 / 3 / 4 rows to send 1 / 2 / 4 gray rows.\n"
                + "Clear rows to cancel incoming gray rows before they arrive.\n"
                + "Master: consecutive successful clears give one bonus attack.\n"
                + "Win two rounds out of up to three.\n\n"
                + "Hold saves one piece; the outline shows where it will land.\n"
                + "Use the controls under your board. Press P to pause.",
                "How to play", JOptionPane.INFORMATION_MESSAGE);
    }
    private void addMode(JPanel content, GameMode gameMode, String description) {
        JButton choice = button(gameMode.title, () -> startGame(gameMode));
        choice.setAlignmentX(Component.CENTER_ALIGNMENT);
        choice.setMaximumSize(new Dimension(360, 36));
        content.add(choice);
        JLabel caption = label(description, 13, MUTED);
        caption.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(Box.createVerticalStrut(4));
        content.add(caption);
        content.add(Box.createVerticalStrut(14));
    }
    private JPanel playScreen() {
        JPanel play = new JPanel(new BorderLayout(0, 9));
        play.setBackground(BACKGROUND);
        play.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setOpaque(false);
        roundStatus.setHorizontalAlignment(JLabel.CENTER);
        resultStatus.setHorizontalAlignment(JLabel.CENTER);
        header.add(roundStatus);
        header.add(resultStatus);
        play.add(header, BorderLayout.NORTH);
        JPanel boards = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        boards.setOpaque(false);
        boards.add(playerOne);
        boards.add(playerTwo);
        play.add(boards, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        actions.setOpaque(false);
        actions.add(nextRound); actions.add(pause);
        actions.add(button("Restart", () -> { if (mode != null) startGame(mode); }));
        actions.add(button("Menu", this::returnToMenu));
        actions.add(label("P Pause  ·  Esc Menu", 12, MUTED));
        play.add(actions, BorderLayout.SOUTH);
        bind(play, KeyEvent.VK_A, true, () -> act(1, g -> g.move(-1)));
        bind(play, KeyEvent.VK_D, true, () -> act(1, g -> g.move(1)));
        bind(play, KeyEvent.VK_W, false, () -> act(1, Game::rotate));
        bind(play, KeyEvent.VK_S, true, () -> act(1, Game::fall));
        bind(play, KeyEvent.VK_F, false, () -> act(1, Game::hardDrop));
        bind(play, KeyEvent.VK_Q, false, () -> act(1, Game::hold));
        bind(play, KeyEvent.VK_LEFT, true, () -> act(2, g -> g.move(-1)));
        bind(play, KeyEvent.VK_RIGHT, true, () -> act(2, g -> g.move(1)));
        bind(play, KeyEvent.VK_UP, false, () -> act(2, Game::rotate));
        bind(play, KeyEvent.VK_DOWN, true, () -> act(2, Game::fall));
        bind(play, KeyEvent.VK_ENTER, false, () -> act(2, Game::hardDrop));
        bind(play, KeyEvent.VK_SHIFT, false, () -> act(2, Game::hold));
        immediate(play, KeyEvent.VK_P, this::togglePause);
        immediate(play, KeyEvent.VK_ESCAPE, this::returnToMenu);
        return play;
    }
    private void startGame(GameMode selected) {
        clock.stop(); releaseKeys(); paused = false; mode = selected;
        playerTwo.setVisible(selected != GameMode.SOLO);
        solo = selected == GameMode.SOLO ? new Game() : null;
        match = selected == GameMode.SOLO ? null : new DuelMatch(selected);
        playerOne.start(match == null ? solo : match.first());
        if (match != null) playerTwo.start(match.second()); else playerTwo.clear();
        layout.show(cards, "play");
        refresh();
        clock.start();
    }
    private void startNextRound() {
        if (match == null || match.matchOver() || match.result() == DuelMatch.Result.PLAYING) return;
        releaseKeys(); match.nextRound(); paused = false;
        playerOne.start(match.first()); playerTwo.start(match.second());
        refresh(); clock.start();
    }
    private boolean playing() {
        return mode != null && (match != null ? match.result() == DuelMatch.Result.PLAYING
                : solo != null && !solo.isOver());
    }
    private void act(int player, java.util.function.Consumer<Game> action) {
        if (!playing() || paused) return;
        Game game = match == null ? (player == 1 ? solo : null) : (player == 1 ? match.first() : match.second());
        if (game != null) action.accept(game);
    }
    private void tick() {
        if (!playing() || paused) return;
        // Poll both players' queued inputs in one shared EDT tick.
        for (HeldKey key : keys) key.advance();
        if (match != null) match.advance(STEP);
        else {
            solo.advance(STEP);
            if (solo.locked()) solo.finishLock();
        }
        if (!playing()) {
            clock.stop(); releaseKeys();
        }
        refresh();
    }
    private void refresh() {
        playerOne.refresh(match == null ? 0 : match.pendingFirst());
        if (match != null) playerTwo.refresh(match.pendingSecond());
        String header = mode.title;
        String result = paused ? "PAUSED" : " ";
        if (match != null) {
            header += "    |    Round " + match.round() + (mode == GameMode.MASTER ? " / 3" : "")
                    + "    |    Wins " + match.firstWins() + " – " + match.secondWins();
            if (match.result() != DuelMatch.Result.PLAYING) {
                result = "Round: " + resultText(match.result());
                if (match.matchOver()) result = "MATCH OVER  ·  " + resultText(match.matchResult());
            }
        } else if (solo.isOver()) result = "GAME OVER  ·  Score " + solo.score();
        roundStatus.setText(header); resultStatus.setText(result);
        nextRound.setVisible(match != null && match.result() != DuelMatch.Result.PLAYING && !match.matchOver());
        pause.setEnabled(playing()); pause.setText(paused ? "Resume" : "Pause");
        playerOne.setPaused(paused); playerTwo.setPaused(paused);
    }
    private static String resultText(DuelMatch.Result result) {
        return switch (result) {
            case PLAYER_ONE -> "Player 1 wins"; case PLAYER_TWO -> "Player 2 wins";
            case DRAW -> "Draw"; default -> "";
        };
    }
    private void togglePause() {
        if (!playing()) return;
        paused = !paused; releaseKeys();
        if (paused) clock.stop(); else clock.start();
        refresh();
    }
    private void returnToMenu() {
        clock.stop(); releaseKeys();
        playerOne.clear(); playerTwo.clear(); match = null; solo = null; mode = null;
        layout.show(cards, "menu");
    }
    private void bind(JComponent screen, int key, boolean repeat, Runnable action) {
        HeldKey control = new HeldKey(action, repeat);
        keys.add(control);
        for (int mods : new int[]{0, InputEvent.SHIFT_DOWN_MASK}) {
            addBinding(screen, KeyStroke.getKeyStroke(key, mods, false), () -> {
                if (!paused && playing()) control.press();
            });
            addBinding(screen, KeyStroke.getKeyStroke(key, mods, true), control::release);
        }
    }
    private void immediate(JComponent screen, int key, Runnable action) {
        // Run on release to avoid OS key-repeat toggling pause repeatedly.
        for (int mods : new int[]{0, InputEvent.SHIFT_DOWN_MASK}) {
            addBinding(screen, KeyStroke.getKeyStroke(key, mods, true), action);
        }
    }
    private static void addBinding(JComponent screen, KeyStroke key, Runnable action) {
        screen.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, key);
        screen.getActionMap().put(key, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { action.run(); }
        });
    }
    private void releaseKeys() { for (HeldKey key : keys) key.reset(); }
    static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color); label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        return label;
    }
    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setBackground(ACCENT); button.setForeground(BACKGROUND);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setMargin(new Insets(7, 14, 7, 14));
        button.setFocusable(false);
        button.addActionListener(e -> action.run());
        return button;
    }
    private static final class HeldKey {
        final Runnable action;
        final boolean repeats;
        boolean pressed, queued;
        int remaining;
        HeldKey(Runnable action, boolean repeats) { this.action = action; this.repeats = repeats; }
        void press() { if (!pressed) { pressed = true; queued = true; remaining = 150; } }
        void release() { pressed = false; }
        void reset() { pressed = queued = false; remaining = 0; }
        void advance() {
            if (queued) { queued = false; action.run(); return; }
            if (pressed && repeats && (remaining -= STEP) <= 0) { action.run(); remaining += 65; }
        }
    }
    public static void main(String[] args) { SwingUtilities.invokeLater(() -> new DuelApp().show()); }
}
