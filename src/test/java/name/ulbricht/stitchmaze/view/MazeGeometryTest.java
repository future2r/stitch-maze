package name.ulbricht.stitchmaze.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import name.ulbricht.stitchmaze.model.Direction;
import name.ulbricht.stitchmaze.model.Maze;
import name.ulbricht.stitchmaze.model.MazeGenerator;
import name.ulbricht.stitchmaze.model.Position;
import name.ulbricht.stitchmaze.model.Prisoner;

class MazeGeometryTest {

    @Test
    void aSingleBlockHasFourWallsAFloorAndACeiling() {
        final var maze = Maze.parse("###", "#E#", "###");
        assertEquals(4, MazeGeometry.walls(maze).size());
        assertEquals(1, MazeGeometry.floors(maze).size());
        assertEquals(1, MazeGeometry.ceilings(maze).size());
    }

    @Test
    void wallsFaceIntoThePassage() {
        final var maze = Maze.parse("###", "#E#", "###");
        final var center = new Position(1, 1);
        for (final var quad : MazeGeometry.walls(maze)) {
            final var corners = quad.corners();
            final var middleX = (corners[0] + corners[3]) / 2;
            final var middleZ = (corners[2] + corners[5]) / 2;
            // from the wall, the normal points back to the center of the block
            assertEquals(MazeGeometry.centerX(center), middleX + quad.normal()[0] * 0.5, 1e-6);
            assertEquals(MazeGeometry.centerZ(center), middleZ + quad.normal()[2] * 0.5, 1e-6);
            assertEquals(0, corners[1]);
            assertEquals(-MazeGeometry.WALL_HEIGHT, corners[7]);
        }
    }

    @Test
    void cornersRunFromLeftToRightAsSeenFromThePassage() {
        final var maze = Maze.parse("###", "#E#", "###");
        // looking east, north (+z) is on the left and south (-z) on the right
        final var east = MazeGeometry.walls(maze).stream()
                .filter(quad -> quad.normal()[0] < 0).findFirst().orElseThrow();
        assertArrayEquals(new float[] {2, 0, -1, 2, 0, -2, 2, -1, -2, 2, -1, -1}, east.corners());
    }

    @Test
    void wallFacesMatchTheBordersOfPassages() {
        final var maze = MazeGenerator.generate(6, 5, 9);
        var borders = 0;
        for (var y = 0; y < maze.height(); y++) {
            for (var x = 0; x < maze.width(); x++) {
                if (!maze.isWall(x, y)) {
                    for (final var direction : Direction.values()) {
                        if (maze.isWall(new Position(x, y).neighbor(direction))) {
                            borders++;
                        }
                    }
                }
            }
        }
        assertEquals(borders, MazeGeometry.walls(maze).size());
        assertEquals(maze.passageCount(), MazeGeometry.floors(maze).size());
    }

    @Test
    void northIsAheadOfTheUnturnedCamera() {
        // the camera looks along +z; north must be +z, so that east lies to the right
        final var origin = new Position(3, 3);
        assertEquals(1, MazeGeometry.centerZ(origin.neighbor(Direction.NORTH)) - MazeGeometry.centerZ(origin));
        assertEquals(1, MazeGeometry.centerX(origin.neighbor(Direction.EAST)) - MazeGeometry.centerX(origin));
        assertEquals(0, MazeGeometry.yaw(Direction.NORTH));
        assertEquals(90, MazeGeometry.yaw(Direction.EAST));
    }

    @Test
    void aNicheReplacesOneFaceByNineParts() {
        final var maze = Maze.parse("###", "#E#", "###");
        final var prisoner = new Prisoner(maze.entrance(), Direction.EAST);
        final var walls = MazeGeometry.walls(maze, List.of(prisoner));
        assertEquals(4 - 1 + 9, walls.size());
        // the back of the niche lies NICHE_DEPTH behind the east face at x = 2
        final var back = walls.stream()
                .filter(quad -> quad.normal()[0] == -1 && quad.corners()[0] > 2)
                .toList();
        assertEquals(1, back.size());
        assertEquals(2 + MazeGeometry.NICHE_DEPTH, back.getFirst().corners()[0], 1e-6);
        final var center = MazeGeometry.inNiche(prisoner, 0.2);
        assertEquals(2.2, center[0], 1e-6);
        assertEquals(-1.5, center[1], 1e-6);
    }

    @Test
    void theFrameOfANicheContinuesTheTexture() {
        final var maze = Maze.parse("###", "#E#", "###");
        final var walls = MazeGeometry.walls(maze, List.of(new Prisoner(maze.entrance(), Direction.EAST)));
        final var leftStrip = walls.stream()
                .filter(quad -> quad.normal()[0] == -1 && quad.corners()[0] == 2 && quad.textureCorners()[0] == 0)
                .findFirst().orElseThrow();
        assertArrayEquals(new float[] {0, 1, MazeGeometry.NICHE_LEFT, 1, MazeGeometry.NICHE_LEFT, 0, 0, 0},
                leftStrip.textureCorners());
    }

    @Test
    void everyWallBlockHasATop() {
        final var maze = Maze.parse("####", "#E.#", "####");
        final var tops = MazeGeometry.tops(maze);
        assertEquals(10, tops.size());
        for (final var top : tops) {
            assertEquals(-MazeGeometry.WALL_HEIGHT, top.corners()[1]);
            assertArrayEquals(new float[] {0, -1, 0}, top.normal());
        }
    }

    @Test
    void aFloorMarkPointsForward() {
        final var mark = MazeGeometry.floorMark(new Position(0, 0), Direction.EAST, 0.5f, 0.01f);
        // the top edge of the texture (corners 2 and 3) lies to the east, at x = 0.75
        assertEquals(0.75, mark.corners()[6], 1e-6);
        assertEquals(0.75, mark.corners()[9], 1e-6);
        assertEquals(-0.01, mark.corners()[1], 1e-6);
    }
}
