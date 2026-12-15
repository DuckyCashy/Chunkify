# Startup World Preloading

## Status

**Design proposal — not implemented yet.**

This document records the intended direction for startup-time world preparation. It does not claim that Chunkify currently preloads a world, retains an integrated server, or reduces time-to-play.

## Goal

Begin safe, reusable preparation while Minecraft is starting and the title screen is visible, so selecting a singleplayer world can require less repeated initialization.

The initial target is Minecraft 26.4. Later Minecraft versions may be added only when their official Fabric toolchain and APIs are available.

## Proposed user experience

1. Minecraft starts and Chunkify initializes.
2. While the title screen is open, Chunkify identifies the most recently played singleplayer world.
3. Chunkify performs only preparation that is safe before that world is opened.
4. If the player selects that same world, compatible prepared resources may be reused.
5. If the player selects another world, the stale preparation is cancelled or discarded and the selected world follows the normal vanilla load path.

The feature must never open the same save concurrently or bypass vanilla world validation.

## Preparation phases

### Phase A: Safe startup preparation

Investigate and, where APIs permit, prepare resources that are independent of a live world instance:

- Resolve the last-played world's save directory and metadata.
- Validate that the save still exists and is eligible for normal loading.
- Identify datapack/resource inputs that can be read without acquiring a conflicting save lock.
- Prepare immutable parsing or lookup data only where vanilla permits safe reuse.
- Keep all work bounded and cancellable.

No world tick, chunk mutation, player data mutation, or save write is allowed in this phase.

### Phase B: World-specific preparation

After the player selects a world, compare the selected save identity and relevant inputs with the prepared state.

Potentially reusable work must be validated against the selected world's current datapacks, registry inputs, world settings, and resource-pack state. Any mismatch invalidates the cached preparation and falls back to vanilla initialization.

### Phase C: Integrated server handoff

Only investigate this after the first two phases are correct.

Do not start a hidden integrated server merely to make the title screen appear faster. Do not create two server instances for one save. Do not retain live world objects across an incompatible resource reload. The integrated server must own the save lock and all mutable world state exactly as vanilla expects.

If a safe handoff cannot be demonstrated from the 26.4 implementation, this phase must remain disabled.

## Cancellation and invalidation

Discard prepared state when:

- The player chooses a different world.
- The last-played save is deleted, moved, or becomes unavailable.
- Datapacks, resource packs, or world settings no longer match.
- Minecraft begins shutting down.
- Preparation fails or exceeds configured resource limits.

Cancellation must not interrupt or corrupt vanilla save operations.

## Resource limits

The eventual implementation should have conservative limits for:

- Worker threads.
- Queued tasks.
- Retained memory.
- Time spent preparing while the title screen is idle.

Prepared data must be released when it is no longer useful. The feature must not starve rendering, input, audio, or other game startup work.

## Initial implementation order

1. Trace Minecraft 26.4's client startup, title-screen, last-played-world selection, datapack preparation, and integrated-server creation paths.
2. Identify which preparation stages are immutable, thread-safe, and reusable.
3. Implement one bounded, cancellable preparation stage with a clear invalidation key.
4. Reuse that result on normal world selection, with vanilla fallback on any mismatch.
5. Add targeted tests for cancellation, save changes, datapack changes, and failed preparation.
6. Verify with the official 26.4 Fabric Loom/Gradle build and real singleplayer launch tests.

## Explicit non-goals

- No benchmark or profiling UI.
- No gameplay content or unrelated GUI.
- No background world ticking.
- No concurrent access to a world save.
- No speculative chunk generation before the selected world is known.
- No bypassing datapack, registry, or world validation.
- No weakening save durability or compatibility for speed.

## Verification requirements

The feature is not considered implemented until:

- The 26.4 build succeeds.
- The same save opens normally with preloading enabled and disabled.
- Selecting another world safely discards the previous preparation.
- Changing datapacks or resource packs invalidates incompatible cached state.
- Cancelling startup or shutting down during preparation leaves the save untouched.
- World contents and save compatibility remain unchanged.
