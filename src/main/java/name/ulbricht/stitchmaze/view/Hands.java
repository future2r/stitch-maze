package name.ulbricht.stitchmaze.view;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ObservableDoubleValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/// What the player holds, drawn over the view: the torch at the bottom left, and further right a blade or
/// the hoard while the player carries one. Everything sways a little with each step, and the blade strikes in a fight.
/// Must be used on the JavaFX thread.
final class Hands extends StackPane {

    private static final double BLADE_HEIGHT = 300;
    /// The blade is held upside down and leans to the left.
    private static final double BLADE_ANGLE = 155;
    private static final double HOARD_HEIGHT = 190;
    private static final double TORCH_ANGLE = 16;
    /// How far the hands dip at most during a step, in pixels.
    private static final double BOB = 14;
    private static final Duration STEP = Duration.millis(220);
    private static final Duration STRIKE = Duration.millis(260);
    /// How far the blade swings to the left in a strike, in degrees.
    private static final double SWING = -70;

    private final HeldTorch torch;
    private final ImageView blade = new ImageView(SpriteArt.figure("blade"));
    private final ImageView hoard = new ImageView(SpriteArt.figure("hoard"));
    /// From 0 to 1 and back during a step.
    private final DoubleProperty bob = new SimpleDoubleProperty();
    private final Timeline steps = new Timeline();
    private Timeline strike;
    private boolean carriesBlade;
    private boolean carriesHoard;
    private boolean overview;

    /// Creates the hands, with the torch only.
    ///
    /// @param flame how bright the flame of the torch is at the moment
    Hands(final ObservableDoubleValue flame) {
        this.torch = new HeldTorch(flame);
        setMouseTransparent(true);
        setPickOnBounds(false);

        this.torch.setRotate(TORCH_ANGLE);
        this.torch.translateYProperty().bind(this.bob.multiply(BOB).add(HeldTorch.HEIGHT * 0.3));
        StackPane.setAlignment(this.torch, Pos.BOTTOM_LEFT);
        StackPane.setMargin(this.torch, new Insets(0, 0, 0, 70));

        this.blade.setPreserveRatio(true);
        this.blade.setFitHeight(BLADE_HEIGHT);
        this.blade.setRotate(BLADE_ANGLE);
        this.blade.setEffect(new DropShadow(18, Color.BLACK));
        // the hilt reaches below the edge of the window, as if held from below; the right hand dips a little later
        // than the left one
        this.blade.translateYProperty().bind(this.bob.multiply(BOB * 0.8).add(BLADE_HEIGHT * 0.3));
        StackPane.setAlignment(this.blade, Pos.BOTTOM_RIGHT);

        this.hoard.setPreserveRatio(true);
        this.hoard.setFitHeight(HOARD_HEIGHT);
        this.hoard.setEffect(new DropShadow(18, Color.BLACK));
        this.hoard.translateYProperty().bind(this.bob.multiply(BOB * 0.8).add(HOARD_HEIGHT * 0.25));
        StackPane.setAlignment(this.hoard, Pos.BOTTOM_RIGHT);

        this.steps.getKeyFrames().setAll(
                new KeyFrame(Duration.ZERO, new KeyValue(this.bob, 0)),
                new KeyFrame(STEP.divide(2), new KeyValue(this.bob, 1, Interpolator.EASE_OUT)),
                new KeyFrame(STEP, new KeyValue(this.bob, 0, Interpolator.EASE_IN)));

        getChildren().setAll(this.torch, this.hoard, this.blade);
        showCarried();
    }

    /// Shows what the player carries.
    ///
    /// @param blade whether the player carries a blade
    /// @param hoard whether the player carries the hoard
    void carry(final boolean blade, final boolean hoard) {
        this.carriesBlade = blade;
        this.carriesHoard = hoard;
        showCarried();
    }

    /// Keeps the space at the right edge free, for the keys for moving.
    ///
    /// @param margin the width of the space in pixels
    void setRightMargin(final double margin) {
        StackPane.setMargin(this.blade, new Insets(0, margin, 0, 0));
        StackPane.setMargin(this.hoard, new Insets(0, margin, 0, 0));
    }

    /// Hides the hands while the camera is up in the air, and shows them again afterwards.
    ///
    /// @param inOverview whether the overview is shown
    void setOverview(final boolean inOverview) {
        this.overview = inOverview;
        showCarried();
    }

    private void showCarried() {
        this.torch.setVisible(!this.overview);
        // a striking blade stays until the strike is over
        this.blade.setVisible(!this.overview && (this.carriesBlade || this.strike != null));
        this.hoard.setVisible(!this.overview && this.carriesHoard);
    }

    /// Sets how far the torch has burnt down.
    ///
    /// @param level from 1 for a fresh torch down to 0 for a burnt-out one
    void setTorchLevel(final double level) {
        this.torch.setLevel(level);
    }

    /// Lets the hands sway once, for a step.
    void step() {
        this.steps.playFromStart();
    }

    /// Strikes with the blade: it swings to the left and vanishes, broken. The blade is shown for the strike even if
    /// the player no longer carries it.
    void strike() {
        if (this.strike != null) {
            this.strike.stop();
        }
        this.blade.setRotate(BLADE_ANGLE);
        this.blade.setOpacity(1);
        this.strike = new Timeline(
                new KeyFrame(STRIKE, new KeyValue(this.blade.rotateProperty(), BLADE_ANGLE + SWING,
                        Interpolator.EASE_IN)),
                new KeyFrame(STRIKE.multiply(2), new KeyValue(this.blade.opacityProperty(), 0)));
        this.strike.setOnFinished(_ -> {
            this.strike = null;
            this.blade.setRotate(BLADE_ANGLE);
            this.blade.setOpacity(1);
            showCarried();
        });
        this.strike.play();
        showCarried();
    }
}
