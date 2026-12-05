# ScriptedSMP 1.2.0 (Fabric 1.21.11)

Needs: Fabric Loader 0.18.2+, Fabric API 0.139.4+1.21.11. VexBot is optional but required for `/smp null` and kit horns.

## 1.2.0 changes
- **Skins and nicks update live.** `/smp skin` and `/smp nick` now refresh instantly for everyone, including your own skin, with no rejoin. (Your own client keeps the old skin cached, so you get a quick same-world respawn packet.)
- **Stasis chamber has no surrounding blocks.** `/smp stasis <x y z> true` now only places the 8-deep shaft: trapdoor on top with the pressure plate on it, an empty drop, soul sand at the bottom, and your pearl. No stone bricks, no water, no platform. You arrive at the coordinates next to the shaft.
- **Kit horns put the bots in the "antagonists" team.** Blowing a horn switches on VexBot's team mass-spawn, makes sure the team exists, and spawns the bots straight into it so you can control them. VexBot's errors (like an unknown kit) now show to the horn blower instead of being hidden.

## 1.1.0 fixes
- **Totems now pop with immortality.** Immortality used to cancel the death before vanilla could use the totem. Now a held totem is used first; immortality only takes over when there is no totem (or for damage a totem can't stop, like `/kill` and the void).
- **Death sound is now the Unstable SMP one** ("Wither Released", `entity.wither.spawn`) instead of the wither death scream.
- **`/smp null <amount>`** works again. It runs the real VexBot command `vexbot null portalspawn ~ ~ ~ <amount>` (falls back to the old `nullportalspawn` spelling if your VexBot is older). Amount is 1-500.
- **`/smp horn <player> <horn> <kit>`** now gives the horn directly (no more `give` command that failed), and the `<kit>` argument tab-completes with the exact same kit list as `/vexbot givekit`. Blowing the horn now runs the correct `vexbot team antagonists massspawn 25 <kit>` (it used `mass-spawn`, which doesn't exist), works for non-op holders, and respects the horn cooldown.

## New
- **`/smp stasis <x y z> <true|false>`** gives you a rod named **Stasis** with 1 durability left, so it breaks the moment you use it and teleports you to the coordinates.
  - `false`: no chamber is built. The rod has Mending, so repair/mend it and it works every time.
  - `true`: builds a stasis chamber at those coordinates. 8 deep: trapdoor on top, water, soul sand on the bottom, a pressure plate next to it, and your pearl auto-loaded. Using the rod flips the trapdoor, presses the plate, consumes the pearl and teleports you. After one use run the command again to reload the pearl.
  - You arrive at the exact coordinates you typed, next to the shaft. The build clears a small area for it, and force-loads that chunk so the pearl stays loaded.

## Notes
- Team mass-spawn needs `/vexbot settings advancedspawn true`.
- Stasis teleports do not deal ender pearl fall damage.
