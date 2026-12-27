package name.ulbricht.stitchmaze.view;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.AmbientLight;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import name.ulbricht.stitchmaze.model.Pose;

/// The look at the maze from above: the camera rises above the player, stays for a moment and comes down again, while
/// it gets brighter. Must be used on the JavaFX thread.
final class Overview {

    private static final Color INSIDE_LIGHT = Color.rgb(34, 29, 24);
    private static final Color ABOVE_LIGHT = Color.rgb(170, 160, 145);

    /// How long the camera takes to rise, and to come down again.
    private static final Duration RISE = Duration.seconds(0.9);

    /// How long the camera stays up.
    private static final Duration HOLD = Duration.seconds(2.6);

    private final ViewRig rig;
    private final World world;
    private final Hands hands;
    private final AmbientLight ambient = new AmbientLight(INSIDE_LIGHT);
    private Timeline timeline;

    /// Creates the overview.
    ///
    /// @param rig   the camera
    /// @param world the maze to look at
    /// @param hands the player's hands, hidden while the camera is up
    Overview(final ViewRig rig, final World world, final Hands hands) {
        this.rig = rig;
        this.world = world;
        this.hands = hands;
    }

    /// Returns the light that shines everywhere, brighter in the overview.
    ///
    /// @return the light, to be added to the scene
    AmbientLight ambient() {
        return this.ambient;
    }

    /// Tells whether the camera is up in the air.
    ///
    /// @return whether the overview is being shown
    boolean isRunning() {
        return this.timeline != null;
    }

    /// Lets the camera rise, look down on the surroundings for a moment and come back.
    ///
    /// @param player where the player stands
    void start(final Pose player) {
        enter(player);
        final var up = new KeyValue[] {
            new KeyValue(this.rig.liftProperty(), 1, Interpolator.EASE_BOTH),
            new KeyValue(this.ambient.colorProperty(), ABOVE_LIGHT, Interpolator.EASE_BOTH),
        };
        final var down = new KeyValue[] {
            new KeyValue(this.rig.liftProperty(), 0, Interpolator.EASE_BOTH),
            new KeyValue(this.ambient.colorProperty(), INSIDE_LIGHT, Interpolator.EASE_BOTH),
        };
        this.timeline = new Timeline(
                new KeyFrame(RISE, up),
                new KeyFrame(RISE.add(HOLD), up),
                new KeyFrame(RISE.multiply(2).add(HOLD), down));
        this.timeline.setOnFinished(_ -> end());
        this.timeline.play();
    }

    /// Shows the overview at its highest point at once and leaves it there, for tests.
    ///
    /// @param player where the player stands
    void showInstantly(final Pose player) {
        enter(player);
        this.rig.liftProperty().set(1);
        this.ambient.setColor(ABOVE_LIGHT);
    }

    private void enter(final Pose player) {
        this.world.showFromAbove(player);
        // the hands stay down below with the player
        this.hands.setOverview(true);
    }

    /// Ends the overview at once.
    void end() {
        if (this.timeline != null) {
            this.timeline.setOnFinished(null);
            this.timeline.stop();
            this.timeline = null;
        }
        this.rig.liftProperty().set(0);
        this.ambient.setColor(INSIDE_LIGHT);
        this.world.showFromInside();
        this.hands.setOverview(false);
    }
}
