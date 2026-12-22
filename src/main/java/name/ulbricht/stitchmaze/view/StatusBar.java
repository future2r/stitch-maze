package name.ulbricht.stitchmaze.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import name.ulbricht.stitchmaze.Messages;

/// The status at the top left: the moves left in large digits, a bar that shows how much of the torch is left, and
/// the current goal. Must be used on the JavaFX thread.
final class StatusBar extends HBox {

    private static final Color BACKGROUND = Color.rgb(20, 14, 10, 0.78);
    private static final Color FRAME = Color.rgb(200, 150, 80, 0.85);
    private static final Color CAPTION = Color.rgb(232, 210, 170);
    private static final Color GOAL = Color.rgb(255, 230, 180);
    private static final Color FULL = Color.rgb(255, 200, 80);
    private static final Color EMPTY = Color.rgb(230, 50, 30);
    private static final Color BAR_BACKGROUND = Color.rgb(60, 45, 35);
    /// Below this share of the torch, the moves are shown in the color of an empty torch.
    private static final double LOW = 0.25;
    private static final double BAR_WIDTH = 150;
    private static final double BAR_HEIGHT = 10;

    private final Label moves = new Label();
    private final Rectangle torch = new Rectangle(BAR_WIDTH, BAR_HEIGHT);
    private final Label goal = new Label();

    /// Creates an empty status bar.
    StatusBar() {
        super(16);
        setAlignment(Pos.CENTER_LEFT);
        setPadding(new Insets(8, 18, 8, 14));
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        frame(this);

        this.moves.setFont(Font.font(null, FontWeight.EXTRA_BOLD, 34));
        this.moves.setMinWidth(USE_PREF_SIZE);
        final var caption = new Label(Messages.format("game.moves"));
        caption.setTextFill(CAPTION);
        caption.setFont(Font.font(null, FontWeight.BOLD, 13));
        final var barBackground = new Rectangle(BAR_WIDTH, BAR_HEIGHT, BAR_BACKGROUND);
        barBackground.setArcWidth(BAR_HEIGHT);
        barBackground.setArcHeight(BAR_HEIGHT);
        this.torch.setArcWidth(BAR_HEIGHT);
        this.torch.setArcHeight(BAR_HEIGHT);
        final var bar = new StackPane(barBackground, this.torch);
        bar.setAlignment(Pos.CENTER_LEFT);
        final var torchBox = new VBox(4, caption, bar);
        torchBox.setAlignment(Pos.CENTER_LEFT);

        this.goal.setTextFill(GOAL);
        this.goal.setFont(Font.font(null, FontWeight.BOLD, 20));
        this.goal.setMinWidth(USE_PREF_SIZE);

        getChildren().setAll(this.moves, torchBox, this.goal);
    }

    /// Gives a region the look of the status bar: a dark panel with a golden frame and a shadow.
    ///
    /// @param region the region
    static void frame(final Region region) {
        region.setBackground(new Background(new BackgroundFill(BACKGROUND, new CornerRadii(12), Insets.EMPTY)));
        region.setBorder(new Border(new BorderStroke(FRAME, BorderStrokeStyle.SOLID, new CornerRadii(12),
                new BorderWidths(2))));
        region.setEffect(new DropShadow(12, Color.BLACK));
    }

    /// Shows the state of a game.
    ///
    /// @param movesLeft the moves left
    /// @param torchLevel the share of the torch left, from 0 to 1
    /// @param goalText the current goal
    void show(final int movesLeft, final double torchLevel, final String goalText) {
        final var level = Math.clamp(torchLevel, 0, 1);
        final var color = EMPTY.interpolate(FULL, level);
        this.moves.setText(Integer.toString(movesLeft));
        this.moves.setTextFill(level < LOW ? EMPTY : FULL);
        this.torch.setWidth(BAR_WIDTH * level);
        this.torch.setFill(color);
        this.goal.setText(goalText);
    }
}
