# Beyond the Overworld (final version)

One Paper plugin that replaces both **ScriptedSMP** and **Flower Dimension**.
Remove the old jars from `/plugins` before installing it.

## Build

    cd beyond
    gradle build        # needs JDK 21; jar ends up in build/libs/beyond-the-overworld-final-version.jar

Pushing to `main` also builds it on GitHub (workflow `beyond-the-overworld`, jar on the `buildlog-beyond` branch and as a run artifact).

## Flower Dimension

Delete the old `flower_dimension` world folder once, so the new terrain generates everywhere.

- **Flower Fields**: the original moss and flower look, now with rolling plains-style hills.
- **Cherry Blossom Forest**: forest-style groves and glades, grass in patches, petals gathered in drifts and around trunks, small ponds, flowers only in small clumps.
- **Withered Wastes**: dead land with pale ground, sparse dead trees and almost no plants, lava pools at the surface, no black blocks.
- Real vanilla biomes per zone (flower forest / cherry grove / pale garden) for correct colours and sky.
- Normal difficulty with mob spawning off: hunger and saturation drain normally and PvP works.

Commands: `/fd`, `/fd back`, `/findflower`, `/findcherry`, `/findwithered` (find commands are op by default, permission `beyond.flower.find`).

## SMP tools

`/smp immortality | keepinv | durability | pot | nick | skin | null | horn | manhunt | spleef`

- **Spleef**: platform radius is `spleef.radius` in `config.yml` (default 20, a 41 x 41 platform), dripstone floor scales with it.
- **Manhunt** (teleport = true): nobody spawns next to the structure. Speedrunners start 100 to 125 blocks away, hunters `hunter-extra-distance` (default 90) blocks farther out on the opposite side.
- Settings from the old ScriptedSMP config (immortal, keepinv, nicks, skins) are imported automatically on first start.
