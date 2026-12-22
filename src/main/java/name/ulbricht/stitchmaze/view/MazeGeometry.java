package name.ulbricht.stitchmaze.view;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

import name.ulbricht.stitchmaze.model.Direction;
import name.ulbricht.stitchmaze.model.Maze;
import name.ulbricht.stitchmaze.model.Position;
import name.ulbricht.stitchmaze.model.Prisoner;

/// Turns a maze into the rectangles of its walls, floor and ceiling, without JavaFX.
///
/// World coordinates follow JavaFX: `y` points down, so the floor lies at `y = 0` and the ceiling at
/// `y = -WALL_HEIGHT`. A block is one unit wide. The map's east is the world's `+x` and the map's north the
/// world's `+z`; this keeps the map and the view from being mirror images. Only the faces of walls that border
/// a passage are created: the inside of the walls can never be seen.
final class MazeGeometry {

    /// The height of the walls; a block is one unit wide.
    static final float WALL_HEIGHT = 1.0f;

    /// The left and right edge of a niche, as shares of the width of the wall face.
    static final float NICHE_LEFT = 0.22f;
    static final float NICHE_RIGHT = 0.78f;

    /// The bottom and top of a niche, as shares of the wall height.
    static final float NICHE_BOTTOM = 0.1f;
    static final float NICHE_TOP = 0.84f;

    /// How deep a niche reaches into the wall, in blocks.
    static final float NICHE_DEPTH = 0.4f;

    private MazeGeometry() {
    }

    /// Returns the world `x` of the center of a block.
    ///
    /// @param position the block
    /// @return the world coordinate
    static double centerX(final Position position) {
        return position.x() + 0.5;
    }

    /// Returns the world `z` of the center of a block.
    ///
    /// @param position the block
    /// @return the world coordinate
    static double centerZ(final Position position) {
        return -position.y() - 0.5;
    }

    /// Returns the rotation about the vertical axis that turns the camera, which looks along `+z`, into a
    /// direction.
    ///
    /// @param direction the direction
    /// @return the angle in degrees: north 0, east 90, south 180, west 270
    static double yaw(final Direction direction) {
        return direction.ordinal() * 90.0;
    }

    /// Returns the faces of the walls that border a passage, each facing into the passage.
    ///
    /// @param maze the maze
    /// @return the rectangles
    static List<Quad> walls(final Maze maze) {
        return walls(maze, List.of());
    }

    /// Returns the faces of the walls that border a passage, each facing into the passage, with a niche in the
    /// face behind every prisoner.
    ///
    /// @param maze      the maze
    /// @param prisoners the prisoners
    /// @return the rectangles
    static List<Quad> walls(final Maze maze, final Collection<Prisoner> prisoners) {
        final var niches = new HashSet<>(prisoners);
        final var quads = new ArrayList<Quad>();
        forEachPassage(maze, position -> {
            for (final var direction : Direction.values()) {
                if (maze.isWall(position.neighbor(direction))) {
                    final var face = new Face(position, direction);
                    if (niches.contains(new Prisoner(position, direction))) {
                        face.addNiche(quads);
                    } else {
                        quads.add(face.front(0, 1, 0, 1, 0));
                    }
                }
            }
        });
        return quads;
    }

    /// Returns the world position of a point in the middle of a prisoner's niche.
    ///
    /// @param prisoner the prisoner
    /// @param depth    how far behind the face of the wall, in blocks
    /// @return the world `x` and `z`
    static double[] inNiche(final Prisoner prisoner, final double depth) {
        final var point = new Face(prisoner.front(), prisoner.niche()).point(0.5f, 0, (float) depth);
        return new double[] {point[0], point[2]};
    }

    /// Returns one square on top of every wall block of the grid, facing up; seen only from above.
    ///
    /// @param maze the maze
    /// @return the rectangles
    static List<Quad> tops(final Maze maze) {
        final var quads = new ArrayList<Quad>();
        for (var y = 0; y < maze.height(); y++) {
            for (var x = 0; x < maze.width(); x++) {
                if (maze.isWall(x, y)) {
                    quads.add(horizontal(new Position(x, y), -WALL_HEIGHT, -1));
                }
            }
        }
        return quads;
    }

    /// Returns a square lying just above the floor in the middle of a block, with the top of its texture
    /// pointing in a direction.
    ///
    /// @param position the block
    /// @param forward  the direction the top of the texture points to
    /// @param size     the side of the square, in blocks
    /// @param lift     how far above the floor, in blocks
    /// @return the rectangle, facing up
    static Quad floorMark(final Position position, final Direction forward, final float size, final float lift) {
        final var centerX = (float) centerX(position);
        final var centerZ = (float) centerZ(position);
        final var half = size / 2;
        final float forwardX = forward.dx() * half;
        final float forwardZ = -forward.dy() * half;
        // to the right of the forward direction, as seen from above with forward at the top
        final var rightX = forwardZ;
        final var rightZ = -forwardX;
        return new Quad(new float[] {
            centerX - forwardX - rightX, -lift, centerZ - forwardZ - rightZ,
            centerX - forwardX + rightX, -lift, centerZ - forwardZ + rightZ,
            centerX + forwardX + rightX, -lift, centerZ + forwardZ + rightZ,
            centerX + forwardX - rightX, -lift, centerZ + forwardZ - rightZ,
        }, new float[] {0, -1, 0});
    }

    /// Returns one rectangle of floor for every passage, facing up.
    ///
    /// @param maze the maze
    /// @return the rectangles
    static List<Quad> floors(final Maze maze) {
        final var quads = new ArrayList<Quad>();
        forEachPassage(maze, position -> quads.add(horizontal(position, 0, -1)));
        return quads;
    }

    /// Returns one rectangle of ceiling for every passage, facing down.
    ///
    /// @param maze the maze
    /// @return the rectangles
    static List<Quad> ceilings(final Maze maze) {
        final var quads = new ArrayList<Quad>();
        forEachPassage(maze, position -> quads.add(horizontal(position, -WALL_HEIGHT, 1)));
        return quads;
    }

    private static void forEachPassage(final Maze maze, final Consumer<Position> action) {
        for (var y = 0; y < maze.height(); y++) {
            for (var x = 0; x < maze.width(); x++) {
                if (!maze.isWall(x, y)) {
                    action.accept(new Position(x, y));
                }
            }
        }
    }

    /// The face of the wall next to a passage, seen from the passage while looking in the direction, with
    /// coordinates of its own: `along` from its left edge (0) to its right edge (1), `up` from the floor (0) to
    /// the ceiling (1) and `depth` into the wall, in blocks. The texture covers the face once, upright; the parts
    /// of a niche continue it.
    private static final class Face {

        private final float leftX;
        private final float leftZ;
        private final float rightX;
        private final float rightZ;
        private final float outX;
        private final float outZ;

        Face(final Position position, final Direction direction) {
            this.outX = direction.dx();
            this.outZ = -direction.dy();
            final var right = direction.right();
            this.rightX = right.dx();
            this.rightZ = -right.dy();
            this.leftX = (float) (centerX(position) + this.outX * 0.5 - this.rightX * 0.5);
            this.leftZ = (float) (centerZ(position) + this.outZ * 0.5 - this.rightZ * 0.5);
        }

        /// A point of the face; `0 -` and `0 +` turn a negative zero into a positive one.
        float[] point(final float along, final float up, final float depth) {
            return new float[] {
                this.leftX + this.rightX * along + this.outX * depth,
                0 - up * WALL_HEIGHT,
                this.leftZ + this.rightZ * along + this.outZ * depth,
            };
        }

        /// A part of the face, or of the back of a niche, facing the passage.
        Quad front(final float along0, final float along1, final float up0, final float up1, final float depth) {
            return new Quad(corners(
                    point(along0, up0, depth), point(along1, up0, depth),
                    point(along1, up1, depth), point(along0, up1, depth)),
                    new float[] {0 - this.outX, 0, 0 - this.outZ},
                    new float[] {along0, 1 - up0, along1, 1 - up0, along1, 1 - up1, along0, 1 - up1});
        }

        void addNiche(final List<Quad> quads) {
            final var left = NICHE_LEFT;
            final var right = NICHE_RIGHT;
            final var bottom = NICHE_BOTTOM;
            final var top = NICHE_TOP;
            final var depth = NICHE_DEPTH;
            // the frame around the opening
            quads.add(front(0, left, 0, 1, 0));
            quads.add(front(right, 1, 0, 1, 0));
            quads.add(front(left, right, 0, bottom, 0));
            quads.add(front(left, right, top, 1, 0));
            // the back and the sides of the niche
            quads.add(front(left, right, bottom, top, depth));
            quads.add(side(left, bottom, top, depth, 1));
            quads.add(side(right, bottom, top, depth, -1));
            // the sill, facing up, and the lintel, facing down
            quads.add(flat(bottom, left, right, depth, -1));
            quads.add(flat(top, left, right, depth, 1));
        }

        /// A side of a niche at `along`, facing to the right (`sign` 1) or to the left (-1).
        private Quad side(final float along, final float up0, final float up1, final float depth, final int sign) {
            return new Quad(corners(
                    point(along, up0, depth), point(along, up0, 0),
                    point(along, up1, 0), point(along, up1, depth)),
                    new float[] {0 + this.rightX * sign, 0, 0 + this.rightZ * sign},
                    new float[] {0, 1 - up0, depth, 1 - up0, depth, 1 - up1, 0, 1 - up1});
        }

        /// The bottom or the top of a niche at `up`, facing up (`normalY` -1) or down (1).
        private Quad flat(final float up, final float along0, final float along1, final float depth,
                final float normalY) {
            return new Quad(corners(
                    point(along0, up, depth), point(along1, up, depth),
                    point(along1, up, 0), point(along0, up, 0)),
                    new float[] {0, normalY, 0},
                    new float[] {along0, 0, along1, 0, along1, depth, along0, depth});
        }

        private static float[] corners(final float[]... points) {
            final var corners = new float[12];
            for (var index = 0; index < points.length; index++) {
                System.arraycopy(points[index], 0, corners, index * 3, 3);
            }
            return corners;
        }
    }

    /// A floor or ceiling square at a height; `normalY` is -1 for up (floor) and 1 for down (ceiling).
    private static Quad horizontal(final Position position, final float y, final float normalY) {
        final var west = (float) position.x();
        final var east = west + 1;
        final var north = (float) -position.y();
        final var south = north - 1;
        if (normalY < 0) {
            // the floor, seen from above with north at the top
            return new Quad(new float[] {west, y, south, east, y, south, east, y, north, west, y, north},
                    new float[] {0, normalY, 0});
        }
        // the ceiling, seen from below with north at the bottom
        return new Quad(new float[] {west, y, north, east, y, north, east, y, south, west, y, south},
                new float[] {0, normalY, 0});
    }
}
