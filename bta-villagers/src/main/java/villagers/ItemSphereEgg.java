package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;

/** The Sphere's egg. Used plainly it calls the god the proper way: the faithful gather and the chant
 *  begins, exactly as /summon does. Used sneaking it skips the ritual - the god arrives already awake. */
public class ItemSphereEgg extends Item {

	public ItemSphereEgg(String key, String texture, int id) {
		super(key, texture, id);
	}

	@Override
	public boolean onUseOnBlock(ItemStack stack, World world, Player player, TilePosc pos, Side side, double xHit, double yHit) {
		if (world.isClientSide) return true;
		MobSphere s = new MobSphere(world);
		s.setPos(pos.x() + side.offsetX() + 0.5, pos.y() + side.offsetY() + 0.5, pos.z() + side.offsetZ() + 0.5);
		world.entityJoinedWorld(s);
		if (player != null && player.isSneaking()) s.awakenNow();
		if (player != null) stack.consumeItem(player);
		return true;
	}
}
