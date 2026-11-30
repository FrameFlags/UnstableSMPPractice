# Unstable SMP Practice

Fabric 1.21.1 singleplayer PvP practice mod. Clicking **Singleplayer** opens a Geometry-Dash-style
level select instead of the vanilla world list, and pressing **P** inside a world reopens it.

## What is implemented

- **10 levels** — data-driven waves of LAW soldiers (normal, high-ranked, and a NULL boss):
  1. 1 LAW soldier in law gear
  2. 1 high-ranked LAW soldier
  3. 10 LAW soldiers
  4. 5 high-ranked LAW soldiers
  5. 5 soldiers + 1 commander
  6. 10 soldiers + 2 commanders
  7. 25 soldiers
  8. 20 soldiers + 5 high-ranked
  9. NULL + 10 soldiers
  10. 50 soldiers + 10 high-ranked + NULL leader
- **4 kits** — `law_chunky`, `framefrags`, `weembu`, `theobaldthebird` (enchanted gear, defined in
  `src/main/resources/unstablesmppractice/kits.json`). No custom kit editor yet.
- **Arena** — a breakable stone-brick/cobblestone arena pasted at x/z 10000, y 64 in the current
  world. Normal terrain generates outside it, so you can leave the arena and survive.
- **Mobs** — natural hostile mobs are periodically removed; tagged practice soldiers are skipped,
  and passive mobs are untouched.
- **Win flow** — the server tracks exact soldier UUIDs, stops the timer when all die, and sends a
  victory screen with elapsed time and **Next Level / Retry / Stay / Level Select** buttons.

## Why PrimeBot is not the bot engine

`MinexInd/PrimeBot` is a Node.js **Discord.js community bot** (slash commands, PostgreSQL, web
dashboard). It contains no Minecraft entity, pathfinding, or combat code, so it cannot supply the
practice bots. Soldiers are therefore built from vanilla mob entities with kit-based equipment and
stat modifiers. A separate player-model/skin renderer and smarter AI are later phases.

## Why the online map is not bundled

The Modrinth "UnstableSMP - Law Fight" modpack is **All Rights Reserved** and credits
CarpetPvpMaps as the original map author. This repo does not redistribute that map or its kits.
The arena is generated in code, and kit/level definitions are original data entries that can be
tuned freely. Bring your own licensed map if you want a different arena.

## Build and test

**Only GitHub Actions builds, compiles, and tests this mod.**

- `.github/workflows/build.yml` — Gradle `clean build`, jar check, JUnit XML check.
- `.github/workflows/runtime-test.yml` — `headlesshq/mc-runtime-test@5.0.0` launches Fabric 1.21.1
  with the jar (positive leg) and without it (negative control), then asserts the
  `USP_TEST_RESULT:` marker is present only in the positive leg.

Pins: Minecraft 1.21.1, Yarn `1.21.1+build.3`, Loader 0.16.14, Fabric API 0.102.0+1.21.1,
Loom 1.7.4, Java 21.
