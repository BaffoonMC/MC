package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;

/** What a dead sheep still wears: its wool colour (wool block meta, white 0) and whether any is left. */
public class TileEntityFleece extends TileEntity {
	public int color;
	public boolean woolly = false;                 // bare unless a living sheep's death dresses it in wool

	@Override
	public void readAdditionalData(CompoundTag tag) {
		color = tag.getInteger("Color");
		woolly = tag.getBoolean("Woolly");
	}

	@Override
	public void writeAdditionalData(CompoundTag tag) {
		tag.putInt("Color", color);
		tag.putBoolean("Woolly", woolly);
	}
}
