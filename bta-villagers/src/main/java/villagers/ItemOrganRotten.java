package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;

/** An organ gone green. The inhuman find it a delicacy; everyone else regrets it. */
public class ItemOrganRotten extends Item {
	private final int heal;

	public ItemOrganRotten(String key, String texture, int id, int heal) {
		super(key, texture, id);
		this.heal = heal + 2;
		setMaxStackSize(8);
	}

	@Override
	public ItemStack onUse(ItemStack stack, World world, Player player) {
		if (world.isClientSide) return stack;
		if (Inhuman.is(player)) {
			if (player.getHealth() >= player.getMaxHealth()) return stack;
			stack.consumeItem(player);
			player.heal(heal);
			world.playSoundAtEntity(null, player, "random.bite", 0.6F, 0.7F);
		} else {
			stack.consumeItem(player);
			player.hurt(null, 2, DamageType.COMBAT);
			player.sendStatusMessage("It has turned. Your whole body objects.");
			world.playSoundAtEntity(null, player, "random.bite", 0.6F, 0.7F);
		}
		return stack;
	}
}
