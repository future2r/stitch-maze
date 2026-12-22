package name.ulbricht.stitchmaze.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SoundTest {

    @ParameterizedTest
    @EnumSource(Sound.class)
    void everyVariantIsAShortMonoWav(final Sound sound) throws IOException, UnsupportedAudioFileException {
        for (var variant = 0; variant < sound.variants(); variant++) {
            try (var stream = AudioSystem.getAudioInputStream(sound.resource(variant))) {
                final var format = stream.getFormat();
                assertEquals(1, format.getChannels());
                assertEquals(16, format.getSampleSizeInBits());
                assertEquals(44_100, format.getSampleRate());
                final var seconds = stream.getFrameLength() / format.getFrameRate();
                assertTrue(seconds > 0.1 && seconds < 10, sound + "-" + variant + ": " + seconds + " s");
            }
        }
    }

    @Test
    void theMusicIsALongMonoWav() throws IOException, UnsupportedAudioFileException {
        final var resource = SoundPlayer.class.getResource(SoundPlayer.MUSIC);
        assertNotNull(resource);
        try (var stream = AudioSystem.getAudioInputStream(resource)) {
            final var format = stream.getFormat();
            assertEquals(1, format.getChannels());
            assertEquals(16, format.getSampleSizeInBits());
            assertTrue(stream.getFrameLength() / format.getFrameRate() > 60);
        }
    }

    @Test
    void aSilentPlayerKeepsTheMusicSwitch() {
        final var player = SoundPlayer.silent();
        player.setMusicOn(true);
        player.setMuted(true);
        assertTrue(player.isMusicOn());
        player.setMusicOn(false);
        assertFalse(player.isMusicOn());
    }

    @ParameterizedTest
    @EnumSource(Sound.class)
    void onlyExistingVariants(final Sound sound) {
        assertThrows(IllegalArgumentException.class, () -> sound.resource(sound.variants()));
        assertThrows(IllegalArgumentException.class, () -> sound.resource(-1));
    }
}
