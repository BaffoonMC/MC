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

	/**
	 * Blends while there is something to blend and power to do it, and stops the moment there isn't: power only
	 * drains while blending, so a half-used redstone waits for the next load. Whirrs while running.
	 */
	@Override
	public void tick() {
		maxCookTime = BLEND_TIME;
		if (worldObj == null || worldObj.isClientSide) return;
		boolean changed = false;
		boolean can = canBlend();
		if (can && currentBurnTime <= 0) {                                 // take a redstone to run on
			int p = power(furnaceItemStacks[POWER]);
			if (p > 0) {
				maxBurnTime = currentBurnTime = p;
				if (--furnaceItemStacks[POWER].stackSize <= 0) furnaceItemStacks[POWER] = null;
				changed = true;
			}
		}
		boolean running = can && currentBurnTime > 0;
		if (running) {
			if (currentCookTime % 30 == 0)                                  // each whirr lasts about 30 ticks
				worldObj.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, tilePos, "btavillagers:blender", 0.9F, 0.9F + worldObj.rand.nextFloat() * 0.2F);
			currentBurnTime--;
			if (++currentCookTime >= maxCookTime) {
				currentCookTime = 0;
				smeltItem();
				changed = true;
				worldObj.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, tilePos, "mob.slimeattack", 0.8F, 0.6F);
				running = canBlend() && (currentBurnTime > 0 || power(furnaceItemStacks[POWER]) > 0);
			}
		} else if (currentCookTime != 0) {
			currentCookTime = 0;                                            // took the meat out half way: start again
			changed = true;
		}
		int data = worldObj.getBlockData(tilePos);
		if (running != BlockLogicBlender.running(data) && worldObj.getBlockType(tilePos) == Flaying.blender)
			worldObj.setBlockDataNotify(tilePos, running ? data | RUNNING : data & ~RUNNING);
		if (changed) setChanged();
	}
}
