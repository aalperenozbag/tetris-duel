package duel;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Random;
import java.util.function.Supplier;
import javax.swing.SwingUtilities;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.io.File;
import javax.imageio.ImageIO;

public final class EngineTests {
    private static int checks;
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }
    private static Object get(Object object, String name) throws Exception {
        Field f = object.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(object);
    }
    private static void set(Object object, String name, Object value) throws Exception {
        Field f = object.getClass().getDeclaredField(name);
        f.setAccessible(true); f.set(object, value);
    }
    private static Board board(Game game) throws Exception { return (Board) get(game, "board"); }
    private static Piece[][] cells(Board board) throws Exception { return (Piece[][]) get(board, "cells"); }
    private static Object call(Object object, String name, Class<?>[] types, Object... args) throws Exception {
        var method = object.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(object, args);
    }
    private static void press(javax.swing.JComponent screen, int key, int modifiers, boolean release) {
        var stroke = javax.swing.KeyStroke.getKeyStroke(key, modifiers, release);
        Object actionKey = screen.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).get(stroke);
        check(actionKey != null, "keyboard binding " + stroke);
        screen.getActionMap().get(actionKey).actionPerformed(new java.awt.event.ActionEvent(screen, 0, "test"));
    }
    // Set up vertical I and a four-row well, or a two-row O well.
    private static void clearFixture(Game game, int rows) throws Exception {
        Piece[][] cells = cells(board(game));
        for (Piece[] row : cells) java.util.Arrays.fill(row, null);
        if (rows >= 3) {
            for (int y = 20 - rows; y < 20; y++) for (int x = 0; x < 10; x++) if (x != 5) cells[y][x] = Piece.GARBAGE;
            set(game, "active", Piece.I); set(game, "turn", 1); set(game, "left", 3); set(game, "top", 0);
        } else {
            for (int y = 20 - rows; y < 20; y++) for (int x = 0; x < 10; x++) if (x != 4 && x != 5) cells[y][x] = Piece.GARBAGE;
            set(game, "active", Piece.O); set(game, "turn", 0); set(game, "left", 4); set(game, "top", 0);
        }
        set(game, "over", false);
        game.hardDrop();
        check(game.locked(), "fixture locks");
    }
    public static void main(String[] args) throws Exception {
        PieceSequence seq = new PieceSequence();
        Supplier<Piece> a = seq.playerPieces(), b = seq.playerPieces();
        for (int bag = 0; bag < 10; bag++) {
            HashSet<Piece> seen = new HashSet<>();
            for (int i = 0; i < 7; i++) {
                Piece p = a.get(); seen.add(p); check(p == b.get(), "shared sequence");
            }
            check(seen.size() == 7 && !seen.contains(Piece.GARBAGE), "seven unique playable pieces");
        }
        Board board = new Board();
        check(!board.fits(Piece.O, 0, -1, 0), "wall collision");
        check(!board.fits(Piece.O, 0, 0, 19), "floor collision");
        board.lock(Piece.O, 0, 0, 18);
        check(!board.fits(Piece.O, 0, 0, 18), "locked cell collision");
        check(board.addGarbage(3), "garbage fits");
        check(board.at(0, 17) == Piece.O && board.at(3, 19) == null, "garbage shifts and has hole");
        check(board.at(0, 19) == Piece.GARBAGE, "gray obstacle");
        cells(board)[0][0] = Piece.O;
        check(!board.addGarbage(3), "overflow detected");

        Game g = new Game(() -> Piece.I, GameMode.EASY);
        g.rotate(); for (int i = 0; i < 10; i++) g.move(-1);
        int before = (int) get(g, "left"); g.rotate();
        check((int) get(g, "turn") == 2 && (int) get(g, "left") > before, "wall kick");
        check(g.ghost() != null, "ghost available");
        Game hold = new Game(new PieceSequence().playerPieces(), GameMode.EASY);
        Piece original = (Piece) get(hold, "active");
        hold.hold(); check(hold.heldPiece() == original && !hold.holdAvailable(), "first hold");
        Piece after = (Piece) get(hold, "active");
        hold.hold(); check(get(hold, "active") == after, "hold limited");
        hold.hardDrop(); hold.finishLock(); check(hold.holdAvailable(), "hold reset");
        hold.hold(); check(get(hold, "active") == original, "swap stored piece");

        Game delay = new Game(() -> Piece.O, GameMode.EASY);
        for (int i = 0; i < 30; i++) delay.fall();
        delay.advance(300); check(!delay.locked(), "lock delay");
        delay.advance(50); check(delay.locked(), "lock after delay");

        DuelMatch battle = new DuelMatch(GameMode.BATTLE, new Random(1));
        clearFixture(battle.first(), 4);
        check(battle.first().attack() == 4 && battle.first().score() == 800, "four line attack and score");
        battle.resolveLocks();
        check(battle.pendingSecond() == 4 && battle.first().sent() == 4, "attack queues");
        clearFixture(battle.second(), 2);
        battle.resolveLocks();
        check(battle.pendingSecond() == 0 && battle.second().cancelled() == 1 && battle.second().received() == 3,
                "one cancelled, three applied");
        check(battle.pendingFirst() == 0, "no excess outgoing attack");
        int gray = 0;
        for (int x = 0; x < 10; x++) if (battle.second().at(x, 19) == Piece.GARBAGE) gray++;
        check(gray == 9, "exactly one hole");
        DuelMatch simultaneous = new DuelMatch(GameMode.BATTLE, new Random(2));
        clearFixture(simultaneous.first(), 4); clearFixture(simultaneous.second(), 4);
        simultaneous.resolveLocks();
        check(simultaneous.first().received() == 4 && simultaneous.second().received() == 4, "symmetric same-tick attacks");
        check(simultaneous.first().sent() == 4 && simultaneous.second().sent() == 4, "symmetric sent totals");

        DuelMatch overflow = new DuelMatch(GameMode.BATTLE, new Random(3));
        clearFixture(overflow.first(), 4); overflow.resolveLocks();
        cells(board(overflow.second()))[0][0] = Piece.O;
        overflow.second().hardDrop(); overflow.resolveLocks(); overflow.checkRound();
        check(overflow.second().isOver() && overflow.result() == DuelMatch.Result.PLAYER_ONE, "garbage top-out ends round");
        DuelMatch defense = new DuelMatch(GameMode.BATTLE, new Random(4));
        clearFixture(defense.first(), 2); defense.resolveLocks();
        clearFixture(defense.second(), 4); defense.resolveLocks();
        check(defense.second().cancelled() == 1 && defense.pendingFirst() == 3, "four attacks minus one queued = three");
        Game one = new Game(() -> Piece.O, GameMode.BATTLE);
        clearFixture(one, 1); check(one.attack() == 0 && one.score() == 100, "single line scores but no attack");

        Game triple = new Game(() -> Piece.I, GameMode.BATTLE);
        clearFixture(triple, 3); check(triple.attack() == 2 && triple.score() == 500, "triple clear attack and score");
        check(GameMode.BATTLE.gravityDelay(30) == GameMode.BATTLE.gravityDelay(0), "Battle fixed speed");

        Game classic = new Game(() -> Piece.O, GameMode.EASY);
        clearFixture(classic, 4); check(classic.attack() == 0, "classic has no attacks");
        check(GameMode.EASY.gravityDelay(10) < GameMode.EASY.gravityDelay(0), "classic speeds up");
        check(GameMode.MASTER.gravityDelay(0) < GameMode.BATTLE.gravityDelay(0), "master starts faster");
        Game master = new Game(() -> Piece.O, GameMode.MASTER);
        clearFixture(master, 2); check(master.attack() == 1, "first clear no combo");
        master.finishLock(); clearFixture(master, 2); check(master.attack() == 2 && master.combo() == 2, "combo bonus");
        master.finishLock(); master.hardDrop(); check(master.combo() == 0, "combo reset");

        DuelMatch series = new DuelMatch(GameMode.MASTER);
        set(series.second(), "over", true); series.checkRound();
        check(series.firstWins() == 1 && !series.matchOver(), "master needs two wins");
        series.checkRound(); check(series.firstWins() == 1, "result counted once");
        series.nextRound(); check(series.round() == 2 && series.firstWins() == 1, "new boards keep wins");
        set(series.second(), "over", true); series.checkRound();
        check(series.matchOver() && series.matchResult() == DuelMatch.Result.PLAYER_ONE, "match winner");
        series.nextRound(); check(series.round() == 2, "finished match cannot advance");
        DuelMatch draw = new DuelMatch(GameMode.MASTER);
        for (int i = 0; i < 3; i++) {
            set(draw.first(), "over", true); set(draw.second(), "over", true); draw.checkRound();
            check(draw.result() == DuelMatch.Result.DRAW, "simultaneous loss draw");
            if (i < 2) draw.nextRound();
        }
        check(draw.matchOver() && draw.matchResult() == DuelMatch.Result.DRAW, "three drawn rounds");
        // Construct the real Swing components and perform layout/paint in headless mode.
        SwingUtilities.invokeAndWait(() -> {
            try {
                PlayerPanel panel = new PlayerPanel("PLAYER 1", "A / D Move", "F Hard drop", DuelApp.ACCENT);
                panel.start(new Game(new PieceSequence().playerPieces(), GameMode.BATTLE)); panel.refresh(4); panel.setSize(panel.getPreferredSize());
                layout(panel);
                BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = image.createGraphics(); panel.paint(graphics); graphics.dispose();
                check(image.getWidth() > 250 && image.getHeight() > 400, "Swing panel rendered");
                if (args.length > 0) ImageIO.write(image, "png", new File(args[0]));
                panel.setRoundState(false, true, DuelMatch.Result.PLAYING, 1); panel.clear();
                DuelApp nav = new DuelApp();
                call(nav, "buildScreens", new Class<?>[0]);
                javax.swing.JPanel cards = (javax.swing.JPanel) get(nav, "cards");
                check(cards.getComponentCount() == 4, "all four screens created");
                cards.setSize(cards.getPreferredSize()); layout(cards);
                check(buttons(cards.getComponent(0)).equals(java.util.List.of("Play", "How to play", "Exit")), "simple main menu");
                findButton(cards.getComponent(0), "Play").doClick(0);
                check(cards.getComponent(1).isVisible(), "Play opens mode chooser");
                findButton(cards.getComponent(1), "Back").doClick(0);
                check(cards.getComponent(0).isVisible(), "Back returns home");
                findButton(cards.getComponent(0), "How to play").doClick(0);
                check(cards.getComponent(2).isVisible(), "help opens");
                findButton(cards.getComponent(2), "Back").doClick(0);
                check(cards.getComponent(0).isVisible(), "help back returns home");
                check(findButton(cards.getComponent(0), "Statistics") == null, "no statistics screen");
                for (String name : new String[]{"menu", "modes", "help"}) {
                    call(nav, "navigate", new Class<?>[]{String.class}, name);
                    layout(cards);
                    if (args.length > 1) render(cards, new File(args[1], name + ".png"));
                }
                check(buttons(cards.getComponent(1)).equals(java.util.List.of("Play", "Play", "Play", "Back")), "mode chooser contains three play actions");
                for (GameMode mode : GameMode.values()) {
                    call(nav, "startGame", new Class<?>[]{GameMode.class}, mode);
                    layout(cards);
                    if (args.length > 1) render(cards, new File(args[1], mode.name().toLowerCase() + ".png"));
                    call(nav, "beginRound", new Class<?>[0]);
                    ((javax.swing.Timer) get(nav, "clock")).stop();
                    layout(cards);
                    if (args.length > 1) render(cards, new File(args[1], mode.name().toLowerCase() + "-playing.png"));
                }
                call(nav, "returnToMenu", new Class<?>[0]);
                // Exercise the real key bindings and EDT clock without requiring a physical display.
                DuelApp app = new DuelApp();
                javax.swing.JComponent screen = (javax.swing.JComponent) call(app, "playScreen", new Class<?>[0]);
                call(app, "startGame", new Class<?>[]{GameMode.class}, GameMode.MASTER);
                check((boolean) get(app, "ready"), "ready screen before gravity");
                PlayerPanel currentPanel = (PlayerPanel) get(app, "playerOne");
                check("READY".equals(get(currentPanel, "overlay")), "ready overlay");
                call(app, "beginRound", new Class<?>[0]);
                check("".equals(get(currentPanel, "overlay")), "start removes overlay");
                javax.swing.Timer clock = (javax.swing.Timer) get(app, "clock");
                clock.stop();
                DuelMatch m = (DuelMatch) get(app, "match");
                int x1 = (int) get(m.first(), "left"), x2 = (int) get(m.second(), "left");
                press(screen, java.awt.event.KeyEvent.VK_A, 0, false);
                press(screen, java.awt.event.KeyEvent.VK_RIGHT, java.awt.event.InputEvent.SHIFT_DOWN_MASK, false);
                call(app, "tick", new Class<?>[0]);
                check((int) get(m.first(), "left") == x1 - 1 && (int) get(m.second(), "left") == x2 + 1,
                        "same-tick keyboard movement");
                press(screen, java.awt.event.KeyEvent.VK_A, 0, true);
                press(screen, java.awt.event.KeyEvent.VK_RIGHT, java.awt.event.InputEvent.SHIFT_DOWN_MASK, true);
                press(screen, java.awt.event.KeyEvent.VK_F, 0, false);
                press(screen, java.awt.event.KeyEvent.VK_ENTER, 0, false);
                call(app, "tick", new Class<?>[0]);
                check(!m.first().locked() && !m.second().locked(), "hard drops resolved in same tick");
                boolean bottom = false;
                for (int x = 0; x < Board.WIDTH; x++) bottom |= m.first().at(x, 19) != null;
                check(bottom, "hard drop placed a block");
                call(app, "togglePause", new Class<?>[0]);
                check((boolean) get(app, "paused") && !clock.isRunning(), "paused clock");
                check("PAUSED".equals(get(currentPanel, "overlay")), "pause overlay");
                int pausedTop = (int) get(m.first(), "top");
                call(app, "tick", new Class<?>[0]);
                check((int) get(m.first(), "top") == pausedTop, "paused game frozen");
                call(app, "togglePause", new Class<?>[0]); clock.stop();
                check(!(boolean) get(app, "paused"), "resume");
                check("".equals(get(currentPanel, "overlay")), "resume clears overlay");
                call(app, "startGame", new Class<?>[]{GameMode.class}, GameMode.BATTLE); clock.stop();
                DuelMatch restarted = (DuelMatch) get(app, "match");
                check(restarted != m && restarted.round() == 1 && restarted.pendingFirst() == 0, "restart clears state");
                check((boolean) get(app, "ready") && !clock.isRunning(), "restart waits for both players");
                check(GameMode.values().length == 3, "exactly three duel modes");
                PlayerPanel firstPanel = (PlayerPanel) get(app, "playerOne");
                check(((javax.swing.JLabel) get(firstPanel, "incoming")).isVisible()
                        && !((javax.swing.JLabel) get(firstPanel, "combo")).isVisible(), "Battle displays attacks but not combo");
                call(app, "startGame", new Class<?>[]{GameMode.class}, GameMode.EASY);
                check(!((javax.swing.JLabel) get(firstPanel, "incoming")).isVisible()
                        && !((javax.swing.JLabel) get(firstPanel, "combo")).isVisible(), "Easy hides attack and combo");
                call(app, "startGame", new Class<?>[]{GameMode.class}, GameMode.MASTER);
                check(((javax.swing.JLabel) get(firstPanel, "incoming")).isVisible()
                        && ((javax.swing.JLabel) get(firstPanel, "combo")).isVisible(), "Master shows both attack and combo");
                call(app, "beginRound", new Class<?>[0]); clock.stop();
                DuelMatch current = (DuelMatch) get(app, "match");
                set(current.second(), "over", true);
                call(app, "tick", new Class<?>[0]);
                check(((javax.swing.JButton) get(app, "nextRound")).isVisible(), "next round available");
                call(app, "startNextRound", new Class<?>[0]);
                check(current.round() == 2 && current.firstWins() == 1 && (boolean) get(app, "ready"), "round two waits for ready");

                call(app, "startGame", new Class<?>[]{GameMode.class}, GameMode.EASY);
                call(app, "beginRound", new Class<?>[0]); clock.stop();
                DuelMatch easyMatch = (DuelMatch) get(app, "match");
                set(easyMatch.second(), "over", true);
                call(app, "tick", new Class<?>[0]); call(app, "tick", new Class<?>[0]);
                check(easyMatch.matchOver() && easyMatch.matchResult() == DuelMatch.Result.PLAYER_ONE
                        && easyMatch.firstWins() == 1 && !clock.isRunning(), "completed match stops once");
                check(((javax.swing.JButton) get(app, "restart")).getText().equals("Play again"), "finished match offers replay");
                check("WINNER".equals(get(firstPanel, "overlay")), "winner overlay");
                call(app, "returnToMenu", new Class<?>[0]);
                check(get(app, "mode") == null && !clock.isRunning(), "menu stops clock");

            } catch (Exception e) { throw new RuntimeException(e); }
        });
        System.out.println("PASS: " + checks + " checks");
    }
    private static javax.swing.JButton findButton(java.awt.Component c, String name) {
        if (c instanceof javax.swing.JButton b && b.getText().equals(name)) return b;
        if (c instanceof java.awt.Container container) for (java.awt.Component child : container.getComponents()) {
            javax.swing.JButton found = findButton(child, name);
            if (found != null) return found;
        }
        return null;
    }
    private static java.util.List<String> buttons(java.awt.Component c) {
        java.util.List<String> names = new java.util.ArrayList<>();
        if (c instanceof javax.swing.JButton b) names.add(b.getText());
        if (c instanceof java.awt.Container container) for (java.awt.Component child : container.getComponents()) names.addAll(buttons(child));
        return names;
    }
    private static void render(java.awt.Container c, File out) throws Exception {
        BufferedImage image = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics(); c.paint(g); g.dispose(); ImageIO.write(image, "png", out);
    }
    private static void layout(java.awt.Container c) {
        c.doLayout();
        for (java.awt.Component child : c.getComponents()) if (child instanceof java.awt.Container container) layout(container);
    }
}
