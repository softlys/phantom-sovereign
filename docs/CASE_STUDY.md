# Phantom Sovereign

**Three-stage boss fight** · Independent portfolio project · [Repository](https://github.com/softlys/phantom-sovereign)

A three-stage ritual boss with recovery windows, spectral reinforcements and a final curse.

![Asset preview](../art/items.gif)

*Preview of the mod artwork. A gameplay capture is still pending.*

## Role and design

Project scope covers gameplay design, server-side implementation, resource production and regression testing. This is a personal project with no employment or production deployment claim.

During the last phase a chime and message warn of the soul mark two seconds before impact. Raise a shield, move outside ten blocks or break sight. The curse resolves only after its warning was scheduled.

## Engineering decision

Unannounced area control could feel unavoidable. A game-time deadline separates the warning from the impact. Administrative removal with the kill damage type bypasses resurrection, and the ritual rejects Peaceful worlds.

The implementation targets Minecraft Java 1.20.1 with Java 17, Forge 47.4.20, Gradle 8.8 and the GameTest framework. See [the implementation and tests](../src/main/java/dev/softlys/phantom_sovereign/PhantomSovereign.java) for the exact rules.

## Evidence

The Forge GameTest server passed all three required tests. See [QA_REPORT.md](../QA_REPORT.md) for what was checked, and [the audit](AUDIT.md) for constraints and follow-up work.
