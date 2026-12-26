package duel;

enum GameMode {
    SOLO("Solo practice", false, false, 650, true),
    CLASSIC("Classic Duel", false, false, 650, true),
    BATTLE("Battle", true, false, 650, false),
    MASTER("Master Battle", true, true, 450, true);

    final String title;
    final boolean attacks, combo;
    private final int startDelay;
    private final boolean accelerates;

    GameMode(String title, boolean attacks, boolean combo, int startDelay, boolean accelerates) {
        this.title = title;
        this.attacks = attacks;
        this.combo = combo;
        this.startDelay = startDelay;
        this.accelerates = accelerates;
    }

    int gravityDelay(int lines) {
        return accelerates ? Math.max(100, startDelay - 65 * (lines / 10)) : startDelay;
    }

    int level(int lines) {
        return accelerates ? 1 + lines / 10 : 1;
    }
}
