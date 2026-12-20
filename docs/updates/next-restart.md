# Campsite loot and frequency (campsite-loot-1, armed 2026-12-20)

Artifacts underground campsites go from `campsite.count` 1 to 20 attempts per
chunk; `mimicChance` stays 0.25. Before the bump, the stock campsite chest and
barrel loot is replaced so campsites (per-player via Lootr) are not a supplies
faucet. Server-only: no client pack update needed.

- `gangs_fixes/data/artifacts/loot_tables/chests/campsite_chest.json`: 1–2
  iron-tier gear rolls, 2–4 supply rolls (torches, arrows, food, coal, raw
  iron, iron ingots, string, ladders), 3% golden apple, 10% regular RSW
  plushie (`gangsplushies:roll_plushie`, pool `rsw_chests`). No diamonds,
  diamond gear, enchanted golden apples, metal blocks, artifacts or books.
- `.../campsite_barrel.json`: 70% chance of one cave-supply entry; the stock
  gems, ingots and ores sub-tables (raw metal blocks) are removed.
- The count applies only to newly generated chunks: new `/wild` terrain and
  RSW after its next reset.

`artifacts/gangs-campsite-restart-1.jar` (SHA-256
`96f459e64eb30b5bc5cbdf1345efe67825178aa19eb0384ffb90a372fff8ac0a`) checks
the predecessor `gangs-hall-of-fame-fix-restart-1.0.93.jar` and helper
`gangs-blood-moon-restart-1.0.81-r4.jar` hashes. Under the world lock it
requires the applied 1.0.93 journal, GoldClaim 1.0.93, the rebalanced Mimic
loot and `mimicChance` 0.25, installs both loot files, backs up the original
config to `backups/campsite-loot-1/originals`, and edits only
`campsite.count`. It accepts count 20 on later boots (Cloth rewrites the
file) and then hands off to the 1.0.93 launcher.

Verification: the packaged launcher test passed (journals, world lock,
GoldClaim, config and loot preflight, install, backup, replay, Cloth rewrite
and hand-off). A local Fabric 0.19.5 smoke boot through
`java -jar gangs-campsite-restart-1.jar` installed the files, passed both
launchers' checks, reached `Done` with no Artifacts loot-table errors and
stopped cleanly; a replay boot was a no-op. In-game loot rolls were not
confirmed locally; verify at the first live campsite.

Rollback: restore `backups/campsite-loot-1/originals/config/artifacts/common.json5`,
delete the two `chests/` loot files and select
`gangs-hall-of-fame-fix-restart-1.0.93.jar` again.

# Armour visibility login sync (armed 2026-12-12)

Cosmetics 2.0.5 includes the joining player's saved mask in the login sync.
The server already saves choices; the previous login snapshot omitted the
joining player. Mounts 1.0.6 accepts the new version without code changes.
An isolated login, change, shutdown and second login verified persistence.
The guarded launcher preserves the existing saved data and checks the
previous applied journal. `gangs-armor-persistence-restart-1.0.0.jar` is
uploaded and selected as `SERVER_JARFILE`; the selection persisted after
a panel page reload. Its local SHA-256 is
`4d1295a20d266774ba8c02b45cb7329112d4bca0b32651250b1fbfa8fca2820f`.
The panel lists the upload at 1.55 MiB, but hosted binary checksum readback
was unavailable. Client pack 1.1.41 is published and both downloadable mod
hashes were verified. No server restart or `/reload` was issued.

# Armour visibility renderer fix (armed 2026-12-11)

Cosmetics 2.0.4 runs the armour hide check before Fabric and Cosmetic Armor
custom renderers, including the Metallurgium Helmet and Boots of Lightness.
The Armour screen headings occupy separate rows. Mounts 1.0.5 updates only
its Cosmetics dependency metadata. The isolated client test passed individual
and all-slot hiding, restoring visibility, equipment preservation, server
state sync and header width; a real two-client visual test is still needed.

The guarded launcher `gangs-armor-visibility-fix-restart-1.0.0.jar` checks
the previous journals and GoldClaim, replays compatible event/config steps,
backs up the exact old jars, and starts the pinned Fabric launcher directly.
Its SHA-256 is
`35532f29b63857012326a0d8def084eb2ce054b9c35356e9f824792fc1050830`.
The launcher is uploaded and selected as `SERVER_JARFILE`; the selection
persisted after a page reload. The panel lists the upload at 1.55 MiB, but
hosted binary checksum readback was unavailable. Client pack 1.1.40 is
published and both downloadable mod hashes were verified. No restart or
`/reload` was issued.

# Armour bundle Mounts compatibility recovery (2026-12-10)

The first bundle boot reached Fabric but failed dependency resolution:
Mounts 1.0.3 requires Cosmetics exactly 2.0.2, whereas the bundle installs 2.0.3.
`gangs-armor-mounts-compat-restart-1.0.0.jar` is uploaded to the server root.
It installs metadata-only Mounts 1.0.4, then hands off to the hash-pinned
armour/claims/event 1.0.1 launcher. Already-applied mod and configuration
journals are replayed without reverting GoldClaim 1.0.87 or Cosmetics 2.0.3.
The exact Mounts 1.0.3 backup is saved under
`backups/armor-claims-1.0.1/gangsmounts/`.

Mounts accepts Cosmetics 2.0.2 or 2.0.3, not experimental 2.1.0.
Tests use the production Fabric 0.19.3 metadata parser to reproduce the
old rejection and verify the new dependency; every non-metadata jar entry
is byte-identical. Installer tests cover locking, corrupt payloads,
duplicate mod IDs, backups, replay, subsequent edits and preservation
of the upgraded armour/claims mods. Client pack version is now 1.1.39.

Local recovery launcher SHA-256:
`03da44d54fea012d45e374de03de3ca28395edd5cda9638fdc5364a33dfb7d58`.
The panel lists the upload at 49.95 KiB; hosted binary checksum readback
has not been performed. The recovery startup selection persisted after
a page reload. One start was requested after fixing the identified cause.
The live Minecraft status protocol then returned version 1.20.1 and
0/40 players, confirming the recovered server is responsive.

# Armour, claims and event bundle staged (2026-12-10; superseded by recovery above)

`gangs-armor-claims-restart-1.0.1.jar` is uploaded to the server root and
selected as `SERVER_JARFILE`; the saved value was verified after a page reload.
It bundles Gangs Cosmetics 2.0.3 and GoldClaim 1.0.87 with the pending
event loot update and retains the compatible plushie/shop, display-case
and collision install steps. It verifies the completed GoldClaim 1.0.85
baseline and its predecessor hashes, then starts Fabric directly; replaying
the older launcher mains would reject or reinstall the replaced GoldClaim.
Exact original mod jars are backed up under `backups/armor-claims-1.0.1/`.
Do not remove the existing predecessor jars or staged Neon/shop payloads.

Included features:

- `/cosmetics` **Armour** switches: hide helmet, chestplate, leggings, boots,
  or all armour. Saved server-side and synced to every updated client.
  Real equipment, protection, enchantments, durability and cosmetics remain.
  Head-slot items and elytra visuals are covered too. Clients need 2.0.3;
  older clients cannot honor the new visibility channel.
- `/claimtool`: golden shovel named exactly `Claim tool`, ten-minute
  UUID-based cooldown persisted in overworld data. Full inventory is an
  explicit failure and consumes no cooldown.
- Admin claims accept recorded offline names/UUIDs. Dynamic rank targets
  `@owner`, `@mod`, `@gang`, `@drifter` (also `@moderator`, `@drifters`)
  grant full building/interaction access, not claim management.
  Rank changes take effect immediately; removing a rank grant leaves
  individual/public trust unchanged. Missing rank data fails closed.
- Pending event table: three independently rolled Pokemon plushies and
  the large-plushie bonus option, plus 35 audited Gems per successful
  `/gangskit event` reward. Failed Gem grants still withhold items.
  This bundle also installs the required `event_large` pool and large-model
  override in plushie rules, after the predecessor's 1% chest-chance update.
  The rules have a separate verified backup and replay/conflict checks;
  the older event-only launcher did not include this dependency.

Validation: focused claim/cooldown/trust-list unit tests; a real Fabric
claim smoke test covering offline commands, dynamic promotion/revocation,
normal-player command access, exact 600,000 ms cooldown boundary and full
inventory; cosmetics save/restore tests and client mixin compilation.
The production cosmetics jar diff is limited to visibility classes,
wardrobe controls and their metadata/refmap. The separate 2.1.0-test admin
catalog is not shipped. The complete pending-chain fixture passes twice
without downgrading GoldClaim; mod tests cover locks, competing IDs,
cross-mod preflight, exact backups, replay and later-file conflicts.
The isolated claim test passed; its shutdown logged a missing CorgiLib
NightConfig fixture dependency, unrelated to the tested commands.

Local launcher SHA-256:
`904cf3e662bbd7d64970c513901d89aa51dc12733195a3bf7829537133abb03c`.
Direct binary download of the earlier 1.0.0 upload failed,
and the panel text-content endpoint re-encodes binary bytes, so its
response cannot independently verify the hosted jar checksum.
No live mod files were replaced and no restart or `/reload` was issued.
The panel lists the final 1.0.1 upload at 1.87 MiB.
Packwiz refresh and index/Git-clean hash validation passed.
Two-client visual armour testing has not been performed.

# Gobber, neon and Gang Shop update

Published and armed for the next owner-controlled restart. GitHub Pages
checksums and the uploaded installer readback match the release artifacts.
`SERVER_JARFILE` is `gangs-gobber-shop-restart-1.0.79-r2.jar`; the hosted
server remained running and was not restarted or reloaded.

GoldClaim source now replaces the chest bonus signs with Neon Energy Sabers and
Neon Teddy Bear. The existing all-world chest-table scope and independent
0.25% rolls are unchanged. Gobber weapons and armor are removed from player
inventories and cursors, including items withdrawn from storage later. Each
enchantment, including curses, is returned separately through `/mailbox`;
normal anvil compatibility applies. The recovery journal preserves pending
deliveries across interrupted saves. Gobber tools retain their matching ingot
repair and Mending eligibility, and End tools lose their unbreakable flag.
The isolated Gobber integration test covered these policies, mailbox recovery,
actual matching-ingot anvil repairs and XP-driven Mending repairs for each
tier. REI client visibility has not been verified. The changes take effect on
the server only after the combined restart installer runs.

Gang Shop source also includes a one-time emptying of its Chipped category.
Items in that category are hidden rather than moved; items already assigned
elsewhere are preserved, and staff can add items back later. Staff can manually add
registered items previously excluded from automatic listings. An isolated server
smoke test covered manually adding and removing an excluded block and non-block
item across catalog reloads; existing gameplay restrictions still apply.

# Gang Shop GUI (1.0.13)

Deployed and started in maintenance mode on 2026-11-21. The shop is restricted
to operators and TinyPickles4 for testing; only operators can edit it.

The CreativeMode.net
[Gang Shop GUI](https://creativemode.net/mod/gang-shop-ozsoihjx) is distributed
unmodified under the [CreativeMode Mods License](https://creativemode.net/mod-license);
its original filename and embedded notices must be retained.

The shop is temporarily restricted to operators and the UUIDs in
`config/gangshop/access.json`. The listed tester can browse and trade but cannot
edit; operators can also use `/shopedit`. Set `restricted` to `false` for public
access on a later restart. Missing configuration fails closed to operators only.
`/shopfoods`, `/shopmetals`, `/shopfoodsbuy` and `/shopmetalsbuy` are removed.
The GUI's public API cannot open a search directly: `/shop <query>` opens the
shop and asks the player to use its search.

The combined launcher `gangs-shop-gui-restart-1.0.13.jar` applies the WildBoss
update below first, backs up the live shop configuration and wallet, then
installs the shop backend and the original GUI jar. Stage the GUI jar under
its original filename and the WildBoss launcher alongside the combined launcher
before selecting it as `SERVER_JARFILE`. Do not use `/reload`.

# Kit countdowns, cosmetic keys and /wild bosses (GoldClaim 1.0.78)

Deployed with the Gang Shop GUI update on 2026-11-21. These GoldClaim and
SkiesKits changes are server-only.

- **Kit countdowns:** GoldClaim registers the Placeholder API placeholder
  `%goldclaim:kit_ready <w1|w2|w3|m>%`, which shows "Ready" or the remaining
  time. `config/skieskits/menu.json` uses it in each kit's `no_permission` lore,
  so the claim GUI shows how long until each of the four kits is ready.
- **Cosmetic keys:** keys from plain `/give` or mailbox/backpack sends (no
  redemption token) are now accepted instead of reporting "already redeemed".
  `/cosmetickey` still mints tokenised keys; redeemed tokens are still rejected.
- **Alex's Caves in /wild (`minecraft:overworld`):** Luxtructosaurus, Forsaken,
  Hullbreaker and Magnetron cannot spawn there (natural, structure, spawn egg,
  Volcanic Core and sacrifice summons). Manual summons are cancelled, the
  catalyst/items are kept or handed back, and the player is told to fight it in
  RSW. Tremorzilla and Atlatitan remain allowed. Natural Tremorsaurus and
  Vallumraptor spawns are blocked in /wild. RSW is unaffected. Bosses already
  saved in /wild chunks still load; op `/summon` gets vanilla's generic failure.

Deployment used `artifacts/gangs-wild-boss-restart-1.0.0.jar` (SHA-256
`dce8ce5f6a691a3ccea89ed9f1c777de75adfc1aaff0824245b2b7e22af06a93`) through
the combined shop launcher above. It verifies the Trials update and backs up
GoldClaim in `backups/wild-boss-goldclaim-1.0.78`. A customised kit menu is
left alone with a warning. No `/reload`.

Validation: GoldClaim build and 98 unit tests passed; the /wild boss runtime
smoke passed (egg and Volcanic Core blocked with items kept, RSW allowed,
plain cosmetic key redeemable). The Alex's Caves block-protection smoke passed
all block scenarios; its Tremorzilla spawn-health assertion (3413.33) fails in
unchanged health-retune code and is pre-existing. Launcher regression tests
passed (chaining, lock, corruption, duplicates, repeat/interrupted installs,
backups, customised menu, packaged manifest). The live client GUI is not tested.

# Trials, Boots of Lightness and mod updates (2026-11-20)

Pack v1.1.32 prepares Gangs Trials 1.0.9 and the six Paxi spawner-pool
overrides together. These address slime spawning and missing spawners in newly
generated Trial Chambers; they do not repair previously generated chambers.
Gangs Boots 1.0.9 displays "Boots of Lightness", keeps the existing item ID and
old command alias, blocks ordinary durability damage and retains flight fuel.

BCLib 3.0.18 and BetterEnd 4.0.14 are pinned together; Packet Fixer is also
installed on clients. Entity Culling, Fast IP Ping, Mouse Tweaks, Inventory
Essentials and Memory Leak Fix are included; ServerCore was already installed.
The restart launcher preserves the existing inventory/mailbox and Dragon/Farseer
updates, verifies hashes and backups and installs under the world lock. The
four third-party server jars are staged separately from their upstream URLs.

The launcher installer regression tests passed, including repeated and
interrupted installs, predecessor verification, duplicates and a world lock.
Isolated production tests covered the boots and actual trial spawners; a
full-server RSW generation sample found 42 structures within borders across
the three dimensions, including a Trial Chamber and structures in the custom
RSW End. This does not certify every structure, live seed, or client GUI.
The isolated full-pack server also logged kit-function, recipe and
display-entity errors which require separate investigation.

Published as `c4463e8`; Pages served the expected pack-index and artifact hashes.
The host launcher and all four separately staged third-party jars were read back
with matching hashes. After the owner stopped the server and authorized startup,
the combined launcher was selected and the server started successfully. The
applied marker, six updated server jars and six Paxi pool hashes were verified.
The server reported `Done`, loaded the RSW End biome source and appeared online.
No `/reload` was issued.

The full client GUI and every structure type are not certified. A client with
the previous BCLib version was observed after startup; players should relaunch
their existing auto-updating Prism instance to receive the new pack.

# Inventory history, inventory viewing and mailbox stacks (2026-11-18)

Historical staging snapshot: the mailbox/history update is now installed.

Server-only update for the next owner-controlled restart. No client pack update,
live mod replacement, restart or `/reload` is needed for staging.

Release `35db581` is published. GitHub Pages deployment succeeded, and all four
served jar hashes matched the release artifacts. The combined launcher was
downloaded into the host root and read back with its exact SHA-256 below.
Saved `SERVER_JARFILE` and the effective startup command both select
`gangs-inventory-mailbox-restart-1.0.0.jar`; `JAVA_ARGS` is unchanged.
The host remains running GoldClaim 1.0.76 with none of the new jars in `mods`:
**activation is pending the owner's next restart**. No stop, restart or
`/reload` was issued. All 18 staff permission grants were confirmed by LuckPerms.

## Mailbox commands (GoldClaim 1.0.77)

- `/mailbox send <MinecraftUsername|all|@a> <item> [amount]` accepts **1?100,000
  items per recipient**, defaulting to one. Large quantities become separate
  legal-sized stacks, preserving item NBT. Nonstackable items get one entry
  each. The complete delivery for each recipient is saved atomically.
- Example: `/mailbox send TinyPickles4 minecraft:deepslate_diamond_ore 1700`
  creates 26 stacks of 64 and one stack of 36, not an oversized item stack.
- Existing staff permissions, offline recipients, `all`/`@a` targeting and
  bulk partial-failure reporting are unchanged. A bulk retry can duplicate
  deliveries to recipients who already succeeded; retry only failed names.
- `/mailbox` opens the first page. There are **45 reward stacks per page**,
  previous/next arrows, and a visible **Page X/Y** indicator.
- `/mailbox page <number>` opens a numbered page; a page above the current
  total opens the last page. Claiming the final reward on the last page returns
  to the remaining last page. There is no separate mailbox capacity limit.
- Click or shift-click to claim a whole stack. If the inventory cannot hold
  the whole stack, nothing is removed from mail. Existing UUID-based storage,
  player-save receipts and stale-click protection remain in use.

The focused Fabric mailbox integration test passed with real LuckPerms,
including amount limits, NBT preservation, 64/16/1-item stack limits, merged
inventory claims and persisted player data, full inventories, crash receipts,
three-page navigation, last-page shrinking, stale clicks and bulk targeting.

## Inventory history and shutdown saving

The release also includes first-party `gangsinvhistory` and unmodified
InvView 1.4.12 by Potatoboy9999 (MIT). Inventory history records join, leave,
pre-drop death and dimension changes with seven-day retention. Its archives
include referenced Sophisticated Backpacks contents rather than only bag UUIDs.
See [history commands, permissions and recovery](../../sources/gangsinvhistory/README.md).

`/view inv <MinecraftUsername>` and `/view echest <MinecraftUsername>` inspect
current online/offline inventories and ender chests; `/view trinket` is
available when Trinkets is loaded. At the owner's request, live InvView screens
are **editable** for Mod/Admin/Owner. History screens remain read-only.
LuckPerms grants use `invview.command.root`, `invview.command.inv`,
`invview.command.echest`, `invview.command.trinket`, `invview.can_modify`
and `gangsinvhistory.view`. The previously absent `admin` group was created
without changing any memberships; ordinary groups receive no viewer grant.

The shutdown fix catches a failing disconnect listener so shutdown can continue
to world/storage saving. It does **not** fix the recurring chunk-ticking
`ConcurrentModificationException` that caused the resets, and cannot protect
against forced process termination or power loss.

Development and production-mapped fixtures passed. A real cross-world
`ServerPlayerEntity.teleport` produced exactly one dimension snapshot.
Seven-day pruning and read-only history screens, including level-4 operators,
passed. The production fixture verified that fresh chunk and exact backpack
contents persisted after the injected disconnect exception. These are isolated
Fabric checks; Multiworld's command implementation and a real LuckPerms
shutdown failure were not directly reproduced.

## Restart deployment

The combined launcher is `gangs-inventory-mailbox-restart-1.0.0.jar`.
SHA-256: `d443adb443b9433f3922c275b6fd76610c2e1c3b24f93840ee60be9a5289ab8b`.
All four release artifact hashes are recorded in [ARTIFACTS](../../ARTIFACTS.md).
It verifies checksums, already-applied Mount/Claim/Boots/graves markers and jars,
and preserves the Dragon/Farseer/logging installer. It cannot call the old
Mount Variants main again because that would reapply GoldClaim 1.0.76.
After verification it installs the three new jars under the world lock, saves
the original GoldClaim in `backups/inventory-mailbox-1.0.0/mods/`, removes only
the old GoldClaim jar, and starts the original checksum-pinned Fabric launcher.
Repeated or interrupted installations are recoverable; unexpected mod hashes,
duplicate IDs, corrupt payloads/backups and a running world stop installation.
Each launcher uses a distinct payload resource directory.

Only the combined launcher is uploaded to the inactive server root during
staging. The running mods, JVM flags, world and existing mail are untouched.
Never install smoke-test jars on the hosted server.

After restart, verify all three mods load, exercise `/mailbox page 1`, send
and claim a small stack, and check that player events create history.
History begins after activation; it cannot reconstruct pre-installation losses.
For rollback, stop the server first, remove the new GoldClaim, history and
InvView jars, restore the saved GoldClaim 1.0.76, and select the previous
Dragon/Farseer launcher. Preserve mailbox and inventory-history data.

# Dragon uniques, Farseer exclusion and Galosphere console noise (2026-11-16)

Server-only patch for the owner's next restart. No client update, live mod
replacement, `/reload`, server stop or server restart is part of staging.
The existing Mounts/GoldClaim/Boots/graves restart chain is preserved.

Release `2f3243e` is published; Pages deployment and both served jar checksums
passed. The restart jar was downloaded into the host root and read back with
the exact checksum below. Saved `SERVER_JARFILE` and the effective startup
command both select it; `JAVA_ARGS` is unchanged. The server remains running
with its original configs and without the new mod installed:
**these fixes activate only at the owner's next restart**.

- **Dragon uniques:** first-party `gangsdragonloot-1.0.0.jar` replaces only the
  dragon's Simply Swords/Simply More unique-tagged loot-table weapon results
  with exactly two different Simply Swords uniques. All registered Simply Swords
  unique-tagged variants are eligible. World RNG advances on every kill;
  a saved `DeathLootTableSeed` cannot freeze the pair. Pairs can recur across
  kills. Non-weapon results, other mobs/chests, direct upstream drops, XP and
  `doMobLoot` are unchanged. The inspected live upstream settings were two
  independent 50% pools, not a guaranteed pair; a fixed seed was not proven
  to be the original live cause.
- **Farseer:** the supported Alex's Mobs biome config becomes `{"biomes":[]}`.
  No biome in any dimension permits natural Farseer spawning. Existing
  Farseers are not killed; commands/spawn eggs are not banned.
- **Galosphere:** console filters suppress WARN/ERROR messages mentioning
  Galosphere, including stale removed-biome/structure references. File logs,
  stack traces, unrelated console warnings/errors, INFO and FATAL are retained.
  This hides noise; it does not repair old chunk biome references.

The checksum-pinned launcher is
`artifacts/gangs-dragon-farseer-restart-1.0.0.jar`, SHA-256
`71e53ee96516b2370707d2d3f9e37db9d6f38f1ab2181fb50cfea17e680606a7`.
Its embedded server mod has SHA-256
`5dcd2cdec782d39ce87b37572a933c86c8195327262a7c9b71589bb255be91a1`.
Use it as `SERVER_JARFILE` only after host upload/readback checksum verification.
It pins the original Fabric launcher, selected Mount Variants 1.0.3 launcher,
both ancestor launchers and all three tested upstream mod jars. Under the
world lock, it backs up both configs in `backups/dragon-farseer-1.0.0`, installs
the payloads atomically per file, sets `log4j.configurationFile` before Fabric
initializes logging, then delegates to the unchanged selected launcher.
`JAVA_ARGS` is not changed. Payloads use `/dragon-farseer-1.0.0-payload/`.
Unexpected changes, duplicate patch mods and a running world stop installation.

Production-mapped isolated Fabric validation passed with the real pinned mods:
2,000 identical-seed rolls reached every eligible unique with distinct pairs;
12 actual dragon deaths produced varied pairs; other loot and `doMobLoot=false`
were preserved. Native Alex's Mobs config matching rejected every registered
biome. Real Log4j testing verified console-only filtering and retained file
exceptions. Installer tests cover repeat/interrupted installs, original backups,
changed configs/dependencies, corrupt payloads, renamed duplicates, world
locking, packaged hashes and transitive predecessor class loading.
See [source and validation](../../sources/gangsdragonloot/README.md).

**Performance evidence, not a claimed lag fix:** the live server snapshot
was 20 TPS with 16.3 ms median, 22.1 ms 95th percentile and 1,087 ms maximum
tick duration over one minute. Current player pings ranged 11-142 ms; the
15-minute median was 69 ms. A separate bounded local vanilla profile completed
201 ticks in 10.03 seconds (20.04 TPS), with 64.53% waiting for the next tick.
Overworld entities were 47.18% of overworld tick work in that short sample;
approximately 35 sand dollars and 26 horseshoe crabs ticking per sampled tick
were notable contributors.
This quiet sample does not identify the cause of the reported lag spikes.
GC logs showed no full-GC/OOM evidence in the inspected current log; the largest
listed pause was about 350 ms during startup. Console memory includes native memory,
not just Java heap. No profiler upload or ongoing capture was started.

Low FPS needs an affected client's log/hardware/settings or frame profile.
The bundled defaults use render/simulation distance 12 and all particles;
testing shaders off, render distance 6-8 and reduced particles is a useful
client-side comparison, not a forced settings change or network-latency fix.
Existing server distance 6/6, spawn-chunk protection, Spawn Animations pause,
gameplay populations and JVM flags remain unchanged. No speculative mod removal
or AI/farm-breaking activation-range changes were made.

After restart, verify the patch mod loads and a normal dragon fight drops two
different uniques. To roll back, stop the server, select the previous Mount
Variants 1.0.3 launcher, remove only `gangsdragonloot-1.0.0.jar`, and restore
the two saved configs. Keep original upstream mods and world data unchanged.

# Mount colors, neon rotation and Boots 1.0.8 (v1.1.31)

Pack v1.1.31 is published: release `9ad71d0` completed Pages deployment, and
the served pack, index, three mod manifests and six release/dependency jars
match their local SHA-256 values. All 15 live prerequisite jars were verified.
The combined launcher was uploaded to the server root, downloaded back and
checksum-verified, then selected as `SERVER_JARFILE`. Readback verified both
the saved variable and effective startup command. Running mods still contain
Boots 1.0.7, Mounts 1.0.0, GoldClaim 1.0.75 and Graves Compat 1.0.0; no new
mod jars were placed in the live mods directory. The owner restart is pending.
No restart or `/reload` was issued.

This release is for the owner's next restart, not a live reload or direct
replacement of running mods. The pre-staging read-only check confirmed Boots
1.0.7 and Gangs Graves Compat 1.0.0 were active: Boots 1.0.8 had been prepared
but not installed. This combined update installs Boots 1.0.8 and preserves the
already-active grave fix. Unrelated prepared Trials 1.0.9 changes are excluded.

- Gangs Mounts 1.0.2: species/color picker with the original animal paw icon.
  All 79 base colors are independent rewards through existing authenticated
  Cosmetic Keys and transferable duplicate vouchers. Existing species ownership
  migrates only to the saved color, or native default if never saved. Decorative
  patterns remain native NBT. Saved equipment is isolated by color.
- Normal inventory key opens player inventory while riding; Ctrl with that key
  retains the native mount equipment screen. Named/damaged/enchanted chestplates
  persist across recall/resummon. Ridden horizontal displacement animates walking
  without changing stationary, unmounted or native flight/climb/swim behavior.
- Catalog application waits for world/resource readiness, including reloads,
  so early renderer access cannot leave the Mounts category missing. Existing
  wardrobe categories/settings and unmodified Cosmetics assets are preserved.
  Clients must update before using the new server color catalog.
- GoldClaim 1.0.76 replaces Crescent Moon/Spirit Mask with Neon Sword/Neon Shield
  in the existing chest bonus hook. Both independent single-roll 0.25% pools and
  the existing all-`chests/` table scope are unchanged, not newly limited to RSW.
  Weekly/monthly all-neon collections are untouched.
- Boots 1.0.8 uses exactly `nextInt(400) == 0` for first personal Lootr
  chest/barrel generation. Reopening/shared/automated fills are unchanged.

Use `gangs-mount-variants-restart-1.0.2.jar` as `SERVER_JARFILE` only after its
host readback SHA-256 matches
`2593aaee423a4359a483f825d28bca0d05b7c6ffdfd1555d775a9e8775e9ac91`.
It requires the unchanged safe-graves and mount-claim predecessor jars,
verifies their hashes before predecessor writes, prepares their dependencies,
then installs Mounts 1.0.2, GoldClaim 1.0.76 and Boots 1.0.8 under the world
lock. It backs up replaced jars in `backups/mount-variants-1.0.2` and directly
starts original Fabric rather than replaying obsolete predecessor mod checks.
Repeated/interrupted startups preserve the active grave fix and Boots update.
Payload resources use their own `/mount-variants-1.0.2-payload/` directory.
No server restart or `/reload` is performed by the rollout.

The production-mapped server smoke passed with exact pinned upstream jars,
including migration, independent rewards/equipment, armor NBT and actual loaded
Neon Sword/Shield loot pools. Combined installer regressions passed bootstrap,
repeat, interruption, embedded payloads, corruption, renamed duplicates, changed
files and world-lock refusal. The separate production client passed actual
resource-reload deferral, all 79 textures (including animated Nightmare frames),
mounted inventory, movement states, native paw icon, and all real GUI pickers
after render-frame refreshes. It closes automatically after showing the wardrobe
for about one minute; no manual input is required.

# Historical: Mythic Mounts and admin claim trust (v1.1.30)

Pack v1.1.30 is published and its manifests and release jars have been
verified on GitHub Pages. The corrected restart launcher is selected and its
effective startup command verified. The server is still running; the owner
will restart it. Do not use `/reload` or restart on the owner's behalf.

The existing Gangs Cosmetics 2.0.2 is unchanged. `/cosmetics` has a Mounts
category with previews, unlocks from Cosmetic Keys, transferable duplicate
vouchers, and summon/recall. The last selected mount can be summoned or
recalled with keys configured in `/cosmetics` Settings. Managed mounts cannot
take damage or breed. Mythic Mounts do not spawn naturally or through other
unmanaged spawn routes. The Summoning Staff cannot be crafted or used and is
hidden from creative listings; existing staff items are not deleted.

Gang Shop 1.0.12 excludes both new mod namespaces, with no change to existing
stock or prices. GoldClaim 1.0.75 allows Admin/Owner ranks and operators to
manage unlimited admin claims. While standing in an admin claim, use
`/claim admin trustlist`, `/claim admin trust interact <player|all>` and
`/claim admin untrust interact <player|all>`. Full and manager trust variants
are also available. A non-admin manager-trusted player can build but cannot
manage or remove an admin claim. Player-claim permissions remain unchanged.

The first-party launcher `gangs-mount-claim-restart-1.0.1.jar` requires the
already-applied furniture update and the checksum-pinned live launcher,
Cosmetics, GeckoLib and Patchouli. It reads the unmodified official Mythic
Mounts jar from `staging/mount-claim-1.0.0`, verifies payloads and existing
mods, acquires the world lock, and backs up the replaced GoldClaim and Gang
Shop jars under `backups/mount-claim-1.0.0`. It installs the new jars only at
startup and then starts the original Fabric launcher. Repeated and interrupted
installs are supported; unexpected files or checksums stop startup explicitly.
Keep the staged upstream jar available for subsequent startups. Rollback must
be performed with the server stopped and a verified world backup, restoring the
previous mods and launcher together; do not assume world-data changes are
reversible.

The separate production-mapped mount smoke passed with the live Cosmetics and
GeckoLib jars, including rewards, all mount lifecycles, damage, spawning,
staff recipe and shop exclusions. The user checked previews and controls in
the isolated client. GoldClaim focused tests and a separate real-server claim
smoke passed. Installer tests covered repeat, corruption, duplicate mods,
changed targets, locked world and interrupted recovery.

# Rotating server GC logs configured for next startup (2026-11-11)

With owner approval, the hosted panel's persisted `JAVA_ARGS` now appends:

```text
-Xlog:gc*:file=logs/gc.log:time,uptime,level,tags:filecount=5,filesize=10M
```

Readback verified that only `JAVA_ARGS` changed and the effective startup
command includes the flag. Existing JVM flags and the effective 9216 MiB heap
limit were unchanged. No restart or `/reload` was issued. On 2026-11-12,
read-only verification found `logs/gc.log` from the subsequent server startup,
with G1 activity and a 9 GiB maximum heap. Actual archive rotation has not yet
been observed. The later furniture launcher selection retains this exact flag.

The existing server `logs` directory was checked before configuration.
GC output uses `logs/gc.log` plus up to five rotated files, approximately
60 MiB total with possible per-file size overshoot. The fixed basename avoids
unbounded timestamp-named sets across restarts. These logs are not heap dumps
and do not change garbage collection policy. No heap dump or JFR capture was
enabled. The furniture release was subsequently authorized on 2026-11-12,
as described below; the GC logging flag is retained.

# Furniture additions and hub projectiles: published and selected, restart pending (2026-11-12)

The owner originally requested staging only on 2026-11-11, then authorized
publication and next-startup selection on 2026-11-12. The owner will restart
the server when ready; no restart or `/reload` is authorized by this release.
The client pack version **1.1.29** is published. Release commit `1327bac`
completed GitHub Pages deployment successfully. Public Packwiz manifests,
all seven changed/new mod metadata files, the furniture config, all three
release jars and the five official upstream downloads were hash-verified.
The restart installer was then moved to the server root, downloaded back,
SHA-256 verified and selected as `SERVER_JARFILE`:
`gangs-furniture-hub-restart-1.0.0.jar`.

Startup readback confirms the selected jar appears in the effective command
and `JAVA_ARGS` is byte-for-byte unchanged, including rotating GC logs.
The server remains running with GoldClaim 1.0.73 and Gang Shop 1.0.10.
The new mods and hub policy become active only after the owner restarts.

The four supplied jars match the exact official Modrinth release hashes:

- Block Pack `1.1.2`: `bf_blockpack-fabric-1.20.1-1.1.2.jar`.
- Immersive Furniture `0.4.1+1.20.1`.
- Urban Decor `1.0.6`.
- Just Outdoor Stuffs `1.0.2`.

Urban Decor requires RunicLib; Packwiz resolved Fabric **4.3.11**. All five
client/server pins download the unmodified upstream jars from Modrinth.
They are staged outside the live mods directory under
`staging/furniture-hub-1.0.0` on the host. The restart installer embeds only
the first-party updates and configuration, not the upstream jars.
All five staged upstream jars were downloaded back and SHA-256 verified
against the installer's embedded manifest. The same directory contains
`gangs-furniture-hub-restart-1.0.0.jar` (424,763 bytes), also readback verified:
`5b983f6db3078bd4698db8d702b6e18a2dcbf89e39721cf226049f8667860e84`.
Pre-publication host inspection on 2026-11-12 reverified all six staged files
and seven original/prerequisite jars. It still showed GoldClaim 1.0.73 and
Gang Shop 1.0.10 as the active versions; none of the new furniture jars were
in the live mods directory. Both existing Discord configuration files remain
present. The running server's mods are not modified by publication or launcher
selection; the installer applies them only at the owner's next restart.

**No new shop stock:** Gang Shop **1.0.11** excludes `bf_blockpack`,
`immersive_furniture`, `urban_decor`, `justoutdoorstuffs` and `runiclib` before
item classification or price initialization. Existing shop configuration,
prices and overrides are not replaced.

**Immersive Furniture policy:** the owner chose the built-in restriction on
**all** Artisan's Workstation crafting, not a custom online-only patch.
`config/immersive_furniture.json` sets `requiredCraftingPermissionLevel` to
**2**, so ordinary players cannot craft either local or online designs,
including in creative mode. Operators with level 2 or above retain crafting.
This is not a LuckPerms permission node and does not automatically grant
non-OP staff access. It does **not** prevent client-side library browsing,
authentication or access to the external website. The library URL and all
other native defaults are retained. The complete config includes its
required `version` and `name`: this upstream loader can otherwise reset the
restriction or deserialize omitted fields without their constructor defaults.

**Hub projectiles:** GoldClaim **1.0.74** uses the existing configured hub
dimension (`portalHubDimension`, normally `gangs:hub`), not `/wild` or RSW.
It rejects projectile spawns and removes existing projectiles before entity
or passenger ticks. This includes vanilla and modded `ProjectileEntity`
subclasses, Eye of Ender entities and the verified Alex's Caves ranged-effect
entities that do not extend that class: waves, daggers, dinosaur spirits,
peppermints, sugar staff hexes, thrown waste drums and magnetic weapons.
Standard projectile item use is denied with a notice before consumption:
bows/crossbows, tridents, throwable items, fireworks, eyes and fishing rods.
There is no staff bypass. Modded launchers are covered at entity spawn even
when their item has no standard launch callback; hitscan attacks or future
custom entities outside these types are not claimed to be projectiles.
Dropped items and armor stands are preserved, and other dimensions retain
normal projectile behavior.

The new **FurnitureHubRestart** launcher deliberately supersedes the
already-applied Botania/Discord/Chef/mailbox/trials chain. Host readback
confirmed the exact old GoldClaim 1.0.73, Gang Shop 1.0.10, Botania
compatibility, Chef compatibility and Discord jars, original Fabric launcher,
and predecessor launcher; the mailbox and trials `APPLIED.txt` markers exist.
Replaying the old chain after upgrading would reject the newer GoldClaim/shop.
Instead, the new launcher verifies those prerequisite jars and the presence
of both private Discord configs, installs under the stopped world's session
lock, and starts the original Fabric launcher directly. It never reads or
rewrites Discord credentials. Every other installed mod/config is retained.

Original GoldClaim/shop jars are saved under
`backups/furniture-hub-1.0.0`. All payloads, staged upstream jars, old files,
targets, backups and managed-mod duplicates are preflighted. Changed or
missing dependencies, unexpected configs/jars and an occupied world lock
abort explicitly. Repeats and interrupted installs are supported; both the
prepared furniture config and its verified native reserialization are
accepted. Keep the staging directory and backups for future starts.
Do not simply reselect an older launcher after this upgrade: its version
checks do not accept these newer jars. Removing furniture mods after players
place their blocks can destroy that content.

Validation passed:

- Gang Shop build and unit tests, including namespace-first exclusions.
- GoldClaim build/unit tests and remapped production/smoke jars.
- Isolated, localhost-only Minecraft 1.20.1 / Fabric Loader 0.19.5 integration:
  **26 vanilla/modded projectile types**, spawn/tick/passenger guards,
  launch-item denial without consumption, ordinary item/display preservation,
  and non-hub projectile spawns.
- All **1,393 registered furniture items** are absent from the shop:
  Block Pack 1,202, Urban Decor 136, Just Outdoor Stuffs 52, Immersive Furniture 3.
  Existing cobblestone stock remains available.
- The native furniture config matches every unrelated default; ordinary
  players are refused local/online crafting in survival and creative, while
  level-2 staff can craft using the real request handler.
- Restart installer tests cover install/repeat/native config, corrupt payloads,
  renamed duplicates, changed config/targets, missing originals/staging/
  prerequisites, world locking and interrupted recovery.
- Packwiz refresh and `scripts\Test-PackwizIndex.ps1` passed with **564**
  indexed files; the served config was normalized to LF before packaging.

The final fixture shut down cleanly. The earlier failed fixture lacked crafting
materials, and its shutdown lacked NightConfig runtime libraries; both fixture
issues were corrected. Existing optional-mod/data-fixer warnings were present.
This is not a full production-pack or interactive client test.

Rebuild the integration fixture with the accepted EULA already copied into
`tmp/goldclaim-hub-furniture-smoke`, using
`sources\goldclaim\gradlew.bat -p sources\goldclaim runHubFurnitureSmoke "-Ploader_version=0.19.5" "-PsmokeModsDir=<absolute dependency directory>" "-PsmokeLibrariesDir=<absolute NightConfig library directory>" --no-daemon --console=plain`.
The dependency directory contains the supplied four jars, pinned RunicLib,
Gang Shop 1.0.11 and the existing projectile fixture dependencies (without its
older Gang Shop jar). Build/check the installer with
`powershell -NoProfile -ExecutionPolicy Bypass -File scripts\hosted\Build-FurnitureHubRestart.ps1`
(add `-TestOnly` to avoid packaging). The builder refuses to overwrite a release.

Publication, public download verification and launcher selection are complete.
Keep the five upstream jars in `staging/furniture-hub-1.0.0` and the selected
installer in the server root for the owner's next restart. Preserve all
`JAVA_ARGS`, including rotating GC logs. Do not initiate that restart.
Clients must fully close Minecraft and launch their auto-updating instance
for the new content mods once the server update is applied.

# Botania-only no-flight compatibility selected for next restart (2026-11-08)

The server policy disallows Botania flight. The first-party
`gangsbotaniacompat-1.0.1.jar` disables the Flugel Tiara's flight eligibility,
including the Eye/infinite-flight path, and cancels its worn-tick movement
on **both client and server**: no glide, dash, fall-distance reduction or
flight mana drain. It does not write shared player flight permissions:
other mods' flight, staff flight and native creative/spectator flight
remain unchanged, even while wearing a Tiara. The Tiara contributes no dash in those
modes either. The Tiara, recipes, cosmetic variants, custom names and Eye
teleportation are retained. Equipping the Tiara displays a server notice;
updated clients also show the policy in its tooltip.

This is a compatibility mod, not a Botania repack. It contains no upstream
Botania code/assets, requires the exact pinned 1.20.1-456-FABRIC build, and
uses required mixin injections so a changed method cannot silently leave
flight enabled. Keep normal movement/anti-cheat protections: this patch is
not a general defense against modified clients spoofing movement.

Prepared artifacts:

- `artifacts/gangsbotaniacompat-1.0.1.jar`, SHA-256
  `8f05304d0976bb90fa9ba51ca58b51ab889083e377fede47bea6c99d3f3f2614`.
- `artifacts/gangs-botania-no-flight-restart-1.0.1.jar`, SHA-256
  `b81fa6f3ecfa645901cd7aa5494366d8af1cd1cc6fc513e7a905dcf26c0d2125`.

The new outer launcher verifies the existing Fabric launcher and
`gangs-discord-bridge-restart-1.0.1.jar`, verifies Botania's full SHA-512,
installs only the compatibility mod under the world lock, then hands off
to the **unchanged pending Discord -> Chef 1.0.2 -> GoldClaim 1.0.73**
chain. This retains the pending Neon rewards, mailbox/RSW features and
private Discord configuration. No existing launcher jar is overwritten.
Missing/changed dependencies, duplicate mod jars or an occupied world lock
abort instead of starting without the patch.

**Selected for the next startup, not yet applied:** the corrected 1.0.1 launcher
is uploaded and its full SHA-256 was verified by downloading its bytes back
from the host. The Fabric, Discord, Chef and GoldClaim launcher hashes on
the host also match the pending chain. With the owner's approval,
`SERVER_JARFILE` is set to `gangs-botania-no-flight-restart-1.0.1.jar`;
the selection was verified after reloading the settings page. The earlier
unselected 1.0.0 trial launcher was removed. Pack v1.1.28 includes the
client metadata and mod artifact alongside the pending Discord/Neon files.
The live server has not been restarted.
Leave every existing chain jar in place. Restart only at the owner's
approved time; never `/reload`. Clients must close Minecraft and launch
their auto-updating Prism instance to receive the compatibility mod.

Validation: the Gradle remapped build passed. An isolated, localhost-only
Minecraft 1.20.1 / Fabric Loader 0.19.5 fixture with the exact pinned Botania
jar passed the production-mapped smoke assertions for flight eligibility,
glide/dash velocity, fall distance, saved flags, preservation of every
allowFlying/flying combination in all four game modes without ability
packets, cosmetic/item preservation and equip notices, then
stopped cleanly. This was a minimal Botania fixture, not a full production
server or interactive client test. Existing Botania data-fixer warnings
were present. Installer tests passed installs/repeats, corrupt payloads,
changed/missing Botania, duplicate/changed compatibility jars, world locking,
and the combined Discord/Chef/GoldClaim 1.0.73 update without modifying the
two Discord configuration files.

Build with
`sources\goldclaim\gradlew.bat -p sources\gangsbotaniacompat build remapSmokeJar --no-daemon --console=plain`;
the production smoke entrypoint is in
`sources/gangsbotaniacompat/src/testmod`. Rebuild/check the launcher with
`powershell -NoProfile -ExecutionPolicy Bypass -File scripts\hosted\Build-BotaniaNoFlightRestart.ps1 -TestOnly`.
The builder refuses to overwrite an existing release launcher.

The shared Google AI search text is not a verified advisory: its generic
claim-bypass, storage/hopper/Crafty Crate duplication and performance claims
have not been reproduced against this pack. No unrelated Botania mechanics
were removed and no claim is made that those alleged exploits are fixed.

# Discord chat bridge active (2026-11-08)

Discord Integration Fabric 3.0.7 is pinned server-only for Minecraft 1.20.1.
The launcher and chat-only configuration files are uploaded to the host;
the owner reports saving the token privately. The launcher is selected as
`SERVER_JARFILE` and ran during the owner's restart. Minecraft started, and
the bot authenticated, but Discord Integration shut down because required
channel permissions were missing. Its error lists message read, message
write, embed links and manage messages; it did not identify which were missing.
With the owner's approval, the bot's member-specific override in the private
`#server-chat` channel now allows View Channel, Send Messages, Embed Links and
Manage Messages. Manage Messages allows moderation of other people's messages
in that channel. After the owner's next restart, the log reported successful
login, a connected WebSocket, "Bot ready", and Minecraft startup complete.
A Minecraft chat message was observed in `#server-chat`; the owner confirmed
that a Discord message appeared in Minecraft. The hosting panel showed no
configured schedules when checked; do not assume one will occur.
The prepared chat-only templates are
`scripts/hosted/discord-integration-chat.example.toml` and
`scripts/hosted/discord-integration-messages.example.toml`. They target
`#server-chat`, disable Discord commands, account linking, the `/discord`
invite command, `/say` and `/me` relays, and join, leave, death, advancement,
and server status messages. Plain chat is intended to flow both ways. Test
privacy and intended channel access before announcing it.

The launcher is `artifacts/gangs-discord-bridge-restart-1.0.0.jar`, SHA-256
`056ea08a29cc00af3b3ecee0b58179c500a08a0aed482bd35b6eb22bb0db2de`.
It verifies the Fabric launcher and existing Chef compatibility chain, requires
both server configuration files, installs the pinned mod under the world lock,
and then hands off to the existing chain. The host's previous selection was
the expected Chef compatibility launcher.

On the host, copy the first template to `config/Discord-Integration.toml` and
the second to `DiscordIntegration-Data/Messages.toml`. The owner must enter
the Discord bot token privately in the first file; never post it in chat,
show it in screenshots or shared browser pages, or commit or distribute it.
The live config and data directory are excluded from Git and Packwiz. Restrict
host panel and backup access to the config. The launcher contains no token.
Restart rather than `/reload`, only after the owner approves the timing.
After future changes, verify the launcher handoff and bot login in the
console, then test one message in each direction without exposing the token.

The launcher installation and lock/conflict checks pass. An isolated server
with a local full-pack fixture, including Ledger and Styled Chat, started and
stopped with the pinned mod and both templates; its Loader was 0.19.5, not a
verified exact copy of production. The fixture used a placeholder token; production authentication and
two-way message delivery have since been verified as described above.
The fixture emitted unrelated mod/config warnings. Fabricord was rejected
after a separate full-pack fixture failed during Ledger's SQLite initialization;
the same fixture without Fabricord started normally.

# Chef trade crash recovery and combined restart (2026-11-07)

The 16:57 server crash was a Chef's Delight Cook villager generating a trade:
Chef's Delight 1.0.5 references Farmer's Delight registry fields removed in
Refabricated 2.5.7. `gangschefcompat-1.0.0.jar` fixes all nine affected trade
factories using the existing item IDs and original prices, use counts, XP and
price multipliers. It does not remove villagers or downgrade either mod.

The stopped-server restart launcher is
`gangs-chefcompat-restart-1.0.0.jar` (SHA-256
`987eb8a222e6357f755a85ade80d17723adf9ffef232d8f16c91872c355c8466`).
It requires the matching Chef's Delight and Farmer's Delight jars, installs
the compatibility mod under the world lock, and applies the verified
GoldClaim 1.0.71 mailbox/RSW map update before handing off to the existing
`gangs-goldclaim-mailbox-rswmap-restart-1.0.78.jar` chain. The combined
launcher refuses to start if a required check or installation fails.

The production Fabric Loader 0.19.3 fixture passed all nine affected trades
and an unchanged trade using the actual mod jars. Installer tests passed for
the combined update, repeat installs, changed/corrupt jars and a locked world.
Both restart launchers are uploaded; the Chef compatibility launcher is
selected as `SERVER_JARFILE`. After approval, the server started normally;
the log confirms `gangschefcompat 1.0.0` and `goldclaim 1.0.71` loaded.
Never use `/reload`.

The retired `goldclaimmap-1.0.2.jar` metadata was normalized to LF and its
Packwiz index hash refreshed after Prism reported an invalid mod file hash.
Run `scripts/Test-PackwizIndex.ps1` after `packwiz refresh` to check both
manifest hashes and Git's line-ending transformations before publishing.

# RSW chest neon rewards prepared (2026-11-08)

The two rare Neon chest rewards change from Neon Fox and Neon Owl to **Neon
Crescent Moon and Stars** (`neon_crescent_moon`) and **Neon Spirit Mask**
(`neon_spirit_mask`). Each has an independent **0.25%** bonus roll; the
trigger and loot scope are unchanged. Both items already exist in the
installed Neon Wall Wonders 11 jar and remain excluded from the Gang Shop.

GoldClaim 1.0.73 contains this server-side-only change and retains the 1.0.71
mailbox/RSW map features. No client pack update, world change, or RSW reset is
needed. A server restart is needed to load the updated GoldClaim code; do not
use `/reload`.

The prepared and uploaded
`artifacts/gangs-chefcompat-restart-1.0.2.jar` (SHA-256
`ceb7ff7e49b85c8c19616ba1606f3f1e5e92d398cb2e5d0d846767dfff7c5154`) installs
the existing Chef compatibility mod and then hands off to
`gangs-goldclaim-mailbox-rswmap-restart-1.0.80.jar` (SHA-256
`2ef28ca884025351918d61aac961cb3e9515694b6ee1b69c057dfd895596b673`).
That installer accepts GoldClaim 1.0.68 through 1.0.72, backs up the active
jar under `backups/goldclaim-mailbox-rswmap-restart-1.0.80/`, and installs
1.0.73 before continuing the existing Trials/Botania restart chain.

GoldClaim 1.0.73 is pinned in Packwiz as
`artifacts/goldclaim-1.0.73.jar` (SHA-256
`4862b7e859130ff5aaa3fd9fd3cd148cf94472c40e88f8ed6cc1ae30cf6f9b5e`).
Installer tests passed for all supported old jars, repeats, interrupted
installs, tampering, and the combined Chef/GoldClaim chain. The mod's Gradle
tests and remapped build passed. The updated Discord bridge launcher
`artifacts/gangs-discord-bridge-restart-1.0.1.jar` (SHA-256
`4a801c6667e5f5bb132e7b8235482cbc044a78e03822a3e25b9d54fb5dc3fab5`)
preserves the currently selected Discord bridge setup while chaining through
the new Chef and GoldClaim installers. All three launchers are uploaded, and
`SERVER_JARFILE` is set to `gangs-discord-bridge-restart-1.0.1.jar` for the
next startup. The selection was verified after reloading the settings page.
The live server has not been restarted.

# GoldClaim mailbox and RSW JourneyMap reset (2026-11-07)

- `/mailbox`: available to every player. Opens a six-row click-to-claim menu
  with 45 rewards per page and previous/next arrows. Click or shift-click a
  reward to receive it. Players cannot take menu icons, deposit items, or
  claim somebody else's mail.
- `/mailbox send <MinecraftUsername> <item>`: Mod, Admin and Owner (including
  inherited LuckPerms groups), or operator level 2+. The explicit permission
  `goldclaim.mailbox.send` overrides these defaults; explicit denial wins.
  Each send creates **one** item without taking an item from the sender.
- `/mailbox send all <item>`: sends one item to each UUID in the server's
  username cache plus connected players, deduplicated by UUID. Includes known
  offline players; it cannot discover names missing from that cache.
- `/mailbox send @a <item>`: normal Minecraft selector, online players only.
  Bulk sends report exact successful/failed counts and identify failed
  recipients. A failure does not undo successful recipients; do not blindly
  repeat an entire bulk send.
- Username completion includes cached offline players and connected players,
  plus `all` and `@a`. Item IDs use Minecraft's registry-backed completion.
  Use real Minecraft usernames, not Discord names or display nicknames.

Example:

```mcfunction
/mailbox send vendetta neon-wall-wonders-gwbzt3mk:neon_arcade_alien
```

If Vendetta's actual Minecraft username differs, substitute that username.
The recipient is notified on joining, or immediately if already online.
A full inventory leaves the reward in the mailbox. Mail is stored by UUID
under `<world>/gangs-mailbox/<uuid>.json`, survives restarts and name changes,
and preserves item NBT. Include this directory in world backups.
Claims save the delivered item and a receipt together in player data before
atomically removing the mailbox entry. An interrupted claim resumes without
delivering a duplicate. Storage errors are logged and shown to the player.

Validation: all 93 GoldClaim unit tests pass; the isolated Fabric mailbox
integration fixture passes with real LuckPerms. It covers public/staff and
explicit grant/deny permissions, offline send, cached name completion,
`all` including offline recipients, `@a` excluding them, exact partial-failure
counts, item persistence, menu/inventory behavior, full inventory, blocked
and stale clicks, page navigation, corrupt storage, and crash receipt recovery.
The fixture registers a test item at the giveaway's exact ID when the neon
mod is absent; it does not validate that mod's artwork or placement behavior.

Reproduce locally with an already accepted EULA in the isolated fixture
directory and the local smoke dependency/library directories:

```powershell
$env:GOLDCLAIM_MAILBOX_SMOKE = 'true'
Set-Location sources\goldclaim
.\gradlew.bat test remapJar runPolicySmoke `
  '-PsmokeModsDir=../../tmp/dragon-recovery-smoke-dependencies' `
  '-PsmokeLibrariesDir=../../tmp/projectile-smoke-libraries' `
  '-Ploader_version=0.19.3' --offline
```

Prepared release artifacts:

- `artifacts/goldclaim-1.0.71.jar`: SHA-256 `3c1af3abe852511f2fd6a432959528c16383fbec077467c5d5a8617d7caa2697`.
- `artifacts/goldclaimmap-1.0.3.jar`: SHA-256 `2d33246fb55d7151521c52cc5a65478d3fd697ff2717b0843b4ad319b0a063ea`.
- `artifacts/gangs-goldclaim-mailbox-rswmap-restart-1.0.78.jar`: SHA-256 `bbd2b2b37bffd0cdbde7da309ef2f71aee0cf04db9ad42b6042ebb7289b3c185`.

Every successful completed RSW reset selects new blank JourneyMap storage for
`multiworld:rsw`, `multiworld:rsw_nether`, and `multiworld:rsw_the_end`.
Previous map folders are retained; they are not deleted. `/wild`
(`minecraft:overworld`), other dimensions, and waypoints are unchanged. This
avoids reusing old RSW tiles; terrain rendering itself is not eliminated and
no performance improvement is promised. Clients must update GoldClaim Map to
1.0.3; a server-only update cannot rotate offline players' local files.

The 1.0.78 restart launcher checksum-verifies the active GoldClaim 1.0.68,
1.0.69, or 1.0.70 jar, backs it up in
`backups/goldclaim-mailbox-rswmap-restart-1.0.78`, and atomically installs
1.0.71 under the world lock. It handles verified interrupted installs and
continues the existing 1.0.74 Trials/Botania chain, bypassing older launchers
that would downgrade GoldClaim.

Validation: all 93 server and 16 client unit tests passed. The mailbox
integration fixture passed, covering public/staff permissions, offline
delivery, claims, persistence and crash recovery. A smoke run against the
pinned JourneyMap jar verified all three RSW paths rotate, image-cache keys
separate generations, old background writes stay pinned, and non-RSW paths are
unchanged.

The Packwiz update is published from `main`; clients can obtain GoldClaim Map
1.0.3 after GitHub Pages finishes updating. The 1.0.78 restart launcher is
uploaded and retained in the Chef compatibility restart chain described above.

Run the isolated installer tests without overwriting the prepared launcher:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File `
  scripts\hosted\Build-GoldClaimMailboxRestart.ps1 -TestOnly
```

Tests cover upgrades from all three supported jars, backups, idempotent and
interrupted installs, and refusal of corrupt payloads or unexpected/tampered
active jars. To rebuild after source changes, remove the existing generated
`artifacts/gangs-goldclaim-mailbox-rswmap-restart-1.0.78.jar` before running
the script without `-TestOnly`; it refuses to overwrite it. The build verifies
source jars, Packwiz pins, and the next launcher checksum.

# GoldClaim 1.0.69: RSW End fountain and dragon respawn bypass BetterEnd (2026-11-07)

1.0.68 did not fix the RSW End. BetterEnd (`customEndPortal=true`) sends every
`EndPortalFeature` to one per-save portal position, so the RSW fountain was
built buried at y≈58 while the fight recorded y=73. It also places its own
portal shape, which vanilla cannot find to close during a respawn, and it
replaces the crystal-ritual check with one for that shape. Results: the portal
stayed buried, stayed lit during respawns, and `/rsw dragon reset` summoned a
bare dragon with no pillar crystals.

Fixes, active outside `minecraft:the_end` only (the main End is unchanged):
- `EnderDragonFightPortalMixin` now cancels `generateEndPortal`. It removes
  every stray `end_portal` block in the central column (±8 blocks, all
  heights), then places the vanilla fountain on the surface. That fountain is
  open after a kill and closed during a respawn.
- `/rsw dragon reset confirm` now runs the vanilla respawn sequence. The
  fountain closes, and when a player reaches the island the pillars rebuild
  with lit crystals before the dragon is summoned. Kill and gateway progress
  are kept.
- Four End Crystals on the fountain rim (the vanilla ritual) are detected
  every second and start the same sequence.
- On startup an open RSW portal whose fountain is missing or buried is rebuilt.
  On the live server this moves the lit portal from y≈58 up to the y=73
  surface.

Validation: the unit tests pass. `runDragonRecoverySmoke` (with BetterEnd
loaded) covered the following:
- Reset starts the respawn with a closed surface fountain, and a buried stray
  portal is removed.
- Pillar crystals rebuild and exactly one dragon spawns.
- The portal opens when that dragon dies.
- Four rim crystals restart the respawn and close the portal.

Deploy: `gangs-end-portal-restart-1.0.76.jar`
(`scripts/hosted/Build-EndPortal2Restart.ps1`) swaps
`mods/goldclaim-1.0.68.jar` (`3c3c59e1…`) for 1.0.69 under the world lock and
keeps a backup in `backups/end-portal-restart-1.0.76`. It then hands off to
`gangs-end-portal-restart-1.0.75.jar`. Never `/reload`.
# GoldClaim 1.0.68: End exit portal always on the island surface (2026-11-07)

Vanilla places the exit fountain at the `MOTION_BLOCKING_NO_LEAVES`
heightmap top at (0, 0). That reports the world bottom when the chunk is not
loaded, and a saved location is never rechecked, so the RSW End exit portal
ended up buried. `EnderDragonFightPortalMixin` (all End fights) now runs
before `generateEndPortal`. It force-loads the centre chunks and takes the
median top solid block within 6 blocks, ignoring air, fluids, leaves,
bedrock and portal blocks. A new fountain is placed at that surface. A saved
location two or more blocks below the surface is moved there, and the old
portal blocks are removed so only one exit remains. On the first server tick
after start, `RswDragonFightService` moves an already-open buried RSW exit
portal once and saves the fight. A closed portal is placed correctly when the
dragon dies or `/rsw dragon reset confirm` rebuilds it. GoldClaim 1.0.68 also
carries the undeployed 1.0.67 dragon-recovery commands.

Validation: all 91 GoldClaim unit tests pass. `runDragonRecoverySmoke` passed
with the mixin applied (exit portal opened at y=57 on the surface, 36
`end_portal` blocks). `EndPortalRestartTest` covers install, idempotent
re-run, backup and refusal of tampered or unexpected GoldClaim jars.

Deploy: `gangs-end-portal-restart-1.0.75.jar`
(`scripts/hosted/Build-EndPortalRestart.ps1`) swaps
`mods/goldclaim-1.0.66.jar` (`82421f35…`) for 1.0.68 under the world lock,
keeps the original in `backups/end-portal-restart-1.0.75`, then hands off to
`gangs-trials-botania-restart-1.0.74.jar`. Select it as `SERVER_JARFILE`.
The change applies at the next restart; never `/reload`.

Deployed 2026-11-07 ~22:27 UTC (no players, maintenance mode on): the
launcher was uploaded with a read-back hash check and selected as
`SERVER_JARFILE`. After restart only `mods/goldclaim-1.0.68.jar` is active,
`backups/end-portal-restart-1.0.75/APPLIED.txt` exists, and the server
reached `Done (10.637s)`.

# Pack v1.1.26: Enhanced Celestials 2 notice hidden (2026-11-07)

Enhanced Celestials 5.0.3.3 (already the newest 1.20.1 build) opens an
"Enhanced Celestials 2 is here!" screen on every world join, and its dismiss
button only lasts until the next join. Enhanced Celestials 2 is published
only for Minecraft 26.x, so it cannot be added to this 1.20.1 pack.
GangsTrials 1.0.8 adds a client-only `@Pseudo` mixin
(`mixin/client/EC2AnnouncementMixin`, optional config
`gangstrials.client.mixins.json`) that cancels
`EC2AnnouncementTrigger.onLogin`, so the screen never opens. Nothing else
changes; the server keeps GangsTrials 1.0.7 (the change is client-only).

Server restart 2026-11-07 ~22:01 UTC (maintenance mode on, no players):
`gangs-trials-botania-restart-1.0.74.jar` applied. Botania, the trial
backport jars, GangsTrials 1.0.7, Gang Shop 1.0.10 and
`alexscaves-2.1.8-gangs-levelseed.jar` are active,
`backups/trials-botania-restart-1.0.74/APPLIED.txt` exists, and the server
reached `Done (11.392s)`.

# Prepared locally: Trial Chambers in RSW, Botania, Lootr chest-only chambers

Adds 1.21-style Trial Chambers (RSW overworld only) and Botania without any
shop additions. "Faithful Chambers" itself is infeasible here: it is a
CurseForge datapack whose required mod "Trials Chambers [1.20.1 Backport]" is
Forge-only. The Fabric-native **Tricky Trials Backport** replaces it and
generates real `minecraft:trial_chambers` with working Trial Spawner and
Vault blocks; Huge Structure Blocks is therefore not needed.

New packwiz entries (clients receive these on update):

- Botania 1.20.1-456 (Modrinth; Patchouli already present).
- Tricky Trials Backport 2026.1 — repacked as
  `artifacts/trickytrialsbackport-fabric-2026.1-gangs.1.jar` because the
  upstream Fabric jar misnames its mixin refmap
  (`trickytrialsbackport-common-common-refmap.json` vs the
  `trickytrialsbackport-refmap.json` its config requests), which crashes a
  production server during mixin apply (RaidMixin). MIT by Daniel Dixon
  (Dandi2k8); the repack only adds a correctly named copy of the refmap.
- Copper Age Backport 0.1.5.1-pre, Trimmed 2.1.4, Sherds API 4.0.4
  (required dependencies, Modrinth).
- GangsTrials 1.0.7 (`artifacts/gangstrials-1.0.7.jar`, client and server,
  first-party `sources/gangstrials`):
  - gates structures to an allowlist of dimensions via
    `config/gangstrials.json`. The default restricts
    `minecraft:trial_chambers` to `multiworld:rsw` for both generation
    (ChunkGenerator) and `/locate`/maps (StructureLocator).
  - replaces the backport's trial spawner loop with vanilla 1.21 behaviour:
    gradual spawning up to the simultaneous cap, total mobs scaled per
    extra player, one weighted reward per player, and ominous conversion
    during cooldown. Keys drop with `spawner_key_chance` (default `0.1`);
    other rolls give the normal or ominous consumable loot.
  - ominous item spawners fire potions, arrows, fire charges and wind
    charges downward as projectiles instead of dropping pickup items, and a
    client renderer stops the client crash.
  - wind charges knock back only on impact. Breezes target only players.
    Trial spawners get vanilla hardness and blast resistance.
  - stops the backport logging "has no detected players" every tick.
- Gang Shop 1.0.10 (`artifacts/gangshop-1.0.10.jar`): adds `botania`,
  `trickytrialsbackport`, `copperagebackport`, `trimmed`, `sherdsapi` to the
  excluded shop namespaces. The backport registers its blocks/items under
  the `minecraft:` namespace, so `config/gangshop/overrides.json` also denies
  the 34 backported ids (tuff family, crafter, heavy_core, vault, mace,
  wind charge, trial keys, discs, sherds, trims, etc.).

Lootr: new `config/lootr.json` blacklists the two loot tables used by trial
chamber barrels (`minecraft:chests/trial_chambers/corridor`,
`minecraft:chests/trial_chambers/intersection_barrel`). Chamber chests
(supply/entrance/intersection) still convert to per-player Lootr chests;
chamber barrels stay shared vanilla barrels. All other Lootr behaviour is
unchanged.

Lootr containers are now indestructible in every dimension. The `breaking`
section of `config/lootr.json` sets `disable_break` (survival players cannot
break them; creative players must sneak), disables fake-player breaking, and
sets `blast_immune`, so TNT, creepers and Supplementaries bombs leave them
intact. The `gangs_fixes` datapack adds `#lootr:containers` to
`minecraft:wither_immune` and `minecraft:dragon_immune`. This stops charged
wither skulls (Scythe of the Forlorn) and the dragon from breaking them.

Spawner and vault rewards use vanilla table ids
(`loot_tables/spawners/trial_chamber/*`, `chests/trial_chambers/reward*`) and
can be overridden later from the `gangs_fixes` Paxi datapack.

Validation (2026-11-06, isolated closed server in `tmp/testserver`, full
263-mod server side, fresh world, no players):

- Boots to `Done` with no new mixin/registry errors after the refmap repack
  (the pre-existing non-fatal necronomicon warning is unchanged).
- `/locate structure minecraft:trial_chambers` fails in `minecraft:overworld`
  and succeeds in `multiworld:rsw` (found 240 blocks from spawn).
- With a test-only config allowing the overworld, a generated chamber
  contained 16 vaults and 2 trial spawners; Lootr converted 13 chests.
- Controlled setblock tests: a barrel with the corridor table stayed
  `minecraft:barrel`; a barrel with `chests/simple_dungeon` converted to
  `lootr:lootr_barrel`; a chest with the supply table converted to
  `lootr:lootr_chest`.
- Gang Shop catalog: no `botania:`/backport entries; denied `minecraft:` ids
  removed (catalog 14464 -> 14447); prices.json gained no new-mod entries.

**Deployment status:** pack v1.1.25 is published, so clients update on their
next launch. The server installs the update on its next normal start through
`artifacts/gangs-trials-botania-restart-1.0.74.jar` (SHA-256
`bdac9539a5c8b0f4917ff97b56b39af349bf3549873fe8a69f54f81eba646c48`), which is
selected as the panel's server jar. It supersedes the never-run 1.0.73. Never
`/reload`. While the world lock is free, it:

- installs Botania, Tricky Trials Backport (repack), Copper Age Backport,
  Trimmed, Sherds API and GangsTrials 1.0.7;
- replaces Gang Shop 1.0.9 with 1.0.10;
- installs `config/gangstrials.json` and the seven new `gangs_fixes`
  datapack files;
- replaces `config/lootr.json` (the live file plus `blast_immune` and the
  trial barrel blacklist) and `config/gangshop/overrides.json` (the live file
  plus the 34 backport deny entries, `scripts/hosted/trials-botania-overrides.json`);
- replaces `mods/alexscaves-2.1.8.jar` with
  `alexscaves-2.1.8-gangs-levelseed.jar`, taken from the map-seed launcher
  already on the server (see below);
- saves the originals in `backups/trials-botania-restart-1.0.74/`.

Until the server restarts, 1.1.25 clients can crash with
`Missing registry: sherdsapi:sherd` (for example rendering decorated pots in
REI), because the server does not have Sherds API yet.

**Why the map-seed update never applied:** the 1.0.71 launcher only accepts
the v1.1.19 Alex's Caves build (`bf0065bb…`). The live server still runs the
earlier build (`f748286c…`), which was only ever updated on clients, so the
launcher refused at every restart since 2026-11-05 and logged "Update NOT
applied". The two builds differ only in the client-side
`grottoceratops_egg_template.json`, and the level-seed jar is the newer build
plus the seed patch, so 1.0.74 swaps the live jar after checking it is
exactly `f748286c…`. After that, 1.0.71 still finds no original jar, logs
that it did not apply, and hands off as before.

Every replaced live file is checked against the hash read before staging. If
any check fails nothing changes and the server starts normally. The launcher
then hands off to `gangs-oux-badges-restart-1.0.72.jar` and the rest of the
existing chain. Source, tests and build script:
`scripts/hosted/TrialsBotaniaRestart*.java` and
`scripts/hosted/Build-TrialsBotaniaRestart.ps1`.

Rollback: stop the server, delete the six new mod jars,
`mods/gangshop-1.0.10.jar` and `mods/alexscaves-2.1.8-gangs-levelseed.jar`,
copy the backed-up files back, and select
`gangs-oux-badges-restart-1.0.72.jar`.

Trial chambers only generate in newly created RSW chunks, so they appear
after the next RSW reset (or in still-ungenerated RSW areas).

# Prepared locally: new-install mismatch fix

New players imported the v1.1.13 All-in-One ZIP, still linked as the
download. It bundles 241 jars without a Packwiz manifest and pins Fabric
Loader 0.19.3, so Packwiz never removed its outdated or retired jars and
those players could not join.

- New installer: `artifacts/The-Gangs-Modpack-Installer.zip`, built by
  `scripts/Build-InstallerZip.ps1`. It contains only `instance.cfg` (with the
  auto-update pre-launch hook), `mmc-pack.json` (Minecraft and Fabric versions
  read from `pack.toml`) and the Packwiz bootstrap. No mods are bundled, so
  the first launch downloads and tracks the exact current pack. Its URL is
  stable: `https://moelotusdead6-spec.github.io/the-gangs-modpack/artifacts/The-Gangs-Modpack-Installer.zip`.
  `index.html` and `README.md` link to it. Rebuild it only when the
  Minecraft or Fabric version changes.
- Auto-heal for existing broken installs: 63 `mods/retired-*.pw.toml`
  client entries cover every jar name shipped by past release ZIPs or
  mrpacks that is no longer in the pack. Each one downloads
  `artifacts/gangs-retired-mod-placeholder.jar` (an empty jar with no
  `fabric.mod.json`) over the stale file. Fabric skips such jars ("Found
  non-fabric mods"); the isolated test server booted normally with two
  placeholders. Do not reuse a retired filename for a real mod; remove the
  matching retired entry first.

# Prepared locally: RSW dragon-only recovery (GoldClaim 1.0.67)

The 2026-11-06 live RSW End fight data had `DragonKilled=1`,
`PreviouslyKilled=1` and `NeedsStateScanning=0`, but no dragon UUID or exit
portal location. The live log recorded a legacy scan declaring the dragon
already killed. This explains the missing automatic fight; the source of the
portal blocks detected by that scan has not been confirmed.

GoldClaim 1.0.67 adds operator-only commands, usable from any dimension or
the server console:

```text
/rsw dragon status
/rsw dragon reset confirm
```

In the panel console, omit the leading `/`. Everyone must leave RSW End
before requesting recovery and stay out until its success message appears.
The command prepares the central chunks asynchronously, saves a
`rsw_dragon_fight-before-reset-*.dat` backup beside the existing fight file,
rebuilds the **closed central exit fountain**, and saves an undefeated fight
without running the misleading legacy scan. The fountain can replace blocks
in its immediate footprint; the dimension, seed and surrounding terrain are
not reset. Previous kill/reward history and remaining gateway progress are
preserved, and vanilla End fight data is untouched.

After success, enter the central island in non-spectator mode to activate
the dragon. The exit portal opens normally when that managed dragon is
defeated. The command refuses an occupied End, an ongoing RSW reset, an
active dragon respawn, a loaded living dragon or a tracked undefeated dragon
that might be unloaded. A duplicate request is rejected; if RSW changes or
a player enters while chunks are being prepared, recovery is cancelled.
Terrain preparation times out after two minutes with an explicit error.

**Deployment status:** the verified server-only jar is prepared at
`artifacts/goldclaim-1.0.67.jar`, SHA-256
`647d41b123886ccf802d683f4bf3b554066d88b09d019e75c56a8d260f502567`.
It has **not** been uploaded or selected for installation on the live server;
the existing startup launcher remains unchanged. It must be installed through
the stopped-server/next-restart deployment workflow before these commands
exist. Installing the jar does not reset a fight automatically. Do not use
`/reload`, delete RSW terrain, or run `/rsw reset` for this repair:
`/rsw reset` resets all three resource worlds.

Validation (2026-11-06): all 88 GoldClaim unit tests pass, and a clean
`build` reproduces the artifact's SHA-256 exactly. The isolated
`runDragonRecoverySmoke` fixture (`GOLDCLAIM_DRAGON_RECOVERY_SMOKE=true`, Fabric
Loader 0.19.3, seeded throwaway world) passed and wrote
`tmp/goldclaim-dragon-recovery-smoke/dragon-recovery-smoke-passed.txt`. It
verified operator and console
access, explicit confirmation, enqueue below 250ms, all refusal conditions,
player-entry cancellation/retry, exact old-state backup, fountain generation,
terrain/seed/gateway/vanilla-End preservation, immediate persistence and
reload, exactly one managed dragon, a closed portal before the defeat and 36
`end_portal` blocks after it. No live world state was modified. The
CorgiLib NightConfig error printed during fixture shutdown is a dev-runtime
artifact that occurs after the result is written. To repeat it, copy an
accepted `eula.txt` into `tmp/goldclaim-dragon-recovery-smoke`, then run:

```powershell
.\sources\goldclaim\gradlew.bat -p .\sources\goldclaim runDragonRecoverySmoke --no-daemon `
  '-PsmokeModsDir=../../tmp/dragon-recovery-smoke-dependencies' '-Ploader_version=0.19.3'
```

The dependency directory holds Multiworld, Fantasy, LuckPerms, Saro's plushie,
WunderLib, Cupboard, CorgiLib and the other `biolith-smoke-dependencies` jars.

# AFK badges and nickname nameplates (client update 1.1.24)

Gangs Oux Badges Compat 1.0.3 replaces the rank label in Essential Commands'
AFK and return announcements with the correct badge, including when a player
has a nickname or their tab entry still has the AFK prefix. Above players'
heads, it uses the nickname already sent in the player list while preserving
the badge and Minecraft's normal nameplate visibility rules.

This is a client-only update: players receive it on their next Packwiz-enabled
launch. The live server does not need a restart or `/reload`. Essential
Commands' `nickname_above_head` remains disabled: that option changes the
client's account-name field and truncates it to 16 characters, which can
interfere with scoreboard-based badges.

# Client launch fix (2026-11-05)

Polymorph 0.49.11's crafting mixin uses an `@Redirect` annotation format that
crashes MixinExtras 0.5.4, which is bundled with Fabric Loader 0.19.3. The
pack now installs the unmodified MixinExtras 0.5.5 Fabric jar from Maven
Central as a client-only mod. Fabric selects it instead of the older bundled
copy; it fixes the crash even if the current launch still uses Loader 0.19.3.

Players with Packwiz automatic updates enabled only need to launch the pack
again. The headless updater also updates Prism's saved Fabric Loader component
to the pack's 0.19.5 pin. The managed MixinExtras jar fixes launches still
using 0.19.3, so a separate manual loader change is unnecessary. No server
restart is needed.

# Safe mod updates (2026-11-05)

37 client-and-server mods and 1 client-only mod (Cinematic Respawn 1.4.3)
received patch or minor updates, including Fabric API 0.92.12, Voice Chat 2.6.27, BCLib 3.0.17 / BetterEnd 4.0.13, Farmer's
Delight Refabricated 2.5.7, Moonlight 2.16.38, Balm 7.3.44,
Puzzles Lib 8.1.36, Oh The Biomes We've Gone 1.8.2 and the Moog's structure
mods. `mods/*.pw.toml` lists the exact versions.

Held back on purpose:
- Major or alpha releases: the Spell Engine family (Spell Engine,
  Spell Power, Archers, Wizards, Paladins, Runes, Ranged Weapon API, Simply
  Swords and its add-ons), AzureLib 3, Alex's Mobs 2.2, Friends & Foes 5,
  Deeper Darker 2.0 alpha, Fisherman House 2, OpenBlocks 1.0 and
  ThreadTweak, which is for 1.20.2.
- Dependency updates held during the original update:
  - Fabric Language Kotlin 1.14.2 and Soulslike Weaponry 1.4.10 need Fabric
    Loader 0.19.5, now pinned by this pack. Soulslike Weaponry also needs
    Ranged Weapon API 2.3.
  - Hybrid Aquatic 1.7.4 needs the missing HAPI library.
  - JourneyMap 6.0.7 changed the plugin loader that GoldClaim Map hooks,
    so clients closed while loading. It was rolled back to 6.0.0-beta.5.

Each new jar's dependencies and conflicts were checked against the whole
pack. An isolated Fabric 1.20.1 server with the live server's exact 265 jars,
plus the updates, started cleanly in 116 s. The live server was stopped, not
`/reload`ed. The 37 old jars were moved to `backups/mod-updates-2026-11-05/`
and the new jars were installed. Rollback: stop the server, delete the new
jars and move the backups back into `mods/`.

# Oux Badges replace Rank Badges (pending)

Rank badges are now picture badges from **Oux Badges 6.0.0, made by oux_y
using [CreativeMode.net](https://creativemode.net)**
([mod page](https://creativemode.net/mod/oux-badges-hiec7dbm),
[license](https://creativemode.net/mod-license)). They show in chat, the tab
list and above heads. GoldClaim 1.0.66 still decides ranks automatically:
Oux_y is Owner, moderators are Mod, the OG roster is Gang and everyone else is
Drifter. Players cannot choose their own badge.

- **Pack.** `mods/oux-badges-direct.pw.toml` is the original, unmodified
  CreativeMode jar (side both). `mods/gangs-oux-badges-compat-direct.pw.toml`
  adds our client-only Gangs Oux Badges Compat 1.0.3
  (`sources/ouxbadges-compat`), and Rank Badges is removed. The compat mod
  contains no Oux code or assets. Oux 6.0.0 does not work properly on 1.20.1
  without it:
  1. Its tab-list mixin targets `drawText(..., boolean)`, but
     `PlayerListHud.render` calls `drawTextWithShadow`, so opening the game
     crashed. The compat mixin plugin rewrites that call to the equivalent
     `drawText(..., true)` before Oux's mixin applies.
  2. Its badge images are about 480x200, which is too large for the font
     atlas, so they showed as empty boxes. They are scaled to 64 px high
     while loading.
  3. Oux only decorates the one-argument `ChatHud.addMessage`, and its server
     sends badge keys before the client channel is registered. As a result,
     tab and name badges could fall back to text. The compat mod now renders
     badge-team prefixes directly from the scoreboard team, without depending
     on that packet. It also badges player chat by sender UUID, including
     Styled Chat's preformatted `<[Owner] ~Oux>` lines and nicknames, and
     badges custom (nickname) tab-list names, which vanilla draws without the
     team prefix. The text label is replaced by the glyph, and every other
     part of the line keeps its original style.
  4. It keeps the Rank Badges tab order: Owner, Mod, Gang, Drifter.

  The compatibility plugin patches Oux's tab-list crash only when Oux is
  exactly version 6.0.0.
- **Server.** `artifacts/gangs-oux-badges-restart-1.0.72.jar` (SHA-256
  `befda734de424031052c8172df52479c126c45116591265100d795884cbe2a6d`).
  Upload it next to the other launchers and select it as the server jar.
  Never `/reload`. While the world lock is free, it:
  - replaces GoldClaim 1.0.64 or 1.0.65 with 1.0.66,
  - removes `mods/rankbadges-1.0.3.jar`,
  - installs `mods/oux-badges-hiec7dbm.jar` and `config/oux-badges.json`,
  - saves the originals in `backups/oux-badges-restart-1.0.72/`.

  It then hands off to `gangs-alex-map-seed-restart-1.0.71.jar`, which
  continues through the alex-boss, passive-spawn and Mimicream launchers. If
  a check fails, nothing is changed and the server starts normally. Source,
  tests and build script: `scripts/hosted/OuxBadgesRestart*.java` and
  `scripts/hosted/Build-OuxBadgesRestart.ps1`.
- **Rollback.** Stop the server. Delete `mods/oux-badges-hiec7dbm.jar` and
  `mods/goldclaim-1.0.66.jar`, copy the jars from the backup folder back into
  `mods/`, and select the previous launcher.

# Passive Wildlife and vanilla animal spawns (2026-11-03)

- Wildlife hamsters and capybaras now use weight 12 instead of 4, a 100%
  Wildlife spawn chance instead of 50%, chunk frequency 1 instead of 3,
  and groups of 3-5 instead of 2-4. Hamsters can use dry habitats and
  capybaras can use jungle habitats, including selected modded biomes.
- Wildlife's chickadee config used an ignored field, and its jungle, mountain
  and snowy biome groups did not match many current biome names. Chickadees,
  cottonbirds, monkeys and other passive Wildlife species now have matching
  habitats. Hostile Wildlife settings were not changed.
- WilderNature no longer removes existing vanilla farm-animal spawn entries
  from forest, savanna, swamp and jungle biome groups. This restores entries
  already provided by those biomes; it does not invent new ones.
- The existing 95% attempt reduction for Critters and Companions roly-polies
  and snails and Naturalist snails remains in place by request.

Validated on an isolated Fabric server with the real chained launchers and
the updated GoldClaim, Wildlife and WilderNature mods. All three updates
installed and the server started. All 74 enabled Wildlife entities had a
loaded biome spawn entry; hamster, capybara, monkey, chickadee and cottonbird
entries and representative vanilla farm-animal entries in all four biome
groups were checked. Wildlife's normal spawn caps, terrain checks and
competition with other ambient mobs still affect how many animals appear.

## Deployment status

The live server was not stopped, restarted or `/reload`ed. Its current
configs remain unchanged; the changes apply only on the next normal restart.
The panel now selects `gangs-alex-boss-restart-1.0.70.jar`, which chains to
`gangs-passive-spawn-restart-1.0.69.jar` (SHA-256
`a209f6a8400431a6cc03ca3064f11ee32041244e846e9aae439d18525dcc7d87`), then
to the existing Mimicream launcher. All three uploaded jars were read back
and verified by hash.

The passive launcher checks the world lock and the original config hashes,
backs up both originals in `backups/passive-spawn-restart-1.0.69/`, and
installs the two complete configs. Later starts do not overwrite config edits
or the files rewritten by the mods. A failed check is logged and the launcher
continues to the Mimicream update. Source, tests and build script:
`scripts/hosted/PassiveSpawnRestart*.java` and
`scripts/hosted/Build-PassiveSpawnRestart.ps1`.

# Alex's Caves cave maps and cave biomes in RSW and the overworld (pending)

Alex's Caves 2.1.8-gangs-levelseed
(`artifacts/alexscaves-2.1.8-gangs-levelseed.jar`, SHA-256
`ec1606e1efdf43f635cf0e74a559a229e133a9f90f85c64119a9027ff421ceeb`).
Clients get it through packwiz. The server change is not live yet.

- **Cause.** Alex's Caves stores the world seed and dimension it uses to
  place cave biomes on the biome source object. GoldClaim creates
  `multiworld:rsw` with Multiworld's `NORMAL` generator, and that generator
  is the overworld's own chunk generator. So the overworld and RSW share one
  biome source, even though RSW has its own random seed. Each chunk generated
  in either level overwrote the stored seed. With the RSW pregenerator and
  C2ME's threaded generation, this happens constantly. The cave-map search
  then used whichever seed was stored at that moment. Maps failed, or pointed
  where the other level would have the biome. Chunks generated while the
  wrong seed was stored also got cave biomes in the wrong places. The shared
  Voronoi generator used by the cave biome layout was also unsafe across
  threads.
- **Fix.** The biome source now uses the seed and dimension of the level
  whose climate sampler asks for the biome. Levels are registered when they
  generate chunks and when a cave map starts searching. The old shared
  values remain only as a fallback for unknown samplers. Each lookup also
  uses its own Voronoi generator. Changed classes: `ACBiomeRarity`,
  `MultiNoiseBiomeSourceMixin`, `ChunkStatusMixin` and
  `CaveBiomeMapWorldWorker`. Everything else in the jar is byte-identical to
  `alexscaves-2.1.8.jar`, and the original mixin refmap is kept because the
  injection targets did not change. Nether and End maps still do not work;
  Alex's Caves only places its biomes in the configured overworld-type
  levels.
- **Existing terrain is not regenerated.** Chunks that were already
  generated keep their current biomes. Overworld areas that were generated
  while RSW's seed was stored may still disagree with new maps. RSW is
  generated again on its daily reset, so it is fully consistent after the
  first reset that follows the restart.
- **Validation.** A disposable Fabric server ran Multiworld, Fabric API and
  a smoke test mod (`sources/alexscaves-levelseed/src/testmod`). The test
  creates `multiworld:rsw` the way GoldClaim does, with a different seed.
  It checks every rare cave-biome sample in a ±4096-block grid for both
  levels, with the shared state set to each level in turn. It also runs a
  real cave-map search in each level with the shared state flipped to the
  other level, then generates the target chunk. With the original jar: 548
  overworld and 692 RSW samples changed, and both maps pointed at
  `snowy_plains` and `taiga`. With the patched jar: 0 changed samples, and
  the maps found `candy_cavity` in the overworld and `primordial_caves` in
  RSW at their real locations. The full launcher chain below was also run on
  that server: it swapped the jar, kept the backup, handed off through every
  pending launcher and the smoke test passed.
- **Source.** LGPL corresponding source:
  `sources/alexscaves-fabric-2.1.8-levelseed-source.zip`. Build with
  `sources\goldclaim\gradlew.bat -p sources\alexscaves-levelseed patchedJar patchedSources`.
  The published 2.1.8 source uses `net.minecraftforge` shim packages, but
  the jar uses the relocated `com.github.alexmodguy.alexscaves.forge_shim`
  packages. The patched `CaveBiomeMapWorldWorker` imports the relocated one
  so that it matches the jar.

## Deployment (not done yet)

Superseded: this launcher refused the live jar (see the trials/Botania
section above); `gangs-trials-botania-restart-1.0.74.jar` performs the swap.

`artifacts/gangs-alex-map-seed-restart-1.0.71.jar` (SHA-256
`b42f1dd8616d1b992ded7f5d399e586f8bc443edbe8f6547a84c9a27266b87b3`).
Upload it next to the other launchers and select it as the panel's server
jar; the live server must not be `/reload`ed. On the next normal start,
while the world lock is free, it:

1. checks `mods/alexscaves-2.1.8.jar` against SHA-256
   `bf0065bbe70b143fafbd7340b1938a99aaefe3ad8236b22ac6aacf277c0b2b4f`,
2. refuses to run if any other `alexscaves-<version>` jar is present,
3. saves the original in `backups/alex-map-seed-restart-1.0.71/`, and
4. installs the patched jar and verifies it by hash.

It then hands off to `gangs-alex-boss-restart-1.0.70.jar`, which continues
to the passive-spawn and Mimicream launchers. A failed check is logged and
the server starts normally with the original jar. Source, tests and build
script: `scripts/hosted/AlexMapSeedRestart*.java` and
`scripts/hosted/Build-AlexMapSeedRestart.ps1`.

Rollback: stop the server and delete
`mods/alexscaves-2.1.8-gangs-levelseed.jar`. Copy
`backups/alex-map-seed-restart-1.0.71/mods/alexscaves-2.1.8.jar` back into
`mods/` and select the previous launcher. On the pack side, point
`mods/alexscaves-direct.pw.toml` back at `alexscaves-2.1.8.jar` and its hash,
then run `packwiz refresh`.

# Alex's Caves bosses can never change blocks; boss health retuned (2026-11-03)

GoldClaim 1.0.65 (server-only, `artifacts/goldclaim-1.0.65.jar`, SHA-256
`d102e4fe1557ddff6afae3dedb4815f2b136ac70a7d9e620f557aa1f4953d6fa`).
No client update is needed.

- **No block changes, anywhere, regardless of gamerules.** The
  `mobGriefing` gamerule and Multiworld's per-world rules did not stop these
  mobs, because much of their block breaking ignores the gamerule. The
  protection covers the Luxtructosaurus, Tremorzilla (including when tamed
  and ridden), Forsaken, Hullbreaker, Magnetron and Tephra. Everything those
  entities do while ticking is wrapped in a guard that cancels every world
  block change. That covers walking, stomping, jumping, crushing, tail and
  bite attacks, the Tremorzilla atomic beam, Lux fissures, fire breath, Lux
  water-to-stone, Forsaken wall breaking, Hullbreaker breaking, Tephra
  explosions, Magnetron block stealing and nuclear bombs set off by the beam.
  Targeted mixins also cancel each known breaking method, and
  `getMobGriefingEvent` returns false for these entities.
- **Exceptions.** Tremorzilla can still lay its egg, but only into an air
  block. A victim's own death handling runs outside the guard, so graves
  still place. A dying Magnetron drops one Heart of Iron item and no falling
  blocks.
- **Maximum health:** Tremorzilla 75,000, Luxtructosaurus 50,000,
  Hullbreaker 25,000, Forsaken 25,000. Magnetron is unchanged. Each boss gets
  a persistent modifier with a fixed UUID when it loads, and keeps its
  current health percentage. Bosses that already exist are adjusted the
  first time they load. Values above 1024 need AttributeFix, which is in the
  pack.

Known limitations: the egg's bedding block is not converted, and bosses do
not trample farmland or press pressure plates. Blocks held by a Magnetron
that formed before this update are not returned when it dies.

Validated with production-remapped jars on two disposable Fabric servers
(Alex's Caves 2.1.8, AttributeFix, Fabric API 0.92.11) with
`mobGriefing=true`, running the same scenarios
(`sources/goldclaim/src/testmod/.../AlexCavesBossSmokeTest.java`).

- **GoldClaim 1.0.64:** every scenario changed blocks. The Tremorzilla beam
  changed 361 blocks, Lux fissures 1,454, natural Tremorzilla ticking 1,596
  and the Hullbreaker 232. The Tremorzilla also set off a nuclear bomb.
- **GoldClaim 1.0.65:** 0 changed blocks in all 16 arenas, including 600
  ticks of natural AI against targets. No bomb went off and Forsaken-caused
  `breakBlock` returned false. Health matched each target exactly and half
  health survived three save/reload cycles with exactly one modifier.

## Deployment (next restart; never `/reload`)

Restart launcher: `artifacts/gangs-alex-boss-restart-1.0.70.jar` (SHA-256
`01d5523cba42dd37543463a227cdfba28529639aa6978bbfff891525e2fcd836`). It is
uploaded, verified and selected as `SERVER_JARFILE` instead of
`gangs-passive-spawn-restart-1.0.69.jar`. Keep the 1.0.69 and
`gangs-mimicream-restart-1.0.67.jar` jars in the root. Each launcher runs
the next one, so every pending update is applied on the same start: Alex
boss, then passive spawn, then Mimicream, then Fabric. Source, tests and
build script: `scripts/hosted/AlexBossRestart*.java` and
`scripts/hosted/Build-AlexBossRestart.ps1`.

On the next start the launcher:
- checks the Fabric launcher and the world lock;
- refuses if there is any other `goldclaim-*.jar` in `mods/` or no
  AttributeFix jar;
- swaps `mods/goldclaim-1.0.64.jar` (checked by hash) for 1.0.65, saving the
  original in `backups/alex-boss-restart-1.0.70/`;
- hands off to `PassiveSpawnRestart` if
  `gangs-passive-spawn-restart-1.0.69.jar` has the expected hash; otherwise
  to `MimicreamRestart` if `gangs-mimicream-restart-1.0.67.jar` has the
  expected hash; otherwise it starts Fabric directly.

Expected console output:
`[AlexBossRestart] Update installed; original saved in backups/alex-boss-restart-1.0.70`,
then `Handing off to gangs-passive-spawn-restart-1.0.69.jar.` and the
passive-spawn and Mimicream lines. Later starts print
`Update already installed and verified.` On a failed check the launcher
prints `Update NOT applied; starting normally.` with a reason, and the
server still boots.

Tested end to end with all three real launchers on a copy of the test
server. The jar swap and backup worked, each launcher read its own payload
and handed off to the next, and the server booted with GoldClaim 1.0.65.

To roll back:
1. Select `gangs-passive-spawn-restart-1.0.69.jar` again.
2. Delete `mods/goldclaim-1.0.65.jar`.
3. Restore `mods/goldclaim-1.0.64.jar` from
   `backups/alex-boss-restart-1.0.70/mods/`.

# Mimicream removal and Gang Boots repair block (2026-11-03)

Server-side data only, shipped in the existing Paxi `gangs_fixes` datapack.
No jars changed and no client update is needed.

- **Mimicream removed.** Alex's Mobs' `mimicream_repair` crafting recipe
  copied items, so it is now rejected with a Fabric load condition.
  Mimicubes drop nothing, and the transmutation table's rare pool no longer
  contains Mimicream. The `gangs_fixes:tick` function clears any leftover
  Mimicream from online players' inventories. Gang Shop denies the item.
  Items already sitting in chests are only removed once a player picks them
  up, and they cannot be crafted with anymore.
- **Hemolymph Blaster** now uses a Slimeball where it used Mimicream. The
  shape and other ingredients are the same.
- **Gobber Ring of Repair** no longer repairs `gangsboots:boots_of_swiftness`.
  The boots are added to `#gobber2:ring_repair_blacklist` with
  `replace: false`, so Gobber's own entries are kept. Other items are still
  repaired.

Validated on a disposable Fabric server with Alex's Mobs 2.0.12, Gobber2
2.9.5, Gang Boots 1.0.7 and Fabric API 0.92.11:
- Fabric logged `Rejected resource of type recipes with id
  alexsmobs:mimicream_repair_recipe`.
- 500 transmutation-table rolls produced no Mimicream.
- The Mimicube loot table dropped 0 items.
- The boots matched the blacklist tag; diamond boots did not.
- The tick function and recipes loaded without errors.

## Deployment (next restart; never `/reload`)

The live server must not be `/reload`ed, so the change is applied by a
restart launcher, `artifacts/gangs-mimicream-restart-1.0.67.jar` (SHA-256
`95cc10a794dc7d4300dce62b561f23f6482b8c6a9fd0690dd0dca3966c33afd6`). It is
uploaded to the server root and selected as `SERVER_JARFILE`, replacing
`gangs-voicechat-restart-1.0.66.jar`, which has already been applied. Source,
tests and build script: `scripts/hosted/MimicreamRestart*.java` and
`scripts/hosted/Build-MimicreamRestart.ps1`.

On the next start the launcher:
- checks the Fabric launcher, the world lock, the voice-chat marker and the
  voice jar;
- installs the five new `gangs_fixes` files and the new `tick.mcfunction`;
- merges the `alexsmobs:mimicream` deny entry into the live
  `config/gangshop/overrides.json`, keeping runtime edits;
- saves the originals in `backups/mimicream-restart-1.0.67/`.

Expected console output:
`[MimicreamRestart] Update installed; originals saved in backups/mimicream-restart-1.0.67`,
then `Starting original Fabric launcher.` Later starts print
`Update already installed and verified.` If any check fails it prints
`Update NOT applied; starting normally.` with a reason, and the server boots
unchanged.

To roll back:
1. Select `gangs-voicechat-restart-1.0.66.jar` again.
2. Restore `tick.mcfunction` and `overrides.json` from the backup folder.
3. Delete the five added `gangs_fixes/data/{alexsmobs,gobber2}` files.

# Simple Voice Chat 2.6.25 prepared for the next restart (2026-11-03)

Adds [Simple Voice Chat](https://modrinth.com/mod/simple-voice-chat) 2.6.25
(Fabric 1.20.1, official Modrinth release) to clients and server: 48-block
proximity voice plus optional private groups. Players without the mod can
still join; they just have no voice. Nothing on the live server was changed
while preparing this.

## Networking: no host input needed

- The server config uses `port=-1`, which makes voice chat listen for UDP on
  the Minecraft port number (25565). Pterodactyl/Wings forwards every
  allocation for both TCP and UDP, so no new allocation or support ticket is
  required.
- This is only safe because server query (which also uses UDP) is off:
  live `server.properties` has `enable-query=false`. The launcher refuses to
  install voice chat if query is enabled on the game port or Geyser is present.
- Blank `voice_host` makes clients use the same address they joined with, and
  blank `bind_address` uses `server-ip=0.0.0.0`.
- Optional alternative: the panel allows 5 allocations and only 1 is in use.
  You can add a second port in **Network**, then change `port=-1` to that port
  in `config/voicechat/voicechat-server.properties`. This takes effect on the next start.

## Restart launcher

`scripts/hosted/Build-VoiceChatRestart.ps1 -LiveServerProperties <copy>`
downloads the official jar (SHA-256
`314765c54a4967a971836469c8ba0a31ff0718f418d54bb770fef8a97f3f1036`), runs
`VoiceChatRestartTest` and writes
`tmp\voicechat-restart\gangs-voicechat-restart-1.0.66.jar`. The mod is
All Rights Reserved, so the launcher is **not** committed or published here;
it is only uploaded to the private server.

On start, the launcher does the following:
1. Checks `fabric-server-launch.jar` is the expected file (SHA-256 `6f921315…0028`).
2. Takes the `world/session.lock`, so it never changes a running world.
3. Requires the claim-trust 1.0.65 `APPLIED.txt` marker.
4. Refuses to continue if another `voicechat*.jar` or a different voice chat config already exists.
5. Atomically installs `mods/voicechat-fabric-1.20.1-2.6.25.jar` and the config.
6. Writes `backups/voicechat-restart-1.0.66/APPLIED.txt`.

On later starts it only verifies the jar, because the mod rewrites its own
config. If any check fails it logs
`[VoiceChatRestart] Voice chat NOT installed; starting normally.` and starts
the server unchanged, so it cannot cause downtime. The launcher then hands off
to the original Fabric launcher, and it also replaces
`gangs-claim-trust-restart-1.0.65.jar`, which only verified already-installed files.

## Arming (only step that touches the server; no restart)

1. Upload `gangs-voicechat-restart-1.0.66.jar` to the server root and confirm
   its SHA-256 matches the build output.
2. In **Startup**, set the server jar file to `gangs-voicechat-restart-1.0.66.jar`.
3. Publish client pack v1.1.21 (push to `main`). This is safe at any time,
   because the server does not force the mod.

## After the restart

- The console shows `[VoiceChatRestart] Voice chat installed` and then the
  voice chat server starting on port 25565.
- Two players with the mod press `V` to open voice chat; the connection icon
  should not show a cross. Test talking within 48 blocks and joining a group.
- If clients cannot connect, UDP is not reaching the server. Use the
  allocation alternative above.

## Rollback

Delete `mods/voicechat-fabric-1.20.1-2.6.25.jar` and `config/voicechat/`,
then set the server jar file back to `gangs-claim-trust-restart-1.0.65.jar`.

Sources: [official server setup](https://modrepo.de/minecraft/voicechat/wiki/server_setup),
[hosted-server requirements](https://modrepo.de/minecraft/voicechat/wiki/server_setup_mc_hosting),
[server configuration](https://modrepo.de/minecraft/voicechat/wiki/server_config).
# Claim trust and Neon 11 installed (2026-11-03)

After the staging described below, the owner started the server. It reached
`Done`, and live hashes matched GoldClaim 1.0.64 and Neon 11. The backup marker
confirmed installation; the old jars were absent. This update is already
installed and is not part of the pending voice-chat preparation.

`gangs-claim-trust-restart-1.0.65.jar` (SHA-256
`9270d5dccf87cd95dab8ba467f315fb84e254ccea7470baf7e309df65bf01d9b`) was
uploaded to the server root, read back with a matching hash, and selected as
`SERVER_JARFILE`, replacing `gangs-neon-loot-restart-1.0.64.jar`. The server
was not stopped or restarted; the update applies on the next restart.

Before the change, the live files were read and hashed: GoldClaim 1.0.63
(`7d665590…e49e`), Neon 8 `neon-wall-wonders-gwbzt3mk (10).jar`
(`a0b36248…58cc`), the 65-entry kit tag (`65e946b2…ed11`) and
`fabric-server-launch.jar` (`6f921315…0028`). Version 9 was a discarded
update and was never used on the server.

On start, while `world/session.lock` is not held, the launcher:

- refuses to change anything if any of those files differ, or another active
  GoldClaim or Neon jar exists;
- backs up the originals and live `config/gangshop/overrides.json` to
  `backups/claim-trust-restart-1.0.65/`;
- installs `goldclaim-1.0.64.jar`, `neon-wall-wonders-gwbzt3mk.jar` (V11) and
  the 87-entry kit tag, then removes the 1.0.63 and Neon 8 jars;
- adds the 32 missing Neon `denyItems` entries to the live shop overrides
  without changing any other line (no Neon prices are added);
- verifies the result, writes `APPLIED.txt`, and starts the original Fabric
  launcher. Later starts verify the installed files and start normally.

Expected console line: `[ClaimTrustRestart] Update installed; originals saved
in backups/claim-trust-restart-1.0.65`. If it reports a refusal instead,
nothing was changed. Select `gangs-neon-loot-restart-1.0.64.jar` again to
start as before.

Rollback after it applied: stop the server, restore the four files from the
backup folder, delete `mods/goldclaim-1.0.64.jar` and
`mods/neon-wall-wonders-gwbzt3mk.jar`, and select
`gangs-neon-loot-restart-1.0.64.jar`. Neon signs placed from the 22 new
designs would be lost by rolling back Neon.

The client pack (v1.1.20) was published at the same time. Clients with Neon 11
can join the Neon 8 server before the restart; after it, clients must update.

# Neon Wall Wonders 11.0.0 prepared (2026-11-03)

The original CreativeMode download `neon-wall-wonders-gwbzt3mk.jar` is
version **11.0.0**, SHA-256
`0c9fcc4a8d8468b477f11214efdf8220bfd3e3402b7d56478caeda84efc26f29`.
Its 87 item models include all 65 in the pack's version 8.0.0 jar plus 22
new IDs. The existing weekly and monthly neon kit tag contains all 87; none
are added to the Gang Shop. The local shop deny list covers all 87 and ten
additional IDs found in version 9.

**Version 9 compatibility:** A separate version 9 download has ten neon IDs
that are absent from version 11: `neon_adventurer_backpack`, `neon_campfire`,
`neon_community_emblem`, `neon_enchanted_forest`, `neon_explorer_compass`,
`neon_moonlit_mountains`, `neon_rustic_cabin`, `neon_sunset_trail_marker`,
`neon_treasure_chest`, and `neon_wilderness_lantern`. If version 9 was ever
used on a server or in a world, those blocks and items may be lost on upgrade.
Back up the world and resolve their absence in the upstream mod before
loading that world with version 11.

This update is prepared locally only: the running server, its startup
selection and the public Packwiz manifest were not changed. At a future
coordinated maintenance window, back up the world and live shop configuration,
verify the installed Neon version, and install the new jar, kit tag and
shop-deny entries together before starting. Merge the neon deny entries into
the current live shop configuration rather than replacing unrelated settings.
Keep only one Neon Wall Wonders jar on the server and each client; clients and
server need the same mod version. Do not publish the client update before the
server is ready for it.

The historical all-in-one builder and its server installer still target
GoldClaim 1.0.44 and older bundled mods. The builder now refuses to create a
current release ZIP, and the installer refuses to downgrade newer GoldClaim
versions. Neither is a deployment method for this update.

# GoldClaim claim-permission update prepared (2026-11-03)

GoldClaim 1.0.64 was built with stricter claim interaction protection:
interact trust can use controls such as levers, buttons, elevators and
pressure plates, while containers and machines including composters remain
owner/full-trust only. The new `/claim trustlist` command shows trusted
players and their permission level in the claim where it is run. The new
`/claimblocks` command reports used and remaining claim blocks for the current
dimension. Direct item placement and bucket use are also checked at claim
boundaries. This update does not add protection against cross-claim piston
movement, fluid flow, hoppers, or other automated changes.

The local artifact is
`artifacts/goldclaim-1.0.64.jar` (SHA-256
`bfed5f9a22681b235d792d6809b4f59c103547a3a6ded5218986b6bde77e7b8b`).
Packwiz metadata points at this checksum-pinned artifact. The historical
1.0.63 artifact was restored from the checksum-verified
`gangs-neon-loot-restart-1.0.64.jar` payload; live files were not re-read.
This update was not installed or activated on the live server.

Before a future coordinated restart, check the selected server startup
launcher as well as the active mod and configuration files. The previously
selected Neon loot launcher expects GoldClaim 1.0.63 and its earlier kit
files; it will refuse an unexpected GoldClaim 1.0.64 jar or changed kit
files. Use a verified deployment and startup selection instead, with exactly
one GoldClaim jar, after backing up the current server files.

## Fiw join allowance and crash recovery (2026-11-01)

Fiw's server-side `timeout_seconds` is now **120**, increased from 60.
This gives slower clients more time to submit the required verification report;
it does not disable verification or require a client update. A longer timeout
does not guarantee that a slow or incompatible client can join.

The server crashed with `OutOfMemoryError: Java heap space` at its 9 GiB heap
limit after sustained lag. The crash report identifies where the error was
observed, not the allocation or mod that exhausted the heap. The memory
problem remains unproven and may recur; the Fiw timeout change is not a fix
for it. After a later independent start and stop, the server logged that all
dimensions were saved; this does not prove that all pre-crash progress survived.

With the server stopped, the existing Fiw configuration was backed up to
`backups/fiw-timeout-120-20261101/config.json` (SHA-256
`a439ded292076820dea603bb700b2ce2cb3a655db303ed6a9c4ce6c01bb6cea4`).
Only the timeout value was changed; the installed file's SHA-256 is
`c481fb4576afb643d1079f6b8ac488e991089915124e9df27b84fc5f49f85512`.
The original `gangs-neon-loot-restart-1.0.64.jar` launcher remains selected.
The approved recovery start reached `Done`, Fiw loaded, and the Minecraft
status handshake succeeded with players reconnecting.

A console-only Spark health snapshot at 12:52 reported 20 TPS, 3.9 GB used
of the 9.0 GB Java heap, and 3.6 GB in old generation after the last GC.
The panel's roughly 10.2 GiB container-memory figure is not the same as
used Java heap. This snapshot does not establish whether memory will grow
again. No heap dump or remote profile was created.

One successful Fiw verification produced 19 Teleport Optimizer
`requestTeleport` preload messages at the same position in eight seconds.
The optimizer can skip or deduplicate preload work but logs the message
regardless, so these messages alone do not prove repeated chunk loading or
identify the cause of the heap exhaustion. No optimizer change was deployed.

To roll back, stop the server and change only `timeout_seconds` back to 60.
Use the backup for reference; restoring the entire old file could overwrite
later exemption or monitoring changes. No experimental client scanning
modification was deployed.

## Neon loot rewards live (2026-10-31)

The 1.0.63 launcher failed safely before applying anything because the live
monthly kit table had been edited since staging (`File changed since staging`).

`gangs-neon-loot-restart-1.0.64.jar` (SHA-256
`ddae35da627805be68569a955d629fa2b921ce6e99e0e753bac5f3925ab398ca`) replaced
it. It keeps every existing monthly pool, preserves the file's UTF-8 BOM,
appends the two-roll neon pool, and refuses malformed JSON before writing.
Tests include a dry run against the exact live monthly table (10 pools
preserved, neon pool added).

It was uploaded (hash read back), selected as `SERVER_JARFILE`, and the server
was started. The installer applied: GoldClaim 1.0.63 is the only active
GoldClaim, the neon tag and all kit tables are installed, and the previous
files are in `backups/neon-loot-restart-1.0.64/` (monthly backup
`966da7af…8cf7`). The server reached `Done` and players joined.

Live now: one random neon sign per weekly kit, two per monthly kit, and Neon
Fox / Neon Owl each at a 0.5% independent chance per Lootr chest generation.
Neon signs remain denied in the Gang Shop. The launcher is idempotent, so it
can stay selected; rollback restores the files in the backup directory.
# Prepared next-restart update

## Neon Wall Wonders staged (2026-10-31)

The original `neon-wall-wonders-gwbzt3mk (10).jar` (mod version **8.0.0**)
is uploaded to the hosted server's `mods/` directory. Server download
readback verified SHA-256
`a0b36248530bfcbc398167b8cb7cade47d494053167822f33d2abe17d42158cc`.
It loads on the next normal restart. No power action, reload or console
command was sent, and the existing `gangs-gameplay-restart-1.0.62.jar`
startup selection was not changed.

The matching **v1.1.17** client update is published through Packwiz.
Close Minecraft and press Play in the same auto-updating Prism instance
before rejoining after restart. Manual update, attribution and rollback:
[Neon Wall Wonders update](v1.1.17.md).

## Player completion, sponges, carver borders and End libraries (2026-10-30)

The prepared launcher is `gangs-gameplay-restart-1.0.62.jar`.
Host upload SHA-256 `819df708acd9b85551c86d11739a242f252da8ba37981eb8a5762373113c7237`
and persisted `SERVER_JARFILE` selection were read back and verified.
The server remains running on its existing installation; no restart, stop,
Minecraft reload or console command was sent. The update applies on the
owner's next normal restart.
It upgrades the currently installed GoldClaim 1.0.61, BCLib 3.0.14 and
Better End 4.0.11 to **GoldClaim 1.0.62, BCLib 3.0.16 and Better End 4.0.12**.
It also updates only the two UUID-specific Fiw exemptions for **Oux_y**
and **Rootamiss**. Other players still undergo verification; claims, banned
items, world borders and ordinary permissions remain enforced for everyone.
AntiXray's existing configuration is unchanged.

- Player-name word arguments without their own completion provider now
  suggest online players, including claim admin commands and their aliases.
  Prefix matching is case-insensitive. Existing command-specific suggestions,
  entity selectors, player profiles and home-name suggestions are preserved.
- Sponge absorption budgets double from 64 to 128 water blocks **per pass**,
  retaining vanilla reach, waterlogging handling, dry/wet conversion and
  neighbor updates. Vanilla can trigger additional passes during placement;
  the isolated per-pass baseline and new limit were both measured.
- Alex's Mobs' shattered dimensional carver portal resolves its destination
  inside the destination world's current border with a three-block safety
  margin. This applies before destination loading, including saved portals
  and portals whose border shrinks later. Ordinary dimensional carvers,
  vertical destinations and unrelated teleport commands are unchanged.

The installer verifies the original Fabric launcher, all three current mod
hashes and the exact existing Fiw configuration before writing anything.
It refuses an active world lock, unexpected duplicate mod versions or
changed inputs, backs up originals to `backups/gameplay-restart-1.0.62/`,
and is safe to repeat or resume after an interrupted installation.
It does not replace shop prices, recipes, rewards, terrain or other configs.
The prior GoldClaim fixes remain byte-identical except for the shared border
helper's public visibility and the three new mixins.

Production-mapped integration tests pass with the actual updated libraries,
Alex's Mobs 2.0.12 and Fiw 2.2.0: all claim completion paths, mixed-case
prefixes, unchanged home suggestions, baseline/new absorption counts,
wet/dry behavior, million-block portal exits in all four directions,
shifted/shrinking borders, unchanged ordinary portals and UUID-only bypasses.
The restart installer regression tests also pass, including exact backups,
idempotency, interrupted recovery, world-lock and changed-file rejection.
GoldClaim continues compiling against the pinned older compatible End APIs;
the new upstream jars require a newer Loom toolchain for development remapping,
so compatibility was validated with their unmodified production jars instead.

**Clients must update both End libraries before rejoining after restart.**
Use `artifacts/The-Gangs-End-Client-Update-20261030.zip`: close Minecraft,
replace the two old jars with the supplied new jars, and keep only one
version of each enabled. GoldClaim is server-only and is not in that ZIP.
The pack metadata is updated locally; this is not a published pack release.

Rollback before restart: select
`gangs-alex-weapon-restart-1.0.61-mining-20261029.jar` again.
After installation, stop the server, restore the three original mod jars and
Fiw configuration from `backups/gameplay-restart-1.0.62/`, remove the three
new mod jars, and restore the old launcher selection. Clients must likewise
restore their old BCLib/Better End pair when rolling the server back.

## Pending-login damage protection prepared locally (2026-10-30)

The live log recorded a player suffocating before the automatic hub transfer
completed. GoldClaim now blocks damage while that transfer is pending, covering
Fiw verification and the settling delay. Existing hub invulnerability and PvP
rules are unchanged. The change and focused tests are local only; it has not
been built into the active host jar or deployed.

## Chipped material removal and near-instant SELL caps (2026-10-29)

The owner selected all Chipped copper, iron, gold, diamond, emerald and
netherite/ancient-debris material variants, including raw/storage blocks and
iron bars. 389 explicit Chipped IDs are denied shop-wide, so neither the
category UI nor search can bypass the removal. Ordinary vanilla materials
and raw storage blocks remain available unless previously denied separately.
Material families come from installed Chipped tags plus material-specific ID
patterns. Diamond-patterned wood/glass and other unrelated decorative shapes
are not diamond resources and are retained.

The confirmed mining rule is **diamond tools, no enchantments or Haste,
at most 0.5 seconds (10 game ticks)**. An isolated local registry measurement
covered 15,825 block items using registered hardness, tool mining speed and
harvest suitability. All Chipped listings were measured. The best of bare
hand and diamond pickaxe/axe/shovel/hoe/sword was used, standing on the ground
out of water, using each block's default state. This includes stone (6 ticks),
cobblestone/logs (8), grass (3) and netherrack (2); deepslate (12) and obsidian
(188) do not qualify directly.

11,908 eligible, non-denied, positive-price stored entries have literal SELL 1
overrides. Dependent recipes propagate reductions, changing 12,273 SELL prices
in total. BUY prices and all existing zero-price entries are preserved.
The live pre-edit snapshot contained four owner changes since the prior
deployment, including netherrack BUY 10 / SELL 1; those BUY edits are retained.
No SELL price increases. Non-block items are not classified as mineable blocks.

The owner approved a whole-dollar batch exception: if ingredient SELL cost
would force an output below 1, all outputs may remain at the minimum 1.
There are 1,202 such modeled recipes. Otherwise the combined output SELL
value cannot exceed ingredient SELL cost. All 16,898 fully priced recipes
were independently checked, including that output SELL value does not exceed
ingredient BUY cost. Reductions cannot introduce a new purchase/resale profit
route because every BUY is preserved and every SELL is unchanged or lower.
This is not a guarantee against unrelated mod mechanics or accepted trades.

`Apply-ShopMiningRules.py` generates the explicit denies/caps from installed
resources and measured properties. Use `Balance-ShopPrices.py --sell-percent
60 --sell-caps <generated-caps.json> --previous-sell-report <previous-report.json>
--allow-batch-floor` with the usual resource/condition/reference arguments to
propagate only downward. The batch relaxation is opt-in and permits excess
output value only when every output is exactly SELL 1.
`moddedBlocksSellMultiplier` is explicitly 1: the shop's default multiplier
of 2 applies to item overrides and would otherwise turn literal SELL 1 into
SELL 2 for modded blocks. Existing stored non-overridden prices bypass this
multiplier and remain unchanged except for the calculated reductions.

New restrictions SHA-256:
`72361b4129384752aa5f321eb1b54c68a7e4cf3a8c1153587d49481a420635f1`.
New formatted prices SHA-256:
`45f577dee51aeaff47f9183e675642a0ed03950e19d2004d97f7b87cafe28da5`;
canonical prices SHA-256:
`330ece1876167b215d18b29a85325b723e9b0d11e04c3affbe69d73c837e7015`.
Backup filenames:
`config/gangshop/overrides.pre-mining-20261029.json` and
`config/gangshop/prices.pre-mining-20261029.json`.

The matching launcher is
`gangs-alex-weapon-restart-1.0.61-mining-20261029.jar`, SHA-256
`bc442669bf18bf3a56c175de53af26d78429e92737de7ad3753025f81f91f75d`.
Compared with the original 1.0.61 artifact, only its embedded shop overrides
and payload hash manifest differ; executable classes, event rewards and all
other payloads are byte-identical. Installer regression tests pass. Selecting
this matching launcher is necessary because the original verifies the old
shop-override hash even on an already-applied installation. Do not select the
old launcher with new overrides; rollback requires restoring both the old
override backup and old launcher selection together.

Deployment is live and verified: shop-only reload logged at 17:04:11; read-only
price checks confirmed SELL 1 for stone, netherrack, grass, oak logs and a
Chipped barrel, with anvil unchanged at BUY 1,005 / SELL 279. All 11,908 caps,
389 added denies, the complete canonical price hash, existing bans/category
settings and matching startup selection were checked. Live JSON formatting
was rewritten by the shop; its raw price SHA-256 is
`9fa91f4198459c5dc59d0df21cc07b28e610d73cc28ae96df589a6eed12fce6f`.
33 pricing regressions and the installer regression suite passed. No power
action or Minecraft `/reload` was sent; server uptime continued increasing.
Only the two temporary config uploads were removed; backups and the selected
launcher remain on the host. The server had already completed its owner's
normal 1.0.61 restart before this task began.

## Per-player event rewards: GoldClaim 1.0.61 launcher (2026-10-29)

Panel `SERVER_JARFILE` now selects `gangs-alex-weapon-restart-1.0.61.jar`
(SHA-256 `39a11b0a753b1c7b86999c45980b09a2d7e8867d54179091d40a1b7524864249`,
uploaded and read back from the host). It supersedes
`gangs-alex-weapon-restart-1.0.60-shop-20261029.jar` and ships everything
that launcher did (TPA fixes, shop overrides `8c43bfac…b70b`, recipe tags, cave
configs). The only payload differences:

- `mods/goldclaim-1.0.61.jar` (`b1347eaf…2211`) replaces 1.0.60; class diff
  against 1.0.60 is limited to `KitService` and the `gangskit event` command.
- New `config/paxi/datapacks/gangs_kits/data/gangs/loot_tables/events/reward.json`
  (`b04611a3…65eb`).
- `config/randomcollections/config.json` (`1c13a133…aa5d`) adds the
  `event_bow_staff` and `event_trinket_gem_totem` pools; the original host file
  (`5d243ca3…cc12`) is saved to `backups/alex-weapon-restart-1.0.61/`.

The installer writes these two event files even though 1.0.59 is already
applied; everything else must already match, exactly as before. Live shop
`prices.json` edits are not part of the payload, so `/gangshop reload` work is
unaffected. Installer regression tests pass, including changed-collections and
conflicting-event-table rejection.

Use `/gangskit event @a` (op level 2). Each player gets their own roll, using
`SecureRandom`, of the monthly kit contents plus 10–12 smelted Mythic Metals
ingots, 3 extra plush boxes, 1 extra golden plush box (2 total) and a 10%
chance at one of the three gang swords. Do not use `/loot give @a` for events:
it rolls once and gives everyone identical loot.

Rollback before restart: set `SERVER_JARFILE` back to
`gangs-alex-weapon-restart-1.0.60-shop-20261029.jar`. After restart: restore
`goldclaim-1.0.59.jar` and `config/randomcollections/config.json` from
`backups/alex-weapon-restart-1.0.61/` and delete `goldclaim-1.0.61.jar`.

## SELL payout flow correction (2026-10-29, after BUY correction)

The owner selected **60% of BUY, capped by ingredient SELL values**.
This supersedes the unchanged-SELL policy of the BUY-only step below.
Targets round down to whole dollars, retaining the existing minimum SELL 1.
The existing integer recipe solver now maximizes SELL toward these hard caps
without changing BUY, enabling disabled entries or modifying removed
Galosphere entries. Every modeled recipe's combined guaranteed output SELL
value must not exceed its cheapest ingredient SELL cost, including alternative
tags, batch yields, reversible conversions and multiple guaranteed outputs.
This also bounds multi-step crafting resale without repeatedly adding premiums.

13,337 stored SELL entries change (13,336 increases, one decrease); no BUY
price changes. Anvil is **BUY 1,005 / SELL 279**: its 60% target is 603, but
its ingredients sell for `3 * 81 + 4 * 9 = 279`, so the ingredient cap applies.
Iron ingots remain SELL 9 and iron blocks SELL 81 because the reversible
nugget recipes constrain their whole-dollar resale ratios. These are ceilings,
not a promise that every finished item pays exactly 60% of BUY.

Validation: 27 regression tests pass. The integer optimization reached the
exact optimum (zero gap); an independent numeric check passed all 16,898
fully valued recipe constraints and percentage ceilings. 589 recipes lack
complete priced inputs/outputs and 568 resource records are unsupported or
inactive, so those paths remain explicitly outside certification.

Generate from the BUY-only catalog using
`--sell-percent 60 --prices <premium-prices.json>
--buy-reference-report <premium-report.json> --resources <resources.json>
--conditions <conditions.json> --output <prices.json> --report <sell-report.json>`.
Generated SHA-256:
`af3719f0bfe279c7d9ced8dd43e012f2283e7c44641a83d0360ccd48f2ac4288`;
canonical JSON SHA-256:
`a789369f501f871b56f9e1c977d70d49b90d26975ad798f1be17579583a80d42`.
Live deployment backs up the BUY-only catalog to
`config/gangshop/prices.pre-sell-flow-60-20261029.json` and uses only
`gangshop reload`. Restrictions and category buying settings are unchanged.
Live verification confirmed the reload at 15:49:16, canonical catalog hash,
read-only in-memory anvil/iron/log prices and continuously increasing uptime.
The shop rewrote JSON formatting; live raw SHA-256 is
`147c302b360631634edda04b4830457d31522c15d0a715169cf5fb5962c8e12d`.
The temporary upload was removed, both price-step backups retained, and the
selected next-restart launcher is unchanged.
The three already-identified multiplication recipes still require the next
normal restart to activate their staged fixes. Villager trades remain
intentionally allowed; this is not a claim that every money exploit is closed.

## Crafted BUY pricing correction (2026-10-29, supersedes initial pricing rule)

The owner requested ingredient BUY cost plus 20%, replacing the earlier
crafted-price ceiling. `Balance-ShopPrices.py --crafted-premium` applies this
to the cheapest modeled recipe, including tag alternatives, ingredient counts,
batch yields and upstream crafted BUY prices. Integer prices round upward.
Existing BUY prices are floors; SELL payouts and disabled BUY entries are
unchanged. Thus this correction cannot make an existing shop purchase/resale
route more profitable. METALS and FOODS buying remain disabled.

The owner approved an exception for reversible material conversions: preserve
equal material value, rather than charging 20% in both directions. Only exact
inverse single-ingredient conversions with matching baseline material values
are grouped, including compression/unpacking and interchangeable variants.
Their cheapest external manufacturing route receives the premium once; all
members retain their material ratios, using whole-dollar material units.
Rounding that shared unit can exceed 20%. Tool recycling is not an
equivalence exception. Closed crafting cycles with no obtainable entry remain
baseline-priced primary market sources and are identified in the report.

The correction changes 5,987 stored BUY entries. Anvil BUY is now 1,005:
`(3 * 243 + 4 * 27) * 1.20 = 1004.4`, rounded up. SELL remains 12.
The earlier 670 example used the old iron BUY prices; iron itself has now
been repriced from its processing ingredients. Other examples: oak planks
BUY 6, oak button BUY 5 (the installed woodcutter makes five from a log),
and piston BUY 119. Removed listings are not re-enabled.

Validation: 21 regression tests, an independent check of 7,298 priced entry
components, and 16,898 fully valued recipe SELL constraints passed. No SELL
payout changed and no BUY price decreased. The scan modeled 16,872 recipes
for this correction; 568 unsupported/inactive records and 615 recipes with
missing ingredient values or multiple guaranteed outputs remain explicitly
reported rather than assigned speculative prices. There are 81 unrooted
market-source groups (96 item/reference IDs); these are not certified
manufacturing paths. This is not a guarantee against every modded exploit.

The generated price file SHA-256 is
`87725862ea48759a96723af7c589b5548ce339e7ecf32a588bdaddc55ebc5344`;
canonical JSON SHA-256 is
`9332bb859a5733b29d1796400e29473fa40c93abde33917d2436bdd3931aa96e`.
Reproduction requires the immutable pre-premium price snapshot, the extracted
installed resources, condition flags and original solver report. Use
`--crafted-premium --prices <pre-premium-prices.json> --resources <resources.json>
--conditions <conditions.json> --baseline-report <original-report.json>
--output <prices.json> --report <premium-report.json>`.
Do not use the already-premium catalog as a fresh baseline: that compounds
market-source floors and material-unit rounding on subsequent runs.

Live deployment backs up the old catalog to
`config/gangshop/prices.pre-crafted-premium-20261029.json` and activates only
with `gangshop reload`, never Minecraft `/reload` or a power action.
Prices are an external configuration file, not embedded in the selected
restart launcher, so that launcher does not need rebuilding for this change.
The three recipe-loop overrides still wait for the next normal restart.

## Live shop exploit restrictions (2026-10-29, after pricing audit)

The owner approved removing all Fortune-sensitive ore listings, confirmed
profitable block-drop source listings, and the four tall flowers. Villager
trades remain intentionally allowed. Raw-metal storage blocks are not ores
and are unchanged. Shop restrictions are not world-item or crafting bans.

The updated `denyItems` covers 87 Fortune-sensitive ore IDs verified against
the installed vanilla/mod loot tables (including IDs already denied), nine
source blocks and four flowers: 100 selected IDs total. Source blocks are
amethyst clusters, sea lanterns, ender chests, gravel, Regions Unexplored silt/
peat/chalk/argillite grass blocks and Biomes We've Gone lush grass blocks.
Sunflower, lilac, rose bush and peony are removed entirely, because this shop
has no per-item sell-disable setting and zero-price selling consumes items.
Existing prices, buy-category settings and previous bans remain unchanged.

Backup: `config/gangshop/overrides.pre-arbitrage-removal-20261029.json`.
New restriction SHA-256:
`8c43bfac5043c0fef442ba956271125451a8a6511c7ad4e7861adc18db9bb70b`.
Activation uses only `gangshop reload`; no Minecraft `/reload` or power action.
Live verification confirmed the shop-only reload at 14:34:54, all 100
selected denies, unchanged price-file hash and category settings, and a
running server without resetting uptime.

The pending launcher was updated with owner approval to
`gangs-alex-weapon-restart-1.0.60-shop-20261029.jar`, SHA-256
`31b7499cc00d6dab4d980db054a4530acd9c2e73dd07352598c9fa93ee927428`.
Its executable classes and all non-shop payloads are byte-identical to the
previous 1.0.60 launcher; only the embedded shop restrictions and payload
hash manifest differ. Installer regression tests passed both baselines,
repeat/resume, original backups, locked worlds, changed configurations,
conflicting tags, duplicate mods and tampering.
Rebuild with `scripts/hosted/Build-AlexWeaponRestart.ps1 -OutputName
'gangs-alex-weapon-restart-1.0.60-shop-20261029.jar'`.
The original artifact is retained as the historical fixture baseline.
Do not select the original 1.0.60 launcher with the new restrictions:
its shop hash check will reject them. If rolling restrictions back before
restart, also restore the matching previous launcher selection.

The three stone/limestone/copper recipe-loop fixes remain staged, not active.
Temporary choices, not applied: (1) leave them until the normal restart;
(2) temporarily remove all involved stone/cobblestone, limestone/cobbled
limestone and copper raw/ingot/storage listings, restoring them after
restart; (3) suspend shop access until restart. A price adjustment alone
cannot stop a resource-multiplication loop while retaining positive payouts.
Villager-trade arbitrage is accepted by the owner, so the shop must not be
described as eliminating every repeatable money source.
The later requested 20% crafted-buy premium was separate from this restriction
deployment; the superseding correction is documented above.

## Live shop prices; recipe-loop fixes await restart (2026-10-29)

The live price file was backed up to
`config/gangshop/prices.pre-recipe-balance-20261029.json` before replacing it.
Only `gangshop reload` was used to activate prices. The server confirmed
`Gang Shop reloaded (catalog + prices).` and rewrote the price file with the
same semantic SHA-256 as the validated catalog:
`c5b08343119468292e0567a3d5b4cb0999fdde32416b21c6b2e2d8b5639dfe2c`.
No Minecraft `/reload`, stop, restart, world reset or power action was sent.
Read-only price commands confirmed the effective in-memory values for oak
logs ($10 sell / $20 buy), oak planks ($2 / $4), bone blocks ($9 / $18) and
tin ingots ($9 / $18). The zero-priced foods, bans and buy-category settings
were preserved, and server uptime continued increasing.

- [Screenshot targets](../../scripts/shop-price-targets.json) cover 273 IDs
  already present in the shop's price table. Galosphere is ignored. Another
  30 requested boat/raft or ore-variant IDs are absent from this shop table;
  no new listings or unavailable ore variants were invented.
- [Prices](../../config/gangshop/prices.json) change 14,709 stored entries.
  Buy prices are twice sell prices, with a minimum $2 buy / $1 sell for
  priced entries. Existing zero-priced foods stay zero; foods and metals
  buying remain disabled. Item bans, category settings, category allowlists
  and overrides are unchanged.
- Targets are starting values, not unconditional markups. Prices account
  for actual input quantities, batch outputs, cheapest tag alternatives,
  multi-step recipes, stonecutting, smithing, log stripping, Chipped
  exchanges and the highest alloy-forge yields. Fuel, labor and tool wear
  are not charged. Reversible storage recipes constrain both directions;
  bone blocks, for example, equal nine bonemeal reference units.
- Raising old crafted-item markups must not inflate ingredients. The
  integer solver first minimizes price increases needed to keep every
  modeled output above the minimum, then fits the requested prices.
  Some screenshot values therefore change substantially.

Three approved overrides are already on disk in the live `gangs_fixes`
datapack, but **are not active until the owner's next normal restart**:

1. `farm_and_charm:mincer/cobblestone`: one stone returns one cobblestone,
   not two.
2. `conditional:farm_and_charm/mincer/cobbled_limestone_from_mincer`:
   one limestone returns one cobbled limestone, not four.
3. `farm_and_charm:mincer/raw_copper_from_copper_ingot`: disabled using a
   false Fabric load condition. Normal ore processing and forge bonuses
   remain unchanged.

Without these fixes, mincing/smelting or mincing/forging can multiply the
same resource indefinitely. No positive price can satisfy ingredient-only
limits around such a loop. The owner explicitly chose immediate shop-only
activation with these three temporary exceptions until restart. The
previously selected restart installer and its existing payload/configuration
hashes were not changed; these three new recipe paths do not replace its
payload files or datapack metadata.

Validation: 11 focused tests pass and all 17,218 modeled recipe or exchange
constraints pass exact integer checks. A separate pass over the persisted
catalog checks 16,898 fully valued recipes, the minimum, spread, protected
entries and all four new pack-index hashes. The audit does not pretend that
unavailable inputs cost zero: 468 recipes have no complete priced ingredient
path and are reported separately. Other skipped resources include inactive
integration recipes, deliberately empty uncraftable tags, custom conditions,
fluid/NBT/dynamic recipes and acquisition mechanics that are not item
crafting. Their costs are not certified by this audit.

Repricing tooling:
[Balance-ShopPrices.py](../../scripts/Balance-ShopPrices.py) and
[Test-ShopPrices.py](../../scripts/Test-ShopPrices.py) require
`scipy==1.17.1`. Capture the current price table and active mod filename/size
inventory before using them. Extract resources with `--minecraft`,
`--inventory`, `--archive`/`--mods`, `--datapacks` and `--resources`.
Use `--extra-resources` for separately inspected live jars not in local
archives. Then supply `--prices`, `--resources`, `--conditions`, `--output`
and `--report` to balance. Custom condition booleans must come from the
actual host configuration, not assumed defaults. This run verified
`mythicmetals:nuggets_enabled`, `mythicmetals:anvils_enabled`,
`farmersdelight:vanilla_crates_enabled` and
`seasonsextras:is_season_messing_crops` as true.

To roll back prices, restore the backup and use **only** `gangshop reload`.
To cancel the pending recipe changes, remove only the three recipe overrides
listed above before restarting. Do not select an older restart installer.

## Staged on host: exact teleport destinations and player autofill (2026-10-28)

GoldClaim 1.0.60 is embedded in the uploaded
`gangs-alex-weapon-restart-1.0.60.jar`, SHA-256
`f1379b4231e048643bb6f152f90e533a5d95687549d48dddc10a05d70cfcd3ae`.
The panel's saved `SERVER_JARFILE` now selects this installer.
No power action, reload or console command was sent.

Read-only inspection confirmed that the earlier 1.0.59 update had already
been applied: its completion marker exists and the active jar matches
`c212e89e0700dcbb3a84b9c5fcc173e17eb5de0d9c4901888f47a9ada055a808`.
All 39 baseline/payload readback checks passed. The installer supports this
already-applied baseline as well as the earlier pending 1.0.57 baseline;
it does not attempt to replay old configuration migrations over 1.0.59.

- `/tpa B`: A lands at B's exact dimension, position, yaw and pitch when B
  accepts. This is the same saved space, not an adjacent landing block.
- `/tpahere B`: B lands at A's exact dimension, position, yaw and pitch when
  A sent the request, even if A has since moved away or changed dimensions.
- Neither command adjusts the landing to avoid hazards. Players choose
  whether the destination is safe. Existing dimension/reset restrictions,
  request expiry and death/disconnect cancellation remain in place.
- Both commands suggest other online players after a space and filter
  typed prefixes case-insensitively. Chat prompts describe the timing.
- Terrain preparation freezes the appropriate snapshot; movement while it
  loads does not retarget the teleport.

On the next normal restart, the installer verifies the original launcher,
world lock, exact existing mod/configuration hashes and embedded payload,
backs up the active 1.0.59 jar under `backups/alex-weapon-restart-1.0.60/`,
installs only GoldClaim 1.0.60 on this baseline, and launches original Fabric.
Existing recipe tags, shop, cave configs and Command Limits are verified
and left unchanged. Repeated starts verify the result; interrupted updates
resume without replacing the original backup.

Before activation, cancel by restoring `SERVER_JARFILE` to
`gangs-alex-weapon-restart-1.0.59.jar` (the previously selected, already-applied
installer), or use `fabric-server-launch.jar`. After activation, stop first,
restore the backed-up 1.0.59 jar, remove `mods/goldclaim-1.0.60.jar`, and
select original Fabric startup. Keep exactly one active GoldClaim jar.
Older unapplied installers must not be selected.

Validation: the focused real-command teleport fixture passes both timing
rules, exact coordinates/facing, dimension changes before acceptance,
movement during preparation, duplicate/death cancellation and online-player
autocomplete. Cold enqueue was 17.1059 ms (required <250 ms), with 36 ticks
continuing and a longest preparation tick of 196.7562 ms (required <1000 ms).
The isolated runtime used the existing CorgiLib and NightConfig dependencies
and excluded the unmapped compile-only Fiw jar via a test-only Gradle init
script; production dependencies were unchanged. Installer fixtures cover
both baselines, repeated starts, interrupted recovery, exact backups,
locked worlds, changed configurations, duplicate mods and tampering.
The live teleport/autofill behavior awaits activation at the owner's restart.
Rebuild with `scripts/hosted/Build-AlexWeaponRestart.ps1` after building and
copying GoldClaim 1.0.60 into `artifacts/`.

## Staged on host: recipes, Wabbajack, staff locate and future worldgen (2026-10-28)

Uploaded and SHA-256 readback verified
`gangs-alex-weapon-restart-1.0.59.jar` in the host root:
`9866cbe15ebe5c6927f129c47502ac3f9eec5a17d3dda5c6c4bbabad33694cac`.
The panel's saved `SERVER_JARFILE` is now that installer, superseding the
unapplied 1.0.58 installer. No power action, console command or reload was
sent. The server remained running with increasing uptime; active GoldClaim
1.0.57, Command Limits 1.0.0, shop, datapack metadata and all six cave
configs retained their original hashes.

On the next normal restart, before Fabric loads, the installer:

1. Verifies the original Fabric launcher, existing datapack metadata,
   GoldClaim 1.0.57, Command Limits 1.0.0, shop, six cave configs and all payload hashes.
   Refuses an occupied world lock, unexpected mod version or conflicting
   target file rather than overwriting unknown changes.
2. Backs up the exact old mods, shop and six cave configurations under
   `backups/alex-weapon-restart-1.0.59/`.
3. Installs GoldClaim 1.0.59 and Command Limits 1.0.1, denies the Wabbajack
   in the shop, adds 29 recipe tags and enables RSW in six cave configs.
   GoldClaim includes the coastal terrain protection described below.
   Writes `APPLIED.txt` only after verification.
4. Starts the original Fabric launcher with the original arguments.
   Repeated starts verify the completed installation; interrupted installs
   can resume without losing the original backups.

GoldClaim 1.0.59 bans only `soulsweapons:withered_wabbajack` in addition to
the existing bans. Its recipes and item commands are rejected; new stacks
and saved copies in inventories, entities and nested containers are emptied
as they load. Other Soulslike weapons remain unchanged. This removes the
problem weapon, not the mod, and does not attempt to repair previously
created terrain or client rendering artifacts. Stack removal persists in
subsequent saves; restoring the old mod does not restore deleted weapons.

Validation: all 79 GoldClaim unit tests pass; installer fixtures cover exact
backups, repeat starts, interrupted recovery, live-world lock refusal,
changed launcher/mod/shop/cave configs, conflicting tags, duplicate mods, missing shop
configuration and post-install tampering. Offline recipe validation scans
551 recipes and resolves all 118 common-tag ingredient references. An isolated
production-mapped Fabric server passed 288 real surface-rule evaluations across
all three Expanded Ecosphere presets, checked the restored locate command tree,
and stopped itself. Live crafting and activation await the owner's restart.

To cancel before restarting, set `SERVER_JARFILE` back to
`fabric-server-launch.jar`; no active content has been replaced yet.
After installation, stop the server before rollback: restore the old mod
and shop plus all six cave configs from the backup, remove
`mods/goldclaim-1.0.59.jar`, `mods/commandlimits-1.0.1.jar` and the 29 newly
added tag files, and restore normal Fabric startup. Keep only the restored
GoldClaim 1.0.57 and Command Limits 1.0.0 jars active. Do not select any of the
older historical next-restart installers.

### Staff locate and Alex's Caves in RSW

Command Limits 1.0.0 cancelled vanilla `/locate` registration entirely.
The 1.0.1 compatibility build removes only that disabling mixin; 11 unrelated
files remain byte-identical. GoldClaim requires operator level 2 or the
primary/inherited LuckPerms groups `mod`, `moderator`, `admin` or `owner`.
Ordinary players are denied. Vanilla biome, structure and POI locate remain
intact; no client update is required.

All six live Alex's Caves configs previously allowed only `minecraft:overworld`.
Add `multiworld:rsw` to magnetic caves, primordial caves, toxic caves, abyssal
chasm, forlorn hollows and candy cavity, preserving every existing distance,
rarity and noise threshold. This enables future generation in RSW Overworld
only, not its Nether/End. Existing chunks are not regenerated, and this does
not certify caves already present in the saved world.

### Future beach terrain protection

Both reported RSW biomes are from Expanded Ecosphere 3.2.4:
`wythers:gravelly_beach` near (-1476, 63, 54) and
`wythers:tropical_beach` near (2681, 63, -872).
A read-only saved gravel chunk (-93, 3) has ground top Y=62 in all 256
columns. The mod's DEFAULT and FORCE_LARGE_BIOMES resources contain a
24-biome surface rule replacing terrain at Y>=63 with air, including these
beaches. This explains the sea-level cutoff; individual floating edge blocks
were not independently traced.

GoldClaim independently excludes six coastal biomes from that exact air-cut
rule: coastal mangroves, black beach, tropical beach and gravelly beach in
`wythers`, plus vanilla beach and snowy beach. The other 18 river/ocean/lake
cases are unchanged. Existing sand/gravel surface rules and terrain noise
remain intact. Expanded Ecosphere's upstream jar is not modified or redistributed.

Only newly generated chunks after activation benefit. Existing flat areas
and floating remnants are untouched. This removes artificial clipping; it
does not force every naturally low-lying beach to become hilly.

### Recipe tag compatibility

Prepared 29 additive item tags in the existing `gangs_fixes` datapack.
Alex's Mobs Continued 2.0.12 uses newer `c:` ingredient paths that are
missing in this Fabric 1.20.1 pack; Alex's Caves 2.1.8 retains several
unsupplied `forge:` ingredient paths. A recipe can therefore be displayed
without accepting the expected vanilla ingredient in a crafting table.

- Restore netherite ingots for Straddleboard and Dimensional Carver,
  iron nuggets for Enderiophage Rocket, sticks for Maraca, Shark Tooth
  Arrow and Tendon Whip, and vanilla glass for Rainbow Glass.
- Supply Alex's Caves' missing wooden barrel, concrete, dye, diamond,
  clear glass, gravel, gold nugget, stick, gold block and redstone block
  ingredient tags. All 16 dye/concrete colors are covered.
- Use `replace: false` throughout, retaining other mods' tag additions.
  Recipe shapes, quantities, outputs and intentional bans are unchanged.
- Existing release packaging and the stopped-server installer already
  include `gangs_fixes`; no mod jar or client update is needed for a
  server-side datapack installation.

Offline regression check (use a local extracted pack's mod directory):
`powershell -NoProfile -ExecutionPolicy Bypass -File scripts\Test-AlexRecipeTags.ps1 -ModsDirectory <mods-directory>`.
This checks common-tag resolution and expected vanilla ingredients against
the bundled recipes, including the original Straddleboard shape/output;
it is not a live crafting-table test.

The tag fix itself needs no client update. The combined restart payload
includes the server-only GoldClaim update for Wabbajack removal.

## Final reopening deployment (2026-10-27)

With approval, gracefully stopped production and backed up the existing
`world/ledger.sqlite` (1,982,406,656 bytes), `config/ledger.toml`, original
Ledger jar and GoldClaim 1.0.56 together. No SQLite WAL/SHM/journal siblings
were present in the stopped world directory. Host-side archive:
`backups/pre-reopening-20261027-ledger-goldclaim.tar.gz` (494,744,964 bytes).
This is a stopped backup, not a live database integrity certification.

Installed GoldClaim **1.0.57** and Ledger **1.2.8+gangs.compat.1**, replacing
only those two active jars. Original jars remain disabled alongside them.
Both uploads were SHA-256 verified before activation. Startup reports both
new versions and `Initializing Ledger 1.2.8+gangs.compat.1`.
Maintenance remains enabled for the owner's reopening decision.

Live checks after the first startup:
- `Done (10.354s)` and maintenance active confirmed.
- Owner confirmed arrival at `(0, 68, 0)` with terrain visible, and both
  `/rsw` and `/hub` working normally.
- Join log: Fiw verification passed at 16:49:40; exactly one hub transfer
  followed at 16:49:41. Earlier repeated `requestTeleport` messages were
  verification freeze corrections, not repeated automatic hub transfers.
- With approval, placed one stone at `(0, 300, 0)` in each of
  `minecraft:overworld` and `multiworld:pvp`, guarded by loaded/air checks.
  Both dimension-filtered Ledger searches returned the exact placement.
  Both blocks were restored to air; both break searches returned the cleanup.
  Temporary force-load tickets were removed; neither chunk had been
  force-loaded before the checks.
- Graceful shutdown at 16:54:03-04 saved all dimensions and exited with no
  missing-world/worker failure or Kotlin Duration linkage error in that run.
  Stopped post-test database/config/log backup:
  `backups/post-reopening-audit-test-20261027.tar.gz` (478,364,672 bytes).
  Final startup reached `Done (10.304s)` at 16:58:10 with maintenance active.
  At 16:58:31-32, all four scoped searches returned the original placement
  and cleanup records in their respective worlds, confirming persistence.
  No missing-world/worker failure or Kotlin Duration linkage error was found.
- The next owner join again passed verification at 16:58:48 and transferred
  once to hub spawn at 16:58:49.
- A scoped older-history query for owner block placements over the prior
  seven days returned no results. It does not certify completeness of old
  history; the original stopped backup is retained.

Ledger's repair registers a missing world in the same logging transaction
and replaces two removed experimental Kotlin Duration calls with stable API
calls. It leaves the database, schema, existing IDs, configuration and Kotlin
runtime in place. The original missing-world failure could drop audit actions;
those historical missing records cannot be recovered by this repair.
Production-mapped fixture tests cover actual vanilla/Multiworld actions and
queries, missing-world recovery, both shutdown paths, restart persistence,
SQLite integrity and foreign-key checks. These are fixture results, not
claims about live database integrity.
The LGPL corresponding-source bundle accompanies the patched jar in
`artifacts/` and is uploaded to the host's `backups/` directory; see
[ARTIFACTS.md](../../ARTIFACTS.md).

## Reopening repair: GoldClaim 1.0.57 RSW entry (2026-10-27)

The October 26 watchdog trace stops in `RswEntrySearch.advance`, called from
`/rsw`. Despite returning a future, `getChunkFutureSyncOnMainThread` waits for
terrain on the main server thread. The existing generic teleport preparation
already avoids this trap, but RSW's safe-ground search still used it.

GoldClaim **1.0.57** queues RSW entry without loading terrain in the command,
and reuses `TeleportChunkArea` to prepare a ticketed 3x3 arrival area through
the nonblocking chunk request invoker. Search ticks yield while chunks load;
safe-ground checks and the final transfer run only after the area is ready.
All completion/cancellation/failure paths release tickets. Terrain work has
the same explicit two-minute timeout as generic teleport preparation.
Duplicate requests, reset generation and player/world validity checks remain.
No world reset, terrain replacement or client update is needed.

Validation: all **76 unit tests** pass; production-mapped Fabric on an
initially unloaded RSW destination verifies enqueue below **250ms**,
**120** waiting ticks, longest preparation **89.64ms** (required <1000ms),
one safe cross-world arrival, duplicate rejection and deferred cancellation
after player death. The previous login/hub ordering repair is retained.

Kit investigation: the two failed legacy datapack functions call `rc` and
`kits resetusage` during early command parsing, which reaches LuckPerms before
its verbose handler initializes. The inspected live Monthly SkiesKits action
instead calls `gangskit monthly`, backed by GoldClaim's Java kit service.
These legacy function load errors alone do not prove a broken current claim
path. Existing player claim/cycle state has not been changed.
All four live kit configurations were confirmed to call the Java path.
The existing production-mapped SkiesKits integration test passes all four
actual reward claims, validates registered reward items and verifies
duplicate/ineligible/full-inventory failures do not consume claims. No
player's live kit was claimed or reset for this check.

## Installed: GoldClaim 1.0.56 login/hub ordering (2026-10-27)

After the host repaired startup, both Oux_y and Rootamiss reproduced a
login-position conflict. GoldClaim transferred them to the hub around one
second after joining; Fiw 2.2.0 then repeatedly restored the coordinates
captured before verification. Those corrections do not restore the original
dimension. Rootamiss's old coordinates (699, 89, 1421) were therefore applied
inside the hub, away from its built area. Rootamiss confirmed that `/hub`
after verification restored terrain.

GoldClaim **1.0.56** pauses its automatic hub countdown while Fiw reports the
player frozen. Once released, the existing 20-tick settling delay runs and
the player transfers once to the configured hub spawn. It does not disable
verification, repeatedly teleport players or change Fiw's freeze state.
Without Fiw installed, the previous login behavior is retained.
Disconnects still discard pending transfers. Manual travel and hub item
restrictions are unchanged.

Validation:
- All **76 unit tests** pass; main and integration source compilation pass.
- Production-mapped Fabric with the unmodified Fiw 2.2.0 jar verifies no
  transfer during a freeze longer than the old hub countdown, the full
  post-release delay, exactly one cross-dimension transfer, exact destination,
  stable position for another 30 ticks and server chunk tracking.
- The same production test passes with Fiw absent, including optional-class
  loading and the original 20-tick countdown.
- These server-side tests do not certify actual client terrain rendering.
  Production affected-player verification is recorded below.

With approval, the server was stopped, the new jar installed and read back
with SHA-256
`5227f39e47aedb447270e47892c788d1b4ef1eb8e514051e8a5816285cfee447`,
then startup was requested. Previous jar preserved exactly as
`mods/goldclaim-1.0.55.jar.disabled-before-1.0.56`
(SHA-256 `b7d814fa2b95f4be621e9458bcc7f59880aa2584039b551589e8b73cdc8b5663`).
Maintenance mode, other mods, saved worlds, player data and startup settings
were not edited. No client update is needed.
Startup verification confirmed `goldclaim 1.0.56`, `Done (11.452s)` and the
panel's running state. The user confirmed Rootamiss rejoins at the hub spawn
with terrain rendering. The corresponding server log shows verification
passing at 16:05:42 and the single automatic hub teleport at 16:05:43,
after verification rather than during the freeze. Fiw's correction messages
while verification is pending remain expected.

## Startup blocker and join verification timeout (2026-10-27)

The hosted JVM exits before Fabric starts because the host-managed startup
command requires `-javaagent:/home/container/dmc-sidecar.jar`, but that file
is missing. The console reports `Error opening zip file or JAR manifest
missing` and `agent library failed to init: instrument` (exit 1, not an
out-of-memory exit). The customer startup variables do not expose this agent
argument. DedicatedMC must restore its agent or remove the broken argument;
do not reinstall the server or reset worlds to address this failure.

Separately, the October 26 running log confirms repeated Fiw verification
timeouts exactly ten seconds after joining, including late reports and
players who passed verification on retry. With approval, changed
`config/fiw-mods-api/config.json`'s `timeout_seconds` from 10 to 60 on the
stopped server and in the repository. The exact original is saved on the host
as `config/fiw-mods-api/config.json.before-timeout-60-20261027`; readback
confirmed that only the timeout changed. Monitoring, staff alerts, report size limits and required client
verification remain unchanged. Clients do not need an update for this
server-side timeout change.

The timeout increase addresses confirmed premature kicks, not a verified
fix for every report of an invisible hub. Startup and actual player
login/chunk rendering still need verification after the host repair.

## Hotfix applied: GoldClaim 1.0.53 restart-loop fix (2026-10-24)

GoldClaim 1.0.52 crash-looped the hosted server. Its lunar migration threw
`Missing Enhanced Celestials forecast for multiworld:rsw` on the first world tick,
and the panel restarted the server about every four minutes.

**Fix**
- GoldClaim **1.0.53** defers the migration (and logs one warning) while a
  world has no forecast, instead of throwing.
- It was installed live as `mods/goldclaim-1.0.53.jar`
  (SHA-256 `0a5820f381d5e6d2d65fea9c836fcd2a0df8c452ba5de322191508349802bdfe`).
  `goldclaim-1.0.52.jar` was removed.
- `SERVER_JARFILE` is back to `fabric-server-launch.jar`. The 1.0.52 installer has
  already applied the datapack events; its backup stays in
  `backups/next-restart-goldclaim-1.0.52/`.

**Verification**
- The production-mapped smoke test passes on a fresh world.
- The hosted server is stable after restart.

## Next restart: RSW Blood Moons actually load (2026-10-24)

**Cause**
- The host had a stale, untracked 3-file copy of `gangs_fixes` at
  `global_packs/required_data/gangs_fixes`.
- Global Packs registers it with the same pack ID as the 24-file Paxi copy,
  and it is registered last, so it replaced the Paxi pack.
- Since at least 2026-10-19 the host therefore never loaded the Paxi-only content:
  - Enhanced Celestials event overrides: Wild kept Blood Moons.
  - The RSW dimension settings: RSW had no forecast, "lunar events are
    disabled for this world".
  - True Ending RSW-End functions and advancement.
  - BetterEnd Lootr convert tags.
  - The empty furniture-bin loot table.
  - The `gangs:rsw_nether` dimension type.

**Staged fix**
- The stale copy was moved to
  `backups/global_packs-gangs_fixes-stale-20261024`. No other file changed.
- Its `load` actions (`keepInventory false`, nickname and graves-list
  permissions) are already applied in Java by GoldClaim's `runGangsFixesLoad`.
- The fix applies at the next restart, because the Enhanced Celestials
  registries are dynamic and load only at startup.

**After the restart, expect**
- RSW: Blood, Super Blood, Blue, Super Blue, Harvest, Super Harvest and Super moons.
- Wild: the five non-blood moons only.
- GoldClaim 1.0.53 performs the one-time RSW forecast recompute.
- Check with `execute in multiworld:rsw run enhancedcelestials lunarForecast`.

**Verification**
- Reproduced locally: the production fixture plus Global Packs 19.3.6 and the
  stale copy fails exactly as the host does.
- With the copy removed, the full smoke test passes:
  - all seven RSW moons activate;
  - Wild keeps five non-blood events;
  - claim blast protection is intact.

**Rollback:** move the folder back into `global_packs/required_data/` while the
server is stopped.

**Note:** `global_packs/required_data/gangs_hub` likewise shadows the
repository's Paxi `gangs_hub`. The host copy is newer (it adds barrier/clear
functions and a straw statue recipe disable), so it was left in place.

## Next restart: cleanup, cannon claim protection and RSW moons (2026-10-24)

Server-only GoldClaim **1.0.52** and five Enhanced Celestials datapack
overrides are packaged in `gangs-claim-lunar-restart-1.0.52.jar`.
No public client-pack update is required.

- Ground-item cleanup runs every **15 minutes**, measured by wall clock,
  instead of five. Existing one-minute, thirty-second and final 10..1 warnings,
  item totals and non-item exclusions are unchanged.
- Supplementaries **3.1.44** bombs (normal, blue and spiky) and cannonballs
  cannot destroy blocks or containers in player/admin claims. Protection
  checks each affected block, not the shooter or blast origin, so firing
  from outside a claim, ownerless/redstone shots and boundary-straddling
  explosions cannot bypass it. Unclaimed blocks retain normal destruction.
  Entity damage is not disabled. The existing PvP terrain-preservation rule
  also applies to these custom explosions.
- RSW **Overworld** now has all seven Enhanced Celestials events: Blood,
  Blue, Harvest and Super Moons, including all three super-colored variants.
  Wild retains its Blue/Harvest moons, their super variants and ordinary
  Super Moons, but no Blood/Super Blood Moons. Nether/End worlds are not
  assigned moon cycles. Existing event probabilities, night spacing,
  full-moon restrictions, clear-weather requirement and effect values remain
  unchanged.
- Existing RSW data already allowed both Blood Moon variants, but excluded
  the five other events. Those events now explicitly include `multiworld:rsw`
  while retaining `minecraft:overworld`. Definitions are based on the
  unmodified [Enhanced Celestials 5.0.3.1 release](https://modrinth.com/mod/enhanced-celestials/version/bGoMMYXA);
  their visuals, loot and mob settings are otherwise unchanged.
- A one-time, per-world saved-state migration rebuilds RSW's persisted
  100-day forecast so the new event pool takes effect immediately. It also
  removes any historical queued Blood Moons from Wild without changing
  Wild's other scheduled events/history. New RSW worlds receive the same
  migration after a normal resource-world reset. This does not reset terrain,
  change the time/weather, force a moon tonight or alter natural-spawn rules.

Validation: all **76 unit tests** and both development and
**production-mapped Fabric** integration runs pass. Tests cover all bomb
variants/cannonballs, claimed stone and chest inventories, vertical coverage,
inside/outside origins and mixed protected/unprotected affected-block lists.
Native Enhanced Celestials verifies the exact seven/five event pools, activates
every RSW moon, checks both Blood Moon monster multipliers and tests stale
forecast migration. The production run launches through the actual restart
installer and original Fabric launcher. Separate installer tests cover exact
backup, repeat startup, interrupted installation, live-world locking and
refusal of changed/corrupt/conflicting files or duplicate active GoldClaim jars.
These are isolated tests, not certification of every production mod interaction.

Payload SHA-256:

| File | SHA-256 |
| --- | --- |
| `artifacts/goldclaim-1.0.52.jar` | `743a81154fec5e668ef37ae50bd22dec9c80ac3682d482c61d73d026d664bd4c` |
| `artifacts/gangs-claim-lunar-restart-1.0.52.jar` | `c34f1478c75ef75c9fbdf59f58104445cd6b87b61144e707e1ff09a46a6dada5` |

Build with `scripts/hosted/Build-ClaimLunarRestart.ps1`. The launcher embeds
the new mod and five JSON overrides, verifies the original launcher, pinned
Supplementaries/Enhanced Celestials versions and existing Blood Moon/RSW
settings, then acquires the world lock before writing anything.
Original GoldClaim 1.0.51 is saved to
`backups/next-restart-goldclaim-1.0.52/goldclaim-1.0.51.jar`.
Existing configs are not overwritten: conflicting new event files abort the
installation. Permissions, other mods and saved world blocks are untouched.

Hosted staging is complete: the uploaded launcher was read back and its
SHA-256 verified, then **Server Jar File** was set to
`gangs-claim-lunar-restart-1.0.52.jar` for the next normal start.
Final readback confirms the server is still running GoldClaim 1.0.51 and
only the original two lunar overrides are active. It installs before delegating
to `fabric-server-launch.jar`. No stop/start/restart or datapack reload is
sent; running GoldClaim remains 1.0.51 until restart.
After successful startup, the wrapper may remain selected (it verifies an
already-applied installation), or normal Fabric startup can be restored.

To cancel before restart, restore Server Jar File to
`fabric-server-launch.jar`; no gameplay payload has yet been installed.
To roll back after installation, stop the server, restore that startup setting,
move only GoldClaim 1.0.52 out of the active mods folder, restore the verified
1.0.51 backup, and remove only the five newly installed non-blood event JSONs
listed above. Keep Blood Moon/RSW settings and all saved worlds/player data.

## Installed while stopped: Vanish 1.5.5 for Minecraft 1.20.1 (2026-10-23)

Requested as a server-only addition, not a public client-pack update.
Source: the user's downloaded `vanish-1.5.5+1.20.1.jar` (Drex, MIT,
Fabric mod ID `melius-vanish`). The original unmodified jar is prepared in
`artifacts/vanish-1.5.5+1.20.1.jar`.

SHA-256:
`80615c026bffc24832616b99ad44c2a74c17d2fdf0eaaca9c85aa77b51f23010`.

Declared requirements are Minecraft 1.20 through 1.20.1, Java 17+, Fabric
Loader 0.15.10+ and Fabric API. Player Data API, Server Translations API,
Placeholder API and Fabric Permissions API are bundled. The host already
has Fabric API, Fabric Permissions API 0.3.1, LuckPerms 5.4.102 and the newer
compatible Placeholder API 2.1.4. No second standalone copy of the bundled
libraries should be installed. No existing Vanish or conflicting Styled Chat
jar was found in the host's active mod list.

Keep upstream defaults and existing live LuckPerms groups unchanged:

- `vanish.command.vanish`: `/vanish` and self enable/disable.
- `vanish.command.vanish.other`: change another player's vanish state.
- `vanish.command.vanish.reload`: reload Vanish configuration.
- `vanish.feature.view`: see vanished players.

These checks fall back to vanilla operator level 2 when no explicit permission
is configured. A moderator group name alone does not grant these nodes.
Do not grant vanish permissions to the default/public group.

The mod generates `config/vanish.hocon` on first start. Defaults include an
action-bar status, disabled chat and `/msg` while vanished, hidden-from-mobs
behavior, prevented pickups/collisions and fake join/disconnect messages.
Invulnerability is **off**; chunk loading remains enabled. No custom live
configuration has been written.

Install only after the user stops the server and offline state is verified.
Upload the checksum-verified original jar, retain normal Fabric startup and
all existing jars, and verify the uploaded bytes before enabling it. No client
installation or world migration is required. Do not stop or restart the
running server as part of preparation. Full production login/rendering and
compatibility with every installed mod require confirmation after installation;
custom command/tab/map integrations may have their own visibility behavior.

Regression entrypoint: `VanishSmokeTest` using
`GOLDCLAIM_VANISH_SMOKE=true` and the existing `runPolicySmoke` task.
The Loom development fixture needs nested bundled libraries exposed as test
dependencies recursively; production Fabric loads those from the original jar.
The final isolated Fabric run passed with GoldClaim 1.0.51, GangSales 1.0.3,
Gang Shop and real LuckPerms 5.4.102: command registration, ordinary-player
denial, permission-granted self toggle, hidden-from-ordinary-observer behavior,
explicit view permission, command-tree serialization, second-toggle visibility
restoration and default configuration generation. Synthetic players are bound
to LuckPerms' login session data before testing its Fabric permission provider.
This is a targeted integration check, not a full production-modpack certification.

After the user stopped the server, verified offline state, uploaded the original
jar as an inactive `.pending` file, read it back and checked SHA-256, then
renamed it to `mods/vanish-1.5.5+1.20.1.jar`. Read back the active file and
verified the same SHA-256 again. Exactly one Vanish jar is present.
GoldClaim 1.0.51 and GangSales 1.0.3 remain installed; startup remains
`fabric-server-launch.jar`. No permissions, configuration, worlds or other
mods were changed. The unchanged original jar is the only new runtime payload;
no GoldClaim update was needed for the test-only fixture additions.

**Server left offline; no start/restart was sent.** The next normal start loads
Vanish and generates its default configuration. Production login and visibility
still need confirmation. To roll back, stop the server and rename only
`mods/vanish-1.5.5+1.20.1.jar` to a non-`.jar` suffix; retain generated
configuration/player state unless intentionally resetting it.

## Installed while stopped: RSW Waystones and command/teleport recovery (2026-10-23)

With the hosted server verified **offline**, installed server-only GoldClaim
**1.0.51** and GangSales **1.0.3**, replacing GoldClaim 1.0.49 and GangSales
1.0.2. GoldClaim 1.0.51 includes the locally prepared 1.0.50 command/teleport
fix and the RSW Waystones policy below. The public Packwiz release is unchanged.

The user explicitly chose **prevent future generation/use, preserving existing
blocks**, not removal of saved Waystones. All three RSW dimensions now reject
Waystones generation through `ChunkRegion`, in addition to existing loaded-chunk
placement rejection, block interaction/item-use rejection, and inbound/outbound
Waystone teleport event cancellation. This closes the protochunk generation
gap. RSW chunk-load removal is disabled, and RSW entries are excluded from
the existing cleanup plan, including when an older plan is resumed. Existing
RSW blocks and registered destinations are left untouched, but cannot be used.
Wild/other-world policy and the separate historical legacy-dimension cleanup
are unchanged.

Installed files, read back from the host and SHA-256 verified:

| Active jar | SHA-256 |
| --- | --- |
| `mods/goldclaim-1.0.51.jar` | `42d7878c3c550bcb3f8a6053f087bdb69df8b5ade60cc8dbd04ce46a9c7bd3d5` |
| `mods/gangsales-1.0.3.jar` | `e1281a5c5541b0409d2b18babc7fc511f5c44b9e7dc2d5611a2a5266af2cf253` |

Exact previous jars retained and hash verified:

- `mods/goldclaim-1.0.49.jar.disabled-before-1.0.51`
  (`d48f42f137b7474ad470e16c52cb7da1f2ab5dfe3f5c7f0fad063f0bc95fdcd3`).
- `mods/gangsales-1.0.2.jar.disabled-before-1.0.3`
  (`78049ad4c246730824ff72862f8af0fdb18768f7583a83c8b9fffd5be4579a09`).

Exactly one active GoldClaim and GangSales jar remains. The Biolith concurrency
fix hash is unchanged. Normal `fabric-server-launch.jar` startup and the
Waystones configuration are unchanged. No saved worlds, chunks, inventories,
registered Waystones or other server configuration files were edited.
**Server left offline; no start or restart was sent.** Production behavior
still needs confirmation after the next authorized start.

Validation: build and all 76 unit tests pass. Native Fabric/Waystones tests
verify generation, placement, item/block use and both teleport directions
are rejected in every RSW, existing blocks survive ticks, and unrelated blocks
and outside-RSW Waystones remain available. Final GoldClaim 1.0.51/GangSales
1.0.3 also pass the real LuckPerms command suite and the request-time teleport
suite: enqueue **12.8996 ms**, **27** continued ticks and longest preparation
tick **89.503 ms**.

Command/teleport behavior:

- `/ec` and `/enderchest` open the same personal ender chest, using the
  existing `gangsales.command.ec` permission.
- `/gs`, `/gs history`, `/gs mine` and `/gs add <amount> <price>` are available
  by default when their LuckPerms nodes are undefined. Explicit denies,
  including contextual/inherited denies, remain enforced. Unavailable users
  and an uninitialized LuckPerms provider still log and deny access.
  This removes the dependency on GoldClaim having already populated the
  default group's public-command permissions.
- `/tpahere B` from A sends B to **A's position when A sent the request**.
  As corrected in GoldClaim 1.0.60, `/tpa B` from A sends A to **B's position
  when B accepts**. Dimension, exact coordinates, yaw and pitch are captured
  together at the respective time, never at terrain-preparation completion.
  Arrival uses the exact saved space with no nearby-block offset, safe-ground
  search or hazard avoidance; players control whether the landing is safe.
  Moving after sending `/tpahere`, or after accepting `/tpa`, does not move
  the saved destination. Both commands offer online-player name autofill
  after a space, filter names as you type (case-insensitive), and omit yourself.
- Tick-spread terrain preparation, duplicate rejection, death/disconnect
  cancellation and RSW reset protections remain active. Requests to an
  unloaded/replaced world or an RSW reset generation that has changed are
  rejected with a request to send a new invitation.

For future reinstalls, install only while the server is stopped: back up and replace the active
GoldClaim/GangSales jars with the two new jars from `artifacts`, retaining
exactly one active jar for each mod. Keep normal `fabric-server-launch.jar`
startup. Do not reuse a historical next-restart installer: it pins older
versions and does not contain these fixes. No world, inventory, sales data
or other configuration migration is required.

Regression entrypoints are `LoginPermissionSmokeTest` and `TeleportSmokeTest`
in the existing GoldClaim test mod. The login fixture uses a player whose
group has no inherited command grants, checks undefined/false/true permissions
for every command, executes sales commands and verifies both ender-chest
inventories. The teleport fixture executes actual request/accept commands
and checks exact acceptance-time `/tpa` and request-time `/tpahere` coordinates
and facing, online-player autocomplete, cross-dimension
movement, asynchronous terrain preparation, duplicate/death cancellation
and, in its full mode, safe `/rtp` arrivals. It resets only the isolated
fixture's RSW scheduling state before running.

With the existing accepted-EULA fixture and dependency directory containing
GangSales 1.0.3, Gang Shop, LuckPerms and Multiworld:

```powershell
$env:GOLDCLAIM_LOGIN_SMOKE = 'true'
.\sources\goldclaim\gradlew.bat -p .\sources\goldclaim runPolicySmoke --no-daemon `
  '-PsmokeModsDir=../../tmp/command-hotfix-smoke-dependencies'
Remove-Item Env:\GOLDCLAIM_LOGIN_SMOKE
$env:GOLDCLAIM_REQUEST_SMOKE = 'true'
.\sources\goldclaim\gradlew.bat -p .\sources\goldclaim runPolicySmoke --no-daemon `
  '-PsmokeModsDir=../../tmp/command-hotfix-smoke-dependencies'
Remove-Item Env:\GOLDCLAIM_REQUEST_SMOKE
```

The broader `GOLDCLAIM_TELEPORT_SMOKE` mode also runs `/rtp` performance and
landing checks. During this update's validation its separate whole-tick
timing assertion exceeded 1 second during `/rtp`; the request-time `/tpa`
and `/tpahere` assertions had already completed. The focused request suite
does not disable or relax that broader check.

Run the RSW Waystones native fixture using `GOLDCLAIM_WAYSTONE_SMOKE=true`
with the same `runPolicySmoke` task and dependencies. Run only one smoke-mode
environment variable at a time.

## Installed while stopped: Biolith concurrency crash fix (2026-10-22)

Crash report `crash-2026-10-22_17.01.05-server.txt` identifies a
`ConcurrentModificationException` in Biolith's
`DimensionBiomePlacement.ReplacementRequestSet.selectReplacement`, during
RSW Overworld generation at chunk **-135, 195**. This is separate from the
GangSales login failure below.

Biolith shares a placement coordinator between worlds of the same dimension
type. Starting another world re-completes its request sets while asynchronous
generation can still read them. The old code publishes an intermediate
`ArrayList`, then removes the vanilla placeholder, shuffles, sorts and replaces
entries in that shared list. A generator iterating it can fail.

The hotfix prepares the entire replacement list locally and publishes one
immutable snapshot only after completion. Sub-biome completion and registration
use the same publication discipline. Snapshot references are volatile; writers
and world-reinitialization calls are serialized. Normal selection remains
lock-free. Registry failures propagate and leave the previous complete list
published rather than hiding the error. This fixes the confirmed list race,
not every possible world-generation or performance problem.

Validation using the actual jar in the isolated Fabric/Multiworld fixture:

- The original jar fails the deterministic blocked-rebuild assertion because
  it publishes an intermediate list.
- Patched replacement and sub-biome rebuilds retain the old immutable list
  until complete; injected registry failures retain that list and propagate.
- **100 seeds x 1,001 noise values** preserve replacement selection, saved
  ordering, interval bounds and resolved entries.
- **800,000 parallel selection pairs** pass during **2,000 world-placement
  reinitializations**, with no incomplete ranges or unresolved real biomes.
- The vanilla placeholder still has no registry lookup, preserving the earlier
  End fix. Binary comparison confirms every non-placement-class entry,
  including `VanillaCompat`, is unchanged.

Installed and SHA-256 verified while the hosted server was offline:

- Active: `mods/biolith-fabric-1.0.1-beta.1-endfix-concurrency.jar`
  (`6092613e0b6c4fa0df01e850a819e6766fa6cae48e2e3725463a79fb9cbeb497`).
- Rollback: `mods/biolith-fabric-1.0.1-beta.1-endfix.jar.disabled-before-concurrency`
  (`eea2f3816d6d6d39e1e1d0ababcaa77b54dba3ba15e00958574df513efe80d92`).
- GoldClaim 1.0.49 and GangSales 1.0.2 hashes remain correct.
- No worlds, chunks, regions or inventories were removed. Teleport Optimizer
  remains enabled; Spawn Animations remains paused. Flight speed, movement
  checks and server startup target are unchanged.

**Server left offline; no start was sent.** Production startup, login and
RSW exploration still need confirmation after the next authorized start.
This is a server-only hotfix, not a public client release.

Build the targeted replacement with Java 17 from the repository root:

```powershell
.\sources\goldclaim\gradlew.bat -p .\sources\biolith-concurrency patchedJar patchedSources --no-daemon
```

The build verifies the exact previous End-fix jar, remaps only the placement
classes, and merges them into that jar. Complete modified LGPL-3.0 source is
distributed in
`sources/biolith-fabric-1.0.1-beta.1-endfix-concurrency-source.zip`.
The small compilation project uses the same Fabric Loom tooling as GoldClaim.

Regression entrypoint:
`sources/goldclaim/src/testmod/java/com/terraformersmc/biolith/impl/biome/BiolithConcurrencySmokeTest.java`.
With the existing accepted-EULA fixture and its normal dependencies plus
exactly one Biolith jar in `tmp/biolith-smoke-dependencies`:

```powershell
$env:GOLDCLAIM_BIOLITH_CONCURRENCY_SMOKE = 'true'
.\sources\goldclaim\gradlew.bat -p .\sources\goldclaim runPolicySmoke --no-daemon `
  '-PsmokeModsDir=../../tmp/biolith-smoke-dependencies' `
  '-PsmokeBiolithJar=../../tmp/biolith-smoke-dependencies/biolith-test.jar'
```

Point **both** compile and runtime configuration at the jar under test; otherwise
the test source set's compile classpath can shadow it with the original jar.
Do not run the completed 1.0.49 next-start installer, which still pins
GangSales 1.0.1.

## Installed while stopped: GangSales 1.0.2 login recovery (2026-10-22)

The 1.0.49 gameplay installer completed during the normal restart. Player
login then exposed a GangSales permission bug: reflective `getQueryOptions`
returned `QueryOptions`, but the code cast it to `Optional`. The uncaught
exception interrupted command-tree construction in `PlayerManager.onPlayerConnect`.
Players reported missing commands, slow login and an unrendered hub; subsequent
movement packets failed in `ChunkTicketManager.handleChunkLeave`. The login
failure is confirmed; whether it fully explains the chunk symptoms needs
production login verification.

GangSales 1.0.2 replaces that reflection with the typed LuckPerms 5.4 API,
using the user's contextual query options. Without LuckPerms the existing
command availability is preserved. With LuckPerms present, unavailable users
or an uninitialized provider are logged and denied rather than failing open.
Seller item-name correction is retained. A real Fabric/LuckPerms 5.4.102 test
passed denied/allowed `/gs` and `/ec` checks, command-tree serialization and
player chunk-position updates.

At the user's request, with the hosted server confirmed offline, installed
`mods/gangsales-1.0.2.jar` and retained the exact previous jar as
`mods/gangsales-1.0.1.jar.disabled-before-1.0.2`. SHA-256:
`78049ad4c246730824ff72862f8af0fdb18768f7583a83c8b9fffd5be4579a09`.
Restored **Server Jar File** to `fabric-server-launch.jar`; do not use the
completed 1.0.49 installer again, as it pins GangSales 1.0.1. GoldClaim 1.0.49,
Teleport Optimizer enabled and the Spawn Animations pause are unchanged and
verified. The server was left offline; no start was sent.

## Prepared: GoldClaim 1.0.49 / GangSales 1.0.1 (2026-10-22)

Server-only update over GoldClaim 1.0.48 and GangSales 1.0.0. No server
restart, shop reload or RSW reset is required during staging.

- **Hub teleport protection:** blocks ender pearls and chorus fruit in either
  hand without consuming them, rejects pearl impacts and random/local teleport
  APIs, and blocks same-world item teleports even when a mod uses the
  administrative teleport API. Explicit command/admin teleports and travel
  between dimensions remain available. Outside-hub behavior is unchanged.
- **Shop exclusions:** deny all 56 distinct item IDs inspected read-only in
  Oux_y's three shulkers (inventory slots 3, 4 and 5), plus `furniture:bin`.
  The existing 36 exclusions, prices and category multipliers are preserved,
  giving 93 deny entries. No inventory items are removed. This is the server
  shop catalog, not a ban on obtaining or using those items.
- **Roaming bosses:** the pinned Brutal Bosses Fabric 8.5 contains a natural
  spawn conversion method but no caller. GoldClaim wires natural mob
  initialization in `multiworld:rsw`, `multiworld:rsw_nether` and
  `multiworld:rsw_the_end`: one 1-in-100 roll per eligible hostile, followed
  by selection of a compatible existing boss profile. An Endborn Enderman
  profile supplies End coverage, including Enderman subclasses. Existing boss
  identity is saved; these encounters do not add mobs or make them persistent,
  and do not protect arbitrary blocks as treasure chests. Wild, hub, PVP,
  spawners, commands, eggs, boss summons and saved entities are not converted.
  Chest settings remain **30% chance / 100-block spacing**.
- **Ground cleanup:** the final ten warnings are `Clean-up in 10` through
  `Clean-up in 1`; the single final announcement is
  `Ground cleanup removed <amount> items.`. The amount counts individual
  items, not dropped stack entities. Five-minute timing, 1-minute/30-second
  warnings, lag catch-up behavior and grave contents remain unchanged.
- **Player sales:** `/gs` snapshots the display name before insertion mutates
  the transferred stack. Seller messages retain both ordinary and custom item
  names instead of reporting air. Payment, item transfer and history behavior
  are unchanged.
- **Performance follow-through:** Teleport Optimizer 1.0.0 remains enabled and
  unmodified, per the user's decision to isolate the Spawn Animations change.
  The previously staged disable operation has been removed. Inspection of the exact hosted
  binary found chunk-ticket mutation from its background executor, a
  dimension-independent preload cache, and redundant teleport interception.
  Its five-minute performance report only logs counters; timing correlation
  with movement warnings is not proof of causation. Vanilla movement checks,
  ServerCore unloaded-chunk protection, flight speed, simulation/view distance
  and GoldClaim's terrain-prepared teleports are unchanged.
- **Spawn Animations temporarily paused, not removed:** a dedicated Paxi pack
  overrides `spawnanimations:main` with an empty function and replaces the
  expensive scheduled loop with a five-second saved-mob recovery check.
  The original mod jar and configuration stay installed. New mobs spawn
  normally without the ground-climbing/poof entrance; existing hidden or
  mid-animation mobs are restored through the mod's own equipment/state
  recovery functions, including mobs loaded after startup. Mob populations,
  boss abilities and chest encounter rates are not reduced. Keeping the
  original functions available avoids stranding invisible mobs or their gear.

Validation: real isolated Fabric tests cover both hands, pearl impacts,
random/local teleportation, a mod-style item calling the direct teleport API,
command and cross-world exceptions, all 93 shop denies, actual normal/custom
sales with balances and transferred quantities, exact countdown text and
67 individual items removed. A deterministic 2,000-mob sample in each RSW
produced 17 bosses per dimension; boss NBT, non-natural and Wild exclusions
were checked. All five `LagControlsTest` unit tests pass. Installer tests cover
backups, idempotence, interruption recovery, changed-shop/corrupt/duplicate
rejection, live-world locking and Fabric classpath delegation. Players should
still confirm the in-game UI and encounters after the next restart.

Performance validation: an isolated Fabric/Paxi test loaded the exact
unmodified Spawn Animations datapack from its pinned jar below the pause
pack. (Its unused Java 25 classes cannot be remapped by the development
toolchain, so this test loads its native datapack rather than its initializer.)
It verified actual override priority, no new animations, and native recovery
of pending-hide, hidden and mid-animation mobs in all three vanilla dimension
types. Weapon/custom name, armor, position, visibility, original silence and
invulnerability were checked, plus a hidden mob introduced after the first
recovery pass. Extended installer tests passed exact active-optimizer/retained-spawn
checks, disabled/changed-optimizer/spawn/pause refusal, backup safety and
interrupted performance installation.

The next-start installer embeds both jars, shop overrides and the pause pack, verifies
checksums before installation and refuses to overwrite a shop file changed
since staging. Backups go to `backups/next-restart-goldclaim-1.0.49/`.
Use `gangs-next-restart-1.0.49.jar` as **Server Jar File** for the next start;
after a successful install restore `fabric-server-launch.jar` before future
updates. To cancel before the first start, restore that original filename.
Startup memory/Chunky flags and reset schedules are unchanged.

Performance evidence: the 10-minute filtered Spark profile
[JZj2BfuRMM](https://spark.lucko.me/JZj2BfuRMM) attributed 16.56% of sampled
slow-tick time to command functions (not 16.56% of all server CPU).
A bounded vanilla `/perf` capture identified Spawn Animations' repeated entity
selectors and position/equipment NBT reads as the main function workload;
True Ending was smaller and is left unchanged. An earlier `/debug start` /
`debug stop` check ran for 16.82 seconds and was stopped; `/perf` completed
its automatic ten-second run. No profiler was left running.

To resume Spawn Animations later, first restore the normal Fabric startup
filename so the installer does not enforce its staged payload. With the server
stopped, move `config/paxi/datapacks/gangs-performance-pause-1.0.0.zip` outside
the datapack search directories, then start normally. The original mod/settings
remain available for a future chosen-mob implementation. Do not remove the mod
while saved hidden mobs may still need recovery. Teleport Optimizer remains
enabled; this comparison changes only Spawn Animations among the performance
suspects.

After restart, verify `/datapack list enabled` includes the performance pause
and check startup for function-loading errors. Repeat
`/spark profiler start --timeout 600 --only-ticks-over 50` during comparable
travel/player activity and compare slow ticks, command-function share and
movement warnings. Reduced rubberbanding requires live confirmation; no
specific TPS improvement or elimination of rubberbanding is claimed.

Hosted staging: the embedded-payload installer was uploaded and **Server Jar
File** was set to `gangs-next-restart-1.0.49.jar`; the running server retains
GoldClaim 1.0.48, GangSales 1.0.0 and its original shop configuration until
restart. Installer SHA-256:
`43e12b92440d7e69f612c811568f74522d57d66de877ac0eccd520844320fa51`.

## Applied: GoldClaim 1.0.48 (2026-10-21)

Emergency RSW landing-safety fix after a player reported suffocating on `/rsw`.
Installed during an authorized restart; Fabric loaded 1.0.48 and reached `Done`
in approximately 3m33s. Installer completion marker and installed jar hash
verified. Normal `fabric-server-launch.jar` restored for future starts.
No RSW reset was sent; reset journal remains IDLE, generation 19.

- Saved `/rsw` positions are checked after loading terrain for full player
  collision clearance, standing headroom, fluids, supporting ground and border
  bounds. Unsafe saved positions use a verified nearby surface instead.
- Border recovery no longer falls back to an unchecked heightmap position.
  If nearby ground is unsafe, the existing safe-entry search near 0,0 is used,
  not a hub teleport or an unsafe landing.
- Repaired `/rsw` destinations are saved, and landing fall distance is cleared.
- Real Fabric regression checks cover head obstruction, adjacent-wall overlap,
  water, a leaf-obstructed heightmap surface, valid ground and full-body border
  bounds. These checks, 18 unit tests and installer tests passed. In-game player
  confirmation remains necessary.
- GoldClaim SHA-256:
  `e5aa5123210110f23d06079936706306ca5212b304c23be061c9c5c6e852b9f3`
- Installer SHA-256:
  `71daca425e5862f5331608ef939027148648a972cd6fcb8dc29af789fb3bc5c0`
- Previous jar is backed up in `backups/next-restart-goldclaim-1.0.48/`.

## Applied: GoldClaim 1.0.47 (2026-10-21)

Installed over 1.0.46 during an authorized clean restart on 2026-10-21.
The installer completion marker and Fabric log confirm 1.0.47; the installed
jar SHA-256 matches the artifact below. Startup took approximately 3m25s.
RSW reset state after startup was IDLE, generation 19. No manual reset was sent.
Player border-return behavior still needs an in-game player check.

- Players outside the RSW Overworld border are no longer sent to the hub. They
  are moved to the nearest safe surface 3 blocks inside it, searching up to 64
  blocks toward 0,0; if nothing safe is found, they go to that column's surface.
- `/rsw` with a saved position outside the border (or build limit) now lands
  just inside the border instead of failing with "notify an operator".
- Launcher `gangs-next-restart-1.0.47.jar` SHA-256 (uploaded and read back):
  `5b2e74bfe464d462dc341c923f6ce78a8218e973ee139439f5d51f3fa1a7cbf0`
- GoldClaim 1.0.47 SHA-256:
  `b726759535bc16cd49cdb70387f83d763a650fd48d3c20a2cb73d36b19fe8677`
- **Server Jar File** was switched back to `fabric-server-launch.jar` after
  successful installation. Backups are in
  `backups/next-restart-goldclaim-1.0.47/`.
- Startup flags remain `-Xmx9216M -Dchunky.maxWorkingCount=12`.

## Applied: GoldClaim 1.0.46 (2026-10-20)

GoldClaim 1.0.46 supersedes the unused 1.0.45 staging. It contains every
1.0.45 reliability fix below plus these lag controls. **No restart was sent**;
the running server still has GoldClaim 1.0.44.

- **RSW Overworld border: 7,000 blocks wide** (from 10,000), centered at 0,0.
  RSW Nether and End stay at 10,000. The border is reapplied at startup, so it
  shrinks the *current* RSW on the next restart. Anyone in the RSW Overworld
  outside the new border, including players who logged out there, is sent to
  the hub with a message instead of taking border damage.
- **Chunky pregenerates the central 60% of the border's area**: a square of
  radius 2,711 blocks from 0,0 (about 5,422 x 5,422 blocks, ~115,600 chunks,
  about 29% of the previous 393,129). The remaining outer ring generates as
  players explore it. RTP still uses the full 7,000-block border.
- **Natural mob caps are cut 12.5%** (vanilla totals 130 -> 112, -13.8%):
  monster 70 -> 61, creature 10 -> 9, ambient 15 -> 13, axolotls,
  underground water and water creatures 5 -> 4, water ambient 20 -> 17. This
  applies to both the global and per-player caps; spawners, commands, eggs and
  breeding are unaffected.
- **Ground cleanup every 5 minutes** (wall clock) removes every dropped item
  in loaded chunks in all worlds. Chat warnings at 1 minute and 30 seconds,
  then `10`..`1` and `Ground Cleared!`. If lag skips a second, only the latest
  number is shown. Graves store death loot, so it is not cleared.
  The number removed is logged.

Validation: `LagControlsTest` (countdown, stall, caps, 60% area),
`NaturalSpawnPolicyTest`, `RswResetServiceTest`, the real Fabric restart smoke
(now also verifying live mob caps and that cleanup removes items but not mobs)
and the installer safety tests passed. The first smoke run failed in the
existing spawner-registration check on the reused smoke world; the immediate
rerun passed all checks.

- Launcher `gangs-next-restart-1.0.46.jar` SHA-256 (uploaded and read back):
  `ddeb50748e4c6612eda3bb583bfeb9024dab767b457df54e01087d7bac4e7dfb`
- GoldClaim 1.0.46 SHA-256:
  `d697694195712ba23c7ae5f7076b5051e4b36236dc0fab5876cc4e1cf3805185`
- **Server Jar File** is `gangs-next-restart-1.0.46.jar`; backups go to
  `backups/next-restart-goldclaim-1.0.46/`. To cancel before first use, set it
  back to `fabric-server-launch.jar`. After a successful install, switch it to
  `fabric-server-launch.jar` before future updates.

### Dynamic Lights removed server-side (spark profile `cLWptdKtZ2`)

- Its per-tick datapack loop scanned players and up to 750 entities and was the
  main source of the ~13% "scheduled functions" tick cost.
- Live: `scoreboard players set $enable ts.dl.settings 0` (was 1), which also
  lets its loop clear existing light markers.
- Live: `mods/dynamiclights-v1.9.3-mc1.17-26.2.9-mod.jar` renamed to
  `.jar.disabled`; the mod stops loading at the next restart. Its pack entry is
  now `side = "client"`. A single "unknown function" warning for the leftover
  `dynamiclights:internal/*` schedule after restart is expected.
- Rollback: rename the jar back and set `$enable` to 1.
- Spawn Animations is intentionally kept.

### Applied 2026-10-20 (hardware upgrade)

- Host upgraded to 4 CPU threads and a 12 GiB container. `JAVA_ARGS` now ends
  with `-Xmx9216M -Dchunky.maxWorkingCount=12` (was `-Xmx6144M` / `8`). The
  final `-Xmx` overrides the panel's `-Xmx12288M`, leaving ~3 GiB native headroom.
- First start: `APPLIED.txt` reports GoldClaim 1.0.46 installed; Fabric loaded
  449 mods, and startup to `Done` took ~4 minutes.
- Note: vanilla `worldborder get` always reports the main Overworld border, even
  under `execute in multiworld:rsw`, so it cannot verify the 7,000-block RSW border.
- `SERVER_JARFILE` switched back to `fabric-server-launch.jar` after the
  successful install; the change takes effect at the next start.

## Superseded staging: GoldClaim 1.0.45 (2026-10-20)

GoldClaim 1.0.45 was staged on DedicatedMC for the next normal restart, then
replaced by 1.0.46 before it was used.
**No restart was sent.** The running server still has GoldClaim 1.0.44;
Rank Badges stays at 1.0.3. World files, reset journal, borders and the
daily/manual reset schedule were not changed.

### Confirmed incident and fixes

- The archived crash report from October 20 records `OutOfMemoryError:
  Java heap space` during chunk I/O. The effective heap is 6 GiB inside an
  8 GiB container; the final `-Xmx6144M` overrides the panel's earlier
  `-Xmx8192M`. Do not remove that headroom by blindly raising the heap.
- GoldClaim 1.0.44's chunk-population spawn filter uses the server world's
  random generator from worldgen workers. C2ME reports thousands of
  off-thread random-access exceptions originating in `NaturalSpawnPolicy`.
  Version 1.0.45 uses the population method's own random generator instead.
  The 95% reduction for the three targeted animals and Wild hostile-spawn
  policy are unchanged.
- Pregeneration now requests a FULL chunk once, with an explicit ticket held
  through validation and released on success or failure, instead of first
  using Chunky's loader and then requesting FULL again. Read/generation
  failures stop the owned task; they do not allow further generation to
  continue unchecked or reopen RSW.
- The panel's saved startup flags now include
  `-Dchunky.maxWorkingCount=8`, down from the pinned Chunky version's default
  of 50 outstanding requests per task. This applies **on next restart** and
  reduces generation pressure; it is not a measured throughput improvement.
  All other JVM flags, including the 6 GiB heap cap, were retained.

The recovery log confirms all **393,129** border chunks were processed and
saved. Its final recovery pass took **3:01:23**, including a fast scan of
existing chunks followed by new generation, usually around 10-25 chunks/s.
The journal was already `IDLE`, generation 18, when inspected after the
user's restart. There is no unfinished task that needs a new reset.

Recent Netty messages are `recvAddress(..) failed: Connection reset by peer`.
They also occur after generation finished. Those lines do not establish a
Chunky deadlock or identify whether a player, probe or network device closed
the connection. Connectivity's extra debug logging is enabled; no network
error filters, timeout changes or blanket exception suppression were applied.
Actual disconnects still require client logs and timestamps to correlate.

### Next start and rollback of staging

The uploaded `gangs-next-restart-1.0.45.jar` was read back and SHA-256 verified.
**Server Jar File** is saved as that filename. The installer checks the
original Fabric launcher, Chunky and GoldClaim 1.0.44 hashes and the stopped
world's session lock before replacing GoldClaim. It preserves the old jar
and the stopped LuckPerms database/configuration under
`backups/next-restart-goldclaim-1.0.45/`. Repeated and interrupted installations
are validated; unrelated installed mods are unchanged.

- Launcher SHA-256:
  `a42abe94538bdb8992e691ccc0ee0288777ebce30efddedf4cec074a7ebc5168`
- GoldClaim 1.0.45 SHA-256:
  `eb4d46afaf752f6e4e8b913df7aa5ec9292a7a82a0290ab4555ee519a25d9316`

To cancel **before its first run**, restore Server Jar File to
`gangs-next-restart-1.0.44.jar` and remove only
`-Dchunky.maxWorkingCount=8` from the custom startup flags. After a successful
1.0.45 installation, use `fabric-server-launch.jar` for subsequent mod
updates: both older version-pinned installers will reject a later mod jar.
Keep the Chunky working-count flag when using the original Fabric launcher.
Do not reinstall the server, force-upgrade worlds, delete task files or
modify the reset journal to apply this update.

Validation: 15 focused spawn/reset unit tests; isolated real Fabric/Chunky
generation of nine new chunks, a saved-chunk rescan, population-RNG isolation
and existing gameplay-policy regressions; installer backup/idempotence,
interrupted-install, checksum/duplicate, live-lock and Fabric-classpath tests.
The smoke run uses two processors and the eight-request Chunky limit. It is
not a full-pack/full-border benchmark and does not certify that OOM cannot
recur. Measure sustained new-chunk rate, heap and tick time on the next reset.

Full-border coverage still costs hours at the observed rates. No smaller
border, partial reopening or replacement-world pipeline was approved or
implemented. Pregenerating a replacement on this same allocation would still
compete with gameplay; a separately provisioned machine can remove that
generation load, but requires identical pack/worldgen versions and a tested
transfer/cutover process. The inspected account lists only one server and
reports no assigned Resource Pool; a second instance is not currently
available in the panel.

## Previous 1.0.44 update (historical)

GoldClaim **1.0.44** and Rank Badges **1.0.3** are prepared locally.
Building this update does not change a running server, live world or LuckPerms
database. Publishing the repository also does not deploy it. Hosted-server
next-start staging is described below; it does not restart the server.

## Changes

- Wild (`minecraft:overworld`): ordinary natural hostile spawns, phantoms,
  patrols and zombie sieges are disabled. Passive mobs, block spawners,
  spawn eggs and commands still work. Existing hostiles are not killed.
  RSW hostile spawning is unchanged. Triggered boss/raid encounters are not
  disabled by this natural-spawn policy.
- All dimensions: natural spawning of `crittersandcompanions:roly_poly`,
  `crittersandcompanions:snail` and `naturalist:snail` rejects 95% of attempts.
  This deliberately exceeds the requested 70% reduction: chunk population
  can retry each animal four times, and even four independent attempts have
  only an 18.55% acceptance probability. Existing animals, pets, breeding
  and artificial spawning are not removed.
- `bosses_of_mass_destruction:earthdive_spear` joins the existing banned-item
  policy. Its recipes are removed and stacks are emptied on creation/load,
  including loot, inventories and nested storage. `/give`, creative packets
  and stack-count mutations cannot restore it. Unloaded saved storage is
  sanitized when loaded rather than rewriting every region offline.
- Server rank assignment has a single owner: GoldClaim. The obsolete Rank
  Badges server join handler is removed in 1.0.3.
- New/default players become **Drifters**, with gray names and `[Drifters]`
  in tab. Only this case-insensitive statue roster gets gold `[Gang]`:
  `grimmnm`, `brooklyn0_0`, `vendettaaaaaaa`, `Ale432`, `Cletus_jp`,
  `hauntdHollow`, `starhauntu`, `koolkat404`, `wooberson`, `kunoisback`.
  Existing Owner/Mod membership takes precedence; the existing Oux_y owner
  and Rootamiss moderator assignments are retained.
- On startup, LuckPerms migrates stored and loaded users, inherited group
  references and promotion tracks from `player` to `drifters`. Player's
  permissions are copied before the old group is deleted. Contexts,
  negative membership and expiry are retained. Conflicting Drifters nodes or
  inheritance cycles stop the migration with an explicit error instead of
  silently dropping permissions. Fix the reported conflict and restart to
  retry. Staff groups and unrelated user permissions are not cleared.
- Tab order is **Owner > Mod > Gang > Drifters**, using ordered server teams.
  Clients need Rank Badges 1.0.3 to keep this order across game modes too:
  vanilla otherwise puts spectators below nonspectators regardless of team.
  Rank refreshes once per second, so LuckPerms changes need no relog.

## RSW reset and Chunky

The existing daily/manual reset schedule, synchronized seeds and
10,000-block borders are retained. On the next scheduled or requested reset,
the reset journal advances through world creation, **PREGENERATING** and
**FINALIZING** before returning to IDLE.

Chunky 1.3.146 must complete the RSW Overworld's full square border, centered
at its world-border center with a 5,000-block radius. Nether/End full-border
pregeneration is not added; existing End readiness/city checks remain.
All RSW dimensions stay closed to travel while this runs. Players can still
join the server and use other available worlds, although generation competes
for CPU/disk and may affect tick rate.

Do not run another Chunky job against RSW during reset. Existing RSW Chunky
jobs prevent unloading rather than racing the reset. An interrupted
PREGENERATING phase stays closed after restart and performs a new pass over
saved FULL chunks instead of trusting stale task counts or an old seed's
in-memory generated-chunk cache. If Chunky's own auto-continue is enabled,
the recovery pass waits for that task to finish first.

Completion uses the owned task's actual 100% progress, not Chunky's generic
"generation complete" event (which also fires for stopped jobs and before
all asynchronous requests necessarily finish). Chunk read/generation errors
keep RSW closed; generated chunks are checked for FULL status and flushed
before completion is journaled. A paused/cancelled owned task requires a
restart to rescan safely; it never reopens RSW just because the job vanished.
The console logs progress/rate/ETA approximately once a minute.

**Estimate:** approximately 392,000 chunks, including border-edge rounding.
Generation time is roughly `392000 / chunks-per-second`, plus reset,
End preparation and disk-flush overhead:

| Sustained rate | Approximate generation time |
| --- | --- |
| 10 chunks/s | 10.9 hours |
| 25 chunks/s | 4.4 hours |
| 50 chunks/s | 2.2 hours |
| 100 chunks/s | 1.1 hours |

Plan for **several hours, potentially 2-12+ hours** on this heavily modded
pack, not the old 15-minute estimate. This is not a measured live-server
benchmark; slower storage/worldgen can take longer. Use the actual Chunky
ETA after the first few minutes. No full-border benchmark is run against
the live server.

## Applying later

Keep a LuckPerms export and a server backup before the first migration.
Do not downgrade GoldClaim while a PREGENERATING/FINALIZING journal exists.

### DedicatedMC next-start staging

Staged on **2026-10-19** for The Gangs Modded Adventure: the uploaded launcher
checksum was verified and **Server Jar File** was saved as
`gangs-next-restart-1.0.44.jar`. The server remained running, the active
GoldClaim 1.0.43 / Rank Badges 1.0.2 jars were unchanged, and the next-start
installer had not run. No Stop, Restart or live console command was sent.

The Linux host launches a jar directly, not the Windows startup script.
`scripts/hosted/Build-NextRestart.ps1` builds
`artifacts/gangs-next-restart-1.0.44.jar`, containing both verified update jars.
Upload that launcher beside the unchanged `fabric-server-launch.jar` and set
the panel's **Server Jar File** to `gangs-next-restart-1.0.44.jar`.
Do not restart until ready. No active mod, world or LuckPerms file is changed
by the upload or startup-setting change.

At the next start the launcher checks the existing launcher, Chunky and old
mod hashes, rejects conflicting versions, and acquires the existing world's
session lock before changing anything. It backs up the stopped H2 LuckPerms
database and configuration, plus both old mod jars, into
`backups/next-restart-goldclaim-1.0.44/`. Then it replaces GoldClaim 1.0.43 and
Rank Badges 1.0.2 with the bundled updates before invoking the original Fabric
launcher in the same JVM. JVM memory flags, console input and normal shutdown
handling are retained. No world reset is triggered by the installer itself.

The installed hashes and `APPLIED.txt` marker make subsequent launches
idempotent; interrupted installations resume from validated backups. Failed
checks stop startup visibly rather than launching an incomplete update.
The launcher remains version-pinned: after successful installation, set
**Server Jar File** back to `fabric-server-launch.jar` before installing
future mod updates. To cancel staging **before its first run**, simply restore
that original setting; the active jars have not yet changed.

The inspected host has no `gangs_hub` Paxi datapack, so no partial datapack is
installed there. GoldClaim supplies the ranks directly. Client Rank Badges
1.0.3 still requires a separate client update; this host staging does not
publish client files.

Local installer tests cover exact backups, repeated launches, interrupted
installation, checksum/duplicate rejection and a locked running world. A real
Fabric 0.19.3 `--help` smoke test verifies the packaged launcher's classpath
delegation without starting a game server.

### Windows or stopped-server payload

The repository's pending-update scripts accept `-Version 1.0.44`.
The staging helper expects the existing checksum-pinned GoldClaim 1.0.43
launcher and pinned Chunky 1.3.146, and packages both new jars plus the two
hub rank functions. It changes active content only when the startup
installer runs. No staging helper has been run against a real server here.

Alternatively use the stopped-server installer from the rebuilt server
payload. Do **not** use `-ResetRswEnd`; no early world reset is needed.
Client auto-updates/manual client installer deliver Rank Badges 1.0.3
after publication. A server restart alone cannot update client mods.

## Verification

Focused JUnit tests cover exact spawn thresholds/retries, Wild-only scope,
restart-closed journal phases, rank roster/precedence/colors/order,
inheritance cycle detection, track replacement and spear stack/recipe
sanitization. An isolated Fabric test uses real LuckPerms to migrate offline
users and scoped/negative/temporary nodes, exercises injected spawning and
spawner/command/egg preservation, and runs real Chunky on a tiny flat-world
border. This is a functional check, not a production timing benchmark.
The tab comparator is compiled and unit-tested; no live-client UI is changed
or used for verification.
