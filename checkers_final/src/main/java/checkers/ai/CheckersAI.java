package checkers.ai;

import checkers.game.Board;
import checkers.game.Move;
import checkers.game.PieceColor;

public interface CheckersAI {
    Move chooseMove(Board board, PieceColor color);
}
