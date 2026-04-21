package checkers.ai;

import checkers.game.Board;
import checkers.game.Move;
import checkers.game.Piece;
import checkers.game.PieceColor;

import java.util.List;

public class HardAI implements CheckersAI {
    private static final int SEARCH_DEPTH = 5;

    @Override
    public Move chooseMove(Board board, PieceColor color) {
        List<Move> moves = board.getValidMoves(color);
        Move bestMove = null;
        int bestScore = Integer.MIN_VALUE;

        for (Move move : moves) {
            Board next = board.copy();
            next.applyMove(move);
            int score = minimax(next, color.opponent(), color, SEARCH_DEPTH - 1, Integer.MIN_VALUE, Integer.MAX_VALUE);
            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
        }
        return bestMove;
    }

    private int minimax(Board board, PieceColor currentPlayer, PieceColor maximizingPlayer, int depth, int alpha, int beta) {
        List<Move> moves = board.getValidMoves(currentPlayer);
        if (depth == 0 || moves.isEmpty()) {
            return evaluate(board, maximizingPlayer);
        }

        if (currentPlayer == maximizingPlayer) {
            int value = Integer.MIN_VALUE;
            for (Move move : moves) {
                Board next = board.copy();
                next.applyMove(move);
                value = Math.max(value, minimax(next, currentPlayer.opponent(), maximizingPlayer, depth - 1, alpha, beta));
                alpha = Math.max(alpha, value);
                if (alpha >= beta) {
                    break;
                }
            }
            return value;
        }

        int value = Integer.MAX_VALUE;
        for (Move move : moves) {
            Board next = board.copy();
            next.applyMove(move);
            value = Math.min(value, minimax(next, currentPlayer.opponent(), maximizingPlayer, depth - 1, alpha, beta));
            beta = Math.min(beta, value);
            if (alpha >= beta) {
                break;
            }
        }
        return value;
    }

    private int evaluate(Board board, PieceColor perspective) {
        int score = 0;
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(row, col);
                if (piece == null) {
                    continue;
                }
                int value = piece.isKing() ? 175 : 100;
                value += piece.getColor() == PieceColor.BLACK ? row * 4 : (7 - row) * 4;
                score += piece.getColor() == perspective ? value : -value;
            }
        }
        score += board.getValidMoves(perspective).size() * 3;
        score -= board.getValidMoves(perspective.opponent()).size() * 3;
        return score;
    }
}
