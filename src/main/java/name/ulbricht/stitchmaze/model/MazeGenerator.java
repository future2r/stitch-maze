package name.ulbricht.stitchmaze.model;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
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

    /// The room of the entrance, counted in rooms.
    private static final Position FIRST_ROOM = new Position(0, 0);

    private final int columns;
    private final int rows;
    private final int width;
    private final int height;
    private final boolean[] walls;
    private final Random random;

    private MazeGenerator(final int columns, final int rows, final long seed) {
        this.columns = columns;
        this.rows = rows;
        this.width = 2 * columns + 1;
        this.height = 2 * rows + 1;
        this.walls = new boolean[this.width * this.height];
        Arrays.fill(this.walls, true);
        this.random = new Random(seed);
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
        final var generator = new MazeGenerator(columns, rows, seed);
        generator.connectRooms();
        generator.addLoops(loopShare);
        return new Maze(generator.width, generator.height, generator.walls, blockOf(FIRST_ROOM));
    }

    /// Goes from room to room, each time through a wall into a room not visited yet, and back when there is none.
    private void connectRooms() {
        final var visited = new HashSet<Position>();
        final var path = new ArrayDeque<Position>();
        visited.add(FIRST_ROOM);
        open(blockOf(FIRST_ROOM));
        path.push(FIRST_ROOM);
        while (!path.isEmpty()) {
            final var room = path.peek();
            final var choices = Arrays.stream(Direction.values())
                    .filter(direction -> isRoom(room.neighbor(direction))
                            && !visited.contains(room.neighbor(direction)))
                    .toList();
            if (choices.isEmpty()) {
                path.pop();
            } else {
                final var direction = choices.get(this.random.nextInt(choices.size()));
                final var next = room.neighbor(direction);
                visited.add(next);
                open(blockOf(room).neighbor(direction));
                open(blockOf(next));
                path.push(next);
            }
        }
    }

    private void addLoops(final double loopShare) {
        // The walls between two rooms lie where exactly one coordinate is even, away from the outer wall.
        for (var y = 1; y < this.height - 1; y++) {
            for (var x = 1; x < this.width - 1; x++) {
                if ((x + y) % 2 == 1 && this.walls[y * this.width + x] && this.random.nextDouble() < loopShare) {
                    open(new Position(x, y));
                }
            }
        }
    }

    /// Tells whether a position, counted in rooms, lies in the maze.
    private boolean isRoom(final Position room) {
        return room.x() >= 0 && room.y() >= 0 && room.x() < this.columns && room.y() < this.rows;
    }

    /// Returns the block of a room, whose position is counted in rooms.
    private static Position blockOf(final Position room) {
        return new Position(2 * room.x() + 1, 2 * room.y() + 1);
    }

    private void open(final Position block) {
        this.walls[block.y() * this.width + block.x()] = false;
    }
}
