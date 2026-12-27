package name.ulbricht.stitchmaze.view;

import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/// The keys for moving at the bottom right, laid out like the arrow keys, in reach of the thumb on a tablet; they grow
/// with the view. Must be used on the JavaFX thread.
final class MovePad extends VBox {

    /// The height of the keys: a share of the width or the height of the view, whichever gives less, within limits in
    /// pixels.
    private static final double WIDTH_SHARE = 0.062;
    private static final double HEIGHT_SHARE = 0.092;
    private static final double MIN_KEY_HEIGHT = 46;
    private static final double MAX_KEY_HEIGHT = 84;
    /// The gap between the keys and between them and the right edge, in pixels, and their distance from the bottom as
    /// a share of their height: a thumb rests a little above the corner.
    private static final double GAP = 10;
    private static final double RIGHT_MARGIN = 24;
    private static final double BOTTOM_SHARE = 0.7;

    private final List<ImageView> keys;

    /// Creates the keys in their smallest size.
    ///
    /// @param pressed told the command of a key when it is clicked
    MovePad(final Consumer<Walker.Command> pressed) {
        super(GAP);
        final var forward = key("key-forward", Walker.Command.FORWARD, pressed);
        final var left = key("key-left", Walker.Command.TURN_LEFT, pressed);
        final var back = key("key-back", Walker.Command.BACK, pressed);
        final var right = key("key-right", Walker.Command.TURN_RIGHT, pressed);
        this.keys = List.of(forward, left, back, right);

        final var row = new HBox(GAP, left, back, right);
        row.setAlignment(Pos.CENTER);
        row.setPickOnBounds(false);
        getChildren().setAll(forward, row);
        setAlignment(Pos.BOTTOM_CENTER);
        setPickOnBounds(false);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
    }

    private static ImageView key(final String picture, final Walker.Command command,
            final Consumer<Walker.Command> pressed) {
        return Buttons.key(SpriteArt.view(picture, MIN_KEY_HEIGHT), () -> pressed.accept(command));
    }

    /// Fits the keys and their distance from the corner to the size of the view.
    ///
    /// @param viewWidth  the width of the view in pixels
    /// @param viewHeight the height of the view in pixels
    void fit(final double viewWidth, final double viewHeight) {
        final var keyHeight = Math.clamp(Math.min(viewWidth * WIDTH_SHARE, viewHeight * HEIGHT_SHARE),
                MIN_KEY_HEIGHT, MAX_KEY_HEIGHT);
        this.keys.forEach(key -> key.setFitHeight(keyHeight));
        StackPane.setMargin(this, new Insets(0, RIGHT_MARGIN, keyHeight * BOTTOM_SHARE, 0));
    }

    /// Returns the space the keys take up at the right edge of the view, with the gaps beside them.
    ///
    /// @return the width in pixels
    double occupiedWidth() {
        return RIGHT_MARGIN + prefWidth(-1) + GAP;
    }
}
