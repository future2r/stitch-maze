package name.ulbricht.stitchmaze.model;

/// One of the four directions of the maze grid, in clockwise order. On the map, `x` grows to the east and `y`
/// to the south.
public enum Direction {

    /// Up on the map: `y` decreases.
    NORTH(0, -1),

    /// Right on the map: `x` increases.
    EAST(1, 0),

    /// Down on the map: `y` increases.
    SOUTH(0, 1),

    /// Left on the map: `x` decreases.
    WEST(-1, 0);

    private static final Direction[] CLOCKWISE = values();

    private final int dx;
    private final int dy;

    Direction(final int dx, final int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    /// Returns the change of `x` for one step in this direction.
    ///
    /// @return -1, 0 or 1
    public int dx() {
        return this.dx;
    }

    /// Returns the change of `y` for one step in this direction.
    ///
    /// @return -1, 0 or 1
    public int dy() {
        return this.dy;
    }

    /// Returns the direction after a quarter turn to the right.
    ///
    /// @return the next direction clockwise
    public Direction right() {
        return CLOCKWISE[(ordinal() + 1) % CLOCKWISE.length];
    }

    /// Returns the direction after a quarter turn to the left.
    ///
    /// @return the next direction counterclockwise
    public Direction left() {
        return CLOCKWISE[(ordinal() + CLOCKWISE.length - 1) % CLOCKWISE.length];
    }

    /// Returns the direction behind.
    ///
    /// @return the opposite direction
    public Direction opposite() {
        return CLOCKWISE[(ordinal() + 2) % CLOCKWISE.length];
    }
}
