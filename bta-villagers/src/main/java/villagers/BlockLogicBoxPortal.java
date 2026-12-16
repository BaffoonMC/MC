package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

import java.util.Random;

/**
 * The box portal: an open cardboard box with its flaps folded out and a purple swirl turning inside it. Step (or
 * jump) into it and you're posted to the Cardboard; the one waiting by where you land there posts you home. It holds
 * nothing up - you sink into it like long grass - and it only fires as you get in: standing in it after you arrive,
 * nothing happens until you step out and back in.
 */
public class BlockLogicBoxPortal extends BlockLogic {
	/** When a player was last inside one (any), and whether that was the same visit (ms). */
	private static long lastTouch;

	public BlockLogicBoxPortal(Block<?> block) {
		super(block, Materials.CLOTH);
	}

	@Override public boolean isCubeShaped() { return false; }
	@Override public boolean isSolidRender() { return false; }
	@Override public AABBdc getCollisionAABB(WorldSource src, TilePosc pos) { return null; }
	@Override public AABBdc getBoundsFromState(WorldSource src, TilePosc pos) { return new AABBd(0.0625, 0.0, 0.0625, 0.9375, 0.625, 0.9375); }

	@Override
	public void onEntityCollision(World world, TilePosc pos, Entity e) {
		if (world.isClientSide || !(e instanceof Player)) return;
		long now = System.currentTimeMillis();
		boolean fresh = now - lastTouch > 500;                           // getting in, not still standing in it
		lastTouch = now;
		if (!fresh || now - Travel.lastArrival < 2500 || Cardboard.dim == null) return;
		if (Travel.request(Cardboard.dim)) world.playSoundAtEntity(null, e, "random.pop", 0.8F, 0.6F);
	}

	@Override
	public void animationTick(World world, TilePosc pos, Random r) {                 // purple motes drifting up out of it
		for (int i = 0; i < 2; i++)
			world.spawnParticle("portal", pos.x() + 0.2 + r.nextDouble() * 0.6, pos.y() + 0.55, pos.z() + 0.2 + r.nextDouble() * 0.6,
				(r.nextDouble() - 0.5) * 0.2, 0.25 + r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.2, 0, false);
	}
}
