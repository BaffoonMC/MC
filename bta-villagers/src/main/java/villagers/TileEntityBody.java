package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;

/**
 * Who a villager-born carcass was: its corpse sort (0 villager, 1 cultist, 2 Blood Priest, 3 Defendor, 4 taken down off
 * a stake) and look (the face or rank, or the staked skin). It rides along in your arms when you carry the body and
 * goes back into it when you set it down, so a body is still the same body after it has been moved.
 */
public class TileEntityBody extends TileEntity {
	public int sort, look;
	/** Whether this came from an actual body (a carcass placed from the inventory knows no one: it keeps the plain carcass look). */
	public boolean known;

	public TileEntityBody() {}
	public TileEntityBody(int sort, int look) { this.sort = sort; this.look = look; this.known = true; }

	/** The skin it is drawn in (models/block/flay/carcass_body_<key>_*), or null for the plain carcass. */
	public String skinKey() {
		if (!known) return null;
		switch (sort) {
			case 0: return "v" + Math.floorMod(look, 5);
			case 1: return "c" + Math.min(2, Math.max(0, look));
			case 2: return "bp";
			case 4: return "d" + Math.min(4, look & 7) + ((look & 8) != 0 ? "m" : "b");
			default: return null;
		}
	}

	@Override
	public void readAdditionalData(CompoundTag tag) {
		sort = tag.getInteger("BodySort");
		look = tag.getInteger("BodyLook");
		known = tag.getBoolean("BodyKnown");
	}

	@Override
	public void writeAdditionalData(CompoundTag tag) {
		tag.putInt("BodySort", sort);
		tag.putInt("BodyLook", look);
		tag.putBoolean("BodyKnown", known);
	}
}
