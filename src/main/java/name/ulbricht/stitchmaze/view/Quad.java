package name.ulbricht.stitchmaze.view;

/// A rectangle of the maze's surface in world coordinates, as seen from the side it faces: its corners in the
/// order bottom left, bottom right, top right, top left, its normal, and the texture coordinates of its corners.
///
/// @param corners         the four corners, each as x, y and z
/// @param normal          the unit vector the rectangle faces, as x, y and z
/// @param textureCorners  the texture coordinates of the four corners, each as u and v
record Quad(float[] corners, float[] normal, float[] textureCorners) {

    /// The texture coordinates that cover a rectangle once, upright.
    static final float[] WHOLE_TEXTURE = {0, 1, 1, 1, 1, 0, 0, 0};

    /// Checks the components.
    ///
    /// @param corners         the four corners, each as x, y and z
    /// @param normal          the unit vector the rectangle faces, as x, y and z
    /// @param textureCorners  the texture coordinates of the four corners, each as u and v
    Quad {
        if (corners.length != 12 || normal.length != 3 || textureCorners.length != 8) {
            throw new IllegalArgumentException(
                    "A quad has four corners, one normal of three coordinates and four texture coordinates");
        }
    }

    /// Creates a rectangle that the texture covers once, upright.
    ///
    /// @param corners the four corners, each as x, y and z
    /// @param normal  the unit vector the rectangle faces, as x, y and z
    Quad(final float[] corners, final float[] normal) {
        this(corners, normal, WHOLE_TEXTURE);
    }
}
