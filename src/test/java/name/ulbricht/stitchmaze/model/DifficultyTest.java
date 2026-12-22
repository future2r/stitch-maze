package name.ulbricht.stitchmaze.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DifficultyTest {

    @Test
    void harderGamesAreLargerWithKeenerCreaturesAndSmallerOverviews() {
        final var levels = Difficulty.values();
        for (var i = 1; i < levels.length; i++) {
            final var name = levels[i].name();
            assertTrue(levels[i].rooms() > levels[i - 1].rooms(), name);
            assertTrue(levels[i].wanderingShare() > levels[i - 1].wanderingShare(), name);
            assertTrue(levels[i].scentDistance() > levels[i - 1].scentDistance(), name);
            assertTrue(levels[i].overviewHeight() < levels[i - 1].overviewHeight(), name);
        }
        assertTrue(Difficulty.EASY.rooms() >= MazeGenerator.MIN_ROOMS);
    }
}
