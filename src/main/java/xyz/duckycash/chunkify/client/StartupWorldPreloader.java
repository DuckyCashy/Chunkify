package xyz.duckycash.chunkify.client;

import net.fabricmc.loader.api.FabricLoader;
import xyz.duckycash.chunkify.Chunkify;
import xyz.duckycash.chunkify.concurrent.BackgroundPreparationExecutor;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.nio.file.StandardOpenOption.READ;

/**
 * Warms the operating system's file cache with recent region data while the
 * title screen is displayed. It never opens a Minecraft LevelStorage session,
 * parses NBT, mutates a world, or keeps a second copy of world data in memory.
 */
final class StartupWorldPreloader {
    private static final long MAX_BYTES_PER_STARTUP = 64L * 1024L * 1024L;
    private static final int BUFFER_SIZE = 1024 * 1024;
    private static final AtomicBoolean STARTED = new AtomicBoolean();

    private StartupWorldPreloader() {
    }

    static void begin(BackgroundPreparationExecutor executor) {
        if (!STARTED.compareAndSet(false, true)) {
            return;
        }

        executor.submit((Runnable) () -> {
            try {
                warmMostRecentlyModifiedWorld();
            } catch (Exception exception) {
                Chunkify.LOGGER.warn("Startup world cache warming was skipped.", exception);
            } finally {
                STARTED.set(false);
            }
        });
    }

    private static void warmMostRecentlyModifiedWorld() throws IOException {
        Path savesDirectory = FabricLoader.getInstance().getGameDir().resolve("saves");
        if (!Files.isDirectory(savesDirectory)) {
            Chunkify.LOGGER.debug("No singleplayer saves directory exists yet.");
            return;
        }

        List<WorldCandidate> worlds = new ArrayList<>();
        try (DirectoryStream<Path> directories = Files.newDirectoryStream(savesDirectory)) {
            for (Path worldDirectory : directories) {
                if (!Files.isDirectory(worldDirectory, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }

                Path regionDirectory = worldDirectory.resolve("region");
                if (!Files.isDirectory(regionDirectory, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }

                FileTime newestRegionTime = newestRegionTimestamp(regionDirectory);
                if (newestRegionTime != null) {
                    worlds.add(new WorldCandidate(worldDirectory, regionDirectory, newestRegionTime));
                }
            }
        }

        WorldCandidate selectedWorld = worlds.stream()
                .max(Comparator.comparing(WorldCandidate::newestRegionTime))
                .orElse(null);

        if (selectedWorld == null) {
            Chunkify.LOGGER.debug("No existing region files were found to warm.");
            return;
        }

        List<RegionFile> regionFiles = listRegionFiles(selectedWorld.regionDirectory());
        regionFiles.sort(Comparator.comparing(RegionFile::modified).reversed());

        long warmedBytes = 0L;
        ByteBuffer buffer = ByteBuffer.allocateDirect(BUFFER_SIZE);

        for (RegionFile regionFile : regionFiles) {
            if (warmedBytes >= MAX_BYTES_PER_STARTUP) {
                break;
            }

            long remaining = MAX_BYTES_PER_STARTUP - warmedBytes;
            long fileBytes = Math.min(Files.size(regionFile.path()), remaining);
            if (fileBytes <= 0L) {
                continue;
            }

            try (FileChannel channel = FileChannel.open(regionFile.path(), READ)) {
                long position = 0L;
                while (position < fileBytes) {
                    buffer.clear();
                    buffer.limit((int) Math.min(buffer.capacity(), fileBytes - position));
                    int read = channel.read(buffer, position);
                    if (read <= 0) {
                        break;
                    }
                    position += read;
                }
                warmedBytes += position;
            } catch (IOException exception) {
                Chunkify.LOGGER.debug("Could not warm region file {}.", regionFile.path(), exception);
            }
        }

        Chunkify.LOGGER.info(
                "Startup region cache warming read {} MiB from {} (read-only, {} MiB limit).",
                warmedBytes / (1024L * 1024L),
                selectedWorld.worldDirectory().getFileName(),
                MAX_BYTES_PER_STARTUP / (1024L * 1024L)
        );
    }

    private static FileTime newestRegionTimestamp(Path regionDirectory) throws IOException {
        FileTime newest = null;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(regionDirectory, "*.mca")) {
            for (Path file : files) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }
                FileTime modified = Files.getLastModifiedTime(file, LinkOption.NOFOLLOW_LINKS);
                if (newest == null || modified.compareTo(newest) > 0) {
                    newest = modified;
                }
            }
        }
        return newest;
    }

    private static List<RegionFile> listRegionFiles(Path regionDirectory) throws IOException {
        List<RegionFile> files = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(regionDirectory, "*.mca")) {
            for (Path file : stream) {
                if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    files.add(new RegionFile(
                            file,
                            Files.getLastModifiedTime(file, LinkOption.NOFOLLOW_LINKS)
                    ));
                }
            }
        }
        return files;
    }

    private record WorldCandidate(Path worldDirectory, Path regionDirectory, FileTime newestRegionTime) {
    }

    private record RegionFile(Path path, FileTime modified) {
    }
}
