package name.ulbricht.stitchmaze.view;

import javafx.beans.value.ObservableDoubleValue;
import javafx.scene.Group;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;

/// The crocheted torch in the player's hand, shown at the bottom left. Its flame flickers with the light of the
/// torch and shrinks into the cup as the torch burns down. Must be used on the JavaFX thread.
final class HeldTorch extends Group {

    /// The height of the torch on the screen in pixels.
    static final double HEIGHT = 340;

    /// Where the flame stands in the cup, as a share of the height of the pictures from the top.
    private static final double FLAME_BASE = 220.0 / 512;
    private static final Color GLOW = Color.rgb(255, 140, 30);
    /// How small the flame gets when the torch has burnt down, as a share of a fresh one.
    private static final double MIN_SIZE = 0.25;
    /// How much of each change of the light the flame takes on, per frame.
    private static final double CALMNESS = 0.06;

    private final ImageView flame = new ImageView(SpriteArt.figure("torch-flame"));
    private final Scale size = new Scale();
    private final ColorAdjust shine = new ColorAdjust();
    private final DropShadow glow = new DropShadow(50, GLOW);
    private double level = 1;
    private double flicker = 1;

    /// Creates the torch.
    ///
    /// @param brightness how bright the flame is at the moment, from 1 down to about 0.7
    HeldTorch(final ObservableDoubleValue brightness) {
        final var handle = new ImageView(SpriteArt.figure("torch"));
        handle.setPreserveRatio(true);
        handle.setFitHeight(HEIGHT);
        this.flame.setPreserveRatio(true);
        this.flame.setFitHeight(HEIGHT);
        this.size.setPivotX(handle.getBoundsInLocal().getWidth() / 2);
        this.size.setPivotY(HEIGHT * FLAME_BASE);
        this.flame.getTransforms().setAll(this.size);
        this.glow.setSpread(0.25);
        this.shine.setInput(this.glow);
        this.flame.setEffect(this.shine);
        getChildren().setAll(this.flame, handle);
        brightness.subscribe(value -> {
            // the light jitters many times a second; the flame follows it only slowly, so that it sways calmly
            this.flicker += (value.doubleValue() - this.flicker) * CALMNESS;
            shape();
        });
    }

    /// Sets how far the torch has burnt down.
    ///
    /// @param torchLevel from 1 for a fresh torch down to 0 for a burnt-out one
    void setLevel(final double torchLevel) {
        this.level = Math.clamp(torchLevel, 0, 1);
        shape();
    }

    private void shape() {
        final var burning = MIN_SIZE + (1 - MIN_SIZE) * Math.sqrt(this.level);
        // the calmed flicker stays near 0.85; a brighter moment makes the flame taller and narrower
        final var lift = (this.flicker - 0.85) / 0.1;
        this.size.setX(burning * (1 - 0.04 * lift));
        this.size.setY(burning * (1 + 0.08 * lift));
        this.shine.setBrightness(0.12 * lift);
        this.glow.setRadius(20 + 40 * burning * (0.8 + 0.2 * lift));
    }
}
