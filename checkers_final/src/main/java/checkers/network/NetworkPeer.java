package checkers.network;

import java.io.Closeable;

public interface NetworkPeer extends Closeable {
    void sendMove(Object move);
    void setOnMoveReceived(MessageHandler handler);
    void setOnStatusChanged(MessageHandler handler);
    boolean isConnected();

    interface MessageHandler {
        void handle(String message);
    }
}
