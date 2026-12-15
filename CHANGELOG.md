# Changelog

All notable changes to Chunkify are documented here.

## Unreleased

### Planned
- Added a design document for startup-time world preloading. This records the proposed safe preparation and reuse architecture; it does not represent an implemented feature.

### Changed
- Set the default spawn preload radius to 0 (disabled). Eagerly requesting extra FULL chunks during initial spawn setup can add world-generation work to startup rather than reduce time to play.
- Documented Minecraft 26.4+ as the supported target. Older 26.x targets are not supported.

### Notes
- Existing configuration files retain their explicitly stored `spawnPreloadRadius` value. Set it to `0` in `config/chunkify.properties` to disable spawn preloading.
- This is a conservative default/configuration change, not a demonstrated end-to-end world-loading speedup.
