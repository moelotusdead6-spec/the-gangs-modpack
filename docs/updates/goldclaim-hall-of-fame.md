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

## Next GoldClaim update (unreleased)

`/halloffame test` lists the available samples without sending anything.
`/halloffame test <type>` sends just the selected sample, marked `[PREVIEW]`.
Both forms remain restricted to the owner and console. Real championship
starts announce the event and include the first-drop lead time, if set.
Test starts, manual `/give`, and manual `/gangskit event` grants do not
announce. This does not change item delivery or championship scoring.

The combined Herald and Collection Log update is still in development and is
not approved for release or deployment. `/log` and `/collection` take no
arguments and only summon the Collection Log book; right-clicking the book is
the only way to open the log. Without the client mod, right-clicking prints a
chat summary of category progress instead.
Plushie collection credit is recorded only after a successful item pickup or
verified kit/event grant; test previews and the PVP test world do not count.
`/cl` is intentionally omitted. The server-owned snapshot channel (protocol 2)
sends each obtainable entry's name with a server-decided owned flag; the
client never claims ownership. Withheld or unreleased entries are excluded
from the catalog, so they never appear in lists, counts or search. The
unreleased client screen has category browsing, name search over owned and
missing entries (global or within a category), greyed missing entries,
filters, a clear-search control and server-persisted theme selection. Missing
obtainable entries show their real names and item silhouettes; `/cl` is not
registered.

The custom `goldclaim:collection_log` item is a bound key, not data storage.
`/log` and `/collection` summon it without opening any screen; first join
grants it when the player has inventory space. Each copy carries an owner UUID
and instance UUID, with the current instance held server-side. Every summon
rebinds the book to a fresh instance, so all other copies become stale at
once. A carried copy is kept and rebound; otherwise a copy in the player's
ender chest is moved out (leaving its source slot empty); otherwise a new book
is issued. Summoning then deletes every other copy in the player's inventory,
ender chest and cursor, so exactly one usable copy exists. Stale copies are removed
on use, player-inventory ticks, and when a container is opened. Unloaded
containers are never force-loaded: an inaccessible copy remains invalid and is
removed the next time it is reached. Issuing a replacement has a five-second
cooldown; a full inventory is refused with a message. The item follows normal
death/grave handling, and `/log` after respawn can issue a new current copy.

The server and client both register the same item id, so the client pack must
be updated before any server deployment. GoldClaim 1.0.97 and the client jar
are staged locally in pack 1.1.45, but have not been published. Nothing is
approved for release or deployment.

Staged pins (not published):

- `goldclaim-1.0.97.jar`, 558,952 bytes, SHA-256
  `8ae999af89900b56d1deb587f0b926bfa74034d70f587ec433f4b2e51a807ef8`.
- `goldclaimclient-1.0.97.jar`, 179,378 bytes, SHA-256
  `61918a5546cf8ec42f69a3886b55b9772860a2e784f4b4e7981d9afeb395f681`.

`artifacts/gangs-collection-log-restart-1.0.97.jar` (530,576 bytes, SHA-256
`6a0a1807281aa27a235c3e8af133c63d1d8dabf2d897ba3dc9d7a55d69d10158`) is built
by `scripts/hosted/Build-CollectionLogRestart.ps1`. It checks the blood-moon
helper and Fabric launcher hashes. If the Minotar journal
(`backups/goldclaim-minotar-1.0.96/applied`) is missing, it first verifies
`gangs-minotar-restart-1.0.96.jar` and applies that launcher. It never replays
an applied Minotar. Under the world lock it then replaces pinned
`mods/goldclaim-1.0.96.jar` (`11dcad45...91d1`) with 1.0.97, backing up the
original to `backups/goldclaim-collection-log-1.0.97/originals/mods/`, and
starts Fabric. The launcher jar, the helper and the Minotar jar must all be in
the server root. It has not been uploaded or selected.

Rollback, with the server stopped:

1. Delete `mods/goldclaim-1.0.97.jar`.
2. Restore `goldclaim-1.0.96.jar` from
   `backups/goldclaim-collection-log-1.0.97/originals/mods/` into `mods/` and
   check its SHA-256 against `11dcad45...91d1`.
3. Select `gangs-minotar-restart-1.0.96.jar` as `SERVER_JARFILE`. Its applied
   journal makes it verify-only, so it does not reinstall anything.
4. Start the server.

If 1.0.97 was never installed, restoring the previous startup selection is
enough. `config/goldclaim-herald.json` (new 1.0.97 state) is ignored by 1.0.96
and can stay, so log progress returns with a later upgrade. On 1.0.96,
`goldclaim:collection_log` books in inventories are dropped as unknown items;
`/log` re-summons the book after the next upgrade. The client pack (1.1.45)
is expected to need no revert, because Fabric tolerates client-only registry
entries, but this has not been tested.

### Collection credit checks before release

The log follows the server ecosystem rule (Oux, 2026-12-21): any survival
acquisition lights the receiver's slot, and the giver stays lit. Creative
players and the PVP test world never credit. Vouchers light nothing until
redeemed. Operator-only commands (`/give`, `/item`, `/loot`, `execute as`
wrappers, op `/function`) never credit, whether run from the console or by an
op on themselves. Player-level commands (kit claims, mail claims) still
credit, and `/gangskit event` grants credit only through the reward pipeline.
The live smoke test (`GOLDCLAIM_COLLECTION_SMOKE=true`, 23 checks, all passing
on 2026-12-22) proves the rows marked "smoke".

| Route | Result |
| --- | --- |
| Chest click-take, shift-click, hotbar swap (plushie, neon, artifact) | Credited once; repeats do not re-credit or bump counters (smoke) |
| Own-inventory slot clicks | Never credit (smoke) |
| Ground pickup, gift, Inventory Mailbox, Gang Sales delivery (`insertStack`) | Credited (smoke) |
| Trade via chest | Receiver lit, giver stays lit (smoke) |
| Creative or `multiworld:pvp` | Never credit (smoke) |
| Admin `/give` from console, op self-give, `execute as` give | Never credit (smoke) |
| Boss kill in survival | Lights the Bosses entry; creative kills do not (smoke) |
| Boss kills recorded before this release | Backfilled from the Hall of Fame on join, Gaia hard mode included (smoke) |
| Kit and real event rewards | Credited through the reward pipeline; previews do not |
| Mimic loot | Credited on ground pickup |
| Voucher | Credits only on redemption |

Known seams (not faked, accepted or open):

- Taking an item from someone's chest and putting it back still credits the
  taker. This matches the ecosystem rule.
- PICKUP_ALL (double-click collect) and THROW out of a container do not
  credit at take time; the item credits later when it is picked up.
- Datapack tick functions that run `/give` are not command executions, so
  they are not suppressed. The only pack functions that give items are the
  legacy `gangs_kits:do_claim_*` functions; live kit claims use GoldClaim's
  Java kit service instead.
- A LuckPerms grant that lets a non-op run `/give` would make that use count
  as a player command and credit.
- Custom screens (RareRotation, Gang Sales GUI, Cosmetics GUI, Snapshot, Gang
  Shop) bypass slot clicks. Their deliveries credit only where they use
  `insertStack` (Mailbox, Gang Sales).

Bound book (smoke): first join grants exactly one book and rejoin none;
`/log` while carrying issues no extra copy; a cloned copy in the owner's
inventory is deleted; a stashed duplicate crumbles when its chest opens; `/log`
recalls the book from the ender chest without a new copy; a lost book is
reissued once and the old copy crumbles; stale copies crumble on use; rapid
reissue is blocked by the cooldown; a full inventory is refused. With copies in
the inventory, ender chest and a chest, both `/log` and `/collection` leave
exactly one book, open no screen, and the chest copy crumbles on reach;
right-clicking the remaining book opens the log once.

Grid rendering: every boss renders as its own entity model at one shared angle
and scale, silhouetted until killed (no heads or spawn eggs). Each boss is
rendered once into an offscreen snapshot and reused, so grid models never
animate (Obsidilith no longer shakes). Unkilled bosses draw an alpha-only white
mask in the silhouette colour, so no model colour leaks through (Magnetron
previously showed red/blue). Neon signs draw
their flat sign art whole inside the cell. Mount variants resolve their real
texture name from the mount's texture list; Nightmare variants 1-6 previously
pointed at a non-existent `.png` name and showed the missing texture. Each
preview's renderer texture is checked once and a missing one is logged by
entry. The tooltip follows the selected theme, and the overall percentage
shows its real value below 1% (two decimals, never rounded up).

Boss credit fix: boss kills previously wrote only the Hall of Fame history and
never lit the log. They now record the Bosses entry, and existing Hall of
Fame kills backfill on join. `BossHallOfFame.defeated` also no longer touches
the Botania accessor unless Botania is loaded and the victim is Gaia; without
that guard, any boss death crashed a server that lacked Botania.

Catalog at boot (full pack, 480 mods, Gangs Dragon Loot loaded, no GoldClaim
errors): 2407 entries — Plushies 2128, Large Plushies 19, Cosmetics 30,
Mounts 79, Neon Signs 98, Artifacts 31, Bosses 22.
