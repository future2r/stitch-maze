package name.ulbricht.stitchmaze.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class DistancesTest {

    private static final Maze MAZE = Maze.parse(
            "#######",
            "#E....#",
            "#.###.#",
            "#.#...#",
            "#######");

    @Test
    void countsTheStepsOfTheShortestWay() {
        final var distances = Distances.from(MAZE, MAZE.entrance());
        assertEquals(0, distances.to(new Position(1, 1)));
        assertEquals(4, distances.to(new Position(5, 1)));
        assertEquals(2, distances.to(new Position(1, 3)));
        assertEquals(8, distances.to(new Position(3, 3)));
    }

    @Test
    void wallsAreUnreachable() {
        final var distances = Distances.from(MAZE, MAZE.entrance());
        assertEquals(Distances.UNREACHABLE, distances.to(new Position(2, 2)));
        assertEquals(Distances.UNREACHABLE, distances.to(new Position(-1, 0)));
    }

    @Test
    void findsTheFarthestBlock() {
        assertEquals(new Position(3, 3), Distances.from(MAZE, MAZE.entrance()).farthest());
    }

    @Test
    void walksAShortestWayBack() {
        final var distances = Distances.from(MAZE, new Position(3, 3));
        assertEquals(List.of(new Position(2, 1), new Position(3, 1), new Position(4, 1), new Position(5, 1),
                new Position(5, 2), new Position(5, 3), new Position(4, 3), new Position(3, 3)),
                distances.wayFrom(new Position(1, 1)));
        assertEquals(List.of(), distances.wayFrom(new Position(3, 3)));
        assertThrows(IllegalArgumentException.class, () -> distances.wayFrom(new Position(2, 2)));
    }

    @Test
    void doesNotStartInAWall() {
        assertThrows(IllegalArgumentException.class, () -> Distances.from(MAZE, new Position(0, 0)));
    }
}
