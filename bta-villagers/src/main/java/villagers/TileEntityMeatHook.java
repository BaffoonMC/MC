package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.player.Player;
import turniplabs.halplibe.helper.network.NetworkHandler;

/** What hangs from the hook: flay stage (0 empty .. 5 skeleton), rot (0..3), and which organs are gone (bitmask). */
public class TileEntityMeatHook extends TileEntity {
	public int stage, rot, organs, kind; // kind: 0 villager, 1 cow, 2 pig
	private int clock;

	public boolean organTaken(int i) { return (organs & (1 << i)) != 0; }

	@Override
	public void readAdditionalData(CompoundTag tag) {
		stage = tag.getInteger("Stage");
		rot = tag.getInteger("Rot");
		organs = tag.getInteger("Organs");
		kind = tag.getInteger("Kind");
	}

	@Override
	public void writeAdditionalData(CompoundTag tag) {
		tag.putInt("Stage", stage);
		tag.putInt("Rot", rot);
		tag.putInt("Organs", organs);
		tag.putInt("Kind", kind);
	}

	@Override
	public void tick() {
		if (worldObj == null || worldObj.isClientSide) return;
		clock++;
		// rot marches on, about nine minutes a level, unless ice sits beside the hook
		if (clock % 1200 == 0 && stage >= 1 && stage <= 4 && worldObj.rand.nextInt(9) == 0
				&& !BlockLogicCarcass.preserved(worldObj, tilePos.x(), tilePos.y(), tilePos.z())) {
			if (rot < 3) rot++;
			else { stage = 5; rot = 0; organs = 0; }
			sync();
		}
		// keep anyone nearby seeing the right body, even if they arrived after it was hung
		if (clock % 100 == 0 && stage > 0) sync();
	}

	/** Tell every player nearby what this hook holds now, and repaint it. */
	public void sync() {
		if (worldObj == null || worldObj.isClientSide) return;
		setChanged();
		for (Player p : worldObj.players) {
			double dx = p.x - tilePos.x(), dy = p.y - tilePos.y(), dz = p.z - tilePos.z();
			if (dx * dx + dy * dy + dz * dz < 64 * 64)
				NetworkHandler.sendToPlayer(p, new SyncHookMsg(tilePos.x(), tilePos.y(), tilePos.z(), stage, rot, organs, kind));
		}
	}
}
