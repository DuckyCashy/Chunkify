# Changelog

All notable changes to Chunkify are documented here.

## Unreleased

### Engineering notes
- Expanded the 26.4 world creation and datapack-loading trace with exact mapped entry-point signatures and executor boundaries. No speculative pipeline mixin was added without bytecode-level dependency evidence.

### Changed
- Disabled startup filesystem cache warming by default. It performs additional disk I/O before a world is selected, and no repeatable improvement to the actual world-loading path has been established. Users can still opt in through Background preparation.

### Added
- Added startup-time region cache warming. While the Minecraft splash screen is displayed, Chunkify selects the singleplayer save with the newest region-file activity and performs a bounded, read-only prefetch of up to 64 MiB on its background executor.
- Registered a client lifecycle initializer for startup preparation.

### Changed
- Clarified that startup preparation warms the operating system's file cache; it does not create a hidden integrated server or claim to reuse parsed Minecraft chunk objects.
- Set the default spawn preload radius to 0 (disabled). Eagerly requesting extra FULL chunks during initial spawn setup can add world-generation work to startup rather than reduce time to play.
- Documented Minecraft 26.4+ as the supported target. Older 26.x targets are not supported.

### Notes
- Startup region cache warming follows the existing **Background preparation** setting and is limited to 64 MiB per launch.
- Existing configuration files retain their explicitly stored `spawnPreloadRadius` value. Set it to `0` in `config/chunkify.properties` to disable spawn preloading.
- Disk-cache warming may reduce subsequent disk reads, but actual time-to-world improvement must be measured on real systems. No performance claim is made before runtime testing.
