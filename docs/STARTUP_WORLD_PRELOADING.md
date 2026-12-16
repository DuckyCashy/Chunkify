# Startup World Preloading

## Status

**Implemented: bounded region-file cache warming.** Reuse of parsed Minecraft world/chunk objects is not implemented.

## What runs during startup

Chunkify registers `ClientLifecycleEvents.CLIENT_STARTED`. Fabric documents this event as occurring when Minecraft is about to tick for the first time, while the splash screen is displayed.

This feature is **disabled by default**. If **Background preparation** is explicitly enabled, Chunkify creates its bounded background executor and starts a read-only scan of the singleplayer `saves` directory.

The worker:

1. Inspects each save's `region` directory without acquiring a Minecraft save session.
2. Selects the save whose region directory contains the most recently modified `.mca` file.
3. Reads the newest region files first, with a hard aggregate limit of **64 MiB per launch**.
4. Discards the read buffer after each operation. The operating system may retain the file pages in its filesystem cache for the subsequent vanilla world load.

## Safety boundaries

- Files are opened read-only.
- No `LevelStorage` access session or save lock is acquired.
- No chunk NBT is parsed, changed, generated, or saved.
- No integrated server is started.
- No Java-side duplicate copy of region data is retained.
- Work runs on Chunkify's bounded, low-priority background executor, not the render/client thread.
- If no save or region files exist, the task exits without changing anything.
- An I/O failure for one region file is logged at debug level and does not stop attempts on other files.

Vanilla remains responsible for save validation, datapacks, registries, chunk deserialization, and integrated-server startup.

## Configuration

The feature follows the existing **Background preparation** toggle. Turn that setting off to disable the startup task. The worker count and queue limit continue to use the existing bounded executor settings.

## Limitations

This is filesystem cache warming, not full world preloading. It does not guarantee that Minecraft will reuse parsed chunk data, and it may provide little or no improvement when:

- The operating system evicts the prefetched pages before the world is selected.
- The player opens a different save.
- The storage device is already fast or the relevant files are already cached.
- Startup I/O competes with other work.

The 64 MiB cap intentionally limits extra disk traffic. Increasing it without testing could make startup slower, especially on HDDs.

## Next engineering stage

## 26.4 world creation and loading pipeline trace

The 26.4 mappings identify the integrated-server entry points in `net.minecraft.server.integrated.IntegratedServerLoader`:

- `createFreshLevel(...)` constructs a new save through the save-loading path.
- `loadWorldStem(...)` and `load(...)` build the world stem for an existing save.
- `recreateWorldData(...)` handles the world-settings recreation path.

`net.minecraft.server.DataPackContents.loadResources(...)` accepts separate background and main-thread executors. Its mapped implementation first obtains the `ReloadableRegistries.LoadResult`, then continues with server resource preparation and data-pack listeners. This means vanilla already has a staged asynchronous resource-loading pipeline; simply moving the whole operation to another executor would be unsafe and would duplicate existing concurrency.

The next implementation target is therefore the registry/resource stage inside `DataPackContents.loadResources`, not save-file reads. Before changing it, the exact 26.4 Loom-remapped bytecode and method descriptors must be inspected so a mixin can preserve the background/apply executor split and error propagation. The current repository does not yet contain that pipeline optimization.

Chunkify must not introduce concurrent save access, reorder dependent registry/tag application, or bypass vanilla validation.

## Verification status

- Source implementation committed to the repository.
- Official Fabric 26.4 client lifecycle hook confirmed in Fabric API documentation.
- Gradle build and in-game singleplayer tests still need to pass before this feature is considered release-ready.
