package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;

/** A villager's body over your shoulder. Lay it down on the ground, or hang it on a meat hook. Its rot travels with it. */
public class ItemCarcass extends Item {
	private final java.util.function.Supplier<net.minecraft.core.block.Block<?>> target;

	public ItemCarcass(String key, String texture, int id, java.util.function.Supplier<net.minecraft.core.block.Block<?>> target) {
		super(key, texture, id);
		this.target = target;
		setMaxStackSize(1);
	}

	/** The carcass block this item places (and is drawn as, carried in both arms). */
	public net.minecraft.core.block.Block<?> carcassBlock() {
		return target.get();
	}

	@Override
	public boolean onUseOnBlock(ItemStack stack, World w, Player p, TilePosc pos, Side side, double xHit, double yHit) {
		int x = pos.x(), y = pos.y(), z = pos.z();
		// clicking the hook is handled by the hook itself
		if (w.getBlockId(x, y, z) == Flaying.meatHook.id()) return false;
		int tx = x + side.offsetX(), ty = y + side.offsetY(), tz = z + side.offsetZ();
		if (w.getBlockId(tx, ty, tz) != 0 || w.getBlockId(tx, ty - 1, tz) == 0) return false;
		if (!w.isClientSide) {
			int facing = Flaying.groundFacing(Flaying.kindOf(target.get()), p.yRot);
			int rot = stack.getMetadata() & 3;
			w.setBlockAndMetadataWithNotify(tx, ty, tz, target.get().id(), facing | (rot << 2));
			stack.consumeItem(p);
		}
		return true;
	}
}
