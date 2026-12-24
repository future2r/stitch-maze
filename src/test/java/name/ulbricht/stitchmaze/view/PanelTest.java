package name.ulbricht.stitchmaze.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

import name.ulbricht.stitchmaze.model.Difficulty;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/// The panels and buttons that make the game playable without a keyboard.
class PanelTest {

    @BeforeAll
    static void startJavaFx() throws Exception {
        final var started = new CompletableFuture<Void>();
        Platform.startup(() -> started.complete(null));
        started.get(10, TimeUnit.SECONDS);
    }

    @Test
    void crossClosesTheHelp() throws Exception {
        onJavaFxThread(() -> {
            final var help = new HelpPanel();
            help.toggle();
            assertTrue(help.isVisible());
            click(help.closeButton());
            assertFalse(help.isVisible());
        });
    }

    @Test
    void everyDifficultyCanBeClicked() throws Exception {
        onJavaFxThread(() -> {
            final var chosen = new ArrayList<Difficulty>();
            final var panel = new NewMazePanel(chosen::add);
            for (final var difficulty : Difficulty.values()) {
                panel.show(Difficulty.NORMAL);
                click(panel.choice(difficulty));
                assertFalse(panel.isVisible());
            }
            assertEquals(List.of(Difficulty.values()), chosen);
        });
    }

    @Test
    void crossKeepsTheRunningGame() throws Exception {
        onJavaFxThread(() -> {
            final var view = new GameView(4711);
            final var game = view.game();
            view.toggleNewMazePanel();
            click(view.newMazePanel().closeButton());
            assertFalse(view.newMazePanel().isVisible());
            assertSame(game, view.game());
        });
    }

    @Test
    void buttonAtTheEndLeadsToANewMazeOfTheChosenDifficulty() throws Exception {
        onJavaFxThread(() -> {
            final var view = new GameView(4711);
            final var game = view.game();
            click(view.againButton());
            assertTrue(view.newMazePanel().isVisible());
            click(view.newMazePanel().choice(Difficulty.HARD));
            assertFalse(view.newMazePanel().isVisible());
            assertNotSame(game, view.game());
            assertEquals(2 * Difficulty.HARD.rooms() + 1, view.game().maze().width());
        });
    }

    @Test
    void onlyOnePanelIsShown() throws Exception {
        onJavaFxThread(() -> {
            final var view = new GameView(4711);
            view.toggleNewMazePanel();
            view.toggleHelp();
            assertFalse(view.newMazePanel().isVisible());
        });
    }

    @Test
    void nothingCostsMovesBehindAPanel() throws Exception {
        onJavaFxThread(() -> {
            final var view = new GameView(4711);
            final var moves = view.game().movesLeft();
            final var pose = view.pose();
            for (final var toggle : List.<Runnable>of(view::toggleHelp, view::toggleNewMazePanel)) {
                toggle.run();
                for (final var code : List.of(KeyCode.B, KeyCode.SPACE, KeyCode.W, KeyCode.A)) {
                    press(view, code);
                }
                assertEquals(moves, view.game().movesLeft());
                assertEquals(pose, view.pose());
                toggle.run();
            }
            press(view, KeyCode.B);
            assertTrue(view.game().movesLeft() < moves, "a blade can be bought again");
        });
    }

    @Test
    void helpFitsIntoTheSmallestView() throws Exception {
        onJavaFxThread(() -> {
            final var view = new GameView(4711);
            final var scene = new Scene(view);
            final var size = view.smallestSize();
            view.toggleHelp();
            view.resize(size.getWidth(), size.getHeight());
            view.applyCss();
            view.layout();
            final var panel = (HelpPanel) view.getChildren().getLast();
            assertSame(view, scene.getRoot());
            assertTrue(panel.getWidth() > 300 && panel.getHeight() > 200, "the texts have a size");
            assertTrue(panel.getLayoutX() >= 0 && panel.getLayoutX() + panel.getWidth() <= size.getWidth());
            assertTrue(panel.getLayoutY() >= 0 && panel.getLayoutY() + panel.getHeight() <= size.getHeight());
        });
    }

    private static void click(final Node node) {
        node.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
                false, false, false, false, false, false, false, true, false, true, null));
    }

    private static void press(final Node node, final KeyCode code) {
        node.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    private static void onJavaFxThread(final Runnable test) throws Exception {
        CompletableFuture.runAsync(test, Platform::runLater).get(30, TimeUnit.SECONDS);
    }
}
