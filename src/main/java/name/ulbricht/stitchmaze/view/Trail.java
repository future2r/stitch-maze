package name.ulbricht.stitchmaze.view;

import java.util.ArrayList;
import java.util.List;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.paint.PhongMaterial;
import javafx.util.Duration;

import name.ulbricht.stitchmaze.model.Position;

/// A glowing trail on the floor along a way, a ball of yarn on every block, which fades out after a while. Must be
/// used on the JavaFX thread.
final class Trail extends Group {

    /// How long a trail shines, fading included.
    static final Duration DURATION = Duration.seconds(15);

    /// How long it takes to fade out, at the end of [#DURATION].
    private static final Duration FADE = Duration.seconds(2.5);

    /// The number of steps in which the trail fades out.
    private static final int FADE_STEPS = 10;

    private static final float ARROW_SIZE = 0.42f;
    private static final float LIFT = 0.006f;

    private final List<Image> frames = new ArrayList<>();
    private final PhongMaterial material;
    private Timeline timeline;

    /// Creates an empty trail.
    ///
    /// @param arrow the picture of a mark, pointing to its top: a ball of yarn with its loose end at the bottom
    Trail(final Image arrow) {
        for (var step = FADE_STEPS; step > 0; step--) {
            this.frames.add(step == FADE_STEPS ? arrow : SpriteArt.faded(arrow, (double) step / FADE_STEPS));
        }
        this.material = Billboard.glowingMaterial(arrow);
    }

    /// Shows the trail along a way, replacing a trail that still shines.
    ///
    /// @param start the block the way starts from
    /// @param way   the blocks of the way, without the start
    void show(final Position start, final List<Position> way) {
        hide();
        if (way.isEmpty()) {
            return;
        }
        final var quads = new ArrayList<Quad>(way.size());
        var from = start;
        for (final var to : way) {
            quads.add(MazeGeometry.floorMark(from, from.directionTo(to), ARROW_SIZE, LIFT));
            from = to;
        }
        getChildren().setAll(MazeNode.meshView(quads, this.material));
        showFrame(0);
        this.timeline = new Timeline();
        final var fadeStart = DURATION.subtract(FADE);
        for (var step = 1; step < FADE_STEPS; step++) {
            final var frame = step;
            this.timeline.getKeyFrames().add(new KeyFrame(fadeStart.add(FADE.multiply((double) step / FADE_STEPS)),
                    _ -> showFrame(frame)));
        }
        this.timeline.getKeyFrames().add(new KeyFrame(DURATION, _ -> hide()));
        this.timeline.play();
    }

    /// Removes the trail at once.
    void hide() {
        if (this.timeline != null) {
            this.timeline.stop();
            this.timeline = null;
        }
        getChildren().clear();
    }

    private void showFrame(final int index) {
        final var frame = this.frames.get(index);
        this.material.setDiffuseMap(frame);
        this.material.setSelfIlluminationMap(frame);
    }
}
