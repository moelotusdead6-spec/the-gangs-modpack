# GoldClaim 1.0.96: Your skin, your spotlight

New Discord Hall of Fame embeds show players' Minecraft skins through Minotar.
The old provider used UUIDs but returned Steve for some players with custom
skins. The new URLs still use UUIDs, never player names. Minotar returns a
default head if a skin is unavailable; missing or invalid UUIDs request the
Steve avatar directly. Already-posted embeds are unchanged.

This is a server-only update. `gangs-minotar-restart-1.0.96.jar` has SHA-256
`f30aac986de02f6cb26a5b4c905cefe8fdeea79665987b1070e7deeb2ee3e396`.
It verifies the installed GoldClaim 1.0.95 and the Fabric launcher, backs up
and replaces the mod under the world lock, then starts Fabric without
replaying older launchers. It does not change loot, cooldowns, or server
configuration.

All 119 GoldClaim unit tests passed, including 7 Hall of Fame tests. The
packaged launcher refused a wrong predecessor hash and a locked world,
and passed backup, replacement, and replay checks.

To roll back after installation, while the server is stopped, remove
`mods/goldclaim-1.0.96.jar`, restore `mods/goldclaim-1.0.95.jar` from
`backups/goldclaim-minotar-1.0.96/originals/mods/`, and select
`gangs-first-kill-restart-1.0.95.jar` for the next start. Before installation,
restoring the startup selection is enough.
