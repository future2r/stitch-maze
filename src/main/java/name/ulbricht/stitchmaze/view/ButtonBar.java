package name.ulbricht.stitchmaze.view;

import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import name.ulbricht.stitchmaze.Messages;
import name.ulbricht.stitchmaze.model.Game;

/// The buttons at the top right: the overview and a blade, each with its cost beside it, and the help, and below them
/// the switches for the sounds, the music and full screen and the key for a new maze. Must be used on the JavaFX
/// thread.
final class ButtonBar extends VBox {

    /// What the player can ask for with a button.
    enum Action {
        /// Take an overview.
        OVERVIEW,
        /// Buy a blade.
        BUY_BLADE,
        /// Show or hide the help.
        HELP,
        /// Turn the sounds off or on.
        SOUNDS,
        /// Turn the music off or on.
        MUSIC,
        /// Fill the screen, or stop that.
        FULL_SCREEN,
        /// Show or hide the choice for a new maze.
        NEW_MAZE
    }

    /// The height of the pictures on the buttons in pixels.
    private static final double BUTTON_HEIGHT = 40;
    /// The height of the crocheted switches in pixels.
    private static final double SWITCH_HEIGHT = 46;
    /// How faint a button gets when the player cannot pay for it.
    private static final double UNAVAILABLE_OPACITY = 0.45;

    private final Label overviewCost = new Label();
    private final HBox overviewButton;
    private final Label bladeCost = new Label();
    private final HBox bladeButton;
    private final ImageView soundSwitch = SpriteArt.view("sound-on", SWITCH_HEIGHT);
    private final ImageView musicSwitch = SpriteArt.view("music-on", SWITCH_HEIGHT);
    private final ImageView fullScreenSwitch = SpriteArt.view("full-screen-on", SWITCH_HEIGHT);

    /// Creates the buttons.
    ///
    /// @param chosen told the action of a button when it is clicked
    ButtonBar(final Consumer<Action> chosen) {
        super(10);
        this.overviewButton = priced(SpriteArt.view("map", BUTTON_HEIGHT), this.overviewCost,
                () -> chosen.accept(Action.OVERVIEW));
        final var blade = SpriteArt.view("blade", BUTTON_HEIGHT);
        // the blade points up
        blade.setRotate(180);
        this.bladeButton = priced(blade, this.bladeCost, () -> chosen.accept(Action.BUY_BLADE));
        final var helpButton = new HBox(SpriteArt.view("info", BUTTON_HEIGHT));
        Buttons.make(helpButton, () -> chosen.accept(Action.HELP));
        final var buttons = new HBox(10, this.overviewButton, this.bladeButton, helpButton);
        buttons.setPickOnBounds(false);

        final var switches = new HBox(8,
                Buttons.key(this.soundSwitch, () -> chosen.accept(Action.SOUNDS)),
                Buttons.key(this.musicSwitch, () -> chosen.accept(Action.MUSIC)),
                Buttons.key(this.fullScreenSwitch, () -> chosen.accept(Action.FULL_SCREEN)),
                Buttons.key(SpriteArt.view("new-maze", SWITCH_HEIGHT), () -> chosen.accept(Action.NEW_MAZE)));
        switches.setPickOnBounds(false);
        switches.setAlignment(Pos.CENTER_RIGHT);

        getChildren().setAll(buttons, switches);
        setAlignment(Pos.TOP_RIGHT);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setPickOnBounds(false);
        followFullScreen();
    }

    /// Creates a button with a picture and its cost beside it.
    private static HBox priced(final ImageView picture, final Label cost, final Runnable action) {
        cost.setTextFill(Buttons.COLOR);
        cost.setFont(Font.font(null, FontWeight.BOLD, 18));
        cost.setMinWidth(USE_PREF_SIZE);
        final var button = new HBox(8, picture, cost);
        button.setAlignment(Pos.CENTER);
        Buttons.make(button, action);
        return button;
    }

    /// Keeps the switch for full screen in line with the window the buttons are in.
    private void followFullScreen() {
        sceneProperty().flatMap(Scene::windowProperty)
                .flatMap(window -> window instanceof final Stage stage ? stage.fullScreenProperty() : null)
                // null without a window
                .subscribe(full -> this.fullScreenSwitch.setImage(
                        SpriteArt.figure(Boolean.TRUE.equals(full) ? "full-screen-off" : "full-screen-on")));
    }

    /// Shows what the overview and a blade cost, and whether the player can pay for them.
    ///
    /// @param game the running game
    void showCosts(final Game game) {
        this.overviewCost.setText(Messages.format("game.overview.cost", game.overviewCost()));
        this.overviewButton.setOpacity(game.canOverview() ? 1 : UNAVAILABLE_OPACITY);
        this.bladeCost.setText(Messages.format("game.blade.cost", game.bladeCost()));
        this.bladeButton.setOpacity(game.canBuyBlade() ? 1 : UNAVAILABLE_OPACITY);
    }

    /// Shows on its switch whether the sounds are off.
    ///
    /// @param muted whether the sounds are off
    void showMuted(final boolean muted) {
        this.soundSwitch.setImage(SpriteArt.figure(muted ? "sound-off" : "sound-on"));
    }

    /// Shows on its switch whether the music is on.
    ///
    /// @param musicOn whether the music is on
    void showMusicOn(final boolean musicOn) {
        this.musicSwitch.setImage(SpriteArt.figure(musicOn ? "music-on" : "music-off"));
    }
}
