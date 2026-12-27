package name.ulbricht.stitchmaze.view;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;

import javafx.scene.Cursor;
import javafx.scene.ImageCursor;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/// The pictures of the billboard sprites and the marks on the floor. The crocheted figures are loaded from the
/// resources `sprites/<name>.png`; the light of the entrance and the marks are drawn at startup, on a transparent
/// background. Must run on the JavaFX thread.
final class SpriteArt {

    /// The side of a drawn sprite picture in pixels.
    static final int SIZE = 256;

    /// The side of the picture of a mark on the floor in pixels.
    static final int MARK_SIZE = 128;

    /// The gold of the hoard.
    static final Color GOLD = Color.rgb(226, 168, 44);

    /// The light at the entrance.
    static final Color DAYLIGHT = Color.rgb(200, 230, 255);

    /// The point of the crocheted mouse pointer that clicks, in pixels of its picture.
    private static final double CURSOR_TIP_X = 4;
    private static final double CURSOR_TIP_Y = 2;

    private SpriteArt() {
    }

    /// Loads a crocheted figure, or the picture of the parts of it that glow.
    ///
    /// @param name the name of the picture: `hoard`, `prisoner`, `blade` or `creature`, or one of them followed by
    ///             `-glow`
    /// @return the picture
    /// @throws IllegalStateException if there is no such picture
    static Image figure(final String name) {
        final var resource = resource(name);
        try (var stream = resource.openStream()) {
            return new Image(stream);
        } catch (final IOException e) {
            throw new UncheckedIOException("Cannot read sprite " + name, e);
        }
    }

    private static URL resource(final String name) {
        final var resource = SpriteArt.class.getResource("/name/ulbricht/stitchmaze/sprites/" + name + ".png");
        if (resource == null) {
            throw new IllegalStateException("Missing sprite " + name);
        }
        return resource;
    }

    /// Loads a picture to be shown undistorted at a height.
    ///
    /// @param name   the name of the picture, as for [#figure(String)]
    /// @param height the height in pixels
    /// @return the view of the picture
    static ImageView view(final String name, final double height) {
        final var view = new ImageView(figure(name));
        view.setPreserveRatio(true);
        view.setFitHeight(height);
        return view;
    }

    /// Returns the crocheted mouse pointer, in the size the system shows pointers best, with its tip as hot spot.
    ///
    /// @return the pointer, or the default one if the system shows no pictures
    static Cursor cursor() {
        final var picture = figure("cursor");
        final var best = ImageCursor.getBestSize(picture.getWidth(), picture.getHeight());
        if (best.getHeight() <= 0) {
            return Cursor.DEFAULT;
        }
        final var scale = Math.min(best.getWidth() / picture.getWidth(), best.getHeight() / picture.getHeight());
        final var scaled = new Image(resource("cursor").toExternalForm(),
                picture.getWidth() * scale, picture.getHeight() * scale, true, true);
        return new ImageCursor(scaled, CURSOR_TIP_X * scale, CURSOR_TIP_Y * scale);
    }

    /// Draws the entrance: a shaft of pale daylight falling onto the floor, which marks the way out.
    ///
    /// @return the picture
    static Image entrance() {
        final var canvas = new Canvas(SIZE, SIZE);
        final var g = canvas.getGraphicsContext2D();
        // the shaft: brightest in the middle, fading to the sides and towards the top
        for (var x = 0; x < SIZE; x++) {
            final var across = 1 - Math.abs(x - SIZE / 2.0) / (SIZE / 2.0);
            final var strength = across * across * (3 - 2 * across);
            g.setStroke(new LinearGradient(0, 0, 0, SIZE, false, CycleMethod.NO_CYCLE,
                    new Stop(0, DAYLIGHT.deriveColor(0, 1, 1, 0.05 * strength)),
                    new Stop(0.75, DAYLIGHT.deriveColor(0, 1, 1, 0.45 * strength)),
                    new Stop(1, DAYLIGHT.deriveColor(0, 1, 1, 0.6 * strength))));
            g.strokeLine(x + 0.5, 0, x + 0.5, SIZE);
        }
        // the lit spot on the floor
        g.setFill(new RadialGradient(0, 0, 128, 240, 100, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(235, 246, 255, 0.95)), new Stop(1, Color.TRANSPARENT)));
        g.fillOval(18, 222, 220, 34);
        // dust in the light
        final double[][] motes = {{104, 60}, {140, 92}, {120, 140}, {150, 176}, {96, 196}, {136, 36}, {110, 112}};
        g.setFill(Color.rgb(255, 255, 255, 0.8));
        for (final var mote : motes) {
            g.fillOval(mote[0], mote[1], 3, 3);
        }
        return snapshot(canvas);
    }

    /// Draws a glowing arrow head for the trail, pointing to the top of the picture.
    ///
    /// @param color the color of the light
    /// @return the picture
    static Image arrow(final Color color) {
        final var canvas = new Canvas(MARK_SIZE, MARK_SIZE);
        final var g = canvas.getGraphicsContext2D();
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        final double[] xs = {24, 64, 104};
        final double[] ys = {84, 40, 84};
        // a soft glow of wide, faint strokes under a bright core
        for (var width = 34; width > 10; width -= 6) {
            g.setStroke(color.deriveColor(0, 1, 1, 0.12));
            g.setLineWidth(width);
            g.strokePolyline(xs, ys, 3);
        }
        g.setStroke(color.interpolate(Color.WHITE, 0.4));
        g.setLineWidth(9);
        g.strokePolyline(xs, ys, 3);
        return snapshot(canvas);
    }

    /// Draws a round glowing spot, brightest in the middle.
    ///
    /// @param color the color of the light
    /// @return the picture
    static Image spot(final Color color) {
        final var canvas = new Canvas(MARK_SIZE, MARK_SIZE);
        final var g = canvas.getGraphicsContext2D();
        g.setFill(new RadialGradient(0, 0, MARK_SIZE / 2.0, MARK_SIZE / 2.0, MARK_SIZE / 2.0, false,
                CycleMethod.NO_CYCLE, new Stop(0, color.interpolate(Color.WHITE, 0.5)), new Stop(0.35, color),
                new Stop(1, Color.TRANSPARENT)));
        g.fillOval(0, 0, MARK_SIZE, MARK_SIZE);
        return snapshot(canvas);
    }

    /// Returns a copy of a picture that is more transparent.
    ///
    /// @param picture the picture
    /// @param opacity the factor for the opacity of every pixel, from 0 to 1
    /// @return the copy
    static Image faded(final Image picture, final double opacity) {
        final var width = (int) picture.getWidth();
        final var height = (int) picture.getHeight();
        final var copy = new WritableImage(width, height);
        final var reader = picture.getPixelReader();
        final var writer = copy.getPixelWriter();
        for (var y = 0; y < height; y++) {
            for (var x = 0; x < width; x++) {
                final var argb = reader.getArgb(x, y);
                final var alpha = (int) Math.round((argb >>> 24) * opacity);
                writer.setArgb(x, y, alpha << 24 | argb & 0xFFFFFF);
            }
        }
        return copy;
    }

    private static Image snapshot(final Canvas canvas) {
        final var parameters = new SnapshotParameters();
        parameters.setFill(Color.TRANSPARENT);
        return canvas.snapshot(parameters, null);
    }
}
