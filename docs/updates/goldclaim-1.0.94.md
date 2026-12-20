# Neon hunts and boss defeats in the Hall of Fame

GoldClaim 1.0.94 is server-only. No client update or new resource pack is required.

## RSW neon rotation

- The starting rotation is **Neon Space Visor** and **Neon Maze Ghost**, the
  two signs previously hard-coded in GoldClaim. Each active sign independently
  gets one exact 1-in-1,000 bonus roll as a chest inventory is filled in an RSW
  dimension. Previously, the two bonuses were added to `chests/` loot tables
  in every dimension. Already-generated inventories are not rerolled.
- Oux_y can use `/rotatingrares` to open the paged menu. Click a sign to
  toggle it; when two are active, turn one off before enabling another. Ops
  other than Oux_y cannot open or change the menu. The console can list the
  active signs with `/rotatingrares neons` and toggle a sign with
  `/rotatingrares neons toggle <full-item-id>`.
- Changes are saved to `config/goldclaim/rotating-rares.json` before they
  affect loot. A malformed configuration is logged and not overwritten.
  Gangs Herald posts the new list after each successful change. It also
  celebrates the player who takes a marked neon from chest loot into their
  inventory or onto their cursor. The menu does not require a reload or restart.

## Boss Hall of Fame

The player credited by the fatal damage source gets the announcement. The
first recorded kill per player and boss is marked **FIRST KILL**; later
kills use **BOSS DEFEATED**. The record is stored with the main world, outside
the RSW worlds, so normal restarts and RSW resets do not clear it. The cooldown
can suppress an announcement without discarding the kill record.

| Mod | Bosses covered |
| --- | --- |
| Minecraft / True Ending | Wither, Ender Dragon |
| Bosses of Mass Destruction | Night Lich, Nether Gauntlet, Obsidilith, Void Blossom |
| Alex's Caves | Forsaken, Hullbreaker, Luxtructosaurus, Magnetron, Tremorzilla |
| Alex's Mobs | Void Worm |
| Marium's Soulslike Weaponry | The Decaying King, Monarch of Chaos, Old Champion's Remains, Day Stalker, Night Prowler, Fallen Icon / Harbinger of Moonlight (one encounter), Frost Giant, Returning Knight |
| Spellblades and Such | Archmagus |
| Botania | Guardian of Gaia, Guardian of Gaia II (tracked separately) |
| Brutal Bosses | Registered boss variants, by boss ID, including RSW roaming variants |

Guardian of Gaia reports damage contributors from Botania's own tracked
attackers. For the other encounters, the announcement credits the killer
only; party membership by itself is not evidence of participation.

Neon, boss and existing pull announcements share the same one-post-per-player
per-minute limit. Herald sends them asynchronously without Discord mentions.
`/halloffame test` previews eight embeds, including neon, boss defeat and
first kill. Start an isolated server with `-Dgoldclaim.hallOfFame.testScope=true`
to suppress all webhook sends and keep test kills out of the history; in this
mode the preview reports how many embeds it built without posting them.

## Restart and rollback

`gangs-rares-hall-of-fame-restart-1.0.94.jar` (SHA-256
`bd3501de559e75e5db23c9eb9d725bc8c0de707650084c4d42fa9eaf132348d6`)
preserves campsite loot and configuration, verifies and backs up GoldClaim
1.0.93, then starts the existing Fabric launcher.
It does not touch the rare rotation or the webhook configuration. To roll
back, while the server is stopped, remove `mods/goldclaim-1.0.94.jar`, restore
the 1.0.93 jar from `backups/goldclaim-rares-hall-of-fame-1.0.94/originals/mods/`,
and select `gangs-campsite-restart-1.jar` for the next start.
