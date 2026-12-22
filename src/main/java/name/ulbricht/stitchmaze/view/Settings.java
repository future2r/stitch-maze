package name.ulbricht.stitchmaze.view;

import java.util.prefs.Preferences;

import name.ulbricht.stitchmaze.model.Difficulty;

/// The settings the player chooses in the game, the difficulty, whether the sound is off and whether the music is
/// on, kept between runs in the user's preferences, or only in memory.
final class Settings {

    /// The node of the preferences.
    static final String NODE = "name/ulbricht/stitch-maze";

    private static final String DIFFICULTY = "difficulty";
    private static final String MUTED = "muted";
    private static final String MUSIC = "music";

    /// The preferences, or `null` if the settings are kept only in memory.
    private final Preferences preferences;
    private Difficulty difficulty;
    private boolean muted;
    private boolean musicOn = true;

    private Settings(final Preferences preferences) {
        this.preferences = preferences;
        this.difficulty = Difficulty.NORMAL;
        if (preferences != null) {
            try {
                this.difficulty = Difficulty.valueOf(preferences.get(DIFFICULTY, Difficulty.NORMAL.name()));
            } catch (IllegalArgumentException _) {
                // a value of an older or newer version: keep the default
            }
            this.muted = preferences.getBoolean(MUTED, false);
            this.musicOn = preferences.getBoolean(MUSIC, true);
        }
    }

    /// Returns the settings kept in the user's preferences.
    ///
    /// @return the settings
    static Settings stored() {
        return new Settings(Preferences.userRoot().node(NODE));
    }

    /// Returns settings with the defaults, kept only in memory.
    ///
    /// @return the settings
    static Settings inMemory() {
        return new Settings(null);
    }

    /// Returns the difficulty of new games.
    ///
    /// @return the difficulty
    Difficulty difficulty() {
        return this.difficulty;
    }

    /// Sets the difficulty of new games.
    ///
    /// @param difficulty the difficulty
    void setDifficulty(final Difficulty difficulty) {
        this.difficulty = difficulty;
        if (this.preferences != null) {
            this.preferences.put(DIFFICULTY, difficulty.name());
        }
    }

    /// Tells whether the sound is off.
    ///
    /// @return whether the sound is off
    boolean isMuted() {
        return this.muted;
    }

    /// Turns the sound off or on.
    ///
    /// @param muted whether the sound is off
    void setMuted(final boolean muted) {
        this.muted = muted;
        if (this.preferences != null) {
            this.preferences.putBoolean(MUTED, muted);
        }
    }

    /// Tells whether the background music is on.
    ///
    /// @return whether the music is on
    boolean isMusicOn() {
        return this.musicOn;
    }

    /// Turns the background music on or off.
    ///
    /// @param musicOn whether the music is on
    void setMusicOn(final boolean musicOn) {
        this.musicOn = musicOn;
        if (this.preferences != null) {
            this.preferences.putBoolean(MUSIC, musicOn);
        }
    }
}
