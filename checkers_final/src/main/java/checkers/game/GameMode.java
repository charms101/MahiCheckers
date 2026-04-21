package checkers.game;

public enum GameMode {
    LOCAL,
    SOLO_EASY,
    SOLO_MEDIUM,
    SOLO_HARD,
    ONLINE_HOST,
    ONLINE_CLIENT;

    public boolean isSolo() {
        return this == SOLO_EASY || this == SOLO_MEDIUM || this == SOLO_HARD;
    }

    public boolean isOnline() {
        return this == ONLINE_HOST || this == ONLINE_CLIENT;
    }
}
