## Startup World Preloading

When Minecraft reaches its startup lifecycle hook (while the splash screen is still displayed), Chunkify uses its bounded background executor to warm the operating system's file cache with up to **64 MiB** of recently modified region data from the singleplayer save containing the newest region-file activity.

This is a real read-only disk prefetch, not a hidden server or fake loading screen. It does not open a save session, parse or mutate chunks, write world data, or retain a duplicate copy of the world in Java memory. Vanilla still performs normal world validation and loading when you select a world. The warmed file pages may reduce later disk reads, but the speedup depends on the storage device, operating-system cache pressure, and which save you open; it is not guaranteed.

The task runs off the client thread and is bounded to 64 MiB per launch. It is enabled when **Background preparation** is enabled in Chunkify's settings. Disable that setting to turn it off. See [Startup World Preloading](docs/STARTUP_WORLD_PRELOADING.md) for implementation details and limitations.
