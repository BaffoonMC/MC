package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.EnumDropCause;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;

/** A dead sheep, wool and all. A knife or shears takes the fleece first (wool of its true colour);
 *  only a bare body is worth carrying off or breaking down. */
public class BlockLogicCarcassSheep extends BlockLogicCarcass {

	public BlockLogicCarcassSheep(Block<?> block) {
		super(block, () -> Flaying.sheepCarcassItem, 0.6, 1, 2);
	}

	private TileEntityFleece fleece(WorldSource w, TilePosc pos) {
		TileEntity t = w.getTileEntity(pos);
		return t instanceof TileEntityFleece ? (TileEntityFleece) t : null;
	}

	@Override
	public boolean onInteracted(World w, TilePosc pos, Player p, Side side, double xHit, double yHit) {
		TileEntityFleece f = fleece(w, pos);
		ItemStack held = p.getHeldItem();
		boolean blade = held != null && (held.getItem() == Flaying.knife
			|| held.getItem() instanceof net.minecraft.core.item.tool.ItemToolShears);
		if (f != null && f.woolly && blade) {                            // the fleece comes off first
			if (w.isClientSide) return true;
			f.woolly = false;
			f.setChanged();
			w.dropItem(pos.x(), pos.y() + 1, pos.z(),
				new ItemStack(net.minecraft.core.block.Blocks.WOOL, 2 + w.rand.nextInt(2), f.color));
			w.markBlockNeedsUpdate(pos.x(), pos.y(), pos.z());
			w.playSoundEffectAtTile(null, net.minecraft.core.sound.SoundCategory.WORLD_SOUNDS, pos, "mob.sheep", 0.8F, 1.1F);
			return true;
		}
		if (f != null && f.woolly) return false;                         // too much wool in the way to carry it
		return super.onInteracted(w, pos, p, side, xHit, yHit);
	}

	@Override
	public ItemStack[] getBreakResult(World w, EnumDropCause cause, int data, TileEntity te) {
		boolean woolly = te instanceof TileEntityFleece && ((TileEntityFleece) te).woolly;
		int color = te instanceof TileEntityFleece ? ((TileEntityFleece) te).color : 0;
		Item meat = Flaying.muttonRaw;
		if (woolly)
			return new ItemStack[]{new ItemStack(net.minecraft.core.block.Blocks.WOOL, 2, color),
				new ItemStack(meat, 2), new ItemStack(net.minecraft.core.item.Items.BONE, 1)};
		return new ItemStack[]{new ItemStack(meat, 2), new ItemStack(net.minecraft.core.item.Items.BONE, 1)};
	}
}
