package villagers;

import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.ListTag;
import com.mojang.nbt.tags.Tag;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.InventorySorter;
import net.minecraft.core.player.inventory.container.Container;

/**
 * The chest at the back of your blimp, where the jumper's bench was: a chest's worth (27 slots), opened with the
 * game's own chest screen. It keeps a note of when it was last looked into (the open screen asks every tick whether
 * it's still good), so the blimp can show its lid up while it's open.
 */
public class BlimpChest implements Container {
	public static final int SIZE = 27;
	private final MobBlimp blimp;
	private final ItemStack[] items = new ItemStack[SIZE];
	/** The blimp's tick when the open screen last asked after it. */
	public int lastLooked = -100;

	public BlimpChest(MobBlimp blimp) { this.blimp = blimp; }

	@Override public int getContainerSize() { return SIZE; }
	@Override public ItemStack getItem(int i) { return items[i]; }

	@Override
	public ItemStack removeItem(int i, int n) {
		ItemStack s = items[i];
		if (s == null) return null;
		if (s.stackSize <= n) { items[i] = null; return s; }
		ItemStack out = s.splitStack(n);
		if (s.stackSize <= 0) items[i] = null;
		return out;
	}

	@Override
	public void setItem(int i, ItemStack s) {
		items[i] = s;
		if (s != null && s.stackSize > getMaxStackSize()) s.stackSize = getMaxStackSize();
	}

	@Override public String getNameTranslationKey() { return "container.btavillagers.blimp_chest.name"; }
	@Override public int getMaxStackSize() { return 64; }
	@Override public void setChanged() {}

	/** Good while the blimp's still there, still has its chest, and you're within reach of it. */
	@Override
	public boolean stillValid(Player p) {
		if (blimp.isRemoved() || !blimp.hasChest()) return false;
		lastLooked = blimp.tickCount;
		return p.distanceToSqr(blimp) <= 64.0;
	}

	@Override public void sort() { InventorySorter.sortInventory(items); }

	public void save(CompoundTag tag) {
		ListTag list = new ListTag();
		for (int i = 0; i < SIZE; i++) {
			if (items[i] == null) continue;
			CompoundTag t = new CompoundTag();
			t.putByte("Slot", (byte) i);
			items[i].writeToNBT(t);
			list.addTag(t);
		}
		tag.put("BlimpChestItems", list);
	}

	public void load(CompoundTag tag) {
		ListTag list = tag.getList("BlimpChestItems");
		if (list == null) return;
		for (int k = 0; k < list.tagCount(); k++) {
			Tag<?> t = list.tagAt(k);
			if (!(t instanceof CompoundTag)) continue;
			int i = ((CompoundTag) t).getByte("Slot") & 255;
			if (i < SIZE) items[i] = ItemStack.readItemStackFromNbt((CompoundTag) t);
		}
	}

	/** Everything in it, spilled out where the blimp was (it's gone, or the chest's coming off). */
	public void spill() {
		int x = net.minecraft.core.util.helper.MathHelper.floor(blimp.x), y = net.minecraft.core.util.helper.MathHelper.floor(blimp.y),
			z = net.minecraft.core.util.helper.MathHelper.floor(blimp.z);
		for (int i = 0; i < SIZE; i++) {
			if (items[i] != null) blimp.world.dropItem(x, y, z, items[i]);
			items[i] = null;
		}
	}
}
