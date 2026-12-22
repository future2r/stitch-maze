package name.ulbricht.stitchmaze.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DirectionTest {

    @Test
    void turnsClockwise() {
        assertEquals(Direction.EAST, Direction.NORTH.right());
        assertEquals(Direction.SOUTH, Direction.EAST.right());
        assertEquals(Direction.WEST, Direction.SOUTH.right());
        assertEquals(Direction.NORTH, Direction.WEST.right());
    }

    @Test
    void leftUndoesRight() {
        for (final var direction : Direction.values()) {
            assertEquals(direction, direction.right().left());
            assertEquals(direction.right().right(), direction.opposite());
        }
    }

    @Test
    void stepsFollowTheMap() {
        final var origin = new Position(5, 5);
        assertEquals(new Position(5, 4), origin.neighbor(Direction.NORTH));
        assertEquals(new Position(6, 5), origin.neighbor(Direction.EAST));
        assertEquals(new Position(5, 6), origin.neighbor(Direction.SOUTH));
        assertEquals(new Position(4, 5), origin.neighbor(Direction.WEST));
    }

    @Test
    void findsTheDirectionToANeighbor() {
        final var origin = new Position(5, 5);
        for (final var direction : Direction.values()) {
            assertEquals(direction, origin.directionTo(origin.neighbor(direction)));
        }
        assertThrows(IllegalArgumentException.class, () -> origin.directionTo(new Position(6, 6)));
        assertEquals(4, origin.manhattanDistance(new Position(3, 7)));
    }
}
