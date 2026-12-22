package name.ulbricht.stitchmaze.view;

import java.util.List;

import javafx.beans.value.ObservableDoubleValue;
import javafx.scene.Group;
import javafx.scene.LightBase;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.transform.Rotate;

import name.ulbricht.stitchmaze.model.Position;

/// A flat picture standing upright on the floor in the middle of a block, always turned towards the player.
///
/// The camera only ever turns about the vertical axis, so the picture just follows its angle.
final class Billboard extends Group {

    /// How far in front of the picture its own light hangs, towards the player.
    private static final double LIGHT_DISTANCE = 0.3;

    /// How far in front of the picture an overlay lies, so that it is drawn over it.
    private static final double OVERLAY_DISTANCE = 0.004;

    private final Rotate rotation = new Rotate(0, Rotate.Y_AXIS);
    private final double width;
    private final double height;

    /// Creates a billboard.
    ///
    /// @param picture  the picture, transparent around the motif
    /// @param glowing  whether the picture shines by itself, like a light, instead of being lit
    /// @param position the block it stands on
    /// @param width    the width in blocks
    /// @param height   the height in blocks
    /// @param yaw      the angle of the camera, which the billboard follows
    Billboard(final Image picture, final boolean glowing, final Position position, final double width,
            final double height, final ObservableDoubleValue yaw) {
        this(picture, glowing, width, height);
        setTranslateX(MazeGeometry.centerX(position));
        setTranslateZ(MazeGeometry.centerZ(position));
        this.rotation.angleProperty().bind(yaw);
    }

    /// Creates a picture that stands still: the caller places and turns it.
    ///
    /// @param picture the picture, transparent around the motif
    /// @param glowing whether the picture shines by itself, like a light, instead of being lit
    /// @param width   the width in blocks
    /// @param height  the height in blocks
    Billboard(final Image picture, final boolean glowing, final double width, final double height) {
        this.width = width;
        this.height = height;
        getChildren().add(face(picture, glowing, 0));
        getTransforms().add(this.rotation);
    }

    /// Lays a second picture of the same size over the first, slightly in front of it, for example parts that
    /// glow on a picture that is lit.
    ///
    /// @param picture the picture, transparent around the parts
    /// @param glowing whether the picture shines by itself
    void addOverlay(final Image picture, final boolean glowing) {
        getChildren().add(face(picture, glowing, -OVERLAY_DISTANCE));
    }

    private MeshView face(final Image picture, final boolean glowing, final double depth) {
        final var halfWidth = (float) (this.width / 2);
        final var top = (float) -this.height;
        final var z = (float) depth;
        final var quad = new Quad(
                new float[] {-halfWidth, 0, z, halfWidth, 0, z, halfWidth, top, z, -halfWidth, top, z},
                new float[] {0, 0, -1});
        final var view = new MeshView(MazeNode.mesh(List.of(quad)));
        view.setMaterial(material(picture, glowing));
        view.setCullFace(CullFace.NONE);
        return view;
    }

    /// Creates the material of a picture with a transparent background.
    ///
    /// @param picture the picture
    /// @param glowing whether it shines by itself, like a light, instead of being lit
    /// @return the material
    static PhongMaterial material(final Image picture, final boolean glowing) {
        final var material = new PhongMaterial(glowing ? Color.BLACK : Color.WHITE);
        material.setDiffuseMap(picture);
        if (glowing) {
            material.setSelfIlluminationMap(picture);
        }
        return material;
    }

    /// Turns the picture so that it faces a camera with a given angle; only for a picture that does not follow
    /// the camera.
    ///
    /// @param yaw the angle in degrees
    void turnTo(final double yaw) {
        this.rotation.setAngle(yaw);
    }

    /// Adds a light that hangs in front of the picture, turning with it, so that it lights the picture and its
    /// surroundings.
    ///
    /// @param light  the light
    /// @param height its height above the floor, in blocks
    void addLight(final LightBase light, final double height) {
        light.setTranslateY(-height);
        light.setTranslateZ(-LIGHT_DISTANCE);
        getChildren().add(light);
    }

    /// Stops following the camera, so that the billboard can be thrown away.
    void dispose() {
        this.rotation.angleProperty().unbind();
    }
}
