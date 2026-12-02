# Flaying Villagers

A Fabric mod for Minecraft 26.3. When a villager (or wandering trader) dies, its body stays on the ground as a carcass.

- Right-click the carcass with any sword to cut it. It takes 4 cuts, and each one uses 1 durability.
- The body is a full-size vanilla villager (the game's own model and villager texture) lying on its back. Each cut edits it further: slashed robe and blood, then half-skinned (scalp and chest peeled, ribs showing), then fully flayed to red muscle with lidless eyes and bared teeth, with the peeled hide in a heap beside it.
- The last cut drops leather, bones, string and sometimes an emerald or two.
- Survival players can't mine a carcass. If nobody butchers it, it rots away after 5 minutes.
- Baby villagers don't leave a carcass.

## Building (GitHub Actions)

1. Push this folder to a GitHub repo.
2. Open the **Actions** tab and wait for the **build** workflow to finish. You can also start it yourself with "Run workflow".
3. Download the `flaying-villagers` artifact. The mod is `flaying-villagers-1.0.0.jar`. Ignore the `-sources` jar if there is one.

## Installing

Install Fabric Loader 0.20.1+ and Fabric API for 26.3. Then put the jar in `mods/` on the server **and** on every player's client, because the mod adds a block.

## Tweaking with a data pack

- `data/flaying_villagers/tags/entity_type/flayable.json` sets which mobs leave a carcass.
- `data/flaying_villagers/tags/item/butchering_tools.json` sets which items can cut. The default is `#minecraft:swords`.
- `data/flaying_villagers/loot_table/blocks/villager_carcass.json` sets what the carcass drops.
