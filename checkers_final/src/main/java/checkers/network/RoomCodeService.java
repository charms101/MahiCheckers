package checkers.network;

import java.io.Closeable;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Collections;

public final class RoomCodeService {
    private static final int DISCOVERY_PORT = 45678;
    private static final SecureRandom RANDOM = new SecureRandom();

    private RoomCodeService() {
    }

    public static String generateCode() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder builder = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            builder.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        }
        return builder.toString();
    }

    public static Closeable advertise(String roomCode, int gamePort) throws IOException {
        DatagramSocket socket = new DatagramSocket(DISCOVERY_PORT);
        socket.setBroadcast(true);
        Thread thread = new Thread(() -> {
            byte[] buffer = new byte[512];
            while (!socket.isClosed()) {
                try {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);
                    String message = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8).trim();
                    if (message.equals("CHECKERS_LOOKUP:" + roomCode)) {
                        String payload = "CHECKERS_HOST:" + roomCode + ":" + bestLocalAddress() + ":" + gamePort;
                        byte[] response = payload.getBytes(StandardCharsets.UTF_8);
                        DatagramPacket reply = new DatagramPacket(response, response.length, packet.getAddress(), packet.getPort());
                        socket.send(reply);
                    }
                } catch (IOException ignored) {
                    break;
                }
            }
        }, "checkers-room-advertiser");
        thread.setDaemon(true);
        thread.start();
        return socket::close;
    }

    public static HostResolution resolve(String roomCode, int timeoutMs) {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            socket.setSoTimeout(timeoutMs);
            byte[] request = ("CHECKERS_LOOKUP:" + roomCode.toUpperCase()).getBytes(StandardCharsets.UTF_8);

            DatagramPacket packet = new DatagramPacket(request, request.length, InetAddress.getByName("255.255.255.255"), DISCOVERY_PORT);
            socket.send(packet);

            for (InetAddress broadcastAddress : NetworkBroadcasts.allBroadcastAddresses()) {
                try {
                    DatagramPacket direct = new DatagramPacket(request, request.length, broadcastAddress, DISCOVERY_PORT);
                    socket.send(direct);
                } catch (IOException ignored) {
                }
            }

            byte[] responseBuffer = new byte[512];
            DatagramPacket response = new DatagramPacket(responseBuffer, responseBuffer.length);
            socket.receive(response);
            String message = new String(response.getData(), 0, response.getLength(), StandardCharsets.UTF_8).trim();
            if (message.startsWith("CHECKERS_HOST:" + roomCode.toUpperCase() + ":")) {
                String[] parts = message.split(":");
                return new HostResolution(parts[2], Integer.parseInt(parts[3]));
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    private static String bestLocalAddress() {
        try {
            for (NetworkInterface networkInterface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!networkInterface.isUp() || networkInterface.isLoopback()) {
                    continue;
                }
                for (InetAddress address : Collections.list(networkInterface.getInetAddresses())) {
                    if (!address.isLoopbackAddress() && address.getHostAddress().indexOf(':') < 0) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (SocketException ignored) {
        }
        return "127.0.0.1";
    }

    public record HostResolution(String host, int port) {
    }
}
