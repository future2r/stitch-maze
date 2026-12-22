package name.ulbricht.stitchmaze.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/// Creates random mazes from a seed: the same seed and size always give the same maze.
///
/// The maze consists of rooms of one block, separated by walls of one block, inside a closed outer wall: a
/// maze of `columns` × `rows` rooms has `2 * columns + 1` × `2 * rows + 1` blocks. A depth-first search with
/// backtracking first connects all rooms by exactly one path each; then some of the remaining inner walls are
/// removed, so that there are loops to escape around. The entrance is the room in the north-west corner.
public final class MazeGenerator {

    /// The smallest number of rooms per side.
    public static final int MIN_ROOMS = 2;

    /// The share of the remaining inner walls that [#generate(int, int, long)] removes.
    public static final double DEFAULT_LOOP_SHARE = 0.08;

    private MazeGenerator() {
    }

    /// Creates a maze with the default share of loops.
    ///
    /// @param columns the number of rooms from west to east, at least [#MIN_ROOMS]
    /// @param rows    the number of rooms from north to south, at least [#MIN_ROOMS]
    /// @param seed    the seed of the random numbers
    /// @return the maze
    public static Maze generate(final int columns, final int rows, final long seed) {
        return generate(columns, rows, seed, DEFAULT_LOOP_SHARE);
    }

    /// Creates a maze.
    ///
    /// @param columns   the number of rooms from west to east, at least [#MIN_ROOMS]
    /// @param rows      the number of rooms from north to south, at least [#MIN_ROOMS]
    /// @param seed      the seed of the random numbers
    /// @param loopShare the share of the inner walls left after connecting all rooms that are removed, from 0
    ///                  (exactly one path between any two rooms) to 1 (no inner walls between rooms)
    /// @return the maze
    public static Maze generate(final int columns, final int rows, final long seed, final double loopShare) {
        if (columns < MIN_ROOMS || rows < MIN_ROOMS) {
            throw new IllegalArgumentException("At least " + MIN_ROOMS + " rooms per side: " + columns + "x" + rows);
        }
        if (!(loopShare >= 0 && loopShare <= 1)) {
            throw new IllegalArgumentException("Loop share out of range: " + loopShare);
        }
        final var width = 2 * columns + 1;
        final var height = 2 * rows + 1;
        final var walls = new boolean[width * height];
        Arrays.fill(walls, true);
        final var random = new Random(seed);

        connectRooms(walls, width, columns, rows, random);
        addLoops(walls, width, height, random, loopShare);
        return new Maze(width, height, walls, new Position(1, 1));
    }

    private static void connectRooms(final boolean[] walls, final int width, final int columns, final int rows,
            final Random random) {
        final var visited = new boolean[columns * rows];
        final var path = new ArrayDeque<Integer>();
        final var choices = new ArrayList<Direction>(Direction.values().length);
        visited[0] = true;
        walls[width + 1] = false;
        path.push(0);
        while (!path.isEmpty()) {
            final int room = path.peek();
            final var column = room % columns;
            final var row = room / columns;
            choices.clear();
            for (final var direction : Direction.values()) {
                final var nextColumn = column + direction.dx();
                final var nextRow = row + direction.dy();
                if (nextColumn >= 0 && nextRow >= 0 && nextColumn < columns && nextRow < rows
                        && !visited[nextRow * columns + nextColumn]) {
                    choices.add(direction);
                }
            }
            if (choices.isEmpty()) {
                path.pop();
            } else {
                final var direction = choices.get(random.nextInt(choices.size()));
                final var nextColumn = column + direction.dx();
                final var nextRow = row + direction.dy();
                visited[nextRow * columns + nextColumn] = true;
                walls[(2 * row + 1 + direction.dy()) * width + 2 * column + 1 + direction.dx()] = false;
                walls[(2 * nextRow + 1) * width + 2 * nextColumn + 1] = false;
                path.push(nextRow * columns + nextColumn);
            }
        }
    }

    private static void addLoops(final boolean[] walls, final int width, final int height, final Random random,
            final double loopShare) {
        // The walls between two rooms lie where exactly one coordinate is even, away from the outer wall.
        for (var y = 1; y < height - 1; y++) {
            for (var x = 1; x < width - 1; x++) {
                if ((x + y) % 2 == 1 && walls[y * width + x] && random.nextDouble() < loopShare) {
                    walls[y * width + x] = false;
                }
            }
        }
    }
}
