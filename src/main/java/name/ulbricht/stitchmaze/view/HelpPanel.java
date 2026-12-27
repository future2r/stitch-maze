package name.ulbricht.stitchmaze.view;

import java.util.List;

import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import name.ulbricht.stitchmaze.Messages;

/// The help, shown in the middle of the view on request: the logo and what every key does. Its cross closes it, and
/// so does a click anywhere on it. Must be used on the JavaFX thread.
final class HelpPanel extends StackPane {

    /// The help texts, each with its keys under `<name>.keys`.
    private static final List<String> ENTRIES = List.of("help.forward", "help.back", "help.turn", "help.overview",
            "help.buy", "help.difficulty", "help.sound", "help.music", "help.fullscreen", "help.new", "help.help");
    private static final Color KEYS = Color.rgb(255, 200, 80);
    private static final Color TEXT = Color.rgb(240, 228, 206);
    private static final double LOGO_WIDTH = 120;

    private final GridPane keys = new GridPane();
    private final HBox close = Buttons.close(() -> setVisible(false));

    /// Creates the help, hidden.
    HelpPanel() {
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StatusBar.frame(this);
        setCursor(Cursor.HAND);
        setVisible(false);
        setOnMouseClicked(_ -> setVisible(false));

        this.keys.setHgap(22);
        this.keys.setVgap(5);
        final var logo = new ImageView(SpriteArt.figure("logo"));
        logo.setPreserveRatio(true);
        logo.setFitWidth(LOGO_WIDTH);
        final var content = new VBox(10, logo, this.keys);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(20, 28, 20, 28));
        StackPane.setAlignment(this.close, Pos.TOP_RIGHT);
        StackPane.setMargin(this.close, new Insets(10));
        getChildren().setAll(content, this.close);
    }

    /// Fills in the texts, one of which names the cost of an overview.
    ///
    /// @param overviewCost the moves an overview costs
    void setOverviewCost(final int overviewCost) {
        this.keys.getChildren().clear();
        for (var row = 0; row < ENTRIES.size(); row++) {
            final var entry = ENTRIES.get(row);
            final var key = new Label(Messages.format(entry + ".keys"));
            key.setTextFill(KEYS);
            key.setFont(Font.font(null, FontWeight.BOLD, 16));
            GridPane.setHalignment(key, HPos.RIGHT);
            final var text = new Label(Messages.format(entry, overviewCost));
            text.setTextFill(TEXT);
            text.setFont(Font.font(16));
            this.keys.addRow(row, key, text);
        }
    }

    /// Returns the button that closes the help, for tests.
    ///
    /// @return the button
    HBox closeButton() {
        return this.close;
    }

    /// Shows the help, or hides it if it is shown.
    void toggle() {
        setVisible(!isVisible());
    }
}
