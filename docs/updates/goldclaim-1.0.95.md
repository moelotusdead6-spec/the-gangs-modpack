# GoldClaim 1.0.95: First kills cut through the cooldown

**FIRST KILL** announcements now reach the Discord send queue even when a
player has already had a Hall of Fame post in the last minute. A first kill
doesn't start or extend that cooldown. Repeat boss kills, neon finds, and
rare pulls still share the existing limit. Kill history and loot are unchanged.

This is a server-only update. The `gangs-first-kill-restart-1.0.95.jar`
launcher (SHA-256 `51d4909231f00fbe7296c753fed0987c0eaa9179629623885f5a03bdfe53c8c7`)
requires the installed, checksum-pinned GoldClaim 1.0.94 release.
On the next restart it backs up and replaces that jar, then starts Fabric
without replaying the previous launcher. It does not change server config.

To roll back while the server is stopped, remove `mods/goldclaim-1.0.95.jar`,
restore `mods/goldclaim-1.0.94.jar` from the `originals` folder under
`backups/goldclaim-first-kill-1.0.95`, and select
`gangs-rares-hall-of-fame-restart-1.0.94.jar` for the next start.
