# GoldClaim 1.0.92: Hall of Fame

GoldClaim can now post Discord embeds for large plushies, rare artifacts, and
Skymeteor, Tree, or Vine swords. It announces successful claims, event kit
grants, vanilla `/give`, and loot dropped by a Mimic on a player-credited kill.
Manual gives never count toward the championship. Test championship drops and
pulls in GoldClaim testing worlds do not post.

Only one pull per player per minute can post, across all sources. When one
grant includes multiple eligible items, large plushies take priority over rare
artifacts, then swords. Completed real sessions post the top three using the
in-game ranking; the designated final also crowns the winner if anyone scored.
These are event-wide announcements, independent of player pull cooldowns.
Discord delivery is best-effort: a full queue or failed request never holds up
loot or scoring and is not retried. Avatar images use Minotar with the player's
Minecraft UUID, not their username. Minotar serves a default head when a skin
is unavailable; embeds with a missing or invalid UUID request the default head directly.

## 1.0.93 boot fix

The 1.0.92 launcher installed correctly, but Fabric then refused to start: its
Mimic hook used `@Redirect` on the `LootTable.generateLoot` call in
`LivingEntity.dropLoot`, which `gangsdragonloot` already redirects. GoldClaim
1.0.93 hooks `LootTable.generateLoot` itself instead. It wraps the drop
consumer and announces after the table returns, so it stacks with Dragon Loot
and other mods. Mimic drops are unchanged.

`gangs-hall-of-fame-fix-restart-1.0.93.jar` requires the applied 1.0.92
journal, the new Mimic loot hash and `mimicChance` 0.25. It then swaps
GoldClaim 1.0.92 for 1.0.93, keeping a backup in
`backups/goldclaim-hall-of-fame-1.0.93`. A production boot with Artifacts and
`gangsdragonloot-1.0.0.jar` reached `Done`, and killing a Mimic and an Ender
Dragon logged no errors.

## Setup and preview

On the dedicated server, put the Discord webhook URL on **line 1** of
`config/goldclaim-hall-of-fame-webhook.txt`, replacing
`PASTE_DISCORD_WEBHOOK_URL_HERE`. If the file is absent, GoldClaim creates it
with that placeholder on startup. The server loads it at startup and rereads
it for an explicit preview. Keep the real file out of Git, Packwiz and logs.

From the console or the owner account only, run `/halloffame test`. It sends
one preview message with all five sample embeds, without granting rewards or
changing standings. Confirm the thumbnails, medal order, points and large
winner avatar in Discord, then check that a real manual give announces the
pull without changing `/event leaderboard`. Verify a second eligible pull for
that player within a minute is suppressed and a test-scope drop never posts.

## Restart

`gangs-hall-of-fame-restart-1.0.92.jar` requires the already-applied GoldClaim
1.0.91 championship journal. With the world locked, it preflights the current
server files, installs GoldClaim 1.0.92, replaces the checksum-pinned Mimic
loot table (1 in 200 large bonus), and changes only Artifacts' campsite
`mimicChance` to `0.25`. It verifies the resulting loot checksum and chance
before handing off to Fabric. The guaranteed regular plushie and the 10:1
weights are unchanged. The previous mod and rebalance files are backed up
under `backups/goldclaim-hall-of-fame-1.0.92/`.

The old Artifacts launcher rejects the new loot checksum. Do not upload the
loot file separately or replay the old launcher after this upgrade.
