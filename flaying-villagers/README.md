# Flaying Villagers

A Fabric mod for Minecraft 26.3 that adds villager butchery.

## How it works

1. **Kill a villager.** Adult villagers and wandering traders leave their body on the ground. It's the real villager model and texture, lying on its back. A body left on the ground rots away after 10 minutes.
2. **Pick it up.** Right-click the body to get a **Villager Carcass** item. You can right-click the ground to put it back down.
3. **Hang it up.** Craft a **Meat Hook** (an iron chain on top of an iron ingot) and place it on the underside of a block, like a hanging lantern. Right-click the hook with the carcass to hang it upside down by the ankles. Right-click an uncut body with an empty hand to take it back down.
4. **Flay it.** Right-click the hanging body with a sword or axe. Each cut takes it one stage further:

| Cut | What happens | Drops |
|---|---|---|
| 1 | The robe is cut off and the bare body is bloody | 1–2 string, 50% chance of an emerald |
| 2 | The scalp, face and chest are skinned, showing muscle and ribs | 1–2 leather |
| 3 | It's fully flayed to red muscle, with lidless eyes and teeth | 1 leather |
| 4 | It's butchered down and the hook is empty again | 3–5 Raw Villager Flesh, 2–3 bones |

5. **Cook it.** Raw Villager Flesh (3 hunger) cooks into Cooked Villager Flesh (8 hunger, like steak) in a furnace, smoker or campfire.

## Installing

You need Fabric Loader 0.20.1+ and Fabric API for 26.3. Put the jar in `mods/` on the server **and** on every player's client.

## Tweaking with a data pack

- `data/flaying_villagers/tags/entity_type/flayable.json` sets which mobs leave a body.
- `data/flaying_villagers/tags/item/butchering_tools.json` sets which items can flay. The default is swords and axes.
