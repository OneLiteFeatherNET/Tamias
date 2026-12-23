package net.theevilreaper.tamias.common.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameConfigReaderTest {

    @TempDir
    Path directory;

    private GameConfig read(String content) throws IOException {
        Files.writeString(this.directory.resolve("config.properties"), content);
        return new GameConfigReader(this.directory).getConfig();
    }

    @Test
    void testMissingFileHasNoSentryDsn() {
        assertNull(new GameConfigReader(this.directory).getConfig().sentryDsn(),
                "without a config file error reporting must stay off");
    }

    @Test
    void testFileWithoutSentryDsnKeepsReportingOff() throws IOException {
        assertNull(read("minPlayers=2\n").sentryDsn(), "an absent key means no DSN");
    }

    @Test
    void testReadsTheSentryDsn() throws IOException {
        assertEquals("https://key@sentry.example.com/1", read("sentryDsn=https://key@sentry.example.com/1\n").sentryDsn());
    }

    @Test
    void testBlankSentryDsnIsNull() throws IOException {
        assertNull(read("sentryDsn=\nminPlayers=2\n").sentryDsn(), "a blank DSN means reporting stays off");
    }

    @Test
    void testNumbersMayBeSurroundedByWhitespace() throws IOException {
        assertEquals(4, read("minPlayers=4 \n").minPlayers(), "a trailing space must not stop the server");
    }

    @Test
    void testInvalidNumberFallsBackToTheDefault() throws IOException {
        GameConfig config = read("gameTime=abc\nmaxPlayers=8\n");

        assertEquals(InternalGameConfig.defaultConfig().gameTime(), config.gameTime());
        assertEquals(8, config.maxPlayers(), "the valid values must be kept");
    }

    @Test
    void testDefaultTeamSizeGrowsWithTheMaxPlayers() throws IOException {
        assertEquals(20, read("maxPlayers=20\n").teamSize(), "without a team size every player must fit into a team");
    }

    @Test
    void testConfiguredTeamSizeMustStillFitEveryPlayer() {
        assertThrows(IllegalArgumentException.class, () -> read("maxPlayers=20\nteamSize=10\n"));
    }
}
