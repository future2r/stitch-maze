package name.ulbricht.stitchmaze.view;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;

import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;

/// The three surfaces of the maze, each with its texture: a color image and a normal map in OpenGL convention,
/// both from the resources `textures/<name>.jpg` and `textures/<name>-normal.jpg`.
///
/// The textures are crocheted patches of different brightness; the tint darkens them, so that they match in
/// the torch light.
enum Surface {

    /// The walls: crocheted grey stone blocks.
    WALL("wall", Color.rgb(235, 228, 220)),

    /// The floor: crocheted wooden planks.
    FLOOR("floor", Color.rgb(190, 180, 170)),

    /// The ceiling: crocheted cream panels between brown beams.
    CEILING("ceiling", Color.rgb(140, 130, 120)),

    /// The tops of the walls, seen only from above: the stone of the walls, darker than the floor.
    WALL_TOP("wall", Color.rgb(120, 112, 104));

    private static final Color SPECULAR = Color.rgb(16, 14, 12);
    private static final double SPECULAR_POWER = 24;

    private final String name;
    private final Color tint;
    private PhongMaterial material;

    Surface(final String name, final Color tint) {
        this.name = name;
        this.tint = tint;
    }

    /// Returns the location of the color image.
    ///
    /// @return the resource
    /// @throws IllegalStateException if the resource is missing
    URL colorResource() {
        return resource(this.name + ".jpg");
    }

    /// Returns the location of the normal map.
    ///
    /// @return the resource
    /// @throws IllegalStateException if the resource is missing
    URL normalResource() {
        return resource(this.name + "-normal.jpg");
    }

    /// Returns the material, loading its images the first time; must be called on the JavaFX thread.
    ///
    /// @return the material, shared by all meshes of this surface
    PhongMaterial material() {
        if (this.material == null) {
            final var created = new PhongMaterial(this.tint);
            created.setDiffuseMap(load(colorResource()));
            created.setBumpMap(load(normalResource()));
            created.setSpecularColor(SPECULAR);
            created.setSpecularPower(SPECULAR_POWER);
            this.material = created;
        }
        return this.material;
    }

    private static URL resource(final String file) {
        final var resource = Surface.class.getResource("/name/ulbricht/stitchmaze/textures/" + file);
        if (resource == null) {
            throw new IllegalStateException("Missing texture " + file);
        }
        return resource;
    }

    private static Image load(final URL resource) {
        try (var stream = resource.openStream()) {
            return new Image(stream);
        } catch (final IOException e) {
            throw new UncheckedIOException("Cannot read texture " + resource, e);
        }
    }
}
