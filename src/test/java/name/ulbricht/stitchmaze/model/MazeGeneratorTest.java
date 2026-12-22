package name.ulbricht.stitchmaze.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MazeGeneratorTest {

    @Test
    void sizeFollowsTheRooms() {
        final var maze = MazeGenerator.generate(12, 7, 1);
        assertEquals(25, maze.width());
        assertEquals(15, maze.height());
        assertEquals(new Position(1, 1), maze.entrance());
    }

    @Test
    void sameSeedGivesTheSameMaze() {
        assertEquals(MazeGenerator.generate(10, 10, 42), MazeGenerator.generate(10, 10, 42));
        assertNotEquals(MazeGenerator.generate(10, 10, 42), MazeGenerator.generate(10, 10, 43));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 1234, 987_654_321})
    void outerWallIsClosed(final long seed) {
        final var maze = MazeGenerator.generate(9, 6, seed);
        for (var x = 0; x < maze.width(); x++) {
            assertTrue(maze.isWall(x, 0));
            assertTrue(maze.isWall(x, maze.height() - 1));
        }
        for (var y = 0; y < maze.height(); y++) {
            assertTrue(maze.isWall(0, y));
            assertTrue(maze.isWall(maze.width() - 1, y));
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 1234, 987_654_321})
    void everyRoomCanBeReachedFromTheEntrance(final long seed) {
        final var maze = MazeGenerator.generate(9, 6, seed);
        final var reachable = reachable(maze);
        assertEquals(maze.passageCount(), reachable.size());
        for (var y = 1; y < maze.height(); y += 2) {
            for (var x = 1; x < maze.width(); x += 2) {
                assertTrue(reachable.contains(new Position(x, y)), "room " + x + "," + y);
            }
        }
    }

    @Test
    void withoutLoopsThereIsExactlyOnePathBetweenRooms() {
        // A tree of n rooms has n - 1 connections; each connection is one opened wall block.
        final var maze = MazeGenerator.generate(8, 8, 7, 0);
        assertEquals(64 + 63, maze.passageCount());
    }

    @Test
    void loopsOpenFurtherWalls() {
        final var tree = MazeGenerator.generate(15, 15, 7, 0);
        final var withLoops = MazeGenerator.generate(15, 15, 7);
        assertTrue(withLoops.passageCount() > tree.passageCount());
        // the corners between four rooms always stay walls
        for (var y = 2; y < withLoops.height() - 1; y += 2) {
            for (var x = 2; x < withLoops.width() - 1; x += 2) {
                assertTrue(withLoops.isWall(x, y));
            }
        }
    }

    @Test
    void entranceIsAPassage() {
        assertFalse(MazeGenerator.generate(2, 2, 5).isWall(1, 1));
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> MazeGenerator.generate(1, 5, 0));
        assertThrows(IllegalArgumentException.class, () -> MazeGenerator.generate(5, 5, 0, 1.5));
        assertThrows(IllegalArgumentException.class, () -> MazeGenerator.generate(5, 5, 0, Double.NaN));
    }

    private static Set<Position> reachable(final Maze maze) {
        final var seen = new HashSet<Position>();
        final var queue = new ArrayDeque<Position>();
        seen.add(maze.entrance());
        queue.add(maze.entrance());
        while (!queue.isEmpty()) {
            final var position = queue.remove();
            for (final var direction : Direction.values()) {
                final var next = position.neighbor(direction);
                if (!maze.isWall(next) && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        return seen;
    }
}
