package name.ulbricht.stitchmaze.sound;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/// Plays the sounds of the game and the background music. Without a sound device it stays silent instead of
/// failing.
public final class SoundPlayer {

    /// The background music in the resources, quiet and played in a loop.
    static final String MUSIC = "/name/ulbricht/stitchmaze/music/dungeon.wav";

    private final Map<Sound, List<Clip>> clips;
    /// The background music, or `null` if the player is silent.
    private final Clip music;
    private boolean muted;
    private boolean musicOn;
    private Sound loop;

    private SoundPlayer(final Map<Sound, List<Clip>> clips, final Clip music) {
        this.clips = clips;
        this.music = music;
    }

    /// Reads all sounds and the music and prepares them for playing; the music stays off until [#setMusicOn(boolean)].
    ///
    /// @return the player, silent if there is no sound device
    public static SoundPlayer open() {
        final var clips = new EnumMap<Sound, List<Clip>>(Sound.class);
        // every clip opened so far, to close them all if one fails
        final var opened = new ArrayList<Clip>();
        try {
            for (final var sound : Sound.values()) {
                final var variants = new ArrayList<Clip>();
                for (var variant = 0; variant < sound.variants(); variant++) {
                    variants.add(openClip(sound.resource(variant), opened));
                }
                clips.put(sound, variants);
            }
            return new SoundPlayer(clips, openClip(SoundPlayer.class.getResource(MUSIC), opened));
        } catch (LineUnavailableException | UnsupportedAudioFileException | IOException | RuntimeException _) {
            opened.forEach(Clip::close);
            return silent();
        }
    }

    /// Reads a WAV file into a clip, which is added to the opened ones even if reading fails.
    private static Clip openClip(final URL resource, final List<Clip> opened)
            throws LineUnavailableException, UnsupportedAudioFileException, IOException {
        try (var stream = AudioSystem.getAudioInputStream(resource)) {
            final var clip = AudioSystem.getClip();
            opened.add(clip);
            clip.open(stream);
            return clip;
        }
    }

    /// Returns a player that plays nothing.
    ///
    /// @return the player
    public static SoundPlayer silent() {
        return new SoundPlayer(Map.of(), null);
    }

    /// Plays a sound once, a random variant of it; a variant that still plays starts again.
    ///
    /// @param sound the sound
    public void play(final Sound sound) {
        final var variants = this.clips.get(sound);
        if (this.muted || variants == null) {
            return;
        }
        final var clip = variants.get(ThreadLocalRandom.current().nextInt(variants.size()));
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }

    /// Plays a sound over and over until [#stopLoop()], replacing another loop.
    ///
    /// @param sound the sound
    public void startLoop(final Sound sound) {
        stopLoop();
        this.loop = sound;
        if (!this.muted) {
            loopClip().ifPresent(clip -> clip.loop(Clip.LOOP_CONTINUOUSLY));
        }
    }

    /// Stops the sound played in a loop.
    public void stopLoop() {
        loopClip().ifPresent(Clip::stop);
        this.loop = null;
    }

    /// Returns the clip of the sound played in a loop, if there is one and the player is not silent.
    private Optional<Clip> loopClip() {
        return Optional.ofNullable(this.loop).map(this.clips::get).map(List::getFirst);
    }

    /// Tells whether the player is muted.
    ///
    /// @return whether no sound is played
    public boolean isMuted() {
        return this.muted;
    }

    /// Tells whether the background music is on; muting the sounds does not stop it.
    ///
    /// @return whether the music is on
    public boolean isMusicOn() {
        return this.musicOn;
    }

    /// Turns the background music on or off.
    ///
    /// @param on whether to play the music
    public void setMusicOn(final boolean on) {
        this.musicOn = on;
        updateMusic();
    }

    /// Plays the music in a loop if it is on, and stops it otherwise.
    private void updateMusic() {
        if (this.music == null) {
            return;
        }
        if (this.musicOn) {
            if (!this.music.isRunning()) {
                this.music.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } else {
            this.music.stop();
        }
    }

    /// Mutes or unmutes the sounds, not the music; a loop pauses meanwhile.
    ///
    /// @param mute whether to play no sound
    public void setMuted(final boolean mute) {
        if (mute == this.muted) {
            return;
        }
        this.muted = mute;
        loopClip().ifPresent(clip -> {
            if (mute) {
                clip.stop();
            } else {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        });
    }

    /// Stops all sounds and releases the sound device.
    public void close() {
        stopLoop();
        if (this.music != null) {
            this.music.close();
        }
        this.clips.values().forEach(list -> list.forEach(Clip::close));
    }
}
