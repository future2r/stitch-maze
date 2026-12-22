package name.ulbricht.stitchmaze.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import name.ulbricht.stitchmaze.model.Direction;
import name.ulbricht.stitchmaze.model.Maze;
import name.ulbricht.stitchmaze.model.Pose;
import name.ulbricht.stitchmaze.model.Position;

class WalkerTest {

    private static final Maze MAZE = Maze.parse(
            "######",
            "#E...#",
            "#.####",
            "######");

    /// Records the movements and finishes them only when told to.
    private static final class RecordingAnimator implements Walker.Animator {

        private final List<Pose> targets = new ArrayList<>();
        private Runnable finished;

        @Override
        public void animate(final Pose from, final Pose to, final Runnable done) {
            this.targets.add(to);
            this.finished = done;
        }

        void finish() {
            final var done = this.finished;
            this.finished = null;
            done.run();
        }
    }

    @Test
    void movesAtOnceAndAnimates() {
        final var animator = new RecordingAnimator();
        final var walker = new Walker(animator, MAZE, Pose.start(MAZE));
        walker.command(Walker.Command.FORWARD);
        assertEquals(new Position(2, 1), walker.pose().position());
        assertTrue(walker.isMoving());
        animator.finish();
        assertFalse(walker.isMoving());
        assertEquals(1, animator.targets.size());
    }

    @Test
    void keepsTheLatestCommandDuringAnAnimation() {
        final var animator = new RecordingAnimator();
        final var walker = new Walker(animator, MAZE, Pose.start(MAZE));
        walker.command(Walker.Command.FORWARD);
        walker.command(Walker.Command.TURN_LEFT);
        walker.command(Walker.Command.FORWARD);
        assertEquals(new Pose(new Position(2, 1), Direction.EAST), walker.pose());
        animator.finish();
        assertEquals(new Pose(new Position(3, 1), Direction.EAST), walker.pose());
        assertTrue(walker.isMoving());
        animator.finish();
        assertFalse(walker.isMoving());
        assertEquals(2, animator.targets.size());
    }

    @Test
    void ignoresStepsIntoWalls() {
        final var animator = new RecordingAnimator();
        final var walker = new Walker(animator, MAZE, Pose.start(MAZE));
        walker.command(Walker.Command.BACK);
        assertEquals(Pose.start(MAZE), walker.pose());
        assertFalse(walker.isMoving());
        assertTrue(animator.targets.isEmpty());
    }

    @Test
    void turnsOnTheSpot() {
        final var walker = new Walker((from, to, done) -> done.run(), MAZE, Pose.start(MAZE));
        walker.command(Walker.Command.TURN_RIGHT);
        assertEquals(new Pose(new Position(1, 1), Direction.SOUTH), walker.pose());
        walker.command(Walker.Command.FORWARD);
        assertEquals(new Position(1, 2), walker.pose().position());
        walker.command(Walker.Command.TURN_LEFT);
        walker.command(Walker.Command.TURN_LEFT);
        assertEquals(Direction.NORTH, walker.pose().facing());
    }

    @Test
    void resetForgetsAKeptCommand() {
        final var animator = new RecordingAnimator();
        final var walker = new Walker(animator, MAZE, Pose.start(MAZE));
        walker.command(Walker.Command.FORWARD);
        walker.command(Walker.Command.FORWARD);
        walker.reset(MAZE, Pose.start(MAZE));
        assertFalse(walker.isMoving());
        assertEquals(Pose.start(MAZE), walker.pose());
    }

    @Test
    void reportsStepsButNotTurns() {
        final var steps = new ArrayList<Position>();
        final var walker = new Walker((from, to, done) -> done.run(), steps::add, MAZE, Pose.start(MAZE));
        walker.command(Walker.Command.FORWARD);
        walker.command(Walker.Command.TURN_LEFT);
        walker.command(Walker.Command.BACK);
        walker.command(Walker.Command.FORWARD);
        assertEquals(List.of(new Position(2, 1)), steps);
    }

    @Test
    void ignoresCommandsWhileDisabled() {
        final var animator = new RecordingAnimator();
        final var walker = new Walker(animator, MAZE, Pose.start(MAZE));
        walker.command(Walker.Command.FORWARD);
        walker.command(Walker.Command.FORWARD);
        walker.disable();
        animator.finish();
        walker.command(Walker.Command.FORWARD);
        assertEquals(new Position(2, 1), walker.pose().position());
        walker.reset(MAZE, Pose.start(MAZE));
        walker.command(Walker.Command.TURN_RIGHT);
        assertEquals(Direction.SOUTH, walker.pose().facing());
    }
}
