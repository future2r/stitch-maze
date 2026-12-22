package name.ulbricht.stitchmaze.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/// One game in a maze: the player looks for the hoard and carries it back to the entrance before the moves run
/// out. Every step costs a move; turning on the spot is free. The player picks up the hoard by stepping onto it.
/// Prisoners in niches of the walls show the way to the current goal; an overview of the surroundings costs a
/// share of the moves. Creatures stand or wander in the maze and fight the player who meets them; a blade, found
/// in the maze, wins a fight for sure but breaks. The player cannot carry the hoard and a blade at once.
public final class Game {

    /// The move budget as a multiple of the shortest way from the entrance to the hoard. The way there and back
    /// takes twice that way, so a player who never strays could do it twice.
    public static final int MOVE_FACTOR = 4;

    /// The share of the move budget that an overview costs.
    public static final double OVERVIEW_COST_SHARE = 0.05;

    /// The highest number of prisoners in a maze; a small maze may hold fewer.
    public static final int PRISONERS = 6;

    /// The fewest steps, walls ignored, between two prisoners, and between a prisoner and the entrance.
    public static final int PRISONER_SPACING = 8;

    /// The highest number of creatures in a maze; a small maze may hold fewer.
    public static final int CREATURES = 8;

    /// The highest number of blades lying in a maze.
    public static final int BLADES = 4;

    /// The fewest steps from the entrance to a creature at the start, so that the player can get going.
    public static final int CREATURE_SAFE_DISTANCE = 8;

    /// The fewest steps, walls ignored, between two creatures at the start, and between two blades.
    public static final int SPREAD = 5;

    /// The chance that a wandering creature moves when the player steps.
    public static final double WANDER_CHANCE = 0.6;

    /// The chance to win a fight without a blade.
    public static final double FIGHT_WIN_CHANCE = 0.5;

    /// How far the game has come.
    public enum State {
        /// The player looks for the hoard.
        SEARCHING,
        /// The player carries the hoard back to the entrance.
        RETURNING,
        /// The player brought the hoard out: the game is over.
        WON,
        /// The moves ran out first: the game is over.
        LOST,
        /// A creature won a fight: the game is over.
        DEFEATED
    }

    /// Something that happened during a step, besides the step itself.
    public enum Event {
        /// The player picked up the hoard.
        HOARD_TAKEN,
        /// The player picked up a blade.
        BLADE_TAKEN,
        /// The player dropped the blade to carry the hoard.
        BLADE_DROPPED,
        /// The player met a creature and slew it with the blade, which broke.
        FIGHT_WON_WITH_BLADE,
        /// The player met a creature and won the fight bare-handed.
        FIGHT_WON,
        /// The player met a creature and lost the fight: the game is over.
        FIGHT_LOST
    }

    private final Maze maze;
    private final Position hoard;
    private final int moveBudget;
    private final List<Prisoner> prisoners;
    private final List<Creature> creatures;
    private final Set<Position> blades;
    private final Random random;
    private final int scentDistance;
    private Position position;
    private int movesLeft;
    private boolean hasBlade;
    private State state = State.SEARCHING;

    /// Starts a game at the entrance, with the hoard on the block farthest from it and prisoners, creatures and
    /// blades placed by a seed.
    ///
    /// @param maze       the maze
    /// @param seed       the seed that places the prisoners, creatures and blades and decides the fights
    /// @param difficulty how many creatures wander
    public Game(final Maze maze, final long seed, final Difficulty difficulty) {
        this(maze, Distances.from(maze, maze.entrance()).farthest(), seed, difficulty);
    }

    private Game(final Maze maze, final Position hoard, final long seed, final Difficulty difficulty) {
        this(maze, hoard, MOVE_FACTOR * Distances.from(maze, maze.entrance()).to(hoard),
                placePrisoners(maze, hoard, seed), placeCreatures(maze, hoard, seed, difficulty),
                placeBlades(maze, hoard, seed), new Random(seed), difficulty.scentDistance());
    }

    /// Starts a game at the entrance with a given hoard, budget and prisoners, without creatures and blades.
    ///
    /// @param maze       the maze
    /// @param hoard      the block of the hoard, a passage other than the entrance
    /// @param moveBudget the number of moves, at least one
    /// @param prisoners  the prisoners, each in front of a wall
    Game(final Maze maze, final Position hoard, final int moveBudget, final List<Prisoner> prisoners) {
        this(maze, hoard, moveBudget, prisoners, List.of(), Set.of(), new Random(0), 0);
    }

    /// Starts a game at the entrance with everything given.
    ///
    /// @param maze       the maze
    /// @param hoard      the block of the hoard, a passage other than the entrance
    /// @param moveBudget the number of moves, at least one
    /// @param prisoners  the prisoners, each in front of a wall
    /// @param creatures  the creatures, on different passages other than the entrance and the hoard
    /// @param blades     the blocks of the blades, passages
    /// @param random     decides the moves of the creatures and the fights
    Game(final Maze maze, final Position hoard, final int moveBudget, final List<Prisoner> prisoners,
            final List<Creature> creatures, final Set<Position> blades, final Random random) {
        this(maze, hoard, moveBudget, prisoners, creatures, blades, random, 0);
    }

    /// Starts a game at the entrance with everything given, with creatures that scent the player.
    ///
    /// @param maze          the maze
    /// @param hoard         the block of the hoard, a passage other than the entrance
    /// @param moveBudget    the number of moves, at least one
    /// @param prisoners     the prisoners, each in front of a wall
    /// @param creatures     the creatures, on different passages other than the entrance and the hoard
    /// @param blades        the blocks of the blades, passages
    /// @param random        decides the moves of the creatures and the fights
    /// @param scentDistance within how many steps a wandering creature comes for the player, 0 for never
    Game(final Maze maze, final Position hoard, final int moveBudget, final List<Prisoner> prisoners,
            final List<Creature> creatures, final Set<Position> blades, final Random random,
            final int scentDistance) {
        this.maze = Objects.requireNonNull(maze);
        this.hoard = Objects.requireNonNull(hoard);
        if (maze.isWall(hoard) || hoard.equals(maze.entrance())) {
            throw new IllegalArgumentException("The hoard " + hoard + " must lie on a passage, not the entrance");
        }
        if (moveBudget < 1) {
            throw new IllegalArgumentException("No moves");
        }
        for (final var prisoner : prisoners) {
            if (maze.isWall(prisoner.front()) || !maze.isWall(prisoner.cell())) {
                throw new IllegalArgumentException("The prisoner " + prisoner + " is not in a wall by a passage");
            }
        }
        final var occupied = new HashSet<Position>();
        for (final var creature : creatures) {
            final var block = creature.position();
            if (maze.isWall(block) || block.equals(maze.entrance()) || block.equals(hoard) || !occupied.add(block)) {
                throw new IllegalArgumentException("The creature " + creature + " cannot stand there");
            }
        }
        for (final var blade : blades) {
            if (maze.isWall(blade)) {
                throw new IllegalArgumentException("The blade at " + blade + " lies in a wall");
            }
        }
        this.moveBudget = moveBudget;
        this.movesLeft = moveBudget;
        this.prisoners = List.copyOf(prisoners);
        this.creatures = new ArrayList<>(creatures);
        this.blades = new HashSet<>(blades);
        this.random = Objects.requireNonNull(random);
        this.scentDistance = scentDistance;
        this.position = maze.entrance();
    }
    /// Chooses niches for the prisoners: in walls inside the maze, next to a passage, apart from each other and
    /// from the entrance, and not in front of the hoard.
    private static List<Prisoner> placePrisoners(final Maze maze, final Position hoard, final long seed) {
        final var candidates = new ArrayList<Prisoner>();
        for (var y = 0; y < maze.height(); y++) {
            for (var x = 0; x < maze.width(); x++) {
                final var front = new Position(x, y);
                if (maze.isWall(front) || front.equals(hoard)
                        || front.manhattanDistance(maze.entrance()) < PRISONER_SPACING) {
                    continue;
                }
                for (final var direction : Direction.values()) {
                    final var cell = front.neighbor(direction);
                    if (maze.isWall(cell) && cell.x() > 0 && cell.y() > 0 && cell.x() < maze.width() - 1
                            && cell.y() < maze.height() - 1) {
                        candidates.add(new Prisoner(front, direction));
                    }
                }
            }
        }
        Collections.shuffle(candidates, new Random(seed));
        final var chosen = new ArrayList<Prisoner>();
        for (final var candidate : candidates) {
            if (chosen.size() == PRISONERS) {
                break;
            }
            if (chosen.stream().allMatch(other ->
                    other.front().manhattanDistance(candidate.front()) >= PRISONER_SPACING)) {
                chosen.add(candidate);
            }
        }
        return chosen;
    }

    /// Chooses the blocks of the creatures: passages far enough from the entrance, apart from each other and not
    /// on the hoard. A share of them, set by the difficulty, wanders.
    private static List<Creature> placeCreatures(final Maze maze, final Position hoard, final long seed,
            final Difficulty difficulty) {
        final var fromEntrance = Distances.from(maze, maze.entrance());
        final var candidates = passages(maze, block -> !block.equals(hoard)
                && fromEntrance.to(block) >= CREATURE_SAFE_DISTANCE);
        final var random = new Random(seed * 31 + 1);
        final var blocks = spread(candidates, CREATURES, random);
        final var wandering = (int) Math.round(blocks.size() * difficulty.wanderingShare());
        final var creatures = new ArrayList<Creature>();
        for (var index = 0; index < blocks.size(); index++) {
            creatures.add(new Creature(index, blocks.get(index), index < wandering));
        }
        return creatures;
    }

    /// Chooses the blocks of the blades: passages apart from each other, not at the entrance and not on the
    /// hoard.
    private static Set<Position> placeBlades(final Maze maze, final Position hoard, final long seed) {
        final var candidates = passages(maze, block -> !block.equals(hoard) && !block.equals(maze.entrance()));
        return new HashSet<>(spread(candidates, BLADES, new Random(seed * 31 + 2)));
    }

    private static List<Position> passages(final Maze maze, final Predicate<Position> allowed) {
        final var passages = new ArrayList<Position>();
        for (var y = 0; y < maze.height(); y++) {
            for (var x = 0; x < maze.width(); x++) {
                final var block = new Position(x, y);
                if (!maze.isWall(block) && allowed.test(block)) {
                    passages.add(block);
                }
            }
        }
        return passages;
    }

    /// Picks up to a number of blocks in random order, each at least [#SPREAD] steps from the ones picked before.
    private static List<Position> spread(final List<Position> candidates, final int count, final Random random) {
        Collections.shuffle(candidates, random);
        final var chosen = new ArrayList<Position>();
        for (final var candidate : candidates) {
            if (chosen.size() == count) {
                break;
            }
            if (chosen.stream().allMatch(other -> other.manhattanDistance(candidate) >= SPREAD)) {
                chosen.add(candidate);
            }
        }
        return chosen;
    }

    /// Returns the maze.
    ///
    /// @return the maze
    public Maze maze() {
        return this.maze;
    }

    /// Returns where the hoard lies, or lay before the player picked it up.
    ///
    /// @return the block of the hoard
    public Position hoard() {
        return this.hoard;
    }

    /// Returns the prisoners.
    ///
    /// @return the prisoners, which never change
    public List<Prisoner> prisoners() {
        return this.prisoners;
    }

    /// Returns the prisoner met on a block.
    ///
    /// @param front the block
    /// @return the prisoner whose niche lies next to the block, if any
    public Optional<Prisoner> prisonerAt(final Position front) {
        return this.prisoners.stream().filter(prisoner -> prisoner.front().equals(front)).findFirst();
    }

    /// Returns where the player stands.
    ///
    /// @return the player's block
    public Position position() {
        return this.position;
    }

    /// Returns where the player has to go now: to the hoard, or with it to the entrance.
    ///
    /// @return the block of the goal
    public Position goal() {
        return hasHoard() ? this.maze.entrance() : this.hoard;
    }

    /// Returns a shortest way from the player to the goal.
    ///
    /// @return the blocks of the way, without the player's block and with the goal
    public List<Position> wayToGoal() {
        return Distances.from(this.maze, goal()).wayFrom(this.position);
    }

    /// Returns the number of moves at the start.
    ///
    /// @return the move budget
    public int moveBudget() {
        return this.moveBudget;
    }

    /// Returns the number of moves the player still has.
    ///
    /// @return the moves left, zero at the earliest when the game is over
    public int movesLeft() {
        return this.movesLeft;
    }

    /// Returns the share of moves left, which sets the brightness of the torch.
    ///
    /// @return from 1 at the start down to 0
    public double torchLevel() {
        return (double) this.movesLeft / this.moveBudget;
    }

    /// Returns how far the game has come.
    ///
    /// @return the state
    public State state() {
        return this.state;
    }

    /// Tells whether the game is over, won or lost.
    ///
    /// @return whether no more steps are possible
    public boolean isOver() {
        return this.state == State.WON || this.state == State.LOST || this.state == State.DEFEATED;
    }

    /// Tells whether the player carries the hoard or has brought it out.
    ///
    /// @return whether the hoard has been picked up
    public boolean hasHoard() {
        return this.state == State.RETURNING || this.state == State.WON;
    }

    /// Returns the number of moves an overview costs.
    ///
    /// @return a share of the move budget, at least one
    public int overviewCost() {
        return Math.max(1, (int) Math.round(this.moveBudget * OVERVIEW_COST_SHARE));
    }

    /// Tells whether the player may take an overview: the game runs and more moves are left than it costs, so
    /// that an overview never ends the game.
    ///
    /// @return whether an overview is possible
    public boolean canOverview() {
        return !isOver() && this.movesLeft > overviewCost();
    }

    /// Takes an overview, which costs [#overviewCost()] moves.
    ///
    /// @throws IllegalStateException if [#canOverview()] is false
    public void overview() {
        if (!canOverview()) {
            throw new IllegalStateException("No overview possible");
        }
        this.movesLeft -= overviewCost();
    }

    /// Returns the creatures still alive.
    ///
    /// @return the creatures, a copy
    public List<Creature> creatures() {
        return List.copyOf(this.creatures);
    }

    /// Returns where blades lie.
    ///
    /// @return the blocks of the blades, a copy
    public Set<Position> blades() {
        return Set.copyOf(this.blades);
    }

    /// Tells whether the player carries a blade.
    ///
    /// @return whether the next fight is won for sure
    public boolean hasBlade() {
        return this.hasBlade;
    }

    /// Returns the number of moves a blade costs: half of the moves left.
    ///
    /// @return the moves
    public int bladeCost() {
        return this.movesLeft / 2;
    }

    /// Tells whether the player may buy a blade: the game runs, the player carries neither a blade nor the hoard,
    /// and the price leaves at least one move.
    ///
    /// @return whether a blade can be bought
    public boolean canBuyBlade() {
        return !isOver() && !this.hasBlade && !hasHoard() && bladeCost() > 0;
    }

    /// Buys a blade for [#bladeCost()] moves.
    ///
    /// @throws IllegalStateException if [#canBuyBlade()] is false
    public void buyBlade() {
        if (!canBuyBlade()) {
            throw new IllegalStateException("No blade can be bought");
        }
        this.movesLeft -= bladeCost();
        this.hasBlade = true;
    }

    /// Returns the number of steps from the player to the nearest creature.
    ///
    /// @return the steps, or [Distances#UNREACHABLE] if no creature is left
    public int nearestCreature() {
        final var distances = Distances.from(this.maze, this.position);
        return this.creatures.stream()
                .mapToInt(creature -> distances.to(creature.position()))
                .filter(steps -> steps != Distances.UNREACHABLE)
                .min()
                .orElse(Distances.UNREACHABLE);
    }

    /// Steps to a neighboring block, which costs one move. A creature on that block is fought; after that,
    /// stepping onto the hoard picks it up and drops the blade, stepping onto a blade without the hoard picks it
    /// up, and stepping onto the entrance with the hoard wins, even with the last move. Then the wandering
    /// creatures move, and one that steps onto the player is fought too.
    ///
    /// @param target the block, a passage next to the player
    /// @return what happened besides the step, in order
    /// @throws IllegalStateException    if the game is over
    /// @throws IllegalArgumentException if the block is no passage next to the player
    public List<Event> step(final Position target) {
        if (isOver()) {
            throw new IllegalStateException("The game is over");
        }
        if (this.maze.isWall(target) || target.manhattanDistance(this.position) != 1) {
            throw new IllegalArgumentException("Cannot step from " + this.position + " to " + target);
        }
        final var events = new ArrayList<Event>();
        this.position = target;
        this.movesLeft--;
        final var met = creatureAt(target);
        if (met.isPresent() && !fight(met.get(), events)) {
            return events;
        }
        if (this.state == State.SEARCHING && target.equals(this.hoard)) {
            this.state = State.RETURNING;
            events.add(Event.HOARD_TAKEN);
            if (this.hasBlade) {
                this.hasBlade = false;
                this.blades.add(target);
                events.add(Event.BLADE_DROPPED);
            }
        } else if (this.state == State.RETURNING && target.equals(this.maze.entrance())) {
            this.state = State.WON;
            return events;
        } else if (!this.hasBlade && !hasHoard() && this.blades.remove(target)) {
            this.hasBlade = true;
            events.add(Event.BLADE_TAKEN);
        }
        if (!moveCreatures(events)) {
            return events;
        }
        if (this.movesLeft == 0) {
            this.state = State.LOST;
        }
        return events;
    }

    private Optional<Creature> creatureAt(final Position block) {
        return this.creatures.stream().filter(creature -> creature.position().equals(block)).findFirst();
    }

    /// Lets every wandering creature take a step, by chance: onto a free passage next to it, never onto the
    /// entrance or the hoard. A creature that scents the player, within [#scentDistance] steps, takes the step
    /// towards the player; the others go at random, back the way they came only from a dead end.
    ///
    /// @return whether the player survived
    private boolean moveCreatures(final List<Event> events) {
        final var scent = this.scentDistance > 0 ? Distances.from(this.maze, this.position) : null;
        for (final var creature : List.copyOf(this.creatures)) {
            if (!creature.wanders() || !this.creatures.contains(creature)
                    || this.random.nextDouble() >= WANDER_CHANCE) {
                continue;
            }
            final var options = new ArrayList<Position>();
            for (final var direction : Direction.values()) {
                final var block = creature.position().neighbor(direction);
                if (!this.maze.isWall(block) && !block.equals(this.maze.entrance()) && !block.equals(this.hoard)
                        && creatureAt(block).isEmpty()) {
                    options.add(block);
                }
            }
            if (options.isEmpty()) {
                continue;
            }
            final Position target;
            final var away = scent == null ? Distances.UNREACHABLE : scent.to(creature.position());
            if (away != Distances.UNREACHABLE && away <= this.scentDistance) {
                target = options.stream().min(Comparator.comparingInt(scent::to)).orElseThrow();
            } else {
                if (options.size() > 1) {
                    options.remove(creature.previous());
                }
                target = options.get(this.random.nextInt(options.size()));
            }
            final var moved = creature.movedTo(target);
            this.creatures.set(this.creatures.indexOf(creature), moved);
            if (moved.position().equals(this.position) && !fight(moved, events)) {
                return false;
            }
        }
        return true;
    }

    /// Fights a creature: with a blade the player wins for sure and the blade breaks; without, by chance. The
    /// creature dies if the player wins; otherwise the game is lost.
    ///
    /// @return whether the player won
    private boolean fight(final Creature creature, final List<Event> events) {
        if (this.hasBlade) {
            this.hasBlade = false;
            events.add(Event.FIGHT_WON_WITH_BLADE);
        } else if (this.random.nextDouble() < FIGHT_WIN_CHANCE) {
            events.add(Event.FIGHT_WON);
        } else {
            this.state = State.DEFEATED;
            events.add(Event.FIGHT_LOST);
            return false;
        }
        this.creatures.remove(creature);
        return true;
    }
}
