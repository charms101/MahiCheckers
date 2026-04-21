package checkers.network;

import checkers.game.Move;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Client implements NetworkPeer {
    private final Socket socket;
    private final BufferedWriter writer;
    private MessageHandler onMoveReceived = message -> {
    };
    private MessageHandler onStatusChanged = message -> {
    };

    public Client(String host, int port) throws IOException {
        socket = new Socket(host, port);
        writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        onStatusChanged.handle("Connected to host. Waiting for Red to move.");
        new Thread(this::listen, "checkers-client-thread").start();
    }

    private void listen() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("MOVE ")) {
                    onMoveReceived.handle(line.substring(5));
                }
            }
        } catch (IOException exception) {
            onStatusChanged.handle("Connection lost: " + exception.getMessage());
        }
    }

    @Override
    public void sendMove(Object move) {
        if (!(move instanceof Move actualMove)) {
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

    @Override
    public boolean isConnected() {
        return socket.isConnected() && !socket.isClosed();
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
