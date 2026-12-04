# Gangs Hub Weather

Server-only holiday component for Minecraft 1.20.1 and Java 17. While installed,
it forces rain without thunder in `gangs:hub`, without changing weather gamerules
or time in other dimensions. The hub's dimension type must have skylight and its
biome must support snow. It requires the Fantasy version bundled with Multiworld
to restrict weather transition packets to their originating dimension. Clear
weather is synchronized when entering a world.
The component also temporarily disables GoldClaim 1.0.80's `/workshop` command;
removing it restores the original command behavior.

This component is not a complete hub deployment. Do not install it without the
separately tested holiday dimension, existing join behavior and rollback procedure.
The Christmas build also references shared Immersive Furniture model files and
global numeric model identifiers. A dimension-folder swap alone will not
preserve those decorations and can conflict with existing furniture.

The local smoke test can also check furniture mappings and the Christmas
build's existing A Man With Plushies decorations when
`hub-furniture-smoke-enabled.txt` is present. That existing pack mod is
separate from the excluded Cobblemon model add-ons.
