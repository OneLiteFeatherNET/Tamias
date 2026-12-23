package net.theevilreaper.tamias.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * The {@link GameConfigReader} can be used to parse a properties file and create a new {@link GameConfig} instance.
 * If the file does not exist or is empty the default values will be used.
 * A file must have the name "config.properties" and must be located in the root directory of the game.
 * <p>
 * The properties are:
 * <ul>
 *     <li>minPlayers</li>
 *     <li>maxPlayers</li>
 *     <li>lobbyTime</li>
 *     <li>gameTime</li>
 *     <li>teamSize</li>
 *     <li>maxRounds</li>
 *     <li>sentryDsn (optional, no default: without it the error reporting stays off)</li>
 * </ul>
 * <p>
 * If a property cannot be found in the file or is not a number, the default value will be used.
 * A number which is out of range still stops the start with an {@link IllegalArgumentException}.
 * The default values are defined in the {@link InternalGameConfig} class.
 *
 * @author theEvilReaper
 * @version 1.0.0
 * @see GameConfig
 * @since 1.0.0
 */
public final class GameConfigReader {

    private static final Logger CONFIG_LOGGER = LoggerFactory.getLogger(GameConfigReader.class);
    private final Path path;

    /**
     * Creates a new instance of the {@link GameConfigReader}.
     * The path must be the root directory of the game.
     *
     * @param path the root directory of the game
     */
    public GameConfigReader(Path path) {
        this.path = path.resolve("config.properties");
    }

    /**
     * Reads the properties file and creates a new {@link GameConfig} instance.
     * If the file does not exist or is empty the default values will be used.
     *
     * @return the new game configuration
     */
    public GameConfig getConfig() {
        if (!Files.exists(path)) {
            CONFIG_LOGGER.warn("No config file found. Using default values");
            return InternalGameConfig.defaultConfig();
        }

        Properties properties = new Properties();

        try (InputStream stream = Files.newInputStream(path)) {
            properties.load(stream);
        } catch (Exception exception) {
            CONFIG_LOGGER.error("Failed to load config file", exception);
            return InternalGameConfig.defaultConfig();
        }

        if (properties.isEmpty()) {
            CONFIG_LOGGER.warn("Found config file but it is empty. Falling back to default values");
            return InternalGameConfig.defaultConfig();
        }

        GameConfig defaults = InternalGameConfig.defaultConfig();
        int maxPlayers = integer(properties, "maxPlayers", defaults.maxPlayers());

        return GameConfig.builder()
                .minPlayers(integer(properties, "minPlayers", defaults.minPlayers()))
                .maxPlayers(maxPlayers)
                .lobbyTime(integer(properties, "lobbyTime", defaults.lobbyTime()))
                .gameTime(integer(properties, "gameTime", defaults.gameTime()))
                // Every player must fit into a team, so the default grows with the max players
                .teamSize(integer(properties, "teamSize", Math.max(defaults.teamSize(), maxPlayers)))
                .maxRounds(integer(properties, "maxRounds", defaults.maxRounds()))
                .sentryDsn(properties.getProperty("sentryDsn"))
                .build();
    }

    /**
     * Reads a number from the properties. Surrounding whitespace is ignored.
     *
     * @param properties the properties to read from
     * @param key        the key of the number
     * @param fallback   the value which is used when the key is missing or the value is no number
     * @return the number
     */
    private static int integer(Properties properties, String key, int fallback) {
        String value = properties.getProperty(key);
        if (value == null) return fallback;
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException _) {
            CONFIG_LOGGER.warn("Failed to parse integer config value for key '{}': '{}'. Falling back to default: {}",
                    key, value, fallback);
            return fallback;
        }
    }
}
