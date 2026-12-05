package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;

/** A spawn egg for one rank of the cult. Cultists from eggs stay put instead of fading away with the night. */
public class ItemCultistEgg extends Item {
	private final int rank;

	public ItemCultistEgg(String key, String texture, int id, int rank) {
		super(key, texture, id);
		this.rank = rank;
	}

	@Override
	public boolean onUseOnBlock(ItemStack stack, World world, Player player, TilePosc pos, Side side, double xHit, double yHit) {
		if (world.isClientSide) return true;
		MobCultist c = new MobCultist(world);
		c.setPos(pos.x() + side.offsetX() + 0.5, pos.y() + side.offsetY(), pos.z() + side.offsetZ() + 0.5);
		c.spawnInit();
		c.setRank(rank);
		c.setPersistent();
		if (stack.hasCustomName()) c.setNickname(stack.getCustomName());
		world.entityJoinedWorld(c);
		if (player != null) stack.consumeItem(player);
		return true;
	}
}
