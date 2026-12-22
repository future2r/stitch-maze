package name.ulbricht.stitchmaze.model;

import java.util.Objects;
import java.util.Optional;

/// Where the player stands in the maze and which way they look.
///
/// @param position the block the player stands on
/// @param facing   the direction the player looks in
public record Pose(Position position, Direction facing) {

    /// Checks the components.
    ///
    /// @param position the block the player stands on
    /// @param facing   the direction the player looks in
    public Pose {
        Objects.requireNonNull(position);
        Objects.requireNonNull(facing);
    }

    /// Returns the pose at the entrance of a maze, looking into the first open direction clockwise from north,
    /// so that the player does not start in front of a wall.
    ///
    /// @param maze the maze
    /// @return the starting pose
    public static Pose start(final Maze maze) {
        final var entrance = maze.entrance();
        for (final var direction : Direction.values()) {
            if (!maze.isWall(entrance.neighbor(direction))) {
                return new Pose(entrance, direction);
            }
        }
        return new Pose(entrance, Direction.NORTH);
    }

    /// Returns the pose after a quarter turn to the left on the spot.
    ///
    /// @return the turned pose
    public Pose turnedLeft() {
        return new Pose(this.position, this.facing.left());
    }

    /// Returns the pose after a quarter turn to the right on the spot.
    ///
    /// @return the turned pose
    public Pose turnedRight() {
        return new Pose(this.position, this.facing.right());
    }

    /// Returns the pose one step ahead, unless a wall is in the way.
    ///
    /// @param maze the maze
    /// @return the moved pose, or empty if the block ahead is a wall
    public Optional<Pose> forward(final Maze maze) {
        return step(maze, this.facing);
    }

    /// Returns the pose one step back, still looking the same way, unless a wall is in the way.
    ///
    /// @param maze the maze
    /// @return the moved pose, or empty if the block behind is a wall
    public Optional<Pose> back(final Maze maze) {
        return step(maze, this.facing.opposite());
    }

    private Optional<Pose> step(final Maze maze, final Direction direction) {
        final var target = this.position.neighbor(direction);
        return maze.isWall(target) ? Optional.empty() : Optional.of(new Pose(target, this.facing));
    }
}
