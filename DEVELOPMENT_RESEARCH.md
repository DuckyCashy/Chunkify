# Chunkify development research

This document records source-level research for the first real optimization pass. It is not a claim that Chunkify is faster.

## Current verified state

- Target: Minecraft 26.4 and newer, Fabric, Java 25.
- The current background preparation executor is infrastructure only. It is not connected to Minecraft's world or chunk pipeline, so its configuration does not currently improve performance.
- A single new-world test with seed `1` previously measured 4 seconds on vanilla and 6 seconds with Chunkify. This is a regression to investigate, not evidence of an optimization.
- Chunkify must be seed-independent. It must work with every possible 64-bit seed and with custom datapacks and world-generation settings.

## First implementation: spawn-area preloading

Chunkify now requests a configurable square of FULL chunks around the selected world's actual spawn position after vanilla has established the initial spawn. The request uses the world's own `ServerChunkCache` and vanilla `ChunkStatus.FULL` pipeline; it does not create a temporary world, synthesize a seed, or write a separate chunk format.

The radius is configurable from 0 (disabled) through 8. The default radius is 2, which requests a 5x5 area. Requests are asynchronous and are not joined on the server thread. The chunk pipeline owns generation, disk access, lighting, and chunk state transitions.

This is an initial preload implementation, not yet a demonstrated startup optimization. It may overlap with other server initialization work, but it also adds work and could increase total world-open time on some systems. Measure the time until the world is playable and the time until nearby movement is hitch-free before considering it successful.

## External implementation research

### C2ME

C2ME is a mature Fabric project whose stated focus is chunk generation, chunk loading, and chunk I/O through concurrent execution. Its upstream repository has a dedicated `dev/26.4.0` branch.

References:

- Repository: https://github.com/RelativityMC/C2ME-fabric
- 26.4 branch: https://github.com/RelativityMC/C2ME-fabric/tree/dev/26.4.0

The inspected 26.4 branch uses a centralized prioritized scheduler rather than simply submitting arbitrary Minecraft work to a generic thread pool. Its Yarn-style names and scheduler library cannot be copied directly into this unobfuscated-name project.

### Minecraft source references

- Fabric source browser: https://mcsrc.dev
- 26.4 mappings: https://mappings.relativitymc.org/26.4/
- Chunk pipeline architecture reference (26.3; verify differences before relying on it): https://minecraftdocs.dev/systems/world/chunk-generation-pipeline

## Implementation constraints

1. Do not move world mutations, registry mutations, chunk status transitions, or thread-affine operations to a worker pool without proving their thread-safety.
2. Do not add a generic executor and call it a world-generation optimization. The executor must be connected to a real, independently executable task in the vanilla pipeline.
3. Prefer a narrow scheduler or repeated-work optimization with a clear fallback over a broad rewrite of chunk generation.
4. Verify exact 26.4 class names, descriptors, injection points, and lifecycle before adding a Mixin.
5. Preserve vanilla world data and generation behavior. If a change is slower, unstable, or changes generated content unexpectedly, revert it.
6. Do not claim a speedup until the user has tested the resulting jar.

## Next engineering target

Build-verify the spawn preloader against the exact 26.4 APIs, then test whether the queued area overlaps vanilla's existing spawn preparation or simply adds latency. The next optimization must improve the actual generation/scheduling path for every seed, not depend on a seed-specific cache.
