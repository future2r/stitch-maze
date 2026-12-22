import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/// Generates the application icon of Stitch Maze: the crocheted red ball of yarn of the logo, from `tools/icon.png`.
///
/// Run it from the project root with `java tools/IconGenerator.java`. It overwrites the window icons
/// `app-<size>.png` in the resources and the icons jpackage uses for Windows (ICO), Linux (PNG) and
/// macOS (ICNS). Every size is scaled down from the picture in halving steps, so that small sizes stay smooth.
public final class IconGenerator {

    /// The directory of the window icons, loaded by the application at runtime.
    private static final Path WINDOW_ICON_DIRECTORY = Path.of("src/main/resources/name/ulbricht/stitchmaze/icons");

    /// The Windows icon for jpackage.
    private static final Path ICO_FILE = Path.of("src/packaging/windows/stitch-maze.ico");

    /// The Linux icon for jpackage.
    private static final Path LINUX_PNG_FILE = Path.of("src/packaging/linux/stitch-maze.png");

    /// The macOS icon for jpackage.
    private static final Path ICNS_FILE = Path.of("src/packaging/macos/stitch-maze.icns");

    /// The sizes of the window icons.
    private static final int[] WINDOW_ICON_SIZES = {16, 20, 24, 32, 40, 48, 64, 128, 256};

    /// The sizes in the Windows icon.
    private static final int[] ICO_SIZES = {16, 20, 24, 32, 40, 48, 64, 256};

    /// The size of the Linux icon.
    private static final int LINUX_PNG_SIZE = 256;

    /// The sizes in the macOS icon, each with the type of its entry in `ICNS_TYPES`.
    private static final int[] ICNS_SIZES = {16, 32, 64, 128, 256, 512, 1024};

    /// The entry types of the macOS icon, all of them holding PNG data.
    private static final String[] ICNS_TYPES = {"icp4", "icp5", "icp6", "ic07", "ic08", "ic09", "ic10"};

    /// The picture of the icon, on a transparent background.
    private static final Path PICTURE = Path.of("tools/icon.png");

    /// The share of the icon the picture fills, so that it keeps a little margin.
    private static final double FILL = 0.94;

    private IconGenerator() {
    }

    /// Writes all icon files.
    ///
    /// @param args not used
    /// @throws IOException if a file cannot be written
    public static void main(final String[] args) throws IOException {
        for (final var size : WINDOW_ICON_SIZES) {
            writePng(WINDOW_ICON_DIRECTORY.resolve("app-" + size + ".png"), size);
        }
        writeIco(ICO_FILE, ICO_SIZES);
        writePng(LINUX_PNG_FILE, LINUX_PNG_SIZE);
        writeIcns(ICNS_FILE, ICNS_SIZES, ICNS_TYPES);
    }

    /// Draws the icon in one size.
    ///
    /// @param size the width and height in pixels
    /// @return the icon with a transparent background
    /// @throws IOException if the picture cannot be read
    private static BufferedImage render(final int size) throws IOException {
        var picture = ImageIO.read(PICTURE.toFile());
        final var scale = size * FILL / Math.max(picture.getWidth(), picture.getHeight());
        final var width = (int) Math.round(picture.getWidth() * scale);
        final var height = (int) Math.round(picture.getHeight() * scale);
        // halving steps keep the stitches from flickering into noise at small sizes
        while (picture.getWidth() / 2 >= width) {
            picture = scaled(picture, picture.getWidth() / 2, picture.getHeight() / 2);
        }
        final var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final var g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(picture, (size - width) / 2, (size - height) / 2, width, height, null);
        } finally {
            g.dispose();
        }
        return image;
    }

    /// Scales a picture with bicubic interpolation.
    ///
    /// @param picture the picture
    /// @param width the new width
    /// @param height the new height
    /// @return the scaled picture
    private static BufferedImage scaled(final BufferedImage picture, final int width, final int height) {
        final var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final var g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(picture, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return image;
    }

    /// Draws the icon in one size and encodes it as PNG.
    ///
    /// @param size the width and height in pixels
    /// @return the PNG data
    /// @throws IOException if the image cannot be encoded
    private static byte[] encodePng(final int size) throws IOException {
        final var bytes = new ByteArrayOutputStream();
        ImageIO.write(render(size), "png", bytes);
        return bytes.toByteArray();
    }

    /// Writes the icon in one size as a PNG file.
    ///
    /// @param file the file to write
    /// @param size the width and height in pixels
    /// @throws IOException if the file cannot be written
    private static void writePng(final Path file, final int size) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, encodePng(size));
    }

    /// Writes a Windows icon whose entries are PNG images.
    ///
    /// @param file the file to write
    /// @param sizes the sizes of the entries in pixels, at most 256
    /// @throws IOException if the file cannot be written
    private static void writeIco(final Path file, final int[] sizes) throws IOException {
        final var pngs = new byte[sizes.length][];
        var length = 6 + 16 * sizes.length;
        for (var index = 0; index < sizes.length; index++) {
            pngs[index] = encodePng(sizes[index]);
            length += pngs[index].length;
        }
        final var buffer = ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        var offset = 6 + 16 * sizes.length;
        for (var index = 0; index < sizes.length; index++) {
            // A width or height of 256 is stored as 0
            final var dimension = (byte) (sizes[index] & 0xFF);
            buffer.put(dimension).put(dimension).put((byte) 0).put((byte) 0);
            buffer.putShort((short) 1).putShort((short) 32);
            buffer.putInt(pngs[index].length).putInt(offset);
            offset += pngs[index].length;
        }
        for (final var png : pngs) {
            buffer.put(png);
        }
        Files.createDirectories(file.getParent());
        Files.write(file, buffer.array());
    }

    /// Writes a macOS icon whose entries are PNG images.
    ///
    /// @param file the file to write
    /// @param sizes the sizes of the entries in pixels
    /// @param types the four-character type of each entry
    /// @throws IOException if the file cannot be written
    private static void writeIcns(final Path file, final int[] sizes, final String[] types) throws IOException {
        final var entries = new ByteArrayOutputStream();
        for (var index = 0; index < sizes.length; index++) {
            final var png = encodePng(sizes[index]);
            entries.write(types[index].getBytes(StandardCharsets.US_ASCII));
            entries.write(ByteBuffer.allocate(4).putInt(8 + png.length).array());
            entries.write(png);
        }
        final var icns = new ByteArrayOutputStream();
        icns.write("icns".getBytes(StandardCharsets.US_ASCII));
        icns.write(ByteBuffer.allocate(4).putInt(8 + entries.size()).array());
        entries.writeTo(icns);
        Files.createDirectories(file.getParent());
        Files.write(file, icns.toByteArray());
    }
}
