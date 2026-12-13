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

	public TileEntityBody() {}
	public TileEntityBody(int sort, int look) { this.sort = sort; this.look = look; }

	@Override
	public void readAdditionalData(CompoundTag tag) {
		sort = tag.getInteger("BodySort");
		look = tag.getInteger("BodyLook");
	}

	@Override
	public void writeAdditionalData(CompoundTag tag) {
		tag.putInt("BodySort", sort);
		tag.putInt("BodyLook", look);
	}
}
