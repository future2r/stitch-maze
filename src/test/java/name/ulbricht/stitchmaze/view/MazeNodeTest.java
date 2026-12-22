package name.ulbricht.stitchmaze.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import name.ulbricht.stitchmaze.model.Maze;

class MazeNodeTest {

    @Test
    void everyQuadBecomesTwoTriangles() {
        final var quads = MazeGeometry.walls(Maze.parse("####", "#E.#", "####"));
        final var mesh = MazeNode.mesh(quads);
        assertEquals(quads.size() * 12, mesh.getPoints().size());
        assertEquals(quads.size() * 3, mesh.getNormals().size());
        assertEquals(quads.size() * 2 * 9, mesh.getFaces().size());
        // the second triangle of the second quad: corners 0, 2, 3 of that quad, its normal, its texture corners
        final int[] expected = {4, 1, 4, 6, 1, 6, 7, 1, 7};
        for (var index = 0; index < expected.length; index++) {
            assertEquals(expected[index], mesh.getFaces().get(18 + 9 + index));
        }
    }
}
