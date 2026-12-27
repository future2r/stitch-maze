package name.ulbricht.stitchmaze.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/// An immutable maze on a grid of blocks, each a wall or a passage. Everything outside the grid counts as wall.
public final class Maze {

    private final int width;
    private final int height;
    private final boolean[] walls;
    private final Position entrance;

    /// Creates a maze; the array is copied.
    ///
    /// @param width    the number of columns
    /// @param height   the number of rows
    /// @param walls    for each block, row by row, whether it is a wall
    /// @param entrance the block where the player starts and must return to
    Maze(final int width, final int height, final boolean[] walls, final Position entrance) {
        if (width < 1 || height < 1 || walls.length != width * height) {
            throw new IllegalArgumentException("Size " + width + "x" + height + " does not match the blocks");
        }
        this.width = width;
        this.height = height;
        this.walls = walls.clone();
        this.entrance = Objects.requireNonNull(entrance);
        if (isWall(entrance)) {
            throw new IllegalArgumentException("The entrance " + entrance + " is not a passage");
        }
    }

    /// Reads a maze from text: `#` is a wall, `.` a passage and `E` the entrance, which is a passage too.
    ///
    /// @param rows the rows of the maze, all of the same length
    /// @return the maze
    /// @throws IllegalArgumentException if the rows differ in length, hold other characters, or there is not
    ///         exactly one entrance
    public static Maze parse(final String... rows) {
        if (rows.length == 0) {
            throw new IllegalArgumentException("No rows");
        }
        final var width = rows[0].length();
        final var walls = new boolean[width * rows.length];
        Position entrance = null;
        for (var y = 0; y < rows.length; y++) {
            if (rows[y].length() != width) {
                throw new IllegalArgumentException("Row " + y + " has a different length");
            }
            for (var x = 0; x < width; x++) {
                switch (rows[y].charAt(x)) {
                    case '#' -> walls[y * width + x] = true;
                    case '.' -> walls[y * width + x] = false;
                    case 'E' -> {
                        if (entrance != null) {
                            throw new IllegalArgumentException("More than one entrance");
                        }
                        entrance = new Position(x, y);
                    }
                    default -> throw new IllegalArgumentException("Unknown block '" + rows[y].charAt(x) + "'");
                }
            }
        }
        if (entrance == null) {
            throw new IllegalArgumentException("No entrance");
        }
        return new Maze(width, rows.length, walls, entrance);
    }

    /// Returns the number of columns.
    ///
    /// @return the width in blocks
    public int width() {
        return this.width;
    }

    /// Returns the number of rows.
    ///
    /// @return the height in blocks
    public int height() {
        return this.height;
    }

    /// Returns the block where the player starts and must return to with the hoard.
    ///
    /// @return the entrance, a passage
    public Position entrance() {
        return this.entrance;
    }

    /// Tells whether a block lies on the grid.
    ///
    /// @param x the column
    /// @param y the row
    /// @return whether the block is part of the grid
    public boolean contains(final int x, final int y) {
        return x >= 0 && y >= 0 && x < this.width && y < this.height;
    }

    /// Tells whether a block is a wall; everything outside the grid is.
    ///
    /// @param x the column
    /// @param y the row
    /// @return whether the block is a wall
    public boolean isWall(final int x, final int y) {
        return !contains(x, y) || this.walls[y * this.width + x];
    }

    /// Tells whether a block is a wall; everything outside the grid is.
    ///
    /// @param position the block
    /// @return whether the block is a wall
    public boolean isWall(final Position position) {
        return isWall(position.x(), position.y());
    }

    /// Returns all passage blocks.
    ///
    /// @return the blocks that are not walls, row by row
    public List<Position> passages() {
        final var passages = new ArrayList<Position>();
        for (var y = 0; y < this.height; y++) {
            for (var x = 0; x < this.width; x++) {
                if (!isWall(x, y)) {
                    passages.add(new Position(x, y));
                }
            }
        }
        return passages;
    }

    /// Returns the number of passage blocks.
    ///
    /// @return the number of blocks that are not walls
    public int passageCount() {
        var count = 0;
        for (final var wall : this.walls) {
            if (!wall) {
                count++;
            }
        }
        return count;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof final Maze maze && this.width == maze.width && this.height == maze.height
                && this.entrance.equals(maze.entrance) && Arrays.equals(this.walls, maze.walls);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.width, this.entrance, Arrays.hashCode(this.walls));
    }

    /// Returns the maze in the text form that [#parse(String...)] reads, one line per row.
    @Override
    public String toString() {
        final var text = new StringBuilder((this.width + 1) * this.height);
        for (var y = 0; y < this.height; y++) {
            for (var x = 0; x < this.width; x++) {
                if (this.entrance.x() == x && this.entrance.y() == y) {
                    text.append('E');
                } else {
                    text.append(isWall(x, y) ? '#' : '.');
                }
            }
            text.append('\n');
        }
        return text.toString();
    }
}
