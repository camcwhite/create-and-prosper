# Create and Prosper

A Minecraft 1.21.1 / NeoForge modpack built around Create, and the custom mods made for it.

| Path | What it is | License |
|---|---|---|
| `mods/create-minting` | Player-made currency on a Create production line, forked from [Minting](https://github.com/brooke-ec/minting) | MIT |
| `mods/planetary-expansion` | Planets and ship machines for Create: Cosmonautics, using Split the Atom and TFMG, forked from [Planetary Expansion](https://github.com/Antme08s/planetary_expansion) | GPL-3.0-or-later |
| `pack` | Mod list, configs and other pack data | |
| `docs/specs` | Design specs for each mod | |

Each directory in `mods/` builds independently and keeps its own license, version and changelog. Don't copy code between
mods with different licenses. Releases are tagged per mod, for example `create-minting/v1.1.0`.

## Building

Needs a Java 21 JDK:

```sh
cd mods/create-minting
export JAVA_HOME=~/.jdks/temurin-21   # wherever your JDK 21 is
./gradlew build                # jar ends up in build/libs
./gradlew runGameTestServer    # in-game tests
./gradlew runClient            # play with the mod
```

TFMG Community Edition isn't on a maven. To develop and test with it, put its jar in `mods/create-minting/libs`, which git
ignores. Without it, the tests use stand-in items for steel.

## Working on several mods at once

Give every person or agent their own worktree. Sharing one checkout means sharing its branch and staging area.

```sh
git worktree add .worktrees/<task> -b <mod>/<task>
git worktree remove .worktrees/<task>   # once merged
```

Stay inside your own `mods/<name>` directory and changes will merge cleanly.

## Pulling in upstream changes

Forks are imported with `git subtree`, so their history is kept:

```sh
git subtree pull --prefix=mods/create-minting https://github.com/brooke-ec/minting main
git subtree pull --prefix=mods/planetary-expansion https://github.com/Antme08s/planetary_expansion cosmonautics-26.12
```
