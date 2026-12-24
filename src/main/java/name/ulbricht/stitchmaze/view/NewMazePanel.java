package name.ulbricht.stitchmaze.view;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import name.ulbricht.stitchmaze.Messages;
import name.ulbricht.stitchmaze.model.Difficulty;

/// The choice of the difficulty of a new maze, shown in the middle of the view on request. Choosing one closes it,
/// and so does its cross, which keeps the running game. Must be used on the JavaFX thread.
final class NewMazePanel extends StackPane {

    private static final Color TITLE = Color.rgb(255, 214, 150);
    private static final Color CHOSEN_TEXT = Color.rgb(40, 24, 10);
    private static final double PICTURE_HEIGHT = 72;

    private final Map<Difficulty, HBox> choices = new EnumMap<>(Difficulty.class);
    private final HBox close = Buttons.close(() -> setVisible(false));

    /// Creates the choice, hidden.
    ///
    /// @param chosen told the difficulty the player chooses
    NewMazePanel(final Consumer<Difficulty> chosen) {
        final var picture = new ImageView(SpriteArt.figure("new-maze"));
        picture.setPreserveRatio(true);
        picture.setFitHeight(PICTURE_HEIGHT);
        final var title = new Label(Messages.format("help.new"));
        title.setTextFill(TITLE);
        title.setFont(Font.font(null, FontWeight.BOLD, 26));
        final var row = new HBox(12);
        row.setAlignment(Pos.CENTER);
        for (final var difficulty : Difficulty.values()) {
            final var button = Buttons.text(Messages.format("difficulty." + difficulty.name()), () -> {
                setVisible(false);
                chosen.accept(difficulty);
            });
            this.choices.put(difficulty, button);
            row.getChildren().add(button);
        }
        final var content = new VBox(18, picture, title, row);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(24, 36, 28, 36));

        StackPane.setAlignment(this.close, Pos.TOP_RIGHT);
        StackPane.setMargin(this.close, new Insets(10));
        getChildren().setAll(content, this.close);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StatusBar.frame(this);
        setVisible(false);
    }

    /// Shows the choice.
    ///
    /// @param current the difficulty to highlight
    void show(final Difficulty current) {
        this.choices.forEach((difficulty, button) -> {
            final var chosen = difficulty == current;
            StatusBar.frame(button);
            if (chosen) {
                button.setBackground(new Background(new BackgroundFill(Buttons.COLOR, new CornerRadii(12),
                        Insets.EMPTY)));
            }
            ((Label) button.getChildren().getFirst()).setTextFill(chosen ? CHOSEN_TEXT : Buttons.COLOR);
        });
        setVisible(true);
    }

    /// Returns the button of a difficulty, for tests.
    ///
    /// @param difficulty the difficulty
    /// @return the button
    HBox choice(final Difficulty difficulty) {
        return this.choices.get(difficulty);
    }

    /// Returns the button that closes the choice, for tests.
    ///
    /// @return the button
    HBox closeButton() {
        return this.close;
    }
}
