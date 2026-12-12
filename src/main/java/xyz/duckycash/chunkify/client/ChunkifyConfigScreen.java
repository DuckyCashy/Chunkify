package xyz.duckycash.chunkify.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import xyz.duckycash.chunkify.Chunkify;
import xyz.duckycash.chunkify.config.ChunkifyConfig;

@Environment(EnvType.CLIENT)
public final class ChunkifyConfigScreen extends Screen {
    private final Screen parent;

    private boolean backgroundPreparationEnabled;
    private int maxBackgroundThreads;
    private int maxQueuedTasks;

    public ChunkifyConfigScreen(Screen parent) {
        super(Component.literal("Chunkify Settings"));
        this.parent = parent;

        ChunkifyConfig config = Chunkify.config();
        this.backgroundPreparationEnabled = config.backgroundPreparationEnabled();
        this.maxBackgroundThreads = config.maxBackgroundThreads();
        this.maxQueuedTasks = config.maxQueuedTasks();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int firstY = this.height / 2 - 54;

        this.addRenderableWidget(Button.builder(
                backgroundLabel(),
                button -> {
                    backgroundPreparationEnabled = !backgroundPreparationEnabled;
                    button.setMessage(backgroundLabel());
                }
        ).bounds(centerX - 110, firstY, 220, 20).build());

        this.addRenderableWidget(Button.builder(
                threadsLabel(),
                button -> {
                    int maximum = Math.max(1, Math.min(8, Runtime.getRuntime().availableProcessors()));
                    maxBackgroundThreads = maxBackgroundThreads >= maximum ? 1 : maxBackgroundThreads + 1;
                    button.setMessage(threadsLabel());
                }
        ).bounds(centerX - 110, firstY + 26, 220, 20).build());

        this.addRenderableWidget(Button.builder(
                queueLabel(),
                button -> {
                    maxQueuedTasks = switch (maxQueuedTasks) {
                        case 128 -> 256;
                        case 256 -> 512;
                        case 512 -> 1024;
                        case 1024 -> 2048;
                        case 2048 -> 4096;
                        default -> 128;
                    };
                    button.setMessage(queueLabel());
                }
        ).bounds(centerX - 110, firstY + 52, 220, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Save"),
                button -> {
                    Chunkify.updateConfig(new ChunkifyConfig(
                            backgroundPreparationEnabled,
                            maxBackgroundThreads,
                            maxQueuedTasks
                    ));
                    this.minecraft.setScreenAndShow(parent);
                }
        ).bounds(centerX - 110, firstY + 88, 105, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Cancel"),
                button -> this.minecraft.setScreenAndShow(parent)
        ).bounds(centerX + 5, firstY + 88, 105, 20).build());
    }

    private Component backgroundLabel() {
        return Component.literal("Background preparation: "
                + (backgroundPreparationEnabled ? "ON" : "OFF"));
    }

    private Component threadsLabel() {
        return Component.literal("Maximum worker threads: " + maxBackgroundThreads);
    }

    private Component queueLabel() {
        return Component.literal("Maximum queued tasks: " + maxQueuedTasks);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(parent);
    }
}
