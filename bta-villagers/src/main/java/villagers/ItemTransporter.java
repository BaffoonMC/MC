package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

/** A stand-in for the portal: use it to pass into the Foam, use it again there to come back. */
public class ItemTransporter extends Item {

	public ItemTransporter(String key, String texture, int id) {
		super(key, texture, id);
		setMaxStackSize(1);
	}

	@Override
	public ItemStack onUse(ItemStack stack, World world, Player player) {
		if (Flaying.foamDim == null) {
			player.sendStatusMessage("The Foam did not register - see the log.");
			return stack;
		}
		if (world.isClientSide) {
			player.sendStatusMessage("The transporter only works in singleplayer for now.");
			return stack;
		}
		Travel.request();
		return stack;
	}
}
