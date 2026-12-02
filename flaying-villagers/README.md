# Flaying Villagers

A Fabric mod for Minecraft 26.3 that adds villager butchery.

## How it works

1. **Kill a villager.** Adult villagers and wandering traders leave their body on the ground: the real villager model, pale with its eyes closed. A body left on the ground rots away after 10 minutes.
2. **Pick it up.** Right-click the body to get a **Villager Carcass** item. You can right-click the ground to put it back down.
3. **Hang it up.** Craft a **Meat Hook** (an iron chain on top of an iron ingot) and place it on the underside of a block, like a hanging lantern. Right-click the hook with the carcass to hang it upside down by the ankles. Right-click an uncut body with an empty hand to take it back down.
4. **Flay it.** Craft a **Flaying Knife** (an iron ingot diagonally above a stick, like a short sword) and right-click the hanging body with it. Each cut takes it one stage further and uses 1 durability:

| Cut | What happens | Drops |
|---|---|---|
| 1 | The robe is cut off and the bare body is bloody | 1–2 string, 50% chance of an emerald |
| 2 | The scalp, face and chest are skinned, showing muscle and ribs | 1–2 leather |
| 3 | It's fully flayed to red muscle, with lidless eyes and teeth | 1 leather |
| 4 | The meat is stripped off, leaving a villager-shaped skeleton | 3–5 Raw Villager Flesh |
| 5 | The skeleton is taken down and the hook is empty again | 3–5 bones and a Villager Skull |

You can also take the skeleton down with your hand.

5. **Cook it.** Raw Villager Flesh (3 hunger) cooks into Cooked Villager Flesh (8 hunger, like steak) in a furnace, smoker or campfire.
6. **Keep the skull.** The Villager Skull is a decoration block that faces you when you place it.

The Flaying Knife also works as a light, fast weapon (4 damage). It can be repaired with iron ingots.

## Installing

You need Fabric Loader 0.20.1+ and Fabric API for 26.3. Put the jar in `mods/` on the server **and** on every player's client.

## Tweaking with a data pack

- `data/flaying_villagers/tags/entity_type/flayable.json` sets which mobs leave a body.
- `data/flaying_villagers/tags/item/butchering_tools.json` sets which items can flay. The default is only the Flaying Knife; add `#minecraft:swords` to let swords flay too.
