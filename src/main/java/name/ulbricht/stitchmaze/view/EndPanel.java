package name.ulbricht.stitchmaze.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import name.ulbricht.stitchmaze.Messages;
import name.ulbricht.stitchmaze.model.Game;

/// The end of a game, shown in the middle of the view: a trophy for a win or a skull for a loss, a message and the
/// button for a new maze. Must be used on the JavaFX thread.
final class EndPanel extends VBox {

    private static final double PICTURE_HEIGHT = 150;

    private final Image wonPicture = SpriteArt.figure("won");
    private final Image lostPicture = SpriteArt.figure("lost");
    private final ImageView picture = new ImageView();
    private final Label text = new Label();
    private final HBox againButton;

    /// Creates the panel.
    ///
    /// @param again what a click on the button for a new maze does
    EndPanel(final Runnable again) {
        super(14);
        this.picture.setPreserveRatio(true);
        this.picture.setFitHeight(PICTURE_HEIGHT);
        this.text.setTextFill(Color.WHITE);
        this.text.setFont(Font.font(null, FontWeight.BOLD, 26));
        this.text.setTextAlignment(TextAlignment.CENTER);
        this.againButton = Buttons.text(Messages.format("game.again"), again);
        getChildren().setAll(this.picture, this.text, this.againButton);
        setAlignment(Pos.CENTER);
        setPadding(new Insets(20, 32, 20, 32));
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StatusBar.frame(this);
    }

    /// Shows how a game ended, or hides the panel while the game runs.
    ///
    /// @param game the game
    void update(final Game game) {
        setVisible(game.isOver());
        switch (game.state()) {
            case WON -> show(this.wonPicture, Messages.format("game.won", game.movesLeft()));
            case LOST -> show(this.lostPicture, Messages.format("game.lost"));
            case DEFEATED -> show(this.lostPicture, Messages.format("game.defeated"));
            default -> {
                // the game still runs: the panel is hidden
            }
        }
    }

    private void show(final Image image, final String message) {
        this.picture.setImage(image);
        this.text.setText(message);
    }

    /// Returns the button for a new maze, for tests.
    ///
    /// @return the button
    HBox againButton() {
        return this.againButton;
    }
}
