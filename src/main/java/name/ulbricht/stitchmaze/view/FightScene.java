package name.ulbricht.stitchmaze.view;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.image.ImageView;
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
    private static final Duration END = Duration.millis(420);
    private static final Color WOUND = Color.rgb(200, 20, 10);

    private final Group creature = new Group();
    private final Rectangle flash = new Rectangle();
    private Timeline timeline;

    /// Creates the scene, empty until a fight.
    FightScene() {
        final var picture = new ImageView(SpriteArt.figure("creature"));
        final var glow = new ImageView(SpriteArt.figure("creature-glow"));
        for (final var view : new ImageView[] {picture, glow}) {
            view.setPreserveRatio(true);
            view.setFitHeight(HEIGHT);
        }
        this.creature.getChildren().setAll(picture, glow);
        this.flash.setFill(WOUND);
        this.flash.widthProperty().bind(widthProperty());
        this.flash.heightProperty().bind(heightProperty());
        this.flash.setManaged(false);
        setMouseTransparent(true);
        setPickOnBounds(false);
        getChildren().setAll(this.flash, this.creature);
        hideAll();
    }

    /// Plays a fight.
    ///
    /// @param won whether the player wins it
    void play(final boolean won) {
        stop();
        final var c = this.creature;
        c.setVisible(true);
        c.setOpacity(0);
        c.setScaleX(0.3);
        c.setScaleY(0.3);
        c.setRotate(0);
        c.setTranslateX(0);
        c.setTranslateY(0);
        this.timeline = new Timeline(
                new KeyFrame(LEAP, new KeyValue(c.opacityProperty(), 1),
                        new KeyValue(c.scaleXProperty(), 1, Interpolator.EASE_IN),
                        new KeyValue(c.scaleYProperty(), 1, Interpolator.EASE_IN),
                        new KeyValue(c.translateYProperty(), -20)),
                // a jolt as the blow lands
                new KeyFrame(LEAP.add(HIT.divide(2)), new KeyValue(c.translateXProperty(), won ? 18 : -12),
                        new KeyValue(c.rotateProperty(), won ? 8 : -6)),
                new KeyFrame(LEAP.add(HIT), new KeyValue(c.translateXProperty(), 0),
                        new KeyValue(c.rotateProperty(), 0)));
        final var end = LEAP.add(HIT).add(END);
        if (won) {
            // the creature tumbles away into the dark
            this.timeline.getKeyFrames().add(new KeyFrame(end, new KeyValue(c.opacityProperty(), 0),
                    new KeyValue(c.scaleXProperty(), 0.25, Interpolator.EASE_IN),
                    new KeyValue(c.scaleYProperty(), 0.25, Interpolator.EASE_IN),
                    new KeyValue(c.rotateProperty(), 120, Interpolator.EASE_IN),
                    new KeyValue(c.translateYProperty(), 160, Interpolator.EASE_IN)));
        } else {
            // the creature comes all the way, and the view flashes red
            this.flash.setVisible(true);
            this.flash.setOpacity(0);
            this.timeline.getKeyFrames().addAll(
                    new KeyFrame(LEAP.add(HIT), new KeyValue(this.flash.opacityProperty(), 0.6)),
                    new KeyFrame(end, new KeyValue(c.opacityProperty(), 0),
                            new KeyValue(c.scaleXProperty(), 2.2, Interpolator.EASE_IN),
                            new KeyValue(c.scaleYProperty(), 2.2, Interpolator.EASE_IN),
                            new KeyValue(this.flash.opacityProperty(), 0.25)));
        }
        this.timeline.setOnFinished(_ -> {
            this.timeline = null;
            this.creature.setVisible(false);
        });
        this.timeline.play();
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
