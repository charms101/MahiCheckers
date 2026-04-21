package checkers.game;

import checkers.ai.CheckersAI;
import checkers.ai.EasyAI;
import checkers.ai.HardAI;
import checkers.ai.MediumAI;
import checkers.network.Client;
import checkers.network.NetworkPeer;
import checkers.network.Server;
import javafx.application.Platform;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GameController {
    private final Board board = new Board();
    private final GameMode gameMode;
    private final PieceColor localPlayerColor;
    private final CheckersAI ai;
    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();
    private final NetworkPeer networkPeer;
    private GameListener listener;
    private PieceColor currentTurn = PieceColor.RED;
    private String statusMessage;
    private boolean gameOver;

    public GameController(GameMode gameMode, String host, int port) throws IOException {
        this(gameMode, host, port, null);
    }

    public GameController(GameMode gameMode, String host, int port, NetworkPeer existingPeer) throws IOException {
        this.gameMode = gameMode;
        this.localPlayerColor = switch (gameMode) {
            case ONLINE_HOST -> PieceColor.RED;
            case ONLINE_CLIENT -> PieceColor.BLACK;
            default -> PieceColor.RED;
        };
        this.ai = createAI(gameMode);
        this.networkPeer = existingPeer != null ? existingPeer : createNetworkPeer(gameMode, host, port);
        this.statusMessage = switch (gameMode) {
            case ONLINE_HOST -> "Hosting game. Waiting for opponent to connect...";
            case ONLINE_CLIENT -> "Connecting to host...";
            default -> "Red to move.";
        };
        if (networkPeer != null) {
            attachNetworkHandlers();
        }
    }

    public Board getBoard() {
        return board;
    }

    public PieceColor getCurrentTurn() {
        return currentTurn;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public PieceColor getLocalPlayerColor() {
        return localPlayerColor;
    }

    public List<Move> getMovesForPiece(Position position) {
        if (gameOver) {
            return List.of();
        }
        return board.getValidMovesForPiece(position, currentTurn);
    }

    public List<Move> getMovesForCurrentTurn() {
        return board.getValidMoves(currentTurn);
    }

    public boolean canLocalPlayerAct() {
        if (gameOver) {
            return false;
        }
        if (gameMode.isOnline()) {
            return networkPeer != null && networkPeer.isConnected() && currentTurn == localPlayerColor;
        }
        if (gameMode.isSolo()) {
            return currentTurn == PieceColor.RED;
        }
        return true;
    }

    public void setListener(GameListener listener) {
        this.listener = listener;
        if (networkPeer != null && networkPeer.isConnected()) {
            listener.onStatusChanged(statusMessage + " Connected to opponent.");
        }
    }

    public Optional<String> attemptMove(Move move) {
        if (!canLocalPlayerAct()) {
            return Optional.of("Wait for your opponent's turn.");
        }

        List<Move> legalMoves = getMovesForCurrentTurn();
        boolean legal = legalMoves.stream().anyMatch(candidate -> candidate.serialize().equals(move.serialize()));
        if (!legal) {
            return Optional.of("That move is not legal.");
        }

        applyMove(move, true);
        return Optional.empty();
    }

    public void requestAiMoveIfNeeded() {
        if (!gameMode.isSolo() || currentTurn != PieceColor.BLACK || gameOver) {
            return;
        }

        statusMessage = "Computer is thinking...";
        notifyBoardChanged();

        backgroundExecutor.submit(() -> {
            Move move = ai.chooseMove(board.copy(), PieceColor.BLACK);
            if (move != null) {
                Platform.runLater(() -> applyMove(move, false));
            }
        });
    }

    public void shutdown() {
        backgroundExecutor.shutdownNow();
        if (networkPeer != null) {
            try {
                networkPeer.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void applyMove(Move move, boolean initiatedLocally) {
        Board.MoveResult moveResult = board.applyMove(move);
        currentTurn = moveResult.nextTurn();
        evaluateGameState();
        if (!gameOver) {
            statusMessage = currentTurn == PieceColor.RED ? "Red to move." : "Black to move.";
        }

        if (initiatedLocally && networkPeer != null) {
            networkPeer.sendMove(move);
            statusMessage = currentTurn == localPlayerColor ? statusMessage : "Waiting for online opponent...";
        }

        notifyBoardChanged();
        if (listener != null) {
            listener.onMoveApplied(moveResult.crowned());
        }
        requestAiMoveIfNeeded();
    }

    private void evaluateGameState() {
        if (!board.hasPieces(PieceColor.RED) || board.getValidMoves(PieceColor.RED).isEmpty()) {
            gameOver = true;
            statusMessage = "Black wins.";
            return;
        }
        if (!board.hasPieces(PieceColor.BLACK) || board.getValidMoves(PieceColor.BLACK).isEmpty()) {
            gameOver = true;
            statusMessage = "Red wins.";
        }
    }

    private void notifyBoardChanged() {
        if (listener != null) {
            listener.onBoardChanged();
            listener.onStatusChanged(statusMessage);
        }
    }

    private CheckersAI createAI(GameMode mode) {
        return switch (mode) {
            case SOLO_EASY -> new EasyAI();
            case SOLO_MEDIUM -> new MediumAI();
            case SOLO_HARD -> new HardAI();
            default -> null;
        };
    }

    private NetworkPeer createNetworkPeer(GameMode mode, String host, int port) throws IOException {
        return switch (mode) {
            case ONLINE_HOST -> new Server(port);
            case ONLINE_CLIENT -> new Client(host, port);
            default -> null;
        };
    }

    private void attachNetworkHandlers() {
        networkPeer.setOnMoveReceived(serializedMove -> Platform.runLater(() -> {
            if (!gameOver) {
                applyMove(Move.deserialize(serializedMove), false);
            }
        }));
        networkPeer.setOnStatusChanged(message -> Platform.runLater(() -> {
            statusMessage = message;
            if (listener != null) {
                listener.onStatusChanged(message);
            }
        }));
    }

    public interface GameListener {
        void onBoardChanged();
        void onStatusChanged(String status);
        default void onMoveApplied(boolean crowned) {
        }
    }
}
