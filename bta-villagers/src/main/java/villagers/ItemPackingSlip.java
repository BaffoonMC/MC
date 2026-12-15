package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

/** Use it to be posted to the Cardboard; use it there to be posted home again. */
public class ItemPackingSlip extends Item {
	public ItemPackingSlip(String key, String texture, int id) {
		super(key, texture, id);
		setMaxStackSize(1);
	}

	@Override
	public ItemStack onUse(ItemStack stack, World world, Player player) {
		if (Cardboard.dim == null) { player.sendStatusMessage("The Cardboard did not register - see the log."); return stack; }
		if (world.isClientSide) { player.sendStatusMessage("The packing slip only works in singleplayer for now."); return stack; }
		Travel.request(Cardboard.dim);
		return stack;
	}
}
