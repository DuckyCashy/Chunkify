package xyz.duckycash.chunkify.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.duckycash.chunkify.Chunkify;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "setInitialSpawn", at = @At("TAIL"))
    private static void chunkify$preloadSpawnChunks(
            ServerLevel level,
            ServerLevelData levelData,
            boolean spawnBonusChest,
            boolean isDebug,
            LevelLoadListener listener,
            CallbackInfo callbackInfo
    ) {
        int radius = Chunkify.config().spawnPreloadRadius();
        if (radius <= 0) {
            return;
        }

        BlockPos spawnPosition = level.getRespawnData().pos();
        ChunkPos spawnChunk = new ChunkPos(spawnPosition.getX() >> 4, spawnPosition.getZ() >> 4);
        List<CompletableFuture<?>> pendingChunks = new ArrayList<>();

        for (int offsetX = -radius; offsetX <= radius; offsetX++) {
            for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                int chunkX = spawnChunk.x() + offsetX;
                int chunkZ = spawnChunk.z() + offsetZ;
                pendingChunks.add(level.getChunkSource().getChunkFuture(
                        chunkX,
                        chunkZ,
                        ChunkStatus.FULL,
                        true
                ));
            }
        }

        int requestedChunks = pendingChunks.size();
        CompletableFuture.allOf(pendingChunks.toArray(CompletableFuture[]::new))
                .whenComplete((ignored, failure) -> {
                    if (failure == null) {
                        Chunkify.LOGGER.info(
                                "Spawn preloading completed: {} chunks around {}, {}.",
                                requestedChunks,
                                spawnChunk.x(),
                                spawnChunk.z()
                        );
                    } else {
                        Chunkify.LOGGER.warn(
                                "Spawn preloading did not complete cleanly around {}, {}.",
                                spawnChunk.x(),
                                spawnChunk.z(),
                                failure
                        );
                    }
                });

        Chunkify.LOGGER.info(
                "Queued {} spawn chunks (radius {}).",
                requestedChunks,
                radius
        );
    }
}
