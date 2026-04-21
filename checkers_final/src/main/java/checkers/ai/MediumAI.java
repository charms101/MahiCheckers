package checkers.ai;

import checkers.game.Board;
import checkers.game.Move;
import checkers.game.Piece;
import checkers.game.PieceColor;

import java.util.Comparator;
import java.util.List;
import java.util.Random;

public class MediumAI implements CheckersAI {
    private final Random random = new Random();

    @Override
    public Move chooseMove(Board board, PieceColor color) {
        List<Move> moves = board.getValidMoves(color);
        if (moves.isEmpty()) {
            return null;
        }

        // Medium mode prefers captures, promotions, and moves that improve board position.
        return moves.stream()
                .max(Comparator.comparingInt(move -> scoreMove(board, move)))
                .orElse(moves.get(random.nextInt(moves.size())));
    }

    private int scoreMove(Board board, Move move) {
        int score = move.capturedPositions().size() * 100;
        Piece movingPiece = board.getPiece(move.start().row(), move.start().col());
        if (movingPiece != null && !movingPiece.isKing()) {
            if (movingPiece.getColor() == PieceColor.BLACK && move.end().row() == 7) {
                score += 60;
            } else if (movingPiece.getColor() == PieceColor.RED && move.end().row() == 0) {
                score += 60;
            }
        }
        score += move.end().row() * (movingPiece != null && movingPiece.getColor() == PieceColor.BLACK ? 4 : -4);
        return score;
    }
}
