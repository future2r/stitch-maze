package name.ulbricht.stitchmaze.sound;

import java.net.URL;
import java.util.Locale;

/// The sounds of the game, each read from the WAV files `sounds/<name>-<variant>.wav` in the resources, with the
/// name in lower case.
public enum Sound {

    /// A footstep; there are several, so that walking does not sound mechanical.
    STEP(10),

    /// The crackling of the torch, played in a loop.
    CRACKLE(1),

    /// Gold coins clinking, when the hoard is picked up.
    PICKUP(1),

    /// A soft, shimmering chord, when a prisoner shows the way.
    PRISONER(1),

    /// A gust of wind, when the overview rises above the maze.
    OVERVIEW(1),

    /// A cheerful tune, when the hoard has been brought out.
    WON(1),

    /// A blade drawn, when a blade is picked up.
    BLADE(3),

    /// A slash and a snarl, when the player fights a creature.
    FIGHT(3),

    /// A low growl, when a creature comes near.
    GROWL(4),

    /// A sad tune, when the game is lost.
    LOST(1);

    private final int variants;

    Sound(final int variants) {
        this.variants = variants;
    }

    /// Returns the number of variants of the sound, of which a random one is played.
    ///
    /// @return at least one
    public int variants() {
        return this.variants;
    }

    /// Returns the WAV file of a variant of the sound.
    ///
    /// @param variant the variant, from zero to below [#variants()]
    /// @return the file in the resources
    /// @throws IllegalArgumentException if there is no such variant or file
    public URL resource(final int variant) {
        if (variant < 0 || variant >= this.variants) {
            throw new IllegalArgumentException("no variant " + variant + " of " + this);
        }
        final var name = "sounds/" + name().toLowerCase(Locale.ROOT) + "-" + variant + ".wav";
        final var url = Sound.class.getResource("/name/ulbricht/stitchmaze/" + name);
        if (url == null) {
            throw new IllegalArgumentException("missing " + name);
        }
        return url;
    }
}
