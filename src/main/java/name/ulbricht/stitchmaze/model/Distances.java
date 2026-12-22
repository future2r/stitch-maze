package name.ulbricht.stitchmaze.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/// The length of the shortest way from one block of a maze to every other block, counted in steps.
public final class Distances {

    /// The distance of a wall or of a block that cannot be reached.
    public static final int UNREACHABLE = -1;

    private final Maze maze;
    private final int[] steps;

    private Distances(final Maze maze, final int[] steps) {
        this.maze = maze;
        this.steps = steps;
    }

    /// Measures the ways from a block by a breadth-first search.
    ///
    /// @param maze  the maze
    /// @param start the block to measure from, a passage
    /// @return the distances
    /// @throws IllegalArgumentException if the start is a wall
    public static Distances from(final Maze maze, final Position start) {
        Objects.requireNonNull(maze);
        if (maze.isWall(start)) {
            throw new IllegalArgumentException("The start " + start + " is a wall");
        }
        final var steps = new int[maze.width() * maze.height()];
        Arrays.fill(steps, UNREACHABLE);
        steps[index(maze, start)] = 0;
        final var queue = new ArrayDeque<Position>();
        queue.add(start);
        while (!queue.isEmpty()) {
            final var current = queue.remove();
            final var next = steps[index(maze, current)] + 1;
            for (final var direction : Direction.values()) {
                final var neighbor = current.neighbor(direction);
                if (!maze.isWall(neighbor) && steps[index(maze, neighbor)] == UNREACHABLE) {
                    steps[index(maze, neighbor)] = next;
                    queue.add(neighbor);
                }
            }
        }
        return new Distances(maze, steps);
    }

    /// Returns the length of the shortest way to a block.
    ///
    /// @param target the block
    /// @return the number of steps, or [#UNREACHABLE] for a wall or a block that cannot be reached
    public int to(final Position target) {
        return this.maze.isWall(target) ? UNREACHABLE : this.steps[index(this.maze, target)];
    }

    /// Returns a shortest way from a block back to the block the distances were measured from.
    ///
    /// @param start the block to go from
    /// @return the blocks of the way, without the start and with the end; empty if the start is the end
    /// @throws IllegalArgumentException if the start is a wall or cannot be reached
    public List<Position> wayFrom(final Position start) {
        var left = to(start);
        if (left == UNREACHABLE) {
            throw new IllegalArgumentException("No way from " + start);
        }
        final var way = new ArrayList<Position>(left);
        var current = start;
        while (left > 0) {
            left--;
            for (final var direction : Direction.values()) {
                final var neighbor = current.neighbor(direction);
                if (to(neighbor) == left) {
                    current = neighbor;
                    break;
                }
            }
            way.add(current);
        }
        return way;
    }

    /// Returns the block farthest away; of several equally far, the first row by row.
    ///
    /// @return the farthest block
    public Position farthest() {
        var best = 0;
        for (var index = 1; index < this.steps.length; index++) {
            if (this.steps[index] > this.steps[best]) {
                best = index;
            }
        }
        return new Position(best % this.maze.width(), best / this.maze.width());
    }

    private static int index(final Maze maze, final Position position) {
        return position.y() * maze.width() + position.x();
    }
}
