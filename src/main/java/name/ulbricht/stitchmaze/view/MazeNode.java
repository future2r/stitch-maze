package name.ulbricht.stitchmaze.view;

import java.util.Collection;
import java.util.List;

import javafx.scene.Group;
import javafx.scene.paint.Material;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;

import name.ulbricht.stitchmaze.model.Maze;
import name.ulbricht.stitchmaze.model.Prisoner;

/// The walls, floor and ceiling of a maze as textured meshes, one per material. For the overview from above, the
/// ceiling can be swapped for the tops of the walls.
final class MazeNode extends Group {

    private final MeshView ceiling;
    private final MeshView tops;

    /// Builds the meshes of a maze.
    ///
    /// @param maze      the maze
    /// @param prisoners the prisoners, whose walls get niches
    MazeNode(final Maze maze, final Collection<Prisoner> prisoners) {
        this.ceiling = meshView(MazeGeometry.ceilings(maze), Surface.CEILING.material());
        this.tops = meshView(MazeGeometry.tops(maze), Surface.WALL_TOP.material());
        this.tops.setVisible(false);
        getChildren().setAll(
                meshView(MazeGeometry.walls(maze, prisoners), Surface.WALL.material()),
                meshView(MazeGeometry.floors(maze), Surface.FLOOR.material()),
                this.ceiling,
                this.tops);
    }

    /// Shows the maze as seen from inside, under its ceiling, or as seen from above, with the tops of the walls.
    ///
    /// @param fromAbove whether to show the tops of the walls instead of the ceiling
    void setFromAbove(final boolean fromAbove) {
        this.ceiling.setVisible(!fromAbove);
        this.tops.setVisible(fromAbove);
    }

    /// Converts rectangles into a mesh with explicit normals: two triangles per rectangle.
    ///
    /// @param quads the rectangles
    /// @return the mesh
    static TriangleMesh mesh(final List<Quad> quads) {
        final var mesh = new TriangleMesh(VertexFormat.POINT_NORMAL_TEXCOORD);
        final var points = new float[quads.size() * 12];
        final var normals = new float[quads.size() * 3];
        final var textureCoordinates = new float[quads.size() * 8];
        // per triangle: three vertices of point, normal and texture coordinate indices
        final var faces = new int[quads.size() * 2 * 9];
        for (var index = 0; index < quads.size(); index++) {
            final var quad = quads.get(index);
            System.arraycopy(quad.corners(), 0, points, index * 12, 12);
            System.arraycopy(quad.normal(), 0, normals, index * 3, 3);
            System.arraycopy(quad.textureCorners(), 0, textureCoordinates, index * 8, 8);
            final var first = index * 4;
            final int[] corners = {0, 1, 2, 0, 2, 3};
            for (var vertex = 0; vertex < corners.length; vertex++) {
                final var face = index * 18 + vertex * 3;
                faces[face] = first + corners[vertex];
                faces[face + 1] = index;
                faces[face + 2] = first + corners[vertex];
            }
        }
        mesh.getPoints().setAll(points);
        mesh.getNormals().setAll(normals);
        mesh.getTexCoords().setAll(textureCoordinates);
        mesh.getFaces().setAll(faces);
        return mesh;
    }

    /// Creates a mesh view of rectangles that shows both of their sides.
    ///
    /// @param quads    the rectangles
    /// @param material the material
    /// @return the mesh view
    static MeshView meshView(final List<Quad> quads, final Material material) {
        final var view = new MeshView(mesh(quads));
        view.setMaterial(material);
        // the normals are explicit, so the order of the corners does not matter
        view.setCullFace(CullFace.NONE);
        return view;
    }
}
