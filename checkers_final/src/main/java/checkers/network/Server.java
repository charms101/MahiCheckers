package checkers.network;

import checkers.game.Move;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Server implements NetworkPeer {
    private final ServerSocket serverSocket;
    private Socket socket;
    private BufferedWriter writer;
    private Runnable onConnected = () -> {
    };
    private MessageHandler onMoveReceived = message -> {
    };
    private MessageHandler onStatusChanged = message -> {
    };

    public Server(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        onStatusChanged.handle("Hosting on port " + port + ". Waiting for opponent...");
        new Thread(this::acceptClient, "checkers-server-thread").start();
    }

    private void acceptClient() {
        try {
            socket = serverSocket.accept();
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            onStatusChanged.handle("Opponent connected. Your turn.");
            onConnected.run();
            listen(socket);
        } catch (IOException exception) {
            onStatusChanged.handle("Server error: " + exception.getMessage());
        }
    }

    private void listen(Socket activeSocket) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(activeSocket.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("MOVE ")) {
                    onMoveReceived.handle(line.substring(5));
                }
            }
        }
    }

    @Override
    public void sendMove(Object move) {
        if (!(move instanceof Move actualMove) || writer == null) {
            return;
        }
        try {
            writer.write("MOVE " + actualMove.serialize());
            writer.newLine();
            writer.flush();
        } catch (IOException exception) {
            onStatusChanged.handle("Unable to send move: " + exception.getMessage());
        }
    }

    @Override
    public void setOnMoveReceived(MessageHandler handler) {
        this.onMoveReceived = handler;
    }

    @Override
    public void setOnStatusChanged(MessageHandler handler) {
        this.onStatusChanged = handler;
    }

    public void setOnConnected(Runnable onConnected) {
        this.onConnected = onConnected;
    }

    @Override
    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    @Override
    public void close() {
        try {
            if (socket != null) {
                socket.close();
            }
            serverSocket.close();
        } catch (IOException ignored) {
        }
    }
}
