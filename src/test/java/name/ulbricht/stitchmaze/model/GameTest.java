package name.ulbricht.stitchmaze.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.Serial;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class GameTest {

    private static final Maze MAZE = Maze.parse(
            "######",
            "#E...#",
            "######");

    private static final Maze CORRIDOR = Maze.parse(
            "#######",
            "#E....#",
            "#######");

    private static final Maze JUNCTION = Maze.parse(
            "#########",
            "#E.....##",
            "#####.###",
            "#####.###",
            "#########");

    /// Where the hoard lies in [#MAZE].
    private static final Position HOARD = new Position(3, 1);

    @Test
    void putsTheHoardFarthestAwayAndGivesFourTimesItsWay() {
        final var game = new Game(MAZE, 1, Difficulty.NORMAL);
        assertEquals(new Position(4, 1), game.hoard());
        assertEquals(12, game.moveBudget());
        assertEquals(12, game.movesLeft());
        assertEquals(MAZE.entrance(), game.position());
        assertEquals(Game.State.SEARCHING, game.state());
        assertEquals(1.0, game.torchLevel());
    }

    @Test
    void picksUpTheHoardAndWinsAtTheEntrance() {
        final var game = new Game(MAZE, HOARD, 10, List.of());
        game.step(new Position(2, 1));
        game.step(HOARD);
        assertEquals(Game.State.RETURNING, game.state());
        assertTrue(game.hasHoard());
        game.step(new Position(2, 1));
        game.step(MAZE.entrance());
        assertEquals(Game.State.WON, game.state());
        assertTrue(game.isOver());
        assertEquals(6, game.movesLeft());
    }

    @Test
    void theEntranceWithoutTheHoardWinsNothing() {
        final var game = new Game(MAZE, HOARD, 10, List.of());
        game.step(new Position(2, 1));
        game.step(MAZE.entrance());
        assertEquals(Game.State.SEARCHING, game.state());
        assertFalse(game.hasHoard());
    }

    @Test
    void losesWhenTheMovesRunOut() {
        final var game = new Game(MAZE, HOARD, 3, List.of());
        game.step(new Position(2, 1));
        game.step(HOARD);
        game.step(new Position(2, 1));
        assertEquals(Game.State.LOST, game.state());
        assertEquals(0.0, game.torchLevel());
        assertThrows(IllegalStateException.class, () -> game.step(MAZE.entrance()));
    }

    @Test
    void theLastMoveCanStillWin() {
        final var game = new Game(MAZE, new Position(2, 1), 2, List.of());
        game.step(new Position(2, 1));
        game.step(MAZE.entrance());
        assertEquals(Game.State.WON, game.state());
    }

    @Test
    void stepsOnlyToNeighboringPassages() {
        final var game = new Game(MAZE, HOARD, 10, List.of());
        assertThrows(IllegalArgumentException.class, () -> game.step(new Position(1, 0)));
        assertThrows(IllegalArgumentException.class, () -> game.step(new Position(3, 1)));
    }

    @Test
    void showsTheWayToTheHoardAndThenBackToTheEntrance() {
        final var game = new Game(MAZE, HOARD, 10, List.of());
        assertEquals(List.of(new Position(2, 1), HOARD), game.wayToGoal());
        game.step(new Position(2, 1));
        game.step(HOARD);
        assertEquals(MAZE.entrance(), game.goal());
        assertEquals(List.of(new Position(2, 1), MAZE.entrance()), game.wayToGoal());
    }

    @Test
    void findsThePrisonerInFrontOfANiche() {
        final var prisoner = new Prisoner(new Position(2, 1), Direction.NORTH);
        final var game = new Game(MAZE, HOARD, 10, List.of(prisoner));
        assertEquals(prisoner, game.prisonerAt(new Position(2, 1)).orElseThrow());
        assertTrue(game.prisonerAt(new Position(3, 1)).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> new Game(MAZE, HOARD, 10, List.of(new Prisoner(new Position(2, 1), Direction.EAST))));
    }

    @Test
    void anOverviewCostsAShareOfTheMoves() {
        final var game = new Game(MAZE, HOARD, 100, List.of());
        assertEquals(5, game.overviewCost());
        game.overview();
        assertEquals(95, game.movesLeft());
    }

    @Test
    void anOverviewNeverTakesTheLastMove() {
        final var game = new Game(MAZE, HOARD, 20, List.of());
        assertEquals(1, game.overviewCost());
        for (var step = 0; step < 19; step++) {
            game.step(step % 2 == 0 ? new Position(2, 1) : MAZE.entrance());
        }
        assertFalse(game.canOverview());
        assertThrows(IllegalStateException.class, game::overview);
    }

    @Test
    void placesPrisonersInInnerWallsApartFromEachOther() {
        final var maze = MazeGenerator.generate(12, 12, 4711);
        final var game = new Game(maze, 4711, Difficulty.NORMAL);
        final var prisoners = game.prisoners();
        assertEquals(Game.PRISONERS, prisoners.size());
        for (final var prisoner : prisoners) {
            assertFalse(maze.isWall(prisoner.front()));
            assertTrue(maze.isWall(prisoner.cell()));
            assertTrue(prisoner.cell().x() > 0 && prisoner.cell().y() > 0);
            assertTrue(prisoner.cell().x() < maze.width() - 1 && prisoner.cell().y() < maze.height() - 1);
            assertTrue(prisoner.front().manhattanDistance(maze.entrance()) >= Game.PRISONER_SPACING);
            for (final var other : prisoners) {
                if (other != prisoner) {
                    assertTrue(other.front().manhattanDistance(prisoner.front()) >= Game.PRISONER_SPACING);
                }
            }
        }
        assertEquals(prisoners, new Game(maze, 4711, Difficulty.NORMAL).prisoners());
    }

    @Test
    void aBladeWinsAFightForSureAndBreaks() {
        final var creature = new Creature(0, new Position(4, 1), false);
        final var game = new Game(CORRIDOR, new Position(5, 1), 20, List.of(), List.of(creature),
                Set.of(new Position(2, 1)), new FixedRandom(0.99));
        assertEquals(List.of(Game.Event.BLADE_TAKEN), game.step(new Position(2, 1)));
        assertTrue(game.hasBlade());
        assertTrue(game.blades().isEmpty());
        assertEquals(List.of(), game.step(new Position(3, 1)));
        assertEquals(List.of(Game.Event.FIGHT_WON_WITH_BLADE), game.step(new Position(4, 1)));
        assertFalse(game.hasBlade());
        assertTrue(game.creatures().isEmpty());
        assertEquals(Game.State.SEARCHING, game.state());
    }

    @Test
    void withoutABladeALuckyPlayerWinsTheFight() {
        final var creature = new Creature(0, new Position(2, 1), false);
        final var game = new Game(CORRIDOR, new Position(5, 1), 20, List.of(), List.of(creature), Set.of(),
                new FixedRandom(Game.FIGHT_WIN_CHANCE / 2));
        assertEquals(List.of(Game.Event.FIGHT_WON), game.step(new Position(2, 1)));
        assertTrue(game.creatures().isEmpty());
    }

    @Test
    void withoutABladeAnUnluckyPlayerIsDefeated() {
        final var creature = new Creature(0, new Position(2, 1), false);
        final var game = new Game(CORRIDOR, new Position(5, 1), 20, List.of(), List.of(creature), Set.of(),
                new FixedRandom(Game.FIGHT_WIN_CHANCE));
        assertEquals(List.of(Game.Event.FIGHT_LOST), game.step(new Position(2, 1)));
        assertEquals(Game.State.DEFEATED, game.state());
        assertTrue(game.isOver());
        assertEquals(List.of(creature), game.creatures());
        assertThrows(IllegalStateException.class, () -> game.step(MAZE.entrance()));
    }

    @Test
    void theHoardTakesThePlaceOfTheBlade() {
        final var game = new Game(CORRIDOR, new Position(3, 1), 20, List.of(), List.of(),
                Set.of(new Position(2, 1)), new FixedRandom(0));
        game.step(new Position(2, 1));
        assertEquals(List.of(Game.Event.HOARD_TAKEN, Game.Event.BLADE_DROPPED), game.step(new Position(3, 1)));
        assertFalse(game.hasBlade());
        assertEquals(Set.of(new Position(3, 1)), game.blades());
        // with the hoard, the blade stays where it lies
        game.step(new Position(4, 1));
        assertEquals(List.of(), game.step(new Position(3, 1)));
        assertFalse(game.hasBlade());
    }

    @Test
    void aWanderingCreatureComesToThePlayer() {
        final var creature = new Creature(0, new Position(5, 1), true);
        final var game = new Game(CORRIDOR, new Position(2, 1), 20, List.of(), List.of(creature), Set.of(),
                new FixedRandom(0));
        assertEquals(4, game.nearestCreature());
        // stepping off the hoard's block; the creature never steps onto it
        game.step(new Position(2, 1));
        assertEquals(new Position(4, 1), game.creatures().getFirst().position());
        assertEquals(List.of(Game.Event.FIGHT_WON), game.step(new Position(3, 1)));
        assertTrue(game.creatures().isEmpty());
        assertEquals(Distances.UNREACHABLE, game.nearestCreature());
    }

    @ParameterizedTest
    @CsvSource({"3, 4", "0, 6"})
    void aCreatureThatScentsThePlayerComesForIt(final int scentDistance, final int column) {
        final var creature = new Creature(0, new Position(5, 1), true);
        final var game = new Game(JUNCTION, new Position(5, 3), 20, List.of(), List.of(creature), Set.of(),
                new FixedRandom(0), scentDistance);
        game.step(new Position(2, 1));
        // at random, the creature would take the first way, to the east
        assertEquals(new Position(column, 1), game.creatures().getFirst().position());
    }

    @Test
    void aBladeCostsHalfOfTheMovesLeft() {
        final var game = new Game(CORRIDOR, new Position(5, 1), 21, List.of());
        game.step(new Position(2, 1));
        assertTrue(game.canBuyBlade());
        assertEquals(10, game.bladeCost());
        game.buyBlade();
        assertEquals(10, game.movesLeft());
        assertTrue(game.hasBlade());
        assertFalse(game.canBuyBlade());
        assertThrows(IllegalStateException.class, game::buyBlade);
    }

    @Test
    void noBladeCanBeBoughtWithTheHoard() {
        final var game = new Game(CORRIDOR, new Position(2, 1), 20, List.of());
        game.step(new Position(2, 1));
        assertFalse(game.canBuyBlade());
    }

    @Test
    void noBladeCanBeBoughtForTheLastMove() {
        final var game = new Game(CORRIDOR, new Position(5, 1), 2, List.of());
        game.step(new Position(2, 1));
        assertFalse(game.canBuyBlade());
    }

    @Test
    void aWaitingCreatureStaysOnItsBlock() {
        final var creature = new Creature(0, new Position(5, 1), false);
        final var game = new Game(CORRIDOR, new Position(2, 1), 20, List.of(), List.of(creature), Set.of(),
                new FixedRandom(0));
        game.step(new Position(2, 1));
        game.step(new Position(3, 1));
        assertEquals(List.of(creature), game.creatures());
        assertEquals(2, game.nearestCreature());
    }

    @Test
    void noCreatureOnTheEntranceOrTheHoard() {
        final var hoard = new Position(3, 1);
        assertThrows(IllegalArgumentException.class, () -> new Game(CORRIDOR, hoard, 20, List.of(),
                List.of(new Creature(0, CORRIDOR.entrance(), false)), Set.of(), new FixedRandom(0)));
        assertThrows(IllegalArgumentException.class, () -> new Game(CORRIDOR, hoard, 20, List.of(),
                List.of(new Creature(0, hoard, false)), Set.of(), new FixedRandom(0)));
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void placesCreaturesApartAndAwayFromTheEntrance(final Difficulty difficulty) {
        final var maze = MazeGenerator.generate(12, 12, 4711);
        final var game = new Game(maze, 4711, difficulty);
        final var fromEntrance = Distances.from(maze, maze.entrance());
        final var creatures = game.creatures();
        assertEquals(Game.CREATURES, creatures.size());
        for (final var creature : creatures) {
            assertFalse(maze.isWall(creature.position()));
            assertTrue(fromEntrance.to(creature.position()) >= Game.CREATURE_SAFE_DISTANCE);
            assertFalse(creature.position().equals(game.hoard()));
            for (final var other : creatures) {
                if (other != creature) {
                    assertTrue(other.position().manhattanDistance(creature.position()) >= Game.SPREAD);
                }
            }
        }
        assertEquals(Math.round(Game.CREATURES * difficulty.wanderingShare()),
                creatures.stream().filter(Creature::wanders).count());
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void placesBladesOnPassagesButNotAtTheEntranceOrTheHoard(final Difficulty difficulty) {
        final var maze = MazeGenerator.generate(12, 12, 4711);
        final var game = new Game(maze, 4711, difficulty);
        final var blades = game.blades();
        assertEquals(Game.BLADES, blades.size());
        for (final var blade : blades) {
            assertFalse(maze.isWall(blade));
            assertFalse(blade.equals(maze.entrance()) || blade.equals(game.hoard()));
        }
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void sameSeedGivesTheSameCreaturesAndBlades(final Difficulty difficulty) {
        final var maze = MazeGenerator.generate(12, 12, 4711);
        final var game = new Game(maze, 4711, difficulty);
        final var again = new Game(maze, 4711, difficulty);
        assertEquals(game.creatures(), again.creatures());
        assertEquals(game.blades(), again.blades());
    }

    /// A random source that always gives the same number, and the first choice.
    private static final class FixedRandom extends Random {

        @Serial
        private static final long serialVersionUID = 1L;

        private final double value;

        FixedRandom(final double value) {
            this.value = value;
        }

        @Override
        public double nextDouble() {
            return this.value;
        }

        @Override
        public int nextInt(final int bound) {
            return 0;
        }
    }
}
