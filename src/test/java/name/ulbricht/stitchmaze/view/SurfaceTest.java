package name.ulbricht.stitchmaze.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/// Checks that every surface has its textures, read with `ImageIO`, so no display is needed.
class SurfaceTest {

    private static final int TEXTURE_SIZE = 1024;

    @Test
    void everySurfaceHasAColorImageAndANormalMap() throws IOException {
        for (final var surface : Surface.values()) {
            for (final var resource : List.of(surface.colorResource(), surface.normalResource())) {
                final var image = ImageIO.read(resource);
                assertNotNull(image, resource.toString());
                assertEquals(TEXTURE_SIZE, image.getWidth(), resource.toString());
                assertEquals(TEXTURE_SIZE, image.getHeight(), resource.toString());
            }
        }
    }
}
