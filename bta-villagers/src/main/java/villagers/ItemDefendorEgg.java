package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;

/** A spawn egg with a soldier inside: use it on a block and a Defendor takes up his post there. */
public class ItemDefendorEgg extends Item {
	public ItemDefendorEgg(String key, String texture, int id) {
		super(key, texture, id);
	}

	@Override
	public boolean onUseOnBlock(ItemStack stack, World world, Player player, TilePosc pos, Side side, double xHit, double yHit) {
		if (world.isClientSide) return true;
		double x = pos.x() + side.offsetX() + 0.5, y = pos.y() + side.offsetY(), z = pos.z() + side.offsetZ() + 0.5;
		MobDefendor d = new MobDefendor(world);
		d.setPos(x, y, z);
		d.spawnInit();
		d.setSkinVariant(0);
		if (stack.hasCustomName()) d.setNickname(stack.getCustomName());
		world.entityJoinedWorld(d);
		if (player != null) stack.consumeItem(player);
		return true;
	}
}
