# Chunkify development research

This document records source-level research for the first real optimization pass. It is not a claim that Chunkify is faster.

## Current verified state

- Target: Minecraft 26.4 and newer, Fabric, Java 25.
- The GitHub Actions build for the current main commit passed.
- The current background preparation executor is infrastructure only. It is not connected to Minecraft's world or chunk pipeline, so its configuration does not currently improve performance.
- A single new-world test with seed `1` previously measured 4 seconds on vanilla and 6 seconds with Chunkify. This is a regression to investigate, not evidence of an optimization.

## External implementation research

### C2ME

C2ME is a mature Fabric project whose stated focus is chunk generation, chunk loading, and chunk I/O through concurrent execution. Its upstream repository has a dedicated `dev/26.4.0` branch, and its 26.4 build workflow shows successful builds for the 26.4 release.

References:

- Repository: https://github.com/RelativityMC/C2ME-fabric
- 26.4 branch: https://github.com/RelativityMC/C2ME-fabric/tree/dev/26.4.0
- 26.4 build workflow: https://github.com/RelativityMC/C2ME-fabric/actions/workflows/build.yml

The inspected 26.4 branch uses a centralized prioritized scheduler rather than simply submitting arbitrary Minecraft work to a generic thread pool:

- `GlobalExecutors` creates a prioritized scheduler and a separate asynchronous scheduler.
- The chunk-loading manager receives a scheduling manager.
- Chunk-level changes feed priority updates into that manager.
- The server chunk manager consolidates level updates during its update pass.

Relevant upstream source files:

- `c2me-base/.../common/GlobalExecutors.java`
- `c2me-base/.../mixin/scheduler/MixinServerChunkManager.java`
- `c2me-base/.../mixin/scheduler/MixinThreadedAnvilChunkStorage.java`

This is useful architectural evidence, but it is not safe to copy directly into Chunkify. The upstream branch uses Yarn-style class/package names and a scheduler library; Chunkify currently builds against Minecraft's unobfuscated names and does not include that scheduler. A direct copy would not compile and could introduce unsafe thread access.

### Minecraft source inspection

Fabric's source-browser project, mcsrc.dev, downloads the official game jar and decompiles it locally in the browser. It supports version comparison and reference navigation. This is the appropriate way to verify exact 26.4 method signatures before writing a Mixin.

- Source browser: https://mcsrc.dev

## Implementation constraints

1. Do not move world mutations, registry mutations, chunk status transitions, or thread-affine operations to a worker pool without proving their thread-safety.
2. Do not add a generic executor and call it a world-generation optimization. The executor must be connected to a real, independently executable task in the vanilla pipeline.
3. Prefer a narrow scheduler or repeated-work optimization with a clear fallback over a broad rewrite of chunk generation.
4. Verify exact 26.4 class names, descriptors, injection points, and lifecycle before adding a Mixin.
5. Preserve vanilla world data and generation behavior. If a change is slower, unstable, or changes generated content unexpectedly, revert it.
6. Do not claim a speedup until the user has tested the resulting jar in the same new-world seed-1 scenario.

## Next engineering target

Trace the 26.4 single-player world-open path into initial spawn chunk preparation, then identify the exact chunk task scheduler and its priority/update behavior. The first implementation should be one narrow optimization in that path, not a speculative parallelization of world initialization.
