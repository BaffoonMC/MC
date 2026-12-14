package villagers;

import net.minecraft.core.item.Item;

/** A surgical tool that wears with use: the Bone Saw, the Orbitoclast. */
public class ItemSurgeryTool extends Item {
	public ItemSurgeryTool(String key, String tex, int id, int uses) {
		super(key, tex, id);
		this.setMaxStackSize(1);
		this.setMaxDamage(uses);
	}
}
