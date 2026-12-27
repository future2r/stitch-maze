package name.ulbricht.stitchmaze.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class MazeTest {

    @Test
    void readsWallsPassagesAndTheEntrance() {
        final var maze = Maze.parse(
                "#####",
                "#E..#",
                "###.#",
                "#####");
        assertEquals(5, maze.width());
        assertEquals(4, maze.height());
        assertEquals(new Position(1, 1), maze.entrance());
        assertFalse(maze.isWall(1, 1));
        assertFalse(maze.isWall(3, 2));
        assertTrue(maze.isWall(2, 2));
        assertEquals(4, maze.passageCount());
    }

    @Test
    void listsThePassagesRowByRow() {
        final var maze = Maze.parse(
                "#####",
                "#E..#",
                "#.#.#",
                "#####");
        assertEquals(List.of(new Position(1, 1), new Position(2, 1), new Position(3, 1),
                new Position(1, 2), new Position(3, 2)), maze.passages());
    }

    @Test
    void everythingOutsideIsWall() {
        final var maze = Maze.parse("E.");
        assertTrue(maze.isWall(-1, 0));
        assertTrue(maze.isWall(2, 0));
        assertTrue(maze.isWall(0, 1));
        assertFalse(maze.contains(0, -1));
    }

    @Test
    void writesWhatItReads() {
        final var text = "###\n#E#\n#.#\n###\n";
        assertEquals(text, Maze.parse(text.split("\n")).toString());
        assertEquals(Maze.parse(text.split("\n")), Maze.parse(text.split("\n")));
    }

    @Test
    void rejectsBrokenText() {
        assertThrows(IllegalArgumentException.class, () -> Maze.parse("#.#"));
        assertThrows(IllegalArgumentException.class, () -> Maze.parse("EE"));
        assertThrows(IllegalArgumentException.class, () -> Maze.parse("E.", "."));
        assertThrows(IllegalArgumentException.class, () -> Maze.parse("E?"));
    }
}
