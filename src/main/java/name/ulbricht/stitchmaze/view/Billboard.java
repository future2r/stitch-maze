package name.ulbricht.stitchmaze.view;

import java.util.List;

import javafx.beans.value.ObservableDoubleValue;
import javafx.scene.Group;
import javafx.scene.LightBase;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.transform.Rotate;

import name.ulbricht.stitchmaze.model.Position;

/// A flat picture standing upright: on the floor in the middle of a block, always turned towards the player, or
/// wherever the caller places and turns it.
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

    private Billboard(final PhongMaterial material, final double width, final double height) {
        this.width = width;
        this.height = height;
        getChildren().add(face(material, 0));
        getTransforms().add(this.rotation);
    }

    /// Creates a picture that is lit by the lights around it. Its width follows from its height, so that it is shown
    /// undistorted.
    ///
    /// @param picture the picture, transparent around the motif
    /// @param height  the height in blocks
    /// @return the billboard, to be placed and turned by the caller
    static Billboard lit(final Image picture, final double height) {
        return new Billboard(litMaterial(picture), height * picture.getWidth() / picture.getHeight(), height);
    }

    /// Creates a picture that shines by itself, like a light, instead of being lit.
    ///
    /// @param picture the picture, transparent around the motif
    /// @param width   the width in blocks
    /// @param height  the height in blocks
    /// @return the billboard, to be placed and turned by the caller
    static Billboard glowing(final Image picture, final double width, final double height) {
        return new Billboard(glowingMaterial(picture), width, height);
    }

    /// Puts the billboard on a block and lets it follow the camera.
    ///
    /// @param block the block
    /// @param yaw   the angle of the camera
    void standOn(final Position block, final ObservableDoubleValue yaw) {
        setTranslateX(MazeGeometry.centerX(block));
        setTranslateZ(MazeGeometry.centerZ(block));
        this.rotation.angleProperty().bind(yaw);
    }

    /// Lays the parts that shine by themselves over the picture, slightly in front of it.
    ///
    /// @param parts a picture of the same size, transparent around the parts
    void addGlow(final Image parts) {
        getChildren().add(face(glowingMaterial(parts), -OVERLAY_DISTANCE));
    }

    private MeshView face(final PhongMaterial material, final double depth) {
        final var halfWidth = (float) (this.width / 2);
        final var top = (float) -this.height;
        final var z = (float) depth;
        final var quad = new Quad(
                new float[] {-halfWidth, 0, z, halfWidth, 0, z, halfWidth, top, z, -halfWidth, top, z},
                new float[] {0, 0, -1});
        return MazeNode.meshView(List.of(quad), material);
    }

    private static PhongMaterial litMaterial(final Image picture) {
        final var material = new PhongMaterial(Color.WHITE);
        material.setDiffuseMap(picture);
        return material;
    }

    /// Creates the material of a picture that shines by itself, like a light, instead of being lit.
    ///
    /// @param picture the picture, transparent around the motif
    /// @return the material
    static PhongMaterial glowingMaterial(final Image picture) {
        final var material = new PhongMaterial(Color.BLACK);
        material.setDiffuseMap(picture);
        material.setSelfIlluminationMap(picture);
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
