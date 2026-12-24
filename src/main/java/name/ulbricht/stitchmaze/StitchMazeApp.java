package name.ulbricht.stitchmaze;

import javafx.application.Application;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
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
            // the frame of the window is known only now; never ask for more than the screen has
            final var smallest = this.view.smallestSize();
            final var scene = primaryStage.getScene();
            primaryStage.setMinWidth(Math.min(screen.getWidth(),
                    Math.max(MIN_VIEW_WIDTH, smallest.getWidth()) + primaryStage.getWidth() - scene.getWidth()));
            primaryStage.setMinHeight(Math.min(screen.getHeight(),
                    Math.max(MIN_VIEW_HEIGHT, smallest.getHeight()) + primaryStage.getHeight() - scene.getHeight()));
        }
        root.requestFocus();
    }

    @Override
    public void stop() {
        if (this.view != null) {
            this.view.close();
        }
    }
}
