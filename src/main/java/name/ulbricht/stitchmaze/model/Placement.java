package name.ulbricht.stitchmaze.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

/// Chooses where everything in a maze is at the start of a game: the same maze and seed always give the same places.
final class Placement {

    private final Maze maze;
    private final long seed;
    private final Distances fromEntrance;
    private final Position hoard;

    /// Creates the placement for a maze, with the hoard on the block farthest from the entrance.
    ///
    /// @param maze the maze
    /// @param seed the seed that places the prisoners, creatures and blades
    Placement(final Maze maze, final long seed) {
        this.maze = maze;
        this.seed = seed;
        this.fromEntrance = Distances.from(maze, maze.entrance());
        this.hoard = this.fromEntrance.farthest();
    }

    /// Returns where the hoard lies.
    ///
    /// @return the block of the hoard
    Position hoard() {
        return this.hoard;
    }

    /// Returns the number of steps from the entrance to the hoard.
    ///
    /// @return the length of the shortest way
    int stepsToHoard() {
        return this.fromEntrance.to(this.hoard);
    }

    /// Chooses niches for the prisoners: in walls inside the maze, next to a passage, apart from each other and
    /// from the entrance, and not in front of the hoard.
    ///
    /// @return the prisoners
    List<Prisoner> prisoners() {
        final var candidates = new ArrayList<Prisoner>();
        for (final var front : this.maze.passages()) {
            if (front.equals(this.hoard)
                    || front.manhattanDistance(this.maze.entrance()) < Game.PRISONER_SPACING) {
                continue;
            }
            for (final var direction : Direction.values()) {
                if (isInnerWall(front.neighbor(direction))) {
                    candidates.add(new Prisoner(front, direction));
                }
            }
        }
        Collections.shuffle(candidates, new Random(this.seed));
        return chooseApart(candidates, Prisoner::front, Game.PRISONERS, Game.PRISONER_SPACING);
    }

    private boolean isInnerWall(final Position block) {
        return this.maze.isWall(block) && block.x() > 0 && block.y() > 0
                && block.x() < this.maze.width() - 1 && block.y() < this.maze.height() - 1;
    }

    /// Chooses the blocks of the creatures: passages far enough from the entrance, apart from each other and not
    /// on the hoard. A share of them, set by the difficulty, wanders.
    ///
    /// @param difficulty how many creatures wander
    /// @return the creatures
    List<Creature> creatures(final Difficulty difficulty) {
        final var candidates = new ArrayList<>(this.maze.passages());
        candidates.removeIf(block -> block.equals(this.hoard)
                || this.fromEntrance.to(block) < Game.CREATURE_SAFE_DISTANCE);
        Collections.shuffle(candidates, new Random(this.seed * 31 + 1));
        final var blocks = chooseApart(candidates, Function.identity(), Game.CREATURES, Game.SPREAD);
        final var wandering = (int) Math.round(blocks.size() * difficulty.wanderingShare());
        final var creatures = new ArrayList<Creature>();
        for (var index = 0; index < blocks.size(); index++) {
            creatures.add(new Creature(index, blocks.get(index), index < wandering));
        }
        return creatures;
    }

    /// Chooses the blocks of the blades: passages apart from each other, not at the entrance and not on the
    /// hoard.
    ///
    /// @return the blocks
    Set<Position> blades() {
        final var candidates = new ArrayList<>(this.maze.passages());
        candidates.removeAll(List.of(this.hoard, this.maze.entrance()));
        Collections.shuffle(candidates, new Random(this.seed * 31 + 2));
        return new HashSet<>(chooseApart(candidates, Function.identity(), Game.BLADES, Game.SPREAD));
    }

    /// Picks up to `count` candidates in their order, each at least `spacing` steps, walls ignored, from the ones
    /// picked before.
    private static <T> List<T> chooseApart(final List<T> candidates, final Function<T, Position> block,
            final int count, final int spacing) {
        final var chosen = new ArrayList<T>();
        for (final var candidate : candidates) {
            if (chosen.size() == count) {
                break;
            }
            final var position = block.apply(candidate);
            if (chosen.stream().allMatch(other -> block.apply(other).manhattanDistance(position) >= spacing)) {
                chosen.add(candidate);
            }
        }
        return chosen;
    }
}
