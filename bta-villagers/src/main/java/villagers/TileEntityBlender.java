package villagers;

import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.sound.SoundCategory;

import java.util.HashMap;
import java.util.Map;

/**
 * The Flesh Blender. Built on the game's furnace, so it has the furnace's three slots, its saving, and its screen
 * syncing on servers: slot 0 takes a carcass, organs or meat, slot 1 takes redstone to power it, slot 2 fills with
 * Flesh Paste. Runs while powered and there is something to blend, and turns its block's "running" bit on and off.
 */
public class TileEntityBlender extends TileEntityFurnace {
	public static final int IN = 0, POWER = 1, OUT = 2;
	/** Ticks to blend one thing, and how long one redstone dust runs it (two blends). */
	public static final int BLEND_TIME = 160, REDSTONE_POWER = 320;
	public static final int RUNNING = 8;
	public static final String TITLE = "gui.btavillagers.blender.label";

	private static final Map<Integer, ItemStack> RECIPES = new HashMap<>();

	public static void add(Item in, ItemStack out) {
		if (in != null && out != null) RECIPES.put(in.id, out);
	}

	/** What blending this gives, or null if it can't be blended. */
	public static ItemStack result(ItemStack in) {
		if (in == null) return null;
		ItemStack r = RECIPES.get(in.itemID);
		return r == null ? null : r.copy();
	}

	public static int power(ItemStack s) {
		return s != null && s.itemID == Items.DUST_REDSTONE.id ? REDSTONE_POWER : 0;
	}

	public TileEntityBlender() {
		maxCookTime = BLEND_TIME;
	}

	@Override
	public String getNameTranslationKey() {
		return TITLE;
	}

	private boolean canBlend() {
		ItemStack r = result(furnaceItemStacks[IN]);
		if (r == null) return false;
		ItemStack out = furnaceItemStacks[OUT];
		if (out == null) return true;
		if (!out.isItemEqual(r)) return false;
		return out.stackSize + r.stackSize <= Math.min(getMaxStackSize(), out.getMaxStackSize());
	}

	@Override
	public void smeltItem() {
		if (!canBlend()) return;
		ItemStack r = result(furnaceItemStacks[IN]);
		if (furnaceItemStacks[OUT] == null) furnaceItemStacks[OUT] = r;
		else furnaceItemStacks[OUT].stackSize += r.stackSize;
		if (--furnaceItemStacks[IN].stackSize <= 0) furnaceItemStacks[IN] = null;
	}

	@Override
	public void tick() {
		maxCookTime = BLEND_TIME;
		boolean wasRunning = currentBurnTime > 0, changed = false;
		if (currentBurnTime > 0) currentBurnTime--;
		if (worldObj != null && !worldObj.isClientSide) {
			if (currentBurnTime == 0 && canBlend()) {                       // take a redstone to run on
				maxBurnTime = currentBurnTime = power(furnaceItemStacks[POWER]);
				if (currentBurnTime > 0) {
					changed = true;
					if (--furnaceItemStacks[POWER].stackSize <= 0) furnaceItemStacks[POWER] = null;
				}
			}
			if (isBurning() && canBlend()) {
				if (++currentCookTime >= maxCookTime) {
					currentCookTime = 0;
					smeltItem();
					changed = true;
					worldObj.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, tilePos, "mob.slimeattack", 0.7F, 0.6F);
				} else if (currentCookTime % 30 == 1) {
					worldObj.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, tilePos, "mob.slime", 0.5F, 0.5F + worldObj.rand.nextFloat() * 0.3F);
				}
			} else {
				currentCookTime = 0;
			}
			boolean running = currentBurnTime > 0;
			if (running != wasRunning) {
				changed = true;
				int data = worldObj.getBlockData(tilePos);
				int next = running ? data | RUNNING : data & ~RUNNING;
				if (next != data && worldObj.getBlockType(tilePos) == Flaying.blender)
					worldObj.setBlockDataNotify(tilePos, next);
			}
		}
		if (changed) setChanged();
	}
}
