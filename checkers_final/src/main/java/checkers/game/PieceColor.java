package checkers.game;

public enum PieceColor {
    RED(-1),
    BLACK(1);

    private final int forwardStep;

    PieceColor(int forwardStep) {
        this.forwardStep = forwardStep;
    }

    public int forwardStep() {
        return forwardStep;
    }

    public PieceColor opponent() {
        return this == RED ? BLACK : RED;
    }
}
