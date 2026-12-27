package name.ulbricht.stitchmaze.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/// The buttons of the game, framed ones and crocheted pictures, large enough for a finger. Must be used on
/// the JavaFX thread.
final class Buttons {

    /// How much a button grows under the mouse.
    private static final double HOVER_SCALE = 1.08;
    /// The color of the texts and signs on the buttons.
    static final Color COLOR = Color.rgb(255, 200, 80);

    private static final double TEXT_MIN_WIDTH = 128;
    private static final double TEXT_HEIGHT = 56;
    private static final double CLOSE_SIZE = 52;

    private Buttons() {
    }

    /// Makes a panel a button: framed like the status bar, a little larger under the mouse, and running an action
    /// when clicked.
    ///
    /// @param panel the panel
    /// @param action what a click does
    static void make(final HBox panel, final Runnable action) {
        panel.setPadding(new Insets(6, 10, 6, 10));
        StatusBar.frame(panel);
        react(panel, action);
    }

    /// Makes a crocheted picture a key: a little larger under the mouse, and running an action when clicked.
    ///
    /// @param picture the picture
    /// @param action  what a click does
    /// @return the picture
    static ImageView key(final ImageView picture, final Runnable action) {
        picture.setPickOnBounds(true);
        react(picture, action);
        return picture;
    }

    private static void react(final Node button, final Runnable action) {
        button.hoverProperty().subscribe(hover -> {
            button.setScaleX(hover ? HOVER_SCALE : 1);
            button.setScaleY(hover ? HOVER_SCALE : 1);
        });
        button.setOnMouseClicked(_ -> action.run());
    }

    /// Creates a button with a text.
    ///
    /// @param text the text
    /// @param action what a click does
    /// @return the button; its only child is the label with the text
    static HBox text(final String text, final Runnable action) {
        final var label = new Label(text);
        label.setTextFill(COLOR);
        label.setFont(Font.font(null, FontWeight.BOLD, 20));
        label.setMinWidth(Region.USE_PREF_SIZE);
        final var button = new HBox(label);
        button.setAlignment(Pos.CENTER);
        make(button, action);
        button.setPadding(new Insets(6, 18, 6, 18));
        button.setMinSize(TEXT_MIN_WIDTH, TEXT_HEIGHT);
        button.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return button;
    }

    /// Creates the button with a cross that closes a panel.
    ///
    /// @param action what a click does
    /// @return the button
    static HBox close(final Runnable action) {
        final var cross = new SVGPath();
        cross.setContent("M0 0 L18 18 M18 0 L0 18");
        cross.setStroke(COLOR);
        cross.setStrokeWidth(4);
        cross.setStrokeLineCap(StrokeLineCap.ROUND);
        final var button = new HBox(cross);
        button.setAlignment(Pos.CENTER);
        make(button, action);
        button.setMinSize(CLOSE_SIZE, CLOSE_SIZE);
        button.setMaxSize(CLOSE_SIZE, CLOSE_SIZE);
        return button;
    }
}
