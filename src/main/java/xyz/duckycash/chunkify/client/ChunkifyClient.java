package xyz.duckycash.chunkify.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import xyz.duckycash.chunkify.Chunkify;
import xyz.duckycash.chunkify.concurrent.BackgroundPreparationExecutor;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public final class ChunkifyClient implements ClientModInitializer {
    private BackgroundPreparationExecutor preparationExecutor;

    @Override
    public void onInitializeClient() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            if (!Chunkify.config().backgroundPreparationEnabled()) {
                Chunkify.LOGGER.info("Startup world cache warming is disabled.");
                return;
            }

            preparationExecutor = new BackgroundPreparationExecutor(
                    Chunkify.config().maxBackgroundThreads(),
                    Chunkify.config().maxQueuedTasks()
            );
            StartupWorldPreloader.begin(preparationExecutor);
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (preparationExecutor != null) {
                preparationExecutor.shutdown();
                preparationExecutor = null;
            }
        });
    }
}
