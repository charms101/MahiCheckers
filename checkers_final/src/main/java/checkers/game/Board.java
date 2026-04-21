package checkers.game;

import java.util.ArrayList;
import java.util.List;

public class Board {
    private final Piece[][] grid;

    public Board() {
        this.grid = new Piece[8][8];
        initializePieces();
    }

    private Board(Piece[][] grid) {
        this.grid = grid;
    }

    public Piece getPiece(int row, int col) {
        return isInside(row, col) ? grid[row][col] : null;
    }

    public List<Move> getValidMoves(PieceColor color) {
        List<Move> captures = new ArrayList<>();
        List<Move> normalMoves = new ArrayList<>();

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = grid[row][col];
                if (piece == null || piece.getColor() != color) {
                    continue;
                }
                Position start = new Position(row, col);
                captures.addAll(getCaptureMoves(start));
                normalMoves.addAll(getSimpleMoves(start));
            }
        }

        // Checkers requires captures when at least one piece can jump.
        return captures.isEmpty() ? normalMoves : captures;
    }

    public List<Move> getValidMovesForPiece(Position position, PieceColor color) {
        List<Move> allMoves = getValidMoves(color);
        return allMoves.stream()
                .filter(move -> move.start().equals(position))
                .toList();
    }

    public MoveResult applyMove(Move move) {
        Position start = move.start();
        Position end = move.end();
        Piece piece = grid[start.row()][start.col()];
        grid[start.row()][start.col()] = null;
        boolean crowned = false;

        for (Position captured : move.capturedPositions()) {
            grid[captured.row()][captured.col()] = null;
        }

        if (!piece.isKing()) {
            if (piece.getColor() == PieceColor.RED && end.row() == 0) {
                piece.crown();
                crowned = true;
            } else if (piece.getColor() == PieceColor.BLACK && end.row() == 7) {
                piece.crown();
                crowned = true;
            }
        }

        grid[end.row()][end.col()] = piece;
        return new MoveResult(piece.getColor().opponent(), crowned);
    }

    public boolean hasPieces(PieceColor color) {
        for (Piece[] row : grid) {
            for (Piece piece : row) {
                if (piece != null && piece.getColor() == color) {
                    return true;
                }
            }
        }
        return false;
    }

    public Board copy() {
        Piece[][] clone = new Piece[8][8];
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                clone[row][col] = grid[row][col] == null ? null : grid[row][col].copy();
            }
        }
        return new Board(clone);
    }

    private void initializePieces() {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 8; col++) {
                if (isPlayableTile(row, col)) {
                    grid[row][col] = new Piece(PieceColor.BLACK);
                }
            }
        }
        for (int row = 5; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                if (isPlayableTile(row, col)) {
                    grid[row][col] = new Piece(PieceColor.RED);
                }
            }
        }
    }

    private List<Move> getSimpleMoves(Position start) {
        Piece piece = getPiece(start.row(), start.col());
        if (piece == null) {
            return List.of();
        }

        List<Move> moves = new ArrayList<>();
        for (int[] direction : directionsFor(piece)) {
            Position destination = new Position(start.row() + direction[0], start.col() + direction[1]);
            if (destination.isInsideBoard() && getPiece(destination.row(), destination.col()) == null) {
                moves.add(new Move(List.of(start, destination), List.of()));
            }
        }
        return moves;
    }

    private List<Move> getCaptureMoves(Position start) {
        Piece piece = getPiece(start.row(), start.col());
        if (piece == null) {
            return List.of();
        }

        List<Move> results = new ArrayList<>();
        collectCaptures(this.copy(), start, start, piece.getColor(), piece.isKing(), new ArrayList<>(List.of(start)), new ArrayList<>(), results);
        return results;
    }

    private void collectCaptures(Board boardState,
                                 Position originalStart,
                                 Position current,
                                 PieceColor color,
                                 boolean king,
                                 List<Position> path,
                                 List<Position> captures,
                                 List<Move> results) {
        boolean foundExtension = false;
        for (int[] direction : directionsFor(color, king)) {
            Position middle = new Position(current.row() + direction[0], current.col() + direction[1]);
            Position landing = new Position(current.row() + direction[0] * 2, current.col() + direction[1] * 2);
            if (!middle.isInsideBoard() || !landing.isInsideBoard()) {
                continue;
            }

            Piece jumped = boardState.getPiece(middle.row(), middle.col());
            if (jumped == null || jumped.getColor() == color || boardState.getPiece(landing.row(), landing.col()) != null) {
                continue;
            }

            foundExtension = true;
            Board nextState = boardState.copy();
            Piece moving = nextState.getPiece(current.row(), current.col());
            nextState.grid[current.row()][current.col()] = null;
            nextState.grid[middle.row()][middle.col()] = null;
            nextState.grid[landing.row()][landing.col()] = moving;

            List<Position> nextPath = new ArrayList<>(path);
            nextPath.add(landing);
            List<Position> nextCaptures = new ArrayList<>(captures);
            nextCaptures.add(middle);

            collectCaptures(nextState, originalStart, landing, color, king, nextPath, nextCaptures, results);
        }

        if (!foundExtension && !captures.isEmpty()) {
            results.add(new Move(path, captures));
        }
    }

    private List<int[]> directionsFor(Piece piece) {
        return directionsFor(piece.getColor(), piece.isKing());
    }

    private List<int[]> directionsFor(PieceColor color, boolean king) {
        if (king) {
            return List.of(
                    new int[]{-1, -1},
                    new int[]{-1, 1},
                    new int[]{1, -1},
                    new int[]{1, 1}
            );
        }
        return List.of(
                new int[]{color.forwardStep(), -1},
                new int[]{color.forwardStep(), 1}
        );
    }

    private boolean isPlayableTile(int row, int col) {
        return (row + col) % 2 == 1;
    }

    private boolean isInside(int row, int col) {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }

    public record MoveResult(PieceColor nextTurn, boolean crowned) {
    }
}
