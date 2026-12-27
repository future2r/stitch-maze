package name.ulbricht.stitchmaze;

import javafx.application.Application;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.geometry.Dimension2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Screen;
import javafx.stage.Stage;

import name.ulbricht.stitchmaze.view.GameView;

/// The JavaFX application of Stitch Maze; [Main] launches it.
public final class StitchMazeApp extends Application {

    private static final double WINDOW_WIDTH = 1024;
    private static final double WINDOW_HEIGHT = 720;
    /// The least the smallest window shows, even if the help needs less.
    private static final double MIN_VIEW_WIDTH = 640;
    private static final double MIN_VIEW_HEIGHT = 420;

    private GameView view;

    /// Creates the application; JavaFX calls this before [#start(Stage)].
    public StitchMazeApp() {
        // all set-up happens in start(Stage)
    }

    @Override
    public void start(final Stage primaryStage) {
        final Parent root;
        if (Platform.isSupported(ConditionalFeature.SCENE3D)) {
            this.view = new GameView();
            root = this.view;
        } else {
            root = new Label(Messages.format("error.no3d"));
        }

        // On small or highly scaled screens, leave room for the title bar and the taskbar.
        final var screen = Screen.getPrimary().getVisualBounds();
        primaryStage.setScene(new Scene(root,
                Math.min(WINDOW_WIDTH, screen.getWidth() * 0.9), Math.min(WINDOW_HEIGHT, screen.getHeight() * 0.85)));
        AppIcons.apply(primaryStage);
        primaryStage.setTitle(Messages.format("application.title"));
        primaryStage.setFullScreenExitHint(Messages.format("fullscreen.hint"));
        primaryStage.show();
        if (this.view != null) {
            limitWindowSize(primaryStage, this.view.smallestSize(), screen);
        }
        root.requestFocus();
    }

    /// Keeps the window large enough for the smallest size of the view, but never larger than the screen. The window
    /// must be shown: only then the size of its frame is known.
    private static void limitWindowSize(final Stage stage, final Dimension2D smallestView, final Rectangle2D screen) {
        final var scene = stage.getScene();
        final var frameWidth = stage.getWidth() - scene.getWidth();
        final var frameHeight = stage.getHeight() - scene.getHeight();
        stage.setMinWidth(Math.min(screen.getWidth(),
                Math.max(MIN_VIEW_WIDTH, smallestView.getWidth()) + frameWidth));
        stage.setMinHeight(Math.min(screen.getHeight(),
                Math.max(MIN_VIEW_HEIGHT, smallestView.getHeight()) + frameHeight));
    }

    @Override
    public void stop() {
        if (this.view != null) {
            this.view.close();
        }
    }
}
