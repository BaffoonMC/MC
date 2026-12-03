# Flaying Villagers

A Fabric mod for Minecraft 26.3 that adds villager butchery.

## How it works

1. **Kill a villager.** Adult villagers and wandering traders leave their body on the ground: the real villager model, pale with its eyes closed.
2. **Pick it up.** Right-click the body to get a **Villager Carcass** item. You can right-click the ground to put it back down.
3. **Hang it up.** Craft a **Meat Hook** (an iron chain on top of an iron ingot) and place it on the underside of a block, like a hanging lantern. Right-click the hook with the carcass to hang it upside down by the ankles. Right-click an uncut body with an empty hand to take it back down.
4. **Butcher it.** Craft a **Flaying Knife** (an iron ingot diagonally above a stick) and right-click the hanging body with it. The **Butchery** screen opens: an anatomy diagram on the left, and on the right the next cut plus a button for each organ. Hover an organ button to see where it is; click to cut it out. Everything goes straight into your inventory, and each action uses 1 knife durability.

| Next cut | What happens | You get |
|---|---|---|
| Cut off robe | The robe comes off, leaving the bare, pale body | 1–2 string, 50% chance of an emerald |
| Peel the skin | The scalp, face and chest are skinned, opening the chest | 1–2 leather |
| Finish skinning | It's fully flayed to red muscle | 1 leather |
| Strip the meat | Leaves a villager-shaped skeleton (organs still inside are lost) | 3–5 Raw Villager Flesh |
| Take down skeleton | The hook is empty again | 3–5 bones and a Villager Skull |

| Organ | When you can cut it out | You get |
|---|---|---|
| Eyes | Any time before the meat is stripped | 2 Villager Eyes |
| Brain | Once the skin is peeled | Villager Brain |
| Heart, Lungs, Liver | Once the skin is peeled | One of each |
| Stomach | Once the skin is peeled | Villager Stomach + whatever it last ate, sometimes a swallowed emerald |

Each organ you remove leaves a hole on the hanging body. Brain, heart, lungs and liver can be eaten raw. Every organ can be cooked in a furnace, smoker or campfire: Cooked Villager Heart (7 hunger), Liver (6), Brain (5), Villager Tripe from the stomach (5), Lungs (4) and Eye (2). You can also take a skeleton down by hand.

5. **Cook it.** Raw Villager Flesh (3 hunger) cooks into Cooked Villager Flesh (8 hunger, like steak) in a furnace, smoker or campfire.
6. **Keep the skull.** The Villager Skull is a decoration block that faces you when you place it.

The Flaying Knife also works as a light, fast weapon (4 damage). It can be repaired with iron ingots.

## Rot

Bodies left alone slowly decompose: **fresh → bloated → rotting → decayed**, each with its own look (greenish marbling, then dark patches, maggots and sunken eyes, then dried skin with bone showing) and flies buzzing around.

- On the ground it takes roughly 5–6 minutes per level; a fully decayed body crumbles into a few bones.
- On a hook it takes roughly 9 minutes per level; a fully decayed body falls apart into its skeleton.
- Rotting or decayed bodies give rotten flesh instead of good meat and leather, and organs come out as **rotten organs** (Rotten Villager Eye, Brain, Heart, Lungs, Liver, Stomach). They're edible like rotten flesh, with the same chance of giving you Hunger. The Butchery screen shows the rot level.
- A carried Villager Carcass keeps its rot level, but doesn't rot further while in your inventory.
- **Ice touching the body's block (e.g. the block the hook hangs from) stops the rot**: build a cold room.

## Installing

You need Fabric Loader 0.20.1+ and Fabric API for 26.3. Put the jar in `mods/` on the server **and** on every player's client.

## Tweaking with a data pack

- `data/flaying_villagers/tags/entity_type/flayable.json` sets which mobs leave a body.
- `data/flaying_villagers/tags/item/butchering_tools.json` sets which items can flay. The default is only the Flaying Knife; add `#minecraft:swords` to let swords flay too.
