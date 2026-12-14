package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicRotatable;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;
import turniplabs.halplibe.helper.network.NetworkHandler;

/**
 * The Operating Table: a padded steel table with straps, longer than the block it stands in, along the way it was
 * placed facing. Click it with a sedated villager lying near and you lift it on and strap it; click it again,
 * gloved, to operate. See Surgery.
 */
public class BlockLogicOperatingTable extends BlockLogicRotatable {
	public BlockLogicOperatingTable(Block<?> block) {
		super(block, Materials.METAL);
	}

	/** The way the table runs, from its data: the game's directions 2..5 (north, south, west, east); 3 if unset. */
	public static int facing(int data) { int d = data & 7; return d >= 2 && d <= 5 ? d : 3; }

	@Override
	public boolean onInteracted(World w, TilePosc pos, Player p, Side side, double xHit, double yHit) {
		if (p.getHeldObject() != null) return false;
		if (w.isClientSide) return true;
		int x = pos.x(), y = pos.y(), z = pos.z();
		MobVillager on = strappedAt(w, x, y, z);
		if (on == null) {
			MobVillager near = null; double best = 6.0 * 6.0;
			AABBd box = new AABBd(x - 6, y - 3, z - 6, x + 7, y + 4, z + 7);
			for (MobVillager v : w.getEntitiesWithinAABB(MobVillager.class, box)) {
				if (v.body() != MobVillager.OUT_COLD || !v.isAlive()) continue;
				double d = v.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
				if (d < best) { best = d; near = v; }
			}
			if (near == null) {
				p.sendStatusMessage("Put a villager under with the Sedative, bring it close, then click the table.");
				return true;
			}
			near.strapTo(x, y, z, facing(w.getBlockData(pos)));
			w.playSoundAtEntity(null, near, "random.door_close", 0.6F, 1.4F);
			p.sendStatusMessage("You lift it onto the table and buckle the straps.");
			return true;
		}
		if (!Surgery.has(p, Surgery.gloves)) {
			p.sendStatusMessage("Gloves on first: you need Surgical Gloves on you to operate.");
			return true;
		}
		NetworkHandler.sendToPlayer(p, new OpenSurgeryMsg(on.id, x, y, z, on.profession(), on.sedatedTicks(), Surgery.tools(p)));
		return true;
	}

	/** The villager strapped to the table here, if any. */
	public static MobVillager strappedAt(World w, int x, int y, int z) {
		AABBd box = new AABBd(x - 2, y - 1, z - 2, x + 3, y + 3, z + 3);
		for (MobVillager v : w.getEntitiesWithinAABB(MobVillager.class, box))
			if (v.isAlive() && v.body() == MobVillager.STRAPPED && v.tableX == x && v.tableY == y && v.tableZ == z) return v;
		return null;
	}

	@Override
	public AABBdc getBoundsFromState(WorldSource src, TilePosc pos) { return new AABBd(0.0, 0.0, 0.0, 1.0, 0.875, 1.0); }

	@Override public boolean isCubeShaped() { return false; }
	@Override public boolean isSolidRender() { return false; }
}
