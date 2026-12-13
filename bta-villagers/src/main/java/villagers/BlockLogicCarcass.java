package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicFallingBlock;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.EnumDropCause;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

import java.util.Random;

/**
 * A villager's body, lying where it fell. Meta: facing (low 2 bits) and rot (high 2 bits).
 * Use it to pick it up (rot comes with it); it slowly decomposes unless ice sits beside it,
 * and a fully decayed body crumbles to bones.
 */
public class BlockLogicCarcass extends BlockLogicFallingBlock {
	private final java.util.function.Supplier<net.minecraft.core.item.Item> drop;
	private final double height;
	private final int bonesBase, bonesSpread;

	public BlockLogicCarcass(Block<?> block) {
		this(block, () -> Flaying.carcassItem, 0.375, 1, 3);
	}

	public BlockLogicCarcass(Block<?> block, java.util.function.Supplier<net.minecraft.core.item.Item> drop, double height, int bonesBase, int bonesSpread) {
		super(block, Materials.WOOD);
		this.drop = drop; this.height = height; this.bonesBase = bonesBase; this.bonesSpread = bonesSpread;
		setBlockBounds(0.0, 0.0, 0.0, 1.0, height, 1.0);
	}

	public static int rotOf(int data) { return (data >> 2) & 3; }

	static boolean preserved(World w, int x, int y, int z) {
		int ice = Blocks.ICE.id();
		return w.getBlockId(x + 1, y, z) == ice || w.getBlockId(x - 1, y, z) == ice
			|| w.getBlockId(x, y, z + 1) == ice || w.getBlockId(x, y, z - 1) == ice
			|| w.getBlockId(x, y + 1, z) == ice || w.getBlockId(x, y - 1, z) == ice;
	}

	@Override
	public boolean onInteracted(World w, TilePosc pos, Player p, Side side, double xHit, double yHit) {
		if (p.getHeldObject() != null) return false;             // arms full: let the game put down what's carried
		if (p.getHeldItem() != null) return false;               // a body takes both hands: empty them first
		if (w.isClientSide) return true;
		int data = w.getBlockData(pos);
		TileEntity te = w.getTileEntity(pos);                            // the fleece (or nothing) comes along
		w.setBlockWithNotify(pos.x(), pos.y(), pos.z(), 0);
		net.minecraft.core.block.motion.CarriedBlock carried = new net.minecraft.core.block.motion.CarriedBlock(p, block, data, te);
		if (te != null) te.carriedBlock = carried;                      // as the game's own pick-up does: placing it back reads this
		p.setHeldObject(carried);
		w.playSoundEffectAtTile(null, net.minecraft.core.sound.SoundCategory.WORLD_SOUNDS, pos, "mob.slimeattack", 0.6F, 0.8F);
		return true;
	}

	/** However it was set down, a body lies the way its setter faces - keeping its rot, never its old angle.
	 *  The carry system calls this right after placing, with the carrier as the mob. */
	@Override
	public void onPlacedByMob(World w, TilePosc pos, Side side, net.minecraft.core.entity.Mob mob, double xHit, double yHit) {
		super.onPlacedByMob(w, pos, side, mob, xHit, yHit);
		if (mob == null) return;
		int data = w.getBlockData(pos);
		// set down in the ordinary way it is a body again, lying at whatever angle you face - not a block.
		// (Sneak while placing to keep it as a block, for building with.)
		if (!w.isClientSide && mob instanceof Player && !mob.isSneaking()) {
			int kind = Flaying.kindOf(this.block);
			TileEntity te = w.getTileEntity(pos);
			int color = te instanceof TileEntityFleece ? ((TileEntityFleece) te).color : 0;
			boolean woolly = te instanceof TileEntityFleece && ((TileEntityFleece) te).woolly;
			int sort = te instanceof TileEntityBody ? ((TileEntityBody) te).sort : 0;      // the same body it was
			int look = te instanceof TileEntityBody ? ((TileEntityBody) te).look : 0;
			w.setBlockWithNotify(pos.x(), pos.y(), pos.z(), 0);
			MobCorpse.lay(w, kind < 0 ? 0 : kind, pos.x() + 0.5, pos.y(), pos.z() + 0.5, mob.yRot, rotOf(data), color, woolly, sort, look);
			return;
		}
		int facing = Flaying.groundFacing(Flaying.kindOf(this.block), mob.yRot);
		if ((data & 3) != facing) w.setBlockMetadataWithNotify(pos.x(), pos.y(), pos.z(), (data & ~3) | facing);
	}

	@Override
	public void updateTick(World w, TilePosc pos, Random rand, boolean randomTick) {
		super.updateTick(w, pos, rand, randomTick);               // gravity first: a body drops if nothing holds it
		if (w.getBlockId(pos.x(), pos.y(), pos.z()) != this.block.id()) return;   // it fell away from here
		if (!randomTick || w.isClientSide) return;
		if (rand.nextInt(5) != 0) return;
		int x = pos.x(), y = pos.y(), z = pos.z();
		if (preserved(w, x, y, z)) return;
		int data = w.getBlockData(pos);
		int rot = rotOf(data);
		if (rot < 3) {
			w.setBlockMetadataWithNotify(x, y, z, (data & 3) | ((rot + 1) << 2));
		} else {
			w.setBlockWithNotify(x, y, z, 0);
			int bones = bonesBase + rand.nextInt(bonesSpread);
			w.dropItem(x, y, z, new ItemStack(net.minecraft.core.item.Items.BONE, bones));
		}
	}

	@Override
	public ItemStack[] getBreakResult(World w, EnumDropCause cause, int data, TileEntity te) {
		// a body is carried, not pocketed: hacked apart where it lies it only gives some meat and bones
		int kind = Flaying.kindOf(block);
		return new ItemStack[]{new ItemStack(Flaying.meatOf(kind < 0 ? 0 : kind), 2), new ItemStack(net.minecraft.core.item.Items.BONE, bonesBase)};
	}

	@Override
	public AABBdc getBoundsFromState(WorldSource src, TilePosc pos) { return new AABBd(0.0, 0.0, 0.0, 1.0, height, 1.0); }

	@Override
	public AABBdc getSelectionAABB(WorldSource src, TilePosc pos) {
		// the outline hugs the body instead of boxing the whole cell
		// in WORLD coordinates - the base method translates by pos, so an override must too,
		// or the clickable box sits at the world origin and the body can never be targeted
		int f = src.getBlockData(pos) & 3;
		double near = 0.08, far = 0.92, h = Math.min(height + 0.07, 0.48);
		double x = pos.x(), y = pos.y(), z = pos.z();
		return (f & 1) == 0
			? new AABBd(x + near, y, z, x + far, y + h, z + 1.0)
			: new AABBd(x, y, z + near, x + 1.0, y + h, z + far);
	}

	@Override public boolean isCubeShaped() { return false; }
	@Override public boolean isSolidRender() { return false; }
}
