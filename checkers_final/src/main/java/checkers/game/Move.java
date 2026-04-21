package checkers.game;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Move {
    private final List<Position> path;
    private final List<Position> capturedPositions;

    public Move(List<Position> path, List<Position> capturedPositions) {
        this.path = List.copyOf(path);
        this.capturedPositions = List.copyOf(capturedPositions);
    }

    public Position start() {
        return path.getFirst();
    }

    public Position end() {
        return path.getLast();
    }

    public boolean isCapture() {
        return !capturedPositions.isEmpty();
    }

    public List<Position> path() {
        return path;
    }

    public List<Position> capturedPositions() {
        return capturedPositions;
    }

    public String serialize() {
        String pathText = path.stream()
                .map(position -> position.row() + "," + position.col())
                .collect(Collectors.joining(";"));
        String captureText = capturedPositions.stream()
                .map(position -> position.row() + "," + position.col())
                .collect(Collectors.joining(";"));
        return pathText + "|" + captureText;
    }

    public static Move deserialize(String text) {
        String[] segments = text.split("\\|", -1);
        List<Position> path = parseSegment(segments[0]);
        List<Position> captures = segments.length > 1 ? parseSegment(segments[1]) : List.of();
        return new Move(path, captures);
    }

    private static List<Position> parseSegment(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<Position> positions = new ArrayList<>();
        for (String point : text.split(";")) {
            String[] coordinates = point.split(",");
            positions.add(new Position(Integer.parseInt(coordinates[0]), Integer.parseInt(coordinates[1])));
        }
        return positions;
    }
}
