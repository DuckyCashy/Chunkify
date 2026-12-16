package xyz.duckycash.chunkify.config;

import net.fabricmc.loader.api.FabricLoader;
import xyz.duckycash.chunkify.Chunkify;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record ChunkifyConfig(
        boolean backgroundPreparationEnabled,
        int maxBackgroundThreads,
        int maxQueuedTasks,
        int spawnPreloadRadius
) {
    private static final String FILE_NAME = "chunkify.properties";

    public ChunkifyConfig {
        int processors = Runtime.getRuntime().availableProcessors();
        int safeThreadLimit = Math.max(1, Math.min(8, processors));

        maxBackgroundThreads = clamp(maxBackgroundThreads, 1, safeThreadLimit);
        maxQueuedTasks = clamp(maxQueuedTasks, 16, 4096);
        spawnPreloadRadius = clamp(spawnPreloadRadius, 0, 8);
    }

    public static ChunkifyConfig defaults() {
        int processors = Runtime.getRuntime().availableProcessors();
        int threads = Math.max(1, Math.min(4, processors / 2));

        // Requesting FULL spawn chunks creates additional generation/loading work
        // during startup. Keep it opt-in until its effect on the critical path
        // has been measured and validated on the supported game version.
        // Filesystem cache warming adds disk I/O before the player chooses a world.
        // Keep it opt-in until measurements show that it helps the actual target save.
        return new ChunkifyConfig(false, threads, 256, 0);
    }

    public static ChunkifyConfig load() {
        Path configPath = configPath();
        Properties properties = new Properties();
        ChunkifyConfig defaults = defaults();

        if (Files.isRegularFile(configPath)) {
            try (Reader reader = Files.newBufferedReader(configPath)) {
                properties.load(reader);
            } catch (IOException exception) {
                Chunkify.LOGGER.warn("Could not read {}. Using defaults.", configPath, exception);
            }
        }

        ChunkifyConfig loaded = new ChunkifyConfig(
                Boolean.parseBoolean(properties.getProperty(
                        "backgroundPreparationEnabled",
                        Boolean.toString(defaults.backgroundPreparationEnabled())
                )),
                parseInt(properties, "maxBackgroundThreads", defaults.maxBackgroundThreads()),
                parseInt(properties, "maxQueuedTasks", defaults.maxQueuedTasks()),
                parseInt(properties, "spawnPreloadRadius", defaults.spawnPreloadRadius())
        );

        if (!Files.exists(configPath)) {
            loaded.save();
        }

        return loaded;
    }

    public void save() {
        Path configPath = configPath();
        Properties properties = new Properties();
        properties.setProperty(
                "backgroundPreparationEnabled",
                Boolean.toString(backgroundPreparationEnabled)
        );
        properties.setProperty("maxBackgroundThreads", Integer.toString(maxBackgroundThreads));
        properties.setProperty("maxQueuedTasks", Integer.toString(maxQueuedTasks));
        properties.setProperty("spawnPreloadRadius", Integer.toString(spawnPreloadRadius));

        try {
            Files.createDirectories(configPath.getParent());
            try (Writer writer = Files.newBufferedWriter(configPath)) {
                properties.store(writer, "Chunkify configuration");
            }
        } catch (IOException exception) {
            Chunkify.LOGGER.warn("Could not write configuration to {}.", configPath, exception);
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    private static int parseInt(Properties properties, String key, int fallback) {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }

        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            Chunkify.LOGGER.warn("Invalid integer for '{}': {}. Using {}.", key, value, fallback);
            return fallback;
        }
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
