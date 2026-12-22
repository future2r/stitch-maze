package name.ulbricht.stitchmaze.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import name.ulbricht.stitchmaze.model.Difficulty;

import org.junit.jupiter.api.Test;

class SettingsTest {

    @Test
    void startsWithNormalDifficultySoundAndMusic() {
        final var settings = Settings.inMemory();
        assertEquals(Difficulty.NORMAL, settings.difficulty());
        assertFalse(settings.isMuted());
        assertTrue(settings.isMusicOn());
    }

    @Test
    void keepsWhatIsSet() {
        final var settings = Settings.inMemory();
        settings.setDifficulty(Difficulty.HARD);
        settings.setMuted(true);
        settings.setMusicOn(false);
        assertEquals(Difficulty.HARD, settings.difficulty());
        assertTrue(settings.isMuted());
        assertFalse(settings.isMusicOn());
    }
}
