# Sover Optimizer (Minecraft 1.21.11, Fabric)

Client-side Fabric mod by Djer_:

- **Nametags**: FIXED / DISTANCE / COMBINED scale, hide beyond a distance
- **Item Scale**: scale dropped items in the world (general + distance factor)
- **Sorting**: Sort / Merge / Save / Load buttons on inventory and chest-like screens
- **Mouse tweaks**: wheel over a stack in a chest moves one item to/from your inventory
- **HUDs**: Inventory, Equipment (durability), Totem count, Totem-pop tracker, Ping / FPS
- **Hitboxes**: configurable entity hitbox outlines (first-person)
- **Config UI**: tabbed Mod Menu screen + drag-and-drop HUD editor

Config files: `config/sover_optimizer.json`, `config/sover_optimizer_kits.json`

## Build
Needs **JDK 21** and **Gradle 9.2+** (Loom 1.14 does not work with Gradle 8).

```bash
gradle wrapper --gradle-version 9.2.0   # only if you have no wrapper yet
./gradlew build                          # jar: build/libs/sover-optimizer-1.2.1.jar
./gradlew runClient
```

Or push to GitHub: `.github/workflows/build.yml` builds the jar for you (Actions tab, Artifacts).
Put **only** the jar without `-sources` / `-dev` in your `mods` folder, together with Fabric API.

## 1.2.1 fixes
- CI used Gradle 8.14.3 (Loom 1.14 needs 9.2+), so the build could not even start
- compile errors: `popHud.entryTimeMs` did not exist, `PopHud.Entry` constructor was not public
- Sort / Merge used a wrong slot count (sorted the wrong slots in chests, touched the crafting grid in the inventory)
- Save / Load layout lost enchantments, damage and names; it now stores the full item data
- Mouse-tweaks scroll picked up whole stacks and broke bundle scrolling; shift-drag / drag-distribute options were dead and were removed
- Equipment HUD durability text was clipped / overlapping
- Hitbox renderer no longer needs the line pipeline; failures disable it instead of crashing
- Sort buttons are no longer added to the creative inventory
- Config is saved when the game closes
