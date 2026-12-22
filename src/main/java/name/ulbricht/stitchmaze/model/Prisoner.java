package name.ulbricht.stitchmaze.model;

import java.util.Objects;

/// A prisoner in a niche of a wall. Whoever steps in front of the niche is shown the way to their goal.
///
/// @param front the passage in front of the niche, where the player meets the prisoner
/// @param niche the direction from the front to the wall with the niche
public record Prisoner(Position front, Direction niche) {

    /// Checks the components.
    ///
    /// @param front the passage in front of the niche, where the player meets the prisoner
    /// @param niche the direction from the front to the wall with the niche
    public Prisoner {
        Objects.requireNonNull(front);
        Objects.requireNonNull(niche);
    }

    /// Returns the wall block with the niche.
    ///
    /// @return the block behind the front
    public Position cell() {
        return this.front.neighbor(this.niche);
    }
}
