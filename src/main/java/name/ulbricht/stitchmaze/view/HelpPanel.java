package name.ulbricht.stitchmaze.view;

import java.util.List;

import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import name.ulbricht.stitchmaze.Messages;

/// The help, shown in the middle of the view on request: the logo, the difficulty and what every key
/// does. A click closes it. Must be used on the JavaFX thread.
final class HelpPanel extends VBox {

    /// The help texts, each with its keys under `<name>.keys`.
    private static final List<String> ENTRIES = List.of("help.forward", "help.back", "help.turn", "help.overview",
            "help.buy", "help.difficulty", "help.sound", "help.music", "help.fullscreen", "help.new", "help.help");
    private static final Color TITLE = Color.rgb(255, 214, 150);
    private static final Color KEYS = Color.rgb(255, 200, 80);
    private static final Color TEXT = Color.rgb(240, 228, 206);
    private static final Color CLOSE = Color.rgb(232, 210, 170, 0.7);
    private static final double LOGO_WIDTH = 190;

    private final Label title = new Label();
    private final GridPane keys = new GridPane();

    /// Creates the help, hidden.
    HelpPanel() {
        super(10);
        setAlignment(Pos.CENTER);
        setPadding(new Insets(20, 28, 16, 28));
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StatusBar.frame(this);
        setCursor(Cursor.HAND);
        setVisible(false);
        setOnMouseClicked(_ -> setVisible(false));

        this.title.setTextFill(TITLE);
        this.title.setFont(Font.font(null, FontWeight.BOLD, 22));
        this.keys.setHgap(22);
        this.keys.setVgap(5);
        final var close = new Label(Messages.format("help.close"));
        close.setTextFill(CLOSE);
        close.setFont(Font.font(12));
        final var logo = new ImageView(SpriteArt.figure("logo"));
        logo.setPreserveRatio(true);
        logo.setFitWidth(LOGO_WIDTH);
        getChildren().setAll(logo, this.title, this.keys, close);
    }

    /// Fills in the texts of a maze.
    ///
    /// @param difficulty the name of the difficulty
    /// @param overviewCost the moves an overview costs
    void show(final String difficulty, final int overviewCost) {
        this.title.setText(Messages.format("help.title", difficulty));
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

    /// Shows the help, or hides it if it is shown.
    void toggle() {
        setVisible(!isVisible());
    }
}
