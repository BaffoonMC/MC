package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.motion.CarriedBlock;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.ICarriable;

/**
 * Carrying a carcass in both arms. The carcass stays an ordinary item (it hangs on the hook, goes in the blender,
 * sits in the inventory), but the game's renderers are shown it as a carried block - the way a player carries a
 * chest - so the arms come forward and hold the body across them, in third person and first person. Only the
 * renderers see this (see the mixins in mixin.client); the game itself never thinks anything is carried.
 *
 * The game draws carried blocks at 0.55 scale; a carcass is drawn at its true size instead (a villager's body is
 * about two blocks long), and a little smaller in first person so it doesn't fill the screen.
 */
@Environment(EnvType.CLIENT)
public final class CarcassCarry {
	private CarcassCarry() {}

	/** Laid across the arms: the carcass model runs front to back, so turn it a quarter. */
	private static final int ACROSS = 1;
	/** How much bigger than a carried block: third person (true size), first person. */
	public static final float THIRD_PERSON = 1.0F / 0.55F, FIRST_PERSON = 1.25F;

	/** A carcass shown as carried, so the drawing code can tell it apart from a real carried block. */
	public static final class Carried extends CarriedBlock {
		Carried(Entity holder, Block<?> block, int data) { super(holder, block, data, null); }
		/** With the body's record, so it is drawn in its own skin (BlockModelCarcass reads it). */
		Carried(Entity holder, Block<?> block, int data, net.minecraft.core.block.entity.TileEntity te) { super(holder, block, data, te); }
	}

	/** Set by whichever renderer asked last: the first-person hand, or a player in the world. */
	public static boolean firstPerson;
	/** Whether the carried object the renderer is drawing right now is one of ours. */
	public static boolean drawingCarcass;

	/** What a renderer should take the mob to be carrying. */
	public static ICarriable heldObject(Mob mob) {
		ICarriable real = mob.getHeldObject();
		ICarriable shown = real;
		if (real instanceof CarriedBlock && Flaying.kindOf(((CarriedBlock) real).block()) >= 0) {
			CarriedBlock c = (CarriedBlock) real;                  // carried for real: shown laid across, whichever way it lay
			shown = new Carried(mob, c.block(), ACROSS | (c.metadata() & ~3), c.entity() instanceof TileEntityBody ? c.entity() : null);
		} else if (real == null && mob instanceof Player) {
			ItemStack s = ((Player) mob).getHeldItem();
			if (s != null && s.getItem() instanceof ItemCarcass) {
				Block<?> body = ((ItemCarcass) s.getItem()).carcassBlock();
				if (body != null) shown = new Carried(mob, body, ACROSS | ((s.getMetadata() & 3) << 2));
			}
		}
		drawingCarcass = shown instanceof Carried;
		return shown;
	}

	/** How much to enlarge what is being drawn now (1 for anything but a carcass). */
	public static float scale() {
		return drawingCarcass ? (firstPerson ? FIRST_PERSON : THIRD_PERSON) : 1.0F;
	}
}
