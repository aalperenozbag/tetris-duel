package duel;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public final class DuelApp {
    static final Color BACKGROUND = new Color(0x121827);
    static final Color PANEL = new Color(0x202C40);
    static final Color TEXT = new Color(0xF5F7FC);
    static final Color MUTED = new Color(0xBEC9DD);
    static final Color ACCENT = new Color(0x72E2CA);
    static final Color GOLD = new Color(0xF5D46B);
    static final Color P2 = new Color(0x91B4FF);
    static final Color RED = new Color(0xFF9DA8);
    private static final int STEP = 20;
    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final PlayerPanel playerOne = new PlayerPanel("PLAYER 1",
            "A / D Move  ·  W Rotate  ·  S Drop", "F Hard drop  ·  Q Hold", ACCENT);
    private final PlayerPanel playerTwo = new PlayerPanel("PLAYER 2",
            "← / → Move  ·  ↑ Rotate  ·  ↓ Drop", "Enter Hard drop  ·  Shift Hold", P2);
    private final List<HeldKey> keys = new ArrayList<>();
    private final Timer clock = new Timer(STEP, e -> tick());
    private final JLabel roundStatus = label("", 18, TEXT);
    private final JLabel resultStatus = label("", 21, GOLD);
    private final JButton nextRound = button("Next round", this::startNextRound);
    private final JButton startRound = button("Start round", this::beginRound);
    private final JButton pause = button("Pause", this::togglePause);
    private final JButton restart = button("Restart", () -> { if (this.mode != null) startGame(this.mode); });
    private DuelMatch match;
    private GameMode mode;
    private boolean paused, ready;
    private JFrame frame;

    private void buildScreens() {
        cards.add(menu(), "menu");
        cards.add(modeScreen(), "modes");
        cards.add(helpScreen(), "help");
        cards.add(playScreen(), "play");
        cards.setPreferredSize(new Dimension(860, 650));
        navigate("menu");
    }

    private void show() {
        buildScreens();
        frame = new JFrame("Tetris Duel");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(cards);
        frame.addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent event) {
                releaseKeys();
                // Both players get a fair pause if the game loses focus.
                if (playing() && !paused && !ready) togglePause();
            }
        });
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void navigate(String screen) {
        layout.show(cards, screen);
    }

    private JPanel menu() {
        JPanel page = page();
        JPanel content = column();
        content.add(new DuelMark());
        center(content, label("Tetris Duel", 48, TEXT));
        center(content, label("Two players. One keyboard.", 17, MUTED));
        content.add(Box.createVerticalStrut(28));
        menuButton(content, "Play", ACCENT, () -> navigate("modes"));
        menuButton(content, "How to play", PANEL, () -> navigate("help"));
        menuButton(content, "Exit", PANEL, () -> {
            if (frame != null) frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING));
        });
        page.add(content);
        return page;
    }

    private JPanel modeScreen() {
        JPanel page = page();
        JPanel content = column();
        center(content, label("Choose your mode", 32, TEXT));
        center(content, label("Choose a challenge together.", 15, MUTED));
        content.add(Box.createVerticalStrut(22));
        modeCard(content, GameMode.EASY, ACCENT, "No attacks · speed increases as you clear rows");
        modeCard(content, GameMode.BATTLE, GOLD, "Send gray rows · cancel incoming attacks");
        modeCard(content, GameMode.MASTER, RED, "Faster play · combo attacks · first to two wins");
        content.add(Box.createVerticalStrut(8));
        menuButton(content, "Back", PANEL, () -> navigate("menu"));
        page.add(content);
        return page;
    }

    private void modeCard(JPanel content, GameMode gameMode, Color accent, String line) {
        JPanel row = new JPanel(new BorderLayout(22, 0));
        row.setBackground(PANEL);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                BorderFactory.createEmptyBorder(13, 19, 13, 15)));
        JPanel copy = column();
        copy.add(label(gameMode.title, 23, accent));
        copy.add(Box.createVerticalStrut(5));
        copy.add(label(line, 14, TEXT));

        row.add(copy, BorderLayout.CENTER);
        JButton select = styledButton("Play", accent, () -> startGame(gameMode));
        select.getAccessibleContext().setAccessibleName("Play " + gameMode.title);
        select.setPreferredSize(new Dimension(90, 40));
        JPanel buttonHolder = new JPanel(new GridBagLayout());
        buttonHolder.setOpaque(false);
        buttonHolder.add(select);
        row.add(buttonHolder, BorderLayout.EAST);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.setMaximumSize(new Dimension(650, 96));
        row.setPreferredSize(new Dimension(650, 96));
        content.add(row);
        content.add(Box.createVerticalStrut(10));
    }

    private JPanel helpScreen() {
        JPanel page = page();
        JPanel content = column();
        center(content, label("How to play", 32, TEXT));
        content.add(Box.createVerticalStrut(12));
        center(content, label("Fill a row with blocks to clear it. Keep your board from filling up.", 15, MUTED));
        content.add(Box.createVerticalStrut(18));
        JPanel controls = new JPanel(new GridLayout(1, 2, 12, 0));
        controls.setOpaque(false);
        controls.add(infoCard("PLAYER 1", ACCENT, new String[]{
                "A / D   Move", "W   Rotate", "S   Soft drop", "F   Hard drop", "Q   Hold"}));
        controls.add(infoCard("PLAYER 2", P2, new String[]{
                "← / →   Move", "↑   Rotate", "↓   Soft drop", "Enter   Hard drop", "Shift   Hold"}));
        controls.setMaximumSize(new Dimension(650, 176));
        controls.setPreferredSize(new Dimension(650, 176));
        center(content, controls);
        content.add(Box.createVerticalStrut(12));
        JPanel rules = infoCard("Remember", GOLD, new String[]{
                "Ghost: shows the landing position. Hold: save a block.",
                "Battle: clear 2 / 3 / 4 rows to send 1 / 2 / 4 gray rows.",
                "Clear rows to cancel incoming attacks before they arrive.",
                "Master: consecutive clears add one attack. Win two rounds!",
                "P   Pause or resume       Esc   Main menu"});
        rules.setMaximumSize(new Dimension(650, 178));
        rules.setPreferredSize(new Dimension(650, 178));
        center(content, rules);
        content.add(Box.createVerticalStrut(14));
        menuButton(content, "Back", PANEL, () -> navigate("menu"));
        page.add(content);
        return page;
    }

    private static JPanel page() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(BACKGROUND);
        p.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        return p;
    }
    private static JPanel column() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }
    private static void center(JPanel p, JComponent c) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(c);
    }
    private static JPanel infoCard(String title, Color accent, String[] lines) {
        JPanel card = column();
        card.setOpaque(true);
        card.setBackground(PANEL);
        card.setBorder(BorderFactory.createEmptyBorder(12, 15, 12, 15));
        card.add(label(title, 16, accent));
        card.add(Box.createVerticalStrut(7));
        for (String line : lines) {
            card.add(label(line, 13, TEXT));
            card.add(Box.createVerticalStrut(2));
        }
        return card;
    }
    private static void menuButton(JPanel content, String text, Color color, Runnable action) {
        JButton b = styledButton(text, color, action);
        b.setMaximumSize(new Dimension(300, 48));
        b.setPreferredSize(new Dimension(300, 48));
        center(content, b);
        content.add(Box.createVerticalStrut(9));
    }

    private JPanel playScreen() {
        JPanel play = new JPanel(new BorderLayout(0, 9));
        play.setFocusable(true);
        play.setBackground(BACKGROUND);
        play.setBorder(BorderFactory.createEmptyBorder(13, 12, 13, 12));
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setOpaque(false);
        roundStatus.setHorizontalAlignment(JLabel.CENTER);
        resultStatus.setHorizontalAlignment(JLabel.CENTER);
        header.add(roundStatus); header.add(resultStatus);
        play.add(header, BorderLayout.NORTH);
        JPanel boards = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 0));
        boards.setOpaque(false);
        boards.add(playerOne); boards.add(playerTwo);
        play.add(boards, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        actions.setOpaque(false);
        actions.add(startRound); actions.add(nextRound); actions.add(pause); actions.add(restart);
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
        clock.stop(); releaseKeys(); paused = false; ready = true;
        mode = selected; match = new DuelMatch(selected);
        playerOne.start(match.first()); playerTwo.start(match.second());
        navigate("play"); refresh();
    }
    private void beginRound() {
        if (!ready || !playing()) return;
        ready = false; releaseKeys(); refresh(); clock.start();
    }
    private void startNextRound() {
        if (match == null || match.matchOver() || match.result() == DuelMatch.Result.PLAYING) return;
        releaseKeys(); match.nextRound(); paused = false; ready = true;
        playerOne.start(match.first()); playerTwo.start(match.second());
        refresh();
    }
    private boolean playing() {
        return match != null && match.result() == DuelMatch.Result.PLAYING;
    }
    private void act(int player, java.util.function.Consumer<Game> action) {
        if (!playing() || paused || ready) return;
        action.accept(player == 1 ? match.first() : match.second());
    }
    private void tick() {
        if (!playing() || paused || ready) return;
        for (HeldKey key : keys) key.advance();
        match.advance(STEP);
        if (!playing()) {
            clock.stop(); releaseKeys();
        }
        refresh();
    }
    private void refresh() {
        if (match == null) return;
        playerOne.refresh(match.pendingFirst()); playerTwo.refresh(match.pendingSecond());
        String header = mode.title;
        String result = ready ? "Ready? Press Start round" : paused ? "PAUSED" : " ";
        if (mode == GameMode.MASTER) {
            header += "    |    Round " + match.round() + " / 3    |    Wins "
                    + match.firstWins() + " – " + match.secondWins();
        }
        if (match.result() != DuelMatch.Result.PLAYING) {
            result = match.matchOver() ? "MATCH OVER  ·  " + resultText(match.matchResult())
                    : "Round " + match.round() + "  ·  " + resultText(match.result());
        }
        roundStatus.setText(header); resultStatus.setText(result);
        startRound.setVisible(ready);
        nextRound.setVisible(!playing() && !match.matchOver());
        pause.setVisible(playing() && !ready); pause.setText(paused ? "Resume" : "Pause");
        restart.setText(match.matchOver() ? "Play again" : "Restart");
        playerOne.setRoundState(ready, paused, match.result(), 1);
        playerTwo.setRoundState(ready, paused, match.result(), 2);
    }
    private static String resultText(DuelMatch.Result result) {
        return switch (result) {
            case PLAYER_ONE -> "Player 1 wins!"; case PLAYER_TWO -> "Player 2 wins!";
            case DRAW -> "Draw"; default -> "";
        };
    }
    private void togglePause() {
        if (!playing() || ready) return;
        paused = !paused; releaseKeys();
        if (paused) clock.stop(); else clock.start();
        refresh();
    }
    private void returnToMenu() {
        clock.stop(); releaseKeys();
        playerOne.clear(); playerTwo.clear(); match = null; mode = null;
        ready = paused = false;
        navigate("menu");
    }
    private void bind(JComponent screen, int key, boolean repeat, Runnable action) {
        HeldKey control = new HeldKey(action, repeat);
        keys.add(control);
        for (int mods : new int[]{0, InputEvent.SHIFT_DOWN_MASK}) {
            addBinding(screen, KeyStroke.getKeyStroke(key, mods, false), () -> {
                if (!paused && !ready && playing()) control.press();
            });
            addBinding(screen, KeyStroke.getKeyStroke(key, mods, true), control::release);
        }
    }
    private void immediate(JComponent screen, int key, Runnable action) {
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
    private static JButton styledButton(String text, Color color, Runnable action) {
        JButton b = new JButton(text);
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        b.setBackground(color); b.setForeground(color.equals(PANEL) ? TEXT : BACKGROUND);
        b.setOpaque(true); b.setContentAreaFilled(true);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(
                color.equals(PANEL) ? new Color(0x3D4D64) : color, 1),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> action.run());
        return b;
    }
    private static JButton button(String text, Runnable action) {
        JButton b = styledButton(text, ACCENT, action);
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        b.setFocusable(false); // Keep Enter and arrow keys available for player 2.
        return b;
    }
    // Original decorative duel mark made from geometric blocks.
    private static final class DuelMark extends JComponent {
        DuelMark() {
            setPreferredSize(new Dimension(134, 70)); setMaximumSize(new Dimension(134, 70));
            setAlignmentX(Component.CENTER_ALIGNMENT);
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int c = 18;
            int[][] left = {{0, 0}, {0, 1}, {1, 1}, {1, 2}};
            int[][] right = {{1, 0}, {1, 1}, {0, 1}, {0, 2}};
            g.setColor(ACCENT);
            for (int[] p : left) g.fillRoundRect(14+p[0]*c, 7+p[1]*c, c-2, c-2, 5, 5);
            g.setColor(P2);
            for (int[] p : right) g.fillRoundRect(85+p[0]*c, 7+p[1]*c, c-2, c-2, 5, 5);
            g.setColor(MUTED); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13)); g.drawString("VS", 57, 37);
        }
    }
    private static final class HeldKey {
        final Runnable action; final boolean repeats;
        boolean pressed, queued; int remaining;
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
