# Development

## Target platform

- Minecraft Java Edition 26.4 and newer
- Fabric Loader
- Java 25
- Fabric Loom 1.19
- Gradle 9.8.0

Chunkify intentionally does not target Minecraft 26.1, 26.2, or 26.3.

## Build

Open the repository as a Gradle project in an IDE configured to use JDK 25 and Gradle 9.8.0, or run:

```powershell
gradle build
```

The build workflow also runs on pushes and pull requests.

## Threading rules

Minecraft world state is thread-affine unless the relevant API explicitly documents otherwise. The background preparation executor is bounded and is only for independent preparation tasks.

Never use it to mutate:
- Level or chunk state
- Registries
- Server lifecycle state
- Chunk ticket or status state
- Saved world data

A task must produce an isolated result that can be handed back to the owning Minecraft thread for application.

## Implementation policy

Every optimization must have:
1. A specific hot path or redundant operation it addresses.
2. A clear thread-ownership and lifecycle model.
3. A safe fallback or disable switch where appropriate.
4. A correctness review for world data and mod compatibility.
5. A build and runtime verification record before being called complete.

No performance claim should be made without measurements from representative workloads. Benchmark tooling is not part of the mod.
