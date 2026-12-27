package name.ulbricht.stitchmaze.view;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.WritableImage;

import name.ulbricht.stitchmaze.model.Creature;
import name.ulbricht.stitchmaze.model.Direction;
import name.ulbricht.stitchmaze.model.Distances;
import name.ulbricht.stitchmaze.model.Position;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/// Renders the game into a PNG file without opening a window, to look at the 3D view. The headless platform
/// of the other tests cannot draw 3D, so this runs on the real graphics pipeline:
///
/// `mvnw test -Dtest=GameViewSnapshot -Dsnapshot=target/snapshot.png "-Dtest.jvm.options=--add-reads
/// name.ulbricht.stitchmaze=java.desktop"`
///
/// `-Dsnapshot.moves=WWDW` walks first (`W` forward, `S` back, `A` left, `D` right; `H` goes along the shortest
/// way until the hoard is two blocks ahead, `E` likewise to the entrance, `P` visits the nearest prisoner and
/// looks into the niche, `C` goes until the nearest waiting creature is two blocks ahead, `B` likewise to the
/// nearest blade, `O` shows the overview, `I` the help, `N` the choice for a new maze). `-Dsnapshot.seed=42` takes
/// another maze than 4711, `-Dsnapshot.width=1368 -Dsnapshot.height=912` another size than 960 × 600.
class GameViewSnapshot {

    private static final int WIDTH = Integer.getInteger("snapshot.width", 960);
    private static final int HEIGHT = Integer.getInteger("snapshot.height", 600);
    private static final long SEED = 4711;

    @Test
    @EnabledIfSystemProperty(named = "snapshot", matches = ".+")
    void renderSnapshot() throws Exception {
        final var started = new CompletableFuture<Void>();
        Platform.startup(() -> started.complete(null));
        started.get(10, TimeUnit.SECONDS);
        assertTrue(Platform.isSupported(ConditionalFeature.SCENE3D), "no 3D on this graphics pipeline");

        final var result = new CompletableFuture<BufferedImage>();
        Platform.runLater(() -> {
            try {
                result.complete(render());
            } catch (final RuntimeException | Error e) {
                result.completeExceptionally(e);
            }
        });
        final var file = new File(System.getProperty("snapshot"));
        ImageIO.write(result.get(30, TimeUnit.SECONDS), "png", file);
        Platform.exit();
    }

    private static BufferedImage render() {
        final var view = new GameView(Long.getLong("snapshot.seed", SEED));
        final var scene = new Scene(view, WIDTH, HEIGHT);
        view.applyCss();
        view.layout();
        for (final var move : System.getProperty("snapshot.moves", "").toCharArray()) {
            perform(view, move);
        }
        return toBufferedImage(scene.snapshot(null));
    }

    private static void perform(final GameView view, final char move) {
        switch (move) {
            case 'H' -> approach(view, view.game().hoard(), 2);
            case 'E' -> approach(view, view.game().maze().entrance(), 2);
            case 'P' -> visitPrisoner(view);
            case 'C' -> approach(view, nearest(view, waitingCreatures(view)), 2);
            case 'B' -> approach(view, nearest(view, List.copyOf(view.game().blades())), 2);
            case 'O' -> view.overviewInstantly();
            case 'I' -> view.toggleHelp();
            case 'N' -> view.toggleNewMazePanel();
            default -> view.walkInstantly(move);
        }
    }

    private static List<Position> waitingCreatures(final GameView view) {
        return view.game().creatures().stream()
                .filter(creature -> !creature.wanders())
                .map(Creature::position)
                .toList();
    }

    /// Walks along the shortest way towards a block until it lies a number of blocks ahead, facing it.
    private static void approach(final GameView view, final Position target, final int ahead) {
        final var distances = Distances.from(view.game().maze(), target);
        // a lost fight ends the walk
        while (distances.to(view.pose().position()) > 0 && !view.game().isOver()) {
            final var here = view.pose().position();
            final var way = Arrays.stream(Direction.values())
                    .filter(direction -> distances.to(here.neighbor(direction)) == distances.to(here) - 1)
                    .findFirst().orElseThrow();
            turn(view, way);
            if (distances.to(here) <= ahead) {
                return;
            }
            view.walkInstantly('W');
        }
    }

    /// Returns the block nearest to the player, by the shortest way.
    private static Position nearest(final GameView view, final List<Position> blocks) {
        final var distances = Distances.from(view.game().maze(), view.pose().position());
        return blocks.stream().min(Comparator.comparingInt(distances::to)).orElseThrow();
    }

    /// Walks to the nearest prisoner, who then shows the way, and looks into the niche.
    private static void visitPrisoner(final GameView view) {
        final var distances = Distances.from(view.game().maze(), view.pose().position());
        final var prisoner = view.game().prisoners().stream()
                .min(Comparator.comparingInt(candidate -> distances.to(candidate.front())))
                .orElseThrow();
        approach(view, prisoner.front(), 0);
        turn(view, prisoner.niche());
    }

    private static void turn(final GameView view, final Direction direction) {
        while (view.pose().facing() != direction && !view.game().isOver()) {
            view.walkInstantly('D');
        }
    }

    private static BufferedImage toBufferedImage(final WritableImage image) {
        final var width = (int) image.getWidth();
        final var height = (int) image.getHeight();
        final var buffered = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (var y = 0; y < height; y++) {
            for (var x = 0; x < width; x++) {
                buffered.setRGB(x, y, image.getPixelReader().getArgb(x, y));
            }
        }
        return buffered;
    }
}
