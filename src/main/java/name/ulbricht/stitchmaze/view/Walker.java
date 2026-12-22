package name.ulbricht.stitchmaze.view;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import name.ulbricht.stitchmaze.model.Maze;
import name.ulbricht.stitchmaze.model.Pose;
import name.ulbricht.stitchmaze.model.Position;

/// Moves the player through the maze one block or one quarter turn at a time, without JavaFX.
///
/// The pose changes at once; an [Animator] then shows the movement. A command that arrives during an
/// animation is kept and carried out right after it, so that quick key presses chain smoothly; a newer command
/// replaces a kept one. A step into a wall does nothing.
final class Walker {

    /// What the player can do.
    enum Command {
        /// One block ahead.
        FORWARD,
        /// One block back, still looking ahead.
        BACK,
        /// A quarter turn to the left.
        TURN_LEFT,
        /// A quarter turn to the right.
        TURN_RIGHT
    }

    /// Shows the movement from one pose to the next.
    interface Animator {

        /// Starts to show a movement.
        ///
        /// @param from     the pose before
        /// @param to       the pose after: one block away or a quarter turn
        /// @param finished to run when the movement has been shown, possibly at once
        void animate(Pose from, Pose to, Runnable finished);
    }

    private final Animator animator;
    private final Consumer<Position> stepped;
    private Maze maze;
    private Pose pose;
    private boolean moving;
    private Command pending;
    private boolean enabled;

    /// Creates a walker in a maze.
    ///
    /// @param animator shows the movements
    /// @param maze     the maze
    /// @param pose     the starting pose
    Walker(final Animator animator, final Maze maze, final Pose pose) {
        this(animator, _ -> { }, maze, pose);
    }

    /// Creates a walker in a maze that reports its steps.
    ///
    /// @param animator shows the movements
    /// @param stepped  told the block of every step before the step is shown; turns are not reported
    /// @param maze     the maze
    /// @param pose     the starting pose
    Walker(final Animator animator, final Consumer<Position> stepped, final Maze maze, final Pose pose) {
        this.animator = Objects.requireNonNull(animator);
        this.stepped = Objects.requireNonNull(stepped);
        reset(maze, pose);
    }

    /// Puts the walker into a maze, forgets a kept command and accepts commands again. The caller stops a
    /// running animation.
    ///
    /// @param newMaze the maze
    /// @param newPose the starting pose
    void reset(final Maze newMaze, final Pose newPose) {
        this.maze = Objects.requireNonNull(newMaze);
        this.pose = Objects.requireNonNull(newPose);
        this.moving = false;
        this.pending = null;
        this.enabled = true;
    }

    /// Ignores all further commands, and forgets a kept one, until the next [#reset(Maze, Pose)]; the running
    /// animation still finishes.
    void disable() {
        this.enabled = false;
        this.pending = null;
    }

    /// Returns where the player stands, or will stand when the running animation has finished.
    ///
    /// @return the pose
    Pose pose() {
        return this.pose;
    }

    /// Tells whether a movement is being shown.
    ///
    /// @return whether an animation runs
    boolean isMoving() {
        return this.moving;
    }

    /// Carries out a command now, or after the running animation; does nothing while disabled.
    ///
    /// @param command the command
    void command(final Command command) {
        Objects.requireNonNull(command);
        if (!this.enabled) {
            return;
        }
        if (this.moving) {
            this.pending = command;
        } else {
            execute(command);
        }
    }

    private void execute(final Command command) {
        final Optional<Pose> target = switch (command) {
            case FORWARD -> this.pose.forward(this.maze);
            case BACK -> this.pose.back(this.maze);
            case TURN_LEFT -> Optional.of(this.pose.turnedLeft());
            case TURN_RIGHT -> Optional.of(this.pose.turnedRight());
        };
        if (target.isEmpty()) {
            return;
        }
        final var from = this.pose;
        this.pose = target.get();
        this.moving = true;
        if (!from.position().equals(this.pose.position())) {
            this.stepped.accept(this.pose.position());
        }
        this.animator.animate(from, this.pose, this::finished);
    }

    private void finished() {
        this.moving = false;
        final var next = this.pending;
        this.pending = null;
        if (next != null) {
            execute(next);
        }
    }
}
