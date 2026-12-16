package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

/** 3D Glasses: put them on (use them) to step into the Grid; use them there to take them off and come home. */
public class ItemGlasses3D extends Item {
	public ItemGlasses3D(String key, String texture, int id) {
		super(key, texture, id);
		setMaxStackSize(1);
	}

	@Override
	public ItemStack onUse(ItemStack stack, World world, Player player) {
		if (Grid.dim == null) { player.sendStatusMessage("The Grid did not register - see the log."); return stack; }
		if (world.isClientSide) { player.sendStatusMessage("The 3D glasses only work in singleplayer for now."); return stack; }
		Travel.request(Grid.dim);
		return stack;
	}
}
