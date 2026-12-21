# Phantom Sovereign

A three-stage ritual boss with recovery windows, spectral reinforcements and a final curse.

[Download the Forge JAR](https://github.com/softlys/phantom-sovereign/releases/download/v1.0.0/phantom_sovereign-1.0.0.jar) · [Java source and tests](src/main/java/dev/softlys/phantom_sovereign/PhantomSovereign.java)

## Play

Use **Minecraft Java 1.20.1**, **Forge 47.4.20** and Java 17. Copy the JAR into the mods directory of your Forge profile. For multiplayer install the same version on the server and clients. Try it in a new test world first.

Use a Wraith Sigil on top of a chiseled stone brick at night during an Overworld full moon. Put four standing soul lanterns three blocks away along each diagonal, at offsets (±3, +1, ±3) relative to the center brick. Support them with solid blocks. Leave at least three empty blocks above the center. Use non-Peaceful difficulty. Test with `/time set 18000`.

The boss uses a wither skeleton body. Its name, powers and health change with each stage. The arena is player-built and is never overwritten. There is no automatic terrain generation.

1. Guardian Wraith (150 HP) knocks opponents back in melee.
2. Mighty Spirit (220 HP) turns invisible for two seconds every ten seconds and calls two short-lived vexes every twenty seconds.
3. Phantom Sovereign (400 HP) leaps toward the target and marks nearby survival players with Slowness III for ten seconds. A raised shield blocks the mark.

Each phase transition pauses combat for ten seconds. Nearby players receive Regeneration II and Absorption II. The final defeat drops a Soulbound Core. Carry it in your off hand for a short Resistance effect while below half health. The ritual consumes the sigil in survival. Move away from other builds and bring a shield.

## Crafting

Use a shapeless recipe on a crafting table. Each line makes one item.

- **Wraith Sigil** — echo shard + bone + gold ingot. Test with `/give @s phantom_sovereign:wraith_sigil`.

## Build and verification

Install JDK 17 and Gradle 8.8. From the repository root run

```sh
gradle build
gradle runGameTestServer
```

The first build downloads Forge and the official mappings. The reobfuscated mod is in `build/libs/phantom_sovereign-1.0.0.jar`. The GameTest server uses the included 5 × 5 fixture. Test cases include `phaseTransitions`, `rejectIncompleteRitual`. They exercise selected rules, not a complete multiplayer playthrough.
