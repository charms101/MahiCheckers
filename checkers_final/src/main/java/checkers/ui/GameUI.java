package checkers.ui;

import checkers.audio.AudioManager;
import checkers.game.Board;
import checkers.game.GameController;
import checkers.game.Move;
import checkers.game.Piece;
import checkers.game.PieceColor;
import checkers.game.Position;
import checkers.model.GameConfig;
import checkers.model.WinnerInfo;
import checkers.theme.ThemeManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class GameUI {
    private static final double CELL_SIZE = 68;
    private static final double BOARD_SIZE = CELL_SIZE * 8;

    private final BorderPane root = new BorderPane();
    private final ThemeManager themeManager;
    private final AudioManager audioManager;
    private final GameController controller;
    private final Map<Position, StackPane> cells = new HashMap<>();
    private final Map<Position, Move> highlightedMoves = new HashMap<>();
    private final Label statusLabel = new Label();
    private final Label topPiecesLabel = new Label();
    private final Label bottomPiecesLabel = new Label();
    private final Label badgeLabel = new Label();
    private final ImageView boardBackground = new ImageView();
    private final ImageView screenBackground = new ImageView();
    private final String playerName;
    private final String opponentName;
    private final GameConfig config;
    private final Runnable onReturnHome;
    private final Consumer<WinnerInfo> onGameFinished;
    private boolean gameFinishedHandled;
    private Position selectedPosition;

    public GameUI(GameConfig config,
                  ThemeManager themeManager,
                  AudioManager audioManager,
                  Runnable onReturnHome,
                  Consumer<WinnerInfo> onGameFinished) {
        this.config = config;
        this.onReturnHome = onReturnHome;
        this.onGameFinished = onGameFinished;
        this.themeManager = themeManager;
        this.audioManager = audioManager;
        this.playerName = config.username();
        this.opponentName = switch (config.gameMode()) {
            case LOCAL -> "Player 2";
            case SOLO_EASY, SOLO_MEDIUM, SOLO_HARD -> "Computer";
            case ONLINE_HOST, ONLINE_CLIENT -> "Opponent";
        };
        themeManager.setCurrentTheme(config.themeName());

        try {
            this.controller = new GameController(config.gameMode(), config.host(), config.port(), config.networkPeer());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to start the requested game mode.", exception);
        }

        ThemeManager.ThemeAssets assets = themeManager.getAssets();
        root.setStyle("-fx-background-color: #220d01;");

        // ITEM 6: Use gameBackground; fall back to loginBackground for consistency across all screens.
        // FUTURE: Add a game-background.png to the theme folder to override the fallback.
        javafx.scene.image.Image bgImage = assets.gameBackground() != null
                ? assets.gameBackground()
                : assets.loginBackground();
        screenBackground.setImage(bgImage);
        screenBackground.setPreserveRatio(false);
        screenBackground.fitWidthProperty().bind(root.widthProperty());
        screenBackground.fitHeightProperty().bind(root.heightProperty());

        StackPane layer = new StackPane(screenBackground, buildContent(onReturnHome));
        root.setCenter(layer);

        controller.setListener(new GameController.GameListener() {
            @Override
            public void onBoardChanged() {
                renderBoard();
                if (controller.isGameOver() && !gameFinishedHandled) {
                    gameFinishedHandled = true;
                    controller.shutdown();
                    onGameFinished.accept(new WinnerInfo(config.username(), outcomeTitle(), outcomeMessage(), didPlayerWin()));
                }
            }

            @Override
            public void onStatusChanged(String status) {
                statusLabel.setText(status);
                updateTurnBadge();
            }

            @Override
            public void onMoveApplied(boolean crowned) {
                audioManager.playMoveSound();
                if (crowned) {
                    audioManager.playKingSound();
                }
            }
        });

        renderBoard();
        controller.requestAiMoveIfNeeded();
    }

    public Parent getView() {
        return root;
    }

    private Parent buildContent(Runnable onReturnHome) {
        BorderPane shell = new BorderPane();
        shell.setPadding(new Insets(0, 0, 20, 0));
        shell.setTop(buildTopBar(onReturnHome));

        GridPane boardGrid = new GridPane();
        boardGrid.setAlignment(Pos.CENTER);
        buildBoard(boardGrid);

        boardBackground.setFitWidth(BOARD_SIZE);
        boardBackground.setFitHeight(BOARD_SIZE);
        boardBackground.setPreserveRatio(false);

        StackPane boardLayer = new StackPane(boardBackground, boardGrid);
        boardLayer.setAlignment(Pos.CENTER);
        boardLayer.setMaxSize(BOARD_SIZE, BOARD_SIZE);
        boardLayer.setStyle("""
                -fx-background-color: rgba(229, 209, 176, 0.06);
                -fx-background-radius: 18;
                -fx-border-color: #8b6a46;
                -fx-border-width: 4;
                -fx-border-radius: 18;
                -fx-padding: 6;
                """);

        VBox boardColumn = new VBox(
                26,
                buildPlayerPanel(opponentName, PieceColor.BLACK, topPiecesLabel, Pos.CENTER_LEFT),
                boardLayer,
                buildBottomStatusRow(),
                buildPlayerPanel(playerName, PieceColor.RED, bottomPiecesLabel, Pos.CENTER_LEFT)
        );
        boardColumn.setAlignment(Pos.CENTER);
        boardColumn.setPadding(new Insets(26, 26, 12, 26));

        shell.setCenter(boardColumn);
        return shell;
    }

    private Parent buildTopBar(Runnable onReturnHome) {
        BorderPane bar = new BorderPane();
        bar.setPadding(new Insets(12, 18, 12, 18));
        bar.setStyle("""
                -fx-background-color: rgba(21, 10, 1, 0.78);
                -fx-border-color: transparent transparent rgba(141, 96, 59, 0.45) transparent;
                -fx-border-width: 0 0 1 0;
                """);

        Button back = new Button("Back");
        back.setOnAction(event -> {
            controller.shutdown();
            onReturnHome.run();
        });
        back.setStyle("-fx-background-color: transparent; -fx-text-fill: #d9c2a1; -fx-font-weight: bold;");

        Label mode = new Label(readableMode());
        mode.setStyle("-fx-text-fill: #a89278; -fx-font-size: 14px; -fx-font-weight: bold;");

        Button quit = new Button("Quit");
        quit.setOnAction(event -> {
            controller.shutdown();
            onReturnHome.run();
        });
        quit.setStyle("-fx-background-color: transparent; -fx-text-fill: #ead8c0; -fx-font-weight: 900;");

        Button music = new Button(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        music.setOnAction(event -> {
            audioManager.toggleMusic();
            music.setText(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        });
        music.setStyle("-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #d8c0a0; -fx-font-weight: bold; -fx-background-radius: 12;");

        HBox right = new HBox(12, music, quit);
        right.setAlignment(Pos.CENTER_RIGHT);

        bar.setLeft(back);
        bar.setCenter(mode);
        BorderPane.setAlignment(mode, Pos.CENTER);
        bar.setRight(right);
        return bar;
    }

    private VBox buildPlayerPanel(String name, PieceColor color, Label piecesLabel, Pos alignment) {
        Circle piece = new Circle(14, color == PieceColor.RED ? Color.web("#c75642") : Color.web("#262626"));
        piece.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 10, 0.3, 0, 4);");

        Label nameLabel = new Label(name);
        nameLabel.setStyle("-fx-text-fill: #efe1c6; -fx-font-size: 20px; -fx-font-weight: 900;");

        piecesLabel.setStyle("-fx-text-fill: #b9a38a; -fx-font-size: 13px;");

        VBox text = new VBox(2, nameLabel, piecesLabel);
        HBox row = new HBox(12, piece, text);
        row.setAlignment(alignment);
        return new VBox(row);
    }

    private Parent buildBottomStatusRow() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        badgeLabel.setStyle("""
                -fx-background-color: rgba(103, 49, 23, 0.85);
                -fx-background-radius: 14;
                -fx-text-fill: #d9c1a1;
                -fx-font-size: 12px;
                -fx-font-weight: 900;
                -fx-padding: 8 16 8 16;
                """);
        statusLabel.setStyle("-fx-text-fill: #9b8369; -fx-font-size: 13px;");
        HBox row = new HBox(14, statusLabel, spacer, badgeLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void buildBoard(GridPane boardGrid) {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Position position = new Position(row, col);
                StackPane cell = new StackPane();
                cell.setPrefSize(CELL_SIZE, CELL_SIZE);
                cell.setMinSize(CELL_SIZE, CELL_SIZE);
                cell.setMaxSize(CELL_SIZE, CELL_SIZE);
                cell.setAlignment(Pos.CENTER);
                cell.setOnMouseClicked(event -> onCellClicked(position));
                cells.put(position, cell);
                boardGrid.add(cell, col, row);
            }
        }
    }

    private void onCellClicked(Position position) {
        if (!controller.canLocalPlayerAct()) {
            statusLabel.setText("It is not your turn.");
            return;
        }

        Piece piece = controller.getBoard().getPiece(position.row(), position.col());
        if (piece != null && piece.getColor() == controller.getCurrentTurn()) {
            selectedPosition = position;
            highlightedMoves.clear();
            for (Move move : controller.getMovesForPiece(position)) {
                highlightedMoves.put(move.end(), move);
            }
            renderBoard();
            return;
        }

        Move chosenMove = highlightedMoves.get(position);
        if (chosenMove != null) {
            controller.attemptMove(chosenMove).ifPresent(statusLabel::setText);
            selectedPosition = null;
            highlightedMoves.clear();
            renderBoard();
        }
    }

    private void renderBoard() {
        Board board = controller.getBoard();
        ThemeManager.ThemeAssets assets = themeManager.getAssets();
        boardBackground.setImage(assets.board());
        // ITEM 6: Consistent background fallback (gameBackground → loginBackground)
        javafx.scene.image.Image bgImg = assets.gameBackground() != null
                ? assets.gameBackground() : assets.loginBackground();
        screenBackground.setImage(bgImg);
        boolean useBoardImage = assets.board() != null;

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Position position = new Position(row, col);
                StackPane cell = cells.get(position);
                cell.getChildren().clear();

                if (!useBoardImage) {
                    Rectangle tile = new Rectangle(CELL_SIZE, CELL_SIZE);
                    tile.setFill(Color.web((row + col) % 2 == 0 ? "#f0dfbd" : "#ba9872"));
                    cell.getChildren().add(tile);
                }

                if (selectedPosition != null && selectedPosition.equals(position)) {
                    Rectangle highlight = new Rectangle(CELL_SIZE - 2, CELL_SIZE - 2);
                    highlight.setArcWidth(12);
                    highlight.setArcHeight(12);
                    highlight.setFill(Color.rgb(246, 218, 95, 0.26));
                    cell.getChildren().add(highlight);
                } else if (highlightedMoves.containsKey(position)) {
                    Move move = highlightedMoves.get(position);
                    if (move.isCapture()) {
                        Rectangle capture = new Rectangle(CELL_SIZE - 4, CELL_SIZE - 4);
                        capture.setArcWidth(14);
                        capture.setArcHeight(14);
                        capture.setFill(Color.rgb(228, 87, 61, 0.35));
                        cell.getChildren().add(capture);
                    } else {
                        Circle dot = new Circle(CELL_SIZE * 0.16, Color.rgb(80, 177, 100, 0.9));
                        cell.getChildren().add(dot);
                    }
                }

                Piece piece = board.getPiece(row, col);
                if (piece != null) {
                    ImageView pieceImage = new ImageView(themeManager.getPieceImage(piece.getColor(), piece.isKing()));
                    pieceImage.setFitWidth(CELL_SIZE * 0.78);
                    pieceImage.setFitHeight(CELL_SIZE * 0.78);
                    cell.getChildren().add(pieceImage);
                }
            }
        }

        topPiecesLabel.setText(countPieces(PieceColor.BLACK) + " pieces");
        bottomPiecesLabel.setText(countPieces(PieceColor.RED) + " pieces");
        statusLabel.setText(controller.getStatusMessage());
        updateTurnBadge();
    }

    private void updateTurnBadge() {
        if (controller.isGameOver()) {
            badgeLabel.setText("GAME OVER");
        } else if (!controller.canLocalPlayerAct()) {
            badgeLabel.setText("THINKING...");
        } else {
            badgeLabel.setText(controller.getCurrentTurn() == PieceColor.RED ? "YOUR TURN" : "OPPONENT TURN");
        }
    }

    private int countPieces(PieceColor color) {
        int count = 0;
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = controller.getBoard().getPiece(row, col);
                if (piece != null && piece.getColor() == color) {
                    count++;
                }
            }
        }
        return count;
    }

    private String readableMode() {
        return switch (config.gameMode()) {
            case LOCAL -> "Local 2-Player";
            case SOLO_EASY -> "vs AI (Easy)";
            case SOLO_MEDIUM -> "vs AI (Medium)";
            case SOLO_HARD -> "vs AI (Hard)";
            case ONLINE_HOST, ONLINE_CLIENT -> "Online Play";
        };
    }

    private String outcomeTitle() {
        String status = controller.getStatusMessage().toLowerCase();
        boolean redWon = status.contains("red wins");
        boolean blackWon = status.contains("black wins");

        return switch (config.gameMode()) {
            case SOLO_EASY, SOLO_MEDIUM, SOLO_HARD -> {
                if (redWon) {
                    yield "You Win!";
                }
                if (blackWon) {
                    yield "Computer Wins!";
                }
                yield "Game Over";
            }
            case ONLINE_HOST, ONLINE_CLIENT -> {
                boolean youAreRed = controller.getLocalPlayerColor() == PieceColor.RED;
                if ((redWon && youAreRed) || (blackWon && !youAreRed)) {
                    yield "You Win!";
                }
                if ((redWon && !youAreRed) || (blackWon && youAreRed)) {
                    yield "Opponent Wins!";
                }
                yield "Game Over";
            }
            case LOCAL -> {
                if (redWon) {
                    yield "Player 1 Wins!";
                }
                if (blackWon) {
                    yield "Player 2 Wins!";
                }
                yield "Game Over";
            }
        };
    }

    private String outcomeMessage() {
        return switch (config.gameMode()) {
            case SOLO_EASY, SOLO_MEDIUM, SOLO_HARD -> didPlayerWin()
                    ? "Nice work. You beat the computer."
                    : "The computer won this round.";
            case ONLINE_HOST, ONLINE_CLIENT -> didPlayerWin()
                    ? "You won the online match."
                    : "Your opponent won the online match.";
            case LOCAL -> "Press OK to return to the home screen.";
        };
    }

    private boolean didPlayerWin() {
        String title = outcomeTitle().toLowerCase();
        return title.contains("you win") || title.contains("player 1 wins");
    }
}
