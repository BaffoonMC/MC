package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.enums.EnumDropCause;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.joml.primitives.AABBdc;

import java.util.Random;

/** Blood on the floor where a body fell: a flat stain you walk through, that soaks away over a few minutes.
 *  Anything placed overwrites it and water washes it off (block tags); breaking it gives nothing. Meta: which stain
 *  (bits 0-1); bit 2 marks old, dried blood, which never soaks away. */
public class BlockLogicBloodSplat extends BlockLogic {
	public BlockLogicBloodSplat(Block<?> block) {
		super(block, Materials.DECORATION);
		setBlockBounds(0.0, 0.0, 0.0, 1.0, 1.0 / 32.0, 1.0);
	}

	@Override public boolean isCubeShaped() { return false; }
	@Override public boolean isSolidRender() { return false; }
	@Override public AABBdc getCollisionAABB(WorldSource src, TilePosc pos) { return null; }

	@Override
	public boolean canPlaceAt(World w, TilePosc pos) {
		return w.isBlockNormalCube(new TilePos(pos.x(), pos.y() - 1, pos.z()));
	}

	@Override
	public void onNeighborChanged(World w, TilePosc pos, Block<?> changed) {
		if (!canPlaceAt(w, pos)) w.setBlockWithNotify(pos.x(), pos.y(), pos.z(), 0);   // the floor went: so does the stain
	}

	@Override
	public void updateTick(World w, TilePosc pos, Random rand, boolean randomTick) {
		if ((w.getBlockData(pos) & 4) != 0) return;     // dried in long ago (abandoned villages): it stays
		if (randomTick && !w.isClientSide && rand.nextInt(4) == 0) w.setBlockWithNotify(pos.x(), pos.y(), pos.z(), 0);
	}

	@Override
	public ItemStack[] getBreakResult(World w, EnumDropCause cause, int data, TileEntity te) { return new ItemStack[0]; }
}
