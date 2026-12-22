package name.ulbricht.stitchmaze.model;

/// A block of the maze grid.
///
/// @param x the column, growing to the east
/// @param y the row, growing to the south
public record Position(int x, int y) {

    /// Returns the neighboring block in a direction.
    ///
    /// @param direction the direction
    /// @return the block one step away
    public Position neighbor(final Direction direction) {
        return new Position(this.x + direction.dx(), this.y + direction.dy());
    }

    /// Returns the direction to a neighboring block.
    ///
    /// @param neighbor a block one step away
    /// @return the direction of that step
    /// @throws IllegalArgumentException if the block is no neighbor
    public Direction directionTo(final Position neighbor) {
        for (final var direction : Direction.values()) {
            if (neighbor(direction).equals(neighbor)) {
                return direction;
            }
        }
        throw new IllegalArgumentException(neighbor + " is no neighbor of " + this);
    }

    /// Returns the number of steps between two blocks when walls are ignored.
    ///
    /// @param other the other block
    /// @return the sum of the differences of columns and rows
    public int manhattanDistance(final Position other) {
        return Math.abs(this.x - other.x) + Math.abs(this.y - other.y);
    }
}
