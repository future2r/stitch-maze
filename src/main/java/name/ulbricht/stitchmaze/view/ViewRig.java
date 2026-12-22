package name.ulbricht.stitchmaze.view;

import javafx.animation.AnimationTimer;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ObservableDoubleValue;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.paint.Color;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.util.Duration;

import name.ulbricht.stitchmaze.model.Difficulty;
import name.ulbricht.stitchmaze.model.Pose;

/// The player's eyes and torch: a camera with a warm, flickering point light, moved and turned through the
/// maze in smooth animations.
final class ViewRig extends Group implements Walker.Animator {

    /// The height of the eyes above the floor, as a share of the wall height.
    private static final double EYE_HEIGHT = 0.5;

    private static final double FIELD_OF_VIEW = 70;
    private static final double NEAR_CLIP = 0.02;
    private static final double FAR_CLIP = 60;

    private static final Duration STEP_DURATION = Duration.millis(220);
    private static final Duration TURN_DURATION = Duration.millis(180);

    private static final Color TORCH_COLOR = Color.rgb(255, 205, 140);
    private static final double TORCH_LINEAR_ATTENUATION = 0.15;
    private static final double TORCH_QUADRATIC_ATTENUATION = 0.22;
    private static final double TORCH_RANGE = 9;

    /// How far the torch still reaches when it has burnt down.
    private static final double TORCH_MIN_RANGE = 1.5;

    /// How bright the torch still is, as a share, when it has burnt down.
    private static final double TORCH_MIN_STRENGTH = 0.12;

    /// How much darker the torch gets at most while it flickers.
    private static final double FLICKER_DEPTH = 0.3;

    /// Where the torch is held, beside and below the eyes, and how far its flame sways from there.
    private static final double TORCH_X = -0.12;
    private static final double TORCH_Y = 0.08;
    private static final double SWAY = 0.035;

    private final Translate position = new Translate();
    private final Rotate rotation = new Rotate(0, Rotate.Y_AXIS);
    private final Rotate pitch = new Rotate(0, Rotate.X_AXIS);
    private final DoubleProperty lift = new SimpleDoubleProperty();
    private final DoubleProperty flame = new SimpleDoubleProperty(1);
    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private final PointLight torch = new PointLight(TORCH_COLOR);
    private final AnimationTimer flicker;
    private Timeline animation;
    private double torchStrength = 1;
    /// The height of the camera above the floor in the overview, in wall heights.
    private double overviewHeight = Difficulty.NORMAL.overviewHeight();

    /// Creates the camera and the torch.
    ViewRig() {
        this.camera.setFieldOfView(FIELD_OF_VIEW);
        this.camera.setNearClip(NEAR_CLIP);
        this.camera.setFarClip(FAR_CLIP);
        this.torch.setLinearAttenuation(TORCH_LINEAR_ATTENUATION);
        this.torch.setQuadraticAttenuation(TORCH_QUADRATIC_ATTENUATION);
        this.torch.setMaxRange(TORCH_RANGE);
        // a little to the left and below the eyes, as if held in the left hand
        this.torch.setTranslateX(TORCH_X);
        this.torch.setTranslateY(TORCH_Y);
        getChildren().setAll(this.camera, this.torch);
        getTransforms().setAll(this.position, this.rotation, this.pitch);
        this.lift.subscribe(this::lifted);
        this.flicker = new AnimationTimer() {
            @Override
            public void handle(final long now) {
                flicker(now);
            }
        };
    }

    /// Returns the camera, which looks along the rig's `+z`.
    ///
    /// @return the camera
    PerspectiveCamera camera() {
        return this.camera;
    }

    /// Sets how high the camera rises for the overview.
    ///
    /// @param height the height above the floor, in wall heights
    void setOverviewHeight(final double height) {
        this.overviewHeight = height;
    }

    /// Returns how bright the flame of the torch is at the moment, while it flickers.
    ///
    /// @return from 1 for the brightest flame down to `1 - FLICKER_DEPTH`
    ObservableDoubleValue flame() {
        return this.flame;
    }

    /// Returns the angle by which the camera is turned about the vertical axis, in degrees.
    ///
    /// @return the angle, which grows with right turns and is not kept between 0 and 360
    ObservableDoubleValue yaw() {
        return this.rotation.angleProperty();
    }

    /// Sets how far the torch has burnt down: the less is left, the weaker and shorter its light. The light
    /// fades slowly at first and quickly towards the end.
    ///
    /// @param level from 1 for a fresh torch down to 0 for a burnt-out one
    void setTorchLevel(final double level) {
        final var left = Math.sqrt(Math.clamp(level, 0, 1));
        this.torchStrength = TORCH_MIN_STRENGTH + (1 - TORCH_MIN_STRENGTH) * left;
        this.torch.setMaxRange(TORCH_MIN_RANGE + (TORCH_RANGE - TORCH_MIN_RANGE) * left);
        this.torch.setColor(TORCH_COLOR.deriveColor(0, 1, this.torchStrength, 1));
    }

    /// Starts the torch's flickering.
    void startFlicker() {
        this.flicker.start();
    }

    /// Stops the torch's flickering.
    void stopFlicker() {
        this.flicker.stop();
    }

    /// Puts the eyes into a pose at once, stopping a running animation.
    ///
    /// @param pose the pose
    void place(final Pose pose) {
        stopAnimation();
        this.lift.set(0);
        this.position.setX(MazeGeometry.centerX(pose.position()));
        this.position.setY(-EYE_HEIGHT * MazeGeometry.WALL_HEIGHT);
        this.position.setZ(MazeGeometry.centerZ(pose.position()));
        this.rotation.setAngle(MazeGeometry.yaw(pose.facing()));
    }

    /// Returns how far the camera has risen for the overview: at 0 it is at eye height looking ahead, at 1 high
    /// above the player looking straight down, with the player's view direction at the top of the picture.
    ///
    /// @return the lift, to be animated from 0 to 1 and back
    DoubleProperty liftProperty() {
        return this.lift;
    }

    private void lifted(final Number value) {
        final var share = value.doubleValue();
        this.position.setY(-(EYE_HEIGHT + (this.overviewHeight - EYE_HEIGHT) * share) * MazeGeometry.WALL_HEIGHT);
        // a negative angle turns the view from ahead (+z) down to the floor (+y)
        this.pitch.setAngle(-90 * share);
    }

    /// Stops a running animation without finishing it.
    void stopAnimation() {
        if (this.animation != null) {
            this.animation.setOnFinished(null);
            this.animation.stop();
            this.animation = null;
        }
    }

    @Override
    public void animate(final Pose from, final Pose to, final Runnable finished) {
        stopAnimation();
        // The angle keeps growing or shrinking instead of jumping between 0 and 360, so turns never take the
        // long way round.
        var angle = this.rotation.getAngle();
        if (to.facing() == from.facing().right()) {
            angle += 90;
        } else if (to.facing() == from.facing().left()) {
            angle -= 90;
        }
        final var turn = to.facing() != from.facing();
        final var end = new KeyFrame(turn ? TURN_DURATION : STEP_DURATION,
                new KeyValue(this.position.xProperty(), MazeGeometry.centerX(to.position()), Interpolator.EASE_BOTH),
                new KeyValue(this.position.zProperty(), MazeGeometry.centerZ(to.position()), Interpolator.EASE_BOTH),
                new KeyValue(this.rotation.angleProperty(), angle, Interpolator.EASE_BOTH));
        this.animation = new Timeline(end);
        this.animation.setOnFinished(_ -> {
            this.animation = null;
            finished.run();
        });
        this.animation.play();
    }

    private void flicker(final long now) {
        // waves of unrelated speeds never repeat visibly; the fast ones make the flame jitter, the slow ones
        // make it breathe
        final var seconds = now / 1e9;
        final var wave = 0.5 + 0.22 * Math.sin(seconds * 3.1) + 0.16 * Math.sin(seconds * 7.3 + 0.4)
                + 0.12 * Math.sin(seconds * 17.9 + 1.3) + 0.08 * Math.sin(seconds * 31.7 + 2.1);
        final var dip = Math.clamp(wave, 0, 1);
        this.flame.set(1 - FLICKER_DEPTH * dip);
        final var brightness = this.torchStrength * (1 - FLICKER_DEPTH * dip);
        // a dimmer flame is a little redder
        this.torch.setColor(TORCH_COLOR.deriveColor(-6 * dip, 1, brightness, 1));
        // the flame sways, so that the shadows move a little
        this.torch.setTranslateX(TORCH_X + SWAY * Math.sin(seconds * 2.3 + Math.sin(seconds * 5.1)));
        this.torch.setTranslateY(TORCH_Y + SWAY * 0.6 * Math.sin(seconds * 3.7 + 0.8));
    }
}
