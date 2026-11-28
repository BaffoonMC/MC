package warriortale;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;

/**
 * The King Size Bed: a true 2x2. The placed block is the north-west
 * quarter (data 0); placement claims east, south and south-east as
 * data 1, 2, 3. Pillows span the two north quarters. Breaking any
 * quarter removes the whole bed. The union anchors to the centre seam.
 */
public class BlockLogicKingBed extends BlockLogic {
	private static boolean removing = false;

	public BlockLogicKingBed(Block<?> block) {
		super(block, Materials.CLOTH);
		setBlockBounds(0.0, 0.0, 0.0, 1.0, 0.5625, 1.0);
	}

	@Override
	public void onPlacedByMob(World w, TilePosc pos, Side side, Mob mob, double xHit, double yHit) {
		super.onPlacedByMob(w, pos, side, mob, xHit, yHit);
		if (w.isClientSide) return;
		int x = pos.x(), y = pos.y(), z = pos.z();
		int id = this.block.id();
		// the clicked block may be ANY corner of the 2x2: try each of the
		// four arrangements and take the first whose other three cells are
		// placeable (air, grass, flowers - the vanilla placement test)
		for (int ox = 0; ox >= -1; ox--) {
			for (int oz = 0; oz >= -1; oz--) {
				int nwX = x + ox, nwZ = z + oz;
				boolean fits = true;
				for (int dx = 0; dx <= 1 && fits; dx++)
					for (int dz = 0; dz <= 1 && fits; dz++) {
						int cx = nwX + dx, cz = nwZ + dz;
						if (cx == x && cz == z) continue;
						if (!w.canBlockBePlacedAt(id, cx, y, cz, false, Side.TOP)) fits = false;
					}
				if (!fits) continue;
				for (int dx = 0; dx <= 1; dx++)
					for (int dz = 0; dz <= 1; dz++) {
						int cx = nwX + dx, cz = nwZ + dz;
						int data = dx | (dz << 1);
						if (cx == x && cz == z) w.setBlockMetadataWithNotify(cx, y, cz, data);
						else w.setBlockAndMetadataWithNotify(cx, y, cz, id, data);
					}
				return;
			}
		}
		if (mob instanceof Player p) {
			p.sendStatusMessage("The king bed needs a clear 2x2 of ground.");
		}
	}

	@Override
	public void onRemoved(World w, TilePosc pos, int data) {
		if (!removing) {
			removing = true;
			try {
				// data: bit 0 = east half, bit 1 = south half; walk back to NW
				int nwX = pos.x() - (data & 1);
				int nwZ = pos.z() - ((data >> 1) & 1);
				int y = pos.y();
				TilePos t = new TilePos();
				for (int dx = 0; dx <= 1; dx++)
					for (int dz = 0; dz <= 1; dz++) {
						t.x = nwX + dx; t.y = y; t.z = nwZ + dz;
						if (t.x == pos.x() && t.z == pos.z()) continue;
						if (w.getBlockType(t) == this.block) w.setBlockWithNotify(t.x, t.y, t.z, 0);
					}
			} finally {
				removing = false;
			}
		}
		super.onRemoved(w, pos, data);
	}

	@Override
	public boolean onInteracted(World w, TilePosc pos, Player p, Side side, double xHit, double yHit) {
		if (!w.isClientSide) p.sendStatusMessage("A king bed. Promised folk will come to it at night; the pillows face north.");
		return true;
	}
}
