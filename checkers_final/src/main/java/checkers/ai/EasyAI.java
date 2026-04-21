package checkers.ai;

import checkers.game.Board;
import checkers.game.Move;
import checkers.game.PieceColor;

import java.util.List;
import java.util.Random;

public class EasyAI implements CheckersAI {
    private final Random random = new Random();

    @Override
    public Move chooseMove(Board board, PieceColor color) {
        List<Move> moves = board.getValidMoves(color);
        if (moves.isEmpty()) {
            return null;
        }
        return moves.get(random.nextInt(moves.size()));
    }
}
