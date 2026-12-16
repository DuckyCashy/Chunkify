<div align="center">

  <img src="https://github.com/DuckyCashy/Chunkify/blob/main/assets/banner.png" width="100%" alt="Chunkify Banner">

  <br>

  ### Minecraft World Optimization

  [![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)
  [![Minecraft](https://img.shields.io/badge/Minecraft-26.4%2B-green.svg)](https://www.minecraft.net/)
  [![Modrinth](https://img.shields.io/badge/Modrinth-Chunkify-1bd96a?logo=modrinth&logoColor=white)](https://modrinth.com/mod/chunkify)
  [![Status](https://img.shields.io/badge/Status-In%20Development-orange.svg)](#development-status)

</div>

---

**Chunkify** is a Minecraft optimization mod focused on improving the internal systems responsible for **world creation, loading, saving, and chunk management**.

The goal is to reduce unnecessary operations, improve resource utilization, and make world-related processes more efficient without changing vanilla gameplay.

## Supported environment

- Minecraft Java Edition **26.4 and newer**, only when the official Fabric toolchain and APIs are available for that version.
- Fabric Loader.
- Java 25 for the initial 26.4 target.
- GPL-3.0-only.

Minecraft 26.3, 26.2, and 26.1 are not supported.

## Objectives

Chunkify focuses on optimizing existing Minecraft systems rather than introducing new gameplay mechanics.

- **World Creation:** Faster world creation and initialization.
- **World Loading:** Reduced world loading times.
- **Chunk Management:** More efficient chunk loading and unloading.
- **World Saving:** Optimized saving and disk operations.
- **World Switching:** Improved transitions and resource cleanup.
- **Memory Management:** Reduced unnecessary memory allocations.
- **Datapack Processing:** More efficient datapack and registry initialization.

## Startup World Preloading

When Minecraft reaches its client-started lifecycle event, Chunkify starts a bounded background task while the splash screen is displayed. **Background preparation is disabled by default.** If explicitly enabled, it scans singleplayer saves, selects the save with the newest region-file activity, and reads up to **64 MiB** of recent region data to warm the operating system's filesystem cache. This extra disk I/O has no proven benefit yet, so it is opt-in.

This is **read-only filesystem cache warming**, not parsed chunk preloading. It does not open a second save session, start a hidden integrated server, mutate chunks, or write to world data. Vanilla still performs normal world validation and loading when a save is selected. Any reduction in later disk reads depends on the operating system and storage device; a faster load is not guaranteed.

See [Startup World Preloading](docs/STARTUP_WORLD_PRELOADING.md) for implementation details and limitations.

## Optimization Categories

### World Creation

Improvements to the processes involved in creating and initializing worlds.

- World initialization.
- Registry initialization.
- Datapack processing.
- Resource initialization.
- Reduction of redundant operations.

### World Loading

Improvements to how Minecraft loads existing worlds.

- Chunk deserialization.
- Region file reading.
- Chunk loading priorities.
- Main-thread workload reduction.
- Resource initialization.

Spawn chunk preloading is available as an opt-in setting. Its default radius is **0 (disabled)** because eagerly requesting additional FULL chunks can add generation and loading work during startup. It will remain opt-in until its effect on the supported vanilla loading path is demonstrated.

### World Saving

Improvements to world persistence and disk operations.

- Autosave operations.
- Region file writing.
- Modified chunk tracking.
- Disk I/O efficiency.
- World shutdown procedures.

### Chunk Management

Improvements to internal chunk handling.

- Chunk loading and unloading.
- Chunk data management.
- Chunk caching.
- Memory allocation.
- Unnecessary chunk processing.

### World Lifecycle

Improvements to operations performed when entering, leaving, or switching worlds.

- World initialization and cleanup.
- Resource disposal.
- World transitions.
- Memory management.
- Dimension transitions.

### Datapack and Registry Processing

Improvements to data loading and initialization.

- Datapack discovery.
- Datapack parsing.
- Registry initialization.
- Redundant data processing.
- Resource preparation.

## Design Principles

### Vanilla Behavior

Optimizations should preserve existing Minecraft mechanics and expected behavior.

### Efficiency

Avoid unnecessary operations, redundant processing, and inefficient resource usage.

### Compatibility

Maintain compatibility with vanilla worlds and other modifications wherever possible.

### Reliability

World data must remain safe. Performance improvements must never compromise world integrity.

### Minimalism

No unnecessary gameplay additions, content, or features unrelated to world optimization.

## Development Status

Chunkify is currently **in development**.

The optimization categories listed above represent project objectives. Individual optimizations will be implemented and documented as development progresses.

**Not all listed objectives are currently implemented.**

## Contributing

Contributions, bug reports, and suggestions are welcome.

When reporting issues, include:

- Minecraft version.
- Mod loader and version.
- Relevant logs.
- Steps to reproduce the issue.

## Star History

<a href="https://www.star-history.com/?repos=duckycashy%2Fchunkify&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=duckycashy/chunkify&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=duckycashy/chunkify&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=duckycashy/chunkify&type=date&legend=top-left" />
 </picture>
</a>

## License

Chunkify is licensed under the **GNU General Public License v3.0 (GPL-3.0)**.

You are free to use, study, modify, and redistribute the software under the terms of the license.

See [LICENSE](LICENSE) for the full license text.

---

<div align="center">

**Chunkify**

*Improving Minecraft's world systems, one optimization at a time.*

</div>
