package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicRotatable;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

import java.util.Random;

/**
 * The Flesh Blender's block: faces whoever placed it (buttons to the front), opens its screen when used, and while
 * running (data bit 8, set by TileEntityBlender) spatters red inside the jar.
 */
public class BlockLogicBlender extends BlockLogicRotatable {
	public BlockLogicBlender(Block<?> block) {
		super(block, Materials.METAL);
	}

	public static boolean running(int data) { return (data & TileEntityBlender.RUNNING) != 0; }

	@Override
	public boolean onInteracted(World w, TilePosc pos, Player p, Side side, double xHit, double yHit) {
		net.minecraft.core.block.motion.CarriedBlock carried = Flaying.carriedCarcass(p);
		if (carried == null && p.getHeldObject() != null) return false;
		if (!w.isClientSide) {
			TileEntity t = w.getTileEntity(pos);
			if (!(t instanceof TileEntityBlender)) return true;
			TileEntityBlender b = (TileEntityBlender) t;
			if (carried != null) {                                  // tip the body you're carrying into the jar
				if (b.getItem(TileEntityBlender.IN) != null) {
					p.sendStatusMessage("The blender is full.");
					return true;
				}
				net.minecraft.core.item.ItemStack body = new net.minecraft.core.item.ItemStack(Flaying.carcassOf(Flaying.kindOf(carried.block())), 1);
				body.setMetadata(BlockLogicCarcass.rotOf(carried.metadata()));
				b.setItem(TileEntityBlender.IN, body);
				p.setHeldObject(null);
				b.setChanged();
				w.playSoundEffectAtTile(null, net.minecraft.core.sound.SoundCategory.WORLD_SOUNDS, pos, "mob.slimeattack", 0.8F, 0.6F);
			} else {
				p.displayFurnaceScreen(b);
			}
		}
		return true;
	}

	@Override
	public void animationTick(World w, TilePosc pos, Random rand) {
		if (!running(w.getBlockData(pos))) return;
		for (int i = 0; i < 2; i++) {
			double x = pos.x() + 0.3 + rand.nextDouble() * 0.4, y = pos.y() + 0.45 + rand.nextDouble() * 0.25, z = pos.z() + 0.3 + rand.nextDouble() * 0.4;
			w.spawnParticle("reddust", x, y, z, 0.0, 0.0, 0.0, 0, false);
		}
	}

	@Override
	public AABBdc getBoundsFromState(WorldSource src, TilePosc pos) { return new AABBd(0.125, 0.0, 0.125, 0.875, 1.0, 0.875); }

	@Override public boolean isCubeShaped() { return false; }
	@Override public boolean isSolidRender() { return false; }
}
