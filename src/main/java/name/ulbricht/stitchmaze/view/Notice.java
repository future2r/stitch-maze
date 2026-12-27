package name.ulbricht.stitchmaze.view;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import name.ulbricht.stitchmaze.Messages;

/// A short text about what has just happened, which vanishes after a while. Must be used on the JavaFX thread.
final class Notice extends Label {

    private static final Duration DURATION = Duration.seconds(3);
    private static final Color BACKGROUND = Color.rgb(0, 0, 0, 0.6);

    private final PauseTransition timer = new PauseTransition(DURATION);

    /// Creates the notice, hidden.
    Notice() {
        setTextFill(Color.WHITE);
        setFont(Font.font(null, FontWeight.BOLD, 18));
        setPadding(new Insets(10, 20, 10, 20));
        setBackground(new Background(new BackgroundFill(BACKGROUND, new CornerRadii(10), Insets.EMPTY)));
        setVisible(false);
        this.timer.setOnFinished(_ -> setVisible(false));
    }

    /// Shows a text for a while, replacing one that is still shown.
    ///
    /// @param key the key of the text
    void show(final String key) {
        setText(Messages.format(key));
        setVisible(true);
        this.timer.playFromStart();
    }

    /// Hides the notice at once.
    void hide() {
        this.timer.stop();
        setVisible(false);
    }
}
