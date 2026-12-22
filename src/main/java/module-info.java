/// Stitch Maze: find the hoard in a dark maze and bring it back to the entrance before the torch burns out.
///
/// The only runtime dependency besides the JDK is JavaFX; the sounds are played with Java Sound (`java.desktop`),
/// the settings are kept with `java.prefs`.
module name.ulbricht.stitchmaze {
    requires javafx.controls;
    requires java.desktop;
    requires java.prefs;

    // Only the JavaFX launcher needs access, to create the application class
    exports name.ulbricht.stitchmaze to javafx.graphics;
}
