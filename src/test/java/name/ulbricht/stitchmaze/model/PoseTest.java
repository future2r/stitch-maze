package name.ulbricht.stitchmaze.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class PoseTest {

    private static final Maze MAZE = Maze.parse(
            "#####",
            "#E..#",
            "#.###",
            "#####");

    @Test
    void startsLookingIntoAnOpenDirection() {
        assertEquals(new Pose(new Position(1, 1), Direction.EAST), Pose.start(MAZE));
        assertEquals(Direction.SOUTH, Pose.start(Maze.parse("#E#", "#.#")).facing());
    }

    @Test
    void walksUntilAWall() {
        final var start = Pose.start(MAZE);
        final var once = start.forward(MAZE).orElseThrow();
        assertEquals(new Position(2, 1), once.position());
        assertEquals(Direction.EAST, once.facing());
        final var twice = once.forward(MAZE).orElseThrow();
        assertTrue(twice.forward(MAZE).isEmpty());
        assertEquals(Optional.of(once), twice.back(MAZE));
    }

    @Test
    void turnsOnTheSpot() {
        final var start = Pose.start(MAZE);
        assertEquals(new Pose(start.position(), Direction.SOUTH), start.turnedRight());
        assertEquals(new Pose(start.position(), Direction.NORTH), start.turnedLeft());
        assertTrue(start.turnedLeft().forward(MAZE).isEmpty());
        assertEquals(new Position(1, 2), start.turnedRight().forward(MAZE).orElseThrow().position());
    }
}
