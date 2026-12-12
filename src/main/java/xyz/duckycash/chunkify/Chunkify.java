package xyz.duckycash.chunkify;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.duckycash.chunkify.config.ChunkifyConfig;

public final class Chunkify implements ModInitializer {
    public static final String MOD_ID = "chunkify";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ChunkifyConfig config;

    @Override
    public void onInitialize() {
        config = ChunkifyConfig.load();

        LOGGER.info("Chunkify {} initialized for Minecraft {}.",
                BuildInfo.MOD_VERSION,
                BuildInfo.MINECRAFT_VERSION);
        LOGGER.info("Background preparation is {}. Worker limit: {}.",
                config.backgroundPreparationEnabled() ? "enabled" : "disabled",
                config.maxBackgroundThreads());
    }

    public static ChunkifyConfig config() {
        if (config == null) {
            throw new IllegalStateException("Chunkify has not been initialized.");
        }
        return config;
    }

    public static void updateConfig(ChunkifyConfig updatedConfig) {
        config = updatedConfig;
        config.save();
        LOGGER.info("Chunkify configuration saved.");
    }
}
