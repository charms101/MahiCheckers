package checkers.model;

import checkers.game.GameMode;
import checkers.network.NetworkPeer;

public record GameConfig(
        String username,
        GameMode gameMode,
        String themeName,
        String host,
        int port,
        NetworkPeer networkPeer,
        String roomCode
) {
}
