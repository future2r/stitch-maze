package name.ulbricht.stitchmaze.model;

import java.util.Objects;

/// A creature in the maze, which fights the player who meets it.
///
/// @param id       a number that tells the creatures of a game apart while they move
/// @param position the block it stands on
/// @param previous the block it came from, the same as `position` if it has not moved yet
/// @param wanders  whether it wanders through the maze, a step at a time, instead of waiting on its block
public record Creature(int id, Position position, Position previous, boolean wanders) {

    /// Checks the arguments.
    ///
    /// @param id       a number that tells the creatures of a game apart while they move
    /// @param position the block it stands on
    /// @param previous the block it came from, the same as `position` if it has not moved yet
    /// @param wanders  whether it wanders through the maze
    public Creature {
        Objects.requireNonNull(position);
        Objects.requireNonNull(previous);
    }

    /// Creates a creature that has not moved yet.
    ///
    /// @param id       a number that tells the creatures of a game apart
    /// @param position the block it stands on
    /// @param wanders  whether it wanders through the maze
    public Creature(final int id, final Position position, final boolean wanders) {
        this(id, position, position, wanders);
    }

    /// Returns the creature after a step.
    ///
    /// @param target the block it steps to
    /// @return the moved creature
    Creature movedTo(final Position target) {
        return new Creature(this.id, target, this.position, this.wanders);
    }
}
