package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.EnumDropCause;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemBucket;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

import java.util.Random;

/**
 * The cauldron: an iron pot on four feet. Fill it with a water bucket, set a fire (or lava, or a lit
 * brazier) beneath it, and drop in villager flesh or organs; once it has simmered, scoop out Hearty
 * Stew with a bowl. Meta: water level (bits 0-1, 0..3) and ingredients (bits 2-3, 0..3).
 */
public class BlockLogicCauldron extends BlockLogic {
	public BlockLogicCauldron(Block<?> block) {
		super(block, Materials.METAL);
		setBlockBounds(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
	}

	public static int water(int data) { return data & 3; }
	public static int filling(int data) { return (data >> 2) & 3; }
	private static int pack(int water, int filling) { return (water & 3) | ((filling & 3) << 2); }

	public static boolean boiling(World w, int x, int y, int z) {
		int below = w.getBlockId(x, y - 1, z);
		return below == Blocks.FIRE.id() || below == Blocks.FLUID_LAVA_STILL.id()
			|| below == Blocks.FLUID_LAVA_FLOWING.id() || below == Blocks.BRAZIER_ACTIVE.id();
	}

	private static boolean isIngredient(Item it) {
		if (it == Flaying.fleshRaw || it == Flaying.fleshCooked || it == Flaying.beefRaw || it == Flaying.beefCooked
			|| it == net.minecraft.core.item.Items.FOOD_PORKCHOP_RAW || it == net.minecraft.core.item.Items.FOOD_PORKCHOP_COOKED) return true;
		for (int i = 0; i < 6; i++)
			if (it == Flaying.organ[i] || it == Flaying.organCooked[i]
				|| it == Flaying.cowOrgan[i] || it == Flaying.cowOrganCooked[i]
				|| it == Flaying.pigOrgan[i] || it == Flaying.pigOrganCooked[i]) return true;
		return false;
	}

	private static boolean isRottenIngredient(Item it) {
		for (int i = 0; i < 6; i++)
			if (it == Flaying.organRotten[i] || it == Flaying.cowOrganRotten[i] || it == Flaying.pigOrganRotten[i]) return true;
		return it == Villagers.rottenMeat;
	}

	@Override
	public boolean onInteracted(World w, TilePosc pos, Player p, Side side, double xHit, double yHit) {
		int x = pos.x(), y = pos.y(), z = pos.z();
		int data = w.getBlockData(pos);
		int lvl = water(data), ing = filling(data);
		ItemStack held = p.getHeldItem();

		// a water bucket fills it to the brim
		if (held != null && held.getItem() instanceof ItemBucket
				&& ItemBucket.STATE_WATER.equals(ItemBucket.getState(held))) {
			if (lvl >= 3) { if (!w.isClientSide) p.sendStatusMessage("It's full."); return true; }
			if (!w.isClientSide) {
				ItemBucket.setState(held, ItemBucket.STATE_EMPTY);
				w.setBlockMetadataWithNotify(x, y, z, pack(3, ing));
				w.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, pos, "random.splash", 0.6F, 1.0F);
			}
			return true;
		}

		if (held != null && isRottenIngredient(held.getItem())) {
			if (!w.isClientSide) p.sendStatusMessage("Not in the pot. Rot spreads.");
			return true;
		}

		// meat and organs go in the water
		if (held != null && isIngredient(held.getItem())) {
			if (lvl == 0) { if (!w.isClientSide) p.sendStatusMessage("It needs water first."); return true; }
			if (ing >= 3) { if (!w.isClientSide) p.sendStatusMessage("The broth is as thick as it gets."); return true; }
			if (!w.isClientSide) {
				held.consumeItem(p);
				w.setBlockMetadataWithNotify(x, y, z, pack(lvl, ing + 1));
				w.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, pos, "random.splash", 0.4F, 1.4F);
			}
			return true;
		}

		// a bowl takes a serving
		if (held != null && held.getItem() == Items.BOWL) {
			if (ing == 0 || lvl == 0) { if (!w.isClientSide) p.sendStatusMessage("Just water in there."); return true; }
			if (!boiling(w, x, y, z)) { if (!w.isClientSide) p.sendStatusMessage("It needs a fire under it."); return true; }
			if (!w.isClientSide) {
				held.consumeItem(p);
				ItemStack stew = new ItemStack(Flaying.stew, 1);
				p.inventory.insertItem(stew, true);
				if (stew.stackSize > 0) p.dropPlayerItem(stew);
				p.inventory.setChanged();
				w.setBlockMetadataWithNotify(x, y, z, pack(lvl - 1, ing - 1));
				w.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, pos, "random.pop", 0.8F, 1.0F);
			}
			return true;
		}

		if (!w.isClientSide) {
			String what = lvl == 0 ? "The cauldron is empty."
				: ing == 0 ? "Water" + (boiling(w, x, y, z) ? ", at a rolling boil." : ", cold.")
				: "A " + (ing == 1 ? "thin" : ing == 2 ? "decent" : "thick") + " broth"
					+ (boiling(w, x, y, z) ? ", bubbling away." : ", gone cold.");
			p.sendStatusMessage(what);
		}
		return true;
	}

	/** Steam and bubbles while it boils. */
	@Override
	public void animationTick(World w, TilePosc pos, Random rand) {
		int data = w.getBlockData(pos);
		if (water(data) == 0 || !boiling(w, pos.x(), pos.y(), pos.z())) return;
		double x = pos.x() + 0.25 + rand.nextDouble() * 0.5;
		double z = pos.z() + 0.25 + rand.nextDouble() * 0.5;
		w.spawnParticle("smoke", x, pos.y() + 1.0, z, 0.0, 0.02, 0.0, 0, false);
	}

	@Override
	public ItemStack[] getBreakResult(World w, EnumDropCause cause, int data, TileEntity te) {
		return new ItemStack[]{new ItemStack(this.block, 1)};
	}

	@Override
	public AABBdc getBoundsFromState(WorldSource src, TilePosc pos) { return new AABBd(0.0, 0.0, 0.0, 1.0, 1.0, 1.0); }

	@Override public boolean isCubeShaped() { return false; }
	@Override public boolean isSolidRender() { return false; }
}
