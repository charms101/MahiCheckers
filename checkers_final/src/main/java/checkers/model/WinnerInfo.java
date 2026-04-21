package checkers.model;

public record WinnerInfo(
        String username,
        String title,
        String message,
        boolean playerWon
) {
}
