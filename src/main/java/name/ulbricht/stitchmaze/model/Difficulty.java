package name.ulbricht.stitchmaze.model;

/// How hard a game is: how large the maze is, how many of the creatures wander through it instead of waiting on
/// their block, how far a wandering creature scents the player, and how much of the maze the overview shows.
public enum Difficulty {

    /// A small maze; the creatures wait where they are, so that the player can go around them; the overview shows
    /// the most.
    EASY(10, 0, 0, 11),

    /// Half of the creatures wander, and come for the player when close.
    NORMAL(12, 0.5, 3, 9),

    /// A large maze; all creatures wander and scent the player from afar; the overview shows the least.
    HARD(14, 1, 6, 7);

    private final int rooms;
    private final double wanderingShare;
    private final int scentDistance;
    private final double overviewHeight;

    Difficulty(final int rooms, final double wanderingShare, final int scentDistance, final double overviewHeight) {
        this.rooms = rooms;
        this.wanderingShare = wanderingShare;
        this.scentDistance = scentDistance;
        this.overviewHeight = overviewHeight;
    }

    /// Returns the size of the maze.
    ///
    /// @return the number of rooms per side
    public int rooms() {
        return this.rooms;
    }

    /// Returns the share of creatures that wander.
    ///
    /// @return from 0 to 1
    public double wanderingShare() {
        return this.wanderingShare;
    }

    /// Returns how far a wandering creature scents the player: within that many steps, it comes for the player
    /// instead of wandering at random.
    ///
    /// @return the steps, 0 for creatures that never scent the player
    public int scentDistance() {
        return this.scentDistance;
    }

    /// Returns how high the overview looks down from: the higher, the more of the maze it shows.
    ///
    /// @return the height above the floor, in wall heights
    public double overviewHeight() {
        return this.overviewHeight;
    }
}
