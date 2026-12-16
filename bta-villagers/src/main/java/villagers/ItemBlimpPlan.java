package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

/**
 * The cult's plan of its blimp, taken from one you brought down: old parchment, the blimp drawn on it in red ink,
 * sealed in red wax. Use it to unroll it (ScreenBlimpPlan): what each part takes, and how they go together. It's
 * the key to making a blimp of your own: it sits in the middle of the workbench, and stays there - crafting hands
 * it back - so one plan builds as many blimps as you like.
 */
public class ItemBlimpPlan extends Item {
	public ItemBlimpPlan(String key, String texture, int id) {
		super(key, texture, id);
		setMaxStackSize(1);
		setContainerItem(this);
	}

	@Override
	public ItemStack onUse(ItemStack stack, World world, Player player) {
		if (!turniplabs.halplibe.helper.EnvironmentHelper.isServerEnvironment()) ClientHooks.openPlan();
		return stack;
	}
}
