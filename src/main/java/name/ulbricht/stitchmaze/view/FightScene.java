package name.ulbricht.stitchmaze.view;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/// A short fight, drawn over the view: the creature leaps at the player, then it either tumbles away, beaten, or
/// the view flashes red. Must be used on the JavaFX thread.
final class FightScene extends StackPane {

    /// The height of the creature at its closest, in pixels.
    private static final double HEIGHT = 380;
    private static final Duration LEAP = Duration.millis(240);
    private static final Duration HIT = Duration.millis(120);
    private static final Duration HIT_END = LEAP.add(HIT);
    private static final Duration FIGHT_END = HIT_END.add(Duration.millis(420));
    private static final Color WOUND = Color.rgb(200, 20, 10);

    private final Group creature = new Group();
    private final Rectangle flash = new Rectangle();
    private Timeline timeline;

    /// Creates the scene, empty until a fight.
    FightScene() {
        this.creature.getChildren().setAll(SpriteArt.view("creature", HEIGHT),
                SpriteArt.view("creature-glow", HEIGHT));
        this.flash.setFill(WOUND);
        this.flash.widthProperty().bind(widthProperty());
        this.flash.heightProperty().bind(heightProperty());
        this.flash.setManaged(false);
        setMouseTransparent(true);
        setPickOnBounds(false);
        getChildren().setAll(this.flash, this.creature);
        hideAll();
    }

    /// Plays a fight the player wins: the creature tumbles away into the dark.
    void playWon() {
        play(18, 8, new KeyFrame(FIGHT_END, new KeyValue(this.creature.opacityProperty(), 0),
                new KeyValue(this.creature.scaleXProperty(), 0.25, Interpolator.EASE_IN),
                new KeyValue(this.creature.scaleYProperty(), 0.25, Interpolator.EASE_IN),
                new KeyValue(this.creature.rotateProperty(), 120, Interpolator.EASE_IN),
                new KeyValue(this.creature.translateYProperty(), 160, Interpolator.EASE_IN)));
    }

    /// Plays a fight the player loses: the creature comes all the way, and the view flashes red.
    void playLost() {
        play(-12, -6,
                new KeyFrame(HIT_END, new KeyValue(this.flash.opacityProperty(), 0.6)),
                new KeyFrame(FIGHT_END, new KeyValue(this.creature.opacityProperty(), 0),
                        new KeyValue(this.creature.scaleXProperty(), 2.2, Interpolator.EASE_IN),
                        new KeyValue(this.creature.scaleYProperty(), 2.2, Interpolator.EASE_IN),
                        new KeyValue(this.flash.opacityProperty(), 0.25)));
        this.flash.setVisible(true);
    }

    /// Lets the creature leap at the player and jolt as the blow lands, and then shows how the fight ends.
    ///
    /// @param joltX     how far the blow throws the creature to the right, in pixels
    /// @param joltAngle how far the blow turns the creature clockwise, in degrees
    /// @param ending    what follows the blow
    private void play(final double joltX, final double joltAngle, final KeyFrame... ending) {
        stop();
        // the animation starts from these values
        prepare();
        this.timeline = new Timeline(
                new KeyFrame(LEAP, new KeyValue(this.creature.opacityProperty(), 1),
                        new KeyValue(this.creature.scaleXProperty(), 1, Interpolator.EASE_IN),
                        new KeyValue(this.creature.scaleYProperty(), 1, Interpolator.EASE_IN),
                        new KeyValue(this.creature.translateYProperty(), -20)),
                new KeyFrame(LEAP.add(HIT.divide(2)), new KeyValue(this.creature.translateXProperty(), joltX),
                        new KeyValue(this.creature.rotateProperty(), joltAngle)),
                new KeyFrame(HIT_END, new KeyValue(this.creature.translateXProperty(), 0),
                        new KeyValue(this.creature.rotateProperty(), 0)));
        this.timeline.getKeyFrames().addAll(ending);
        this.timeline.setOnFinished(_ -> {
            this.timeline = null;
            this.creature.setVisible(false);
        });
        this.timeline.play();
    }

    /// Puts the creature far away and makes the flash transparent.
    private void prepare() {
        this.flash.setOpacity(0);
        this.creature.setOpacity(0);
        this.creature.setScaleX(0.3);
        this.creature.setScaleY(0.3);
        this.creature.setRotate(0);
        this.creature.setTranslateX(0);
        this.creature.setTranslateY(0);
        this.creature.setVisible(true);
    }

    /// Ends a fight at once and removes everything it shows.
    void stop() {
        if (this.timeline != null) {
            this.timeline.stop();
            this.timeline = null;
        }
        hideAll();
    }

    private void hideAll() {
        this.creature.setVisible(false);
        this.flash.setVisible(false);
    }
}
