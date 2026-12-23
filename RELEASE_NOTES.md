# ScriptedSMP 1.6.0

- Practice is now `/smp practice <mode> [easy|hard]`; `/smp practice` shows a clickable menu.
- New modes: crystal, anchor, bow, mlg. Detailed themed maps.
- 10 seconds to arrange your items on a new mode; layouts and records are saved.
- Divebomb glides for you. Stun slam launches you. Every hit says why it did or didn't count.

# ScriptedSMP 1.5.0

- New: `/smp practice bot <stunslam|divebomb|lungerace|lungemace|sword|stunweb|xbowcart|cart> [easy|hard]`, `/smp practice stop` (Fabric only).
- Manhunt: hunters and speedrunners now start 100+ blocks from the structure, on opposite sides.
- Removed `/smp null`.

# ScriptedSMP 1.4.0

- Removed `/smp horn` and `/smp stasis`.
- Fixed: with keepinv on, a held totem was taken away before it could pop.
- `/smp skin` and `/smp nick`: resend world info after the refresh so no rejoin should be needed.

# ScriptedSMP 1.3.0

- `/smp pot`: Fire Resistance is always the normal level (I) for the timer you set. Strength/Speed still use level 1-2.
- Totems work normally (immortality steps aside when a totem is held).
- NEW `/smp manhunt <hunter> <speedrunner> <true|false> [hunter2 [speedrunner2]]`
  - Hunters get a "Speedrunner Tracker" compass (Curse of Vanishing) pointing at the nearest speedrunner, refreshed every 0.5s and re-given on respawn.
  - `true` finds a random village / pillager outpost / ruined portal / desert pyramid within 50k blocks of 0,0 and teleports everyone to a safe dry spot next to it. `false` = no teleport.
  - Ends when all speedrunners die (hunters win) or the Ender Dragon dies (runners win). `/smp manhunt stop` ends it.
- NEW `/smp spleef <player1> <player2> <rounds>`
  - 13x13 snow platform at 0 250 0, dripstone spikes ~30 blocks below, Efficiency V diamond shovels, 3-2-1 countdown with movement/camera lock.
  - "Round Won!" / "Round Lost!" titles with both player heads and the score, "Round 2"... between rounds, platform rebuilt each round.
  - After the match everything is removed (platform, dripstone, shovels) and players return to their old position and gamemode. `/smp spleef stop` cancels.

