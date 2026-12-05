package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.motion.CarriedBlock;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.ICarriable;

/**
 * Carrying a carcass in both arms. The carcass stays an ordinary item (it hangs on the hook, goes in the blender,
 * sits in the inventory), but the game's renderers are shown it as a carried block - the way a player carries a
 * chest - so the arms come forward and hold the body across them, in third person and first person. Only the
 * renderers see this (see the mixins in mixin.client); the game itself never thinks anything is carried.
 */
@Environment(EnvType.CLIENT)
public final class CarcassCarry {
	private CarcassCarry() {}

	/** Laid across the arms: the carcass model runs front to back, so turn it a quarter. */
	private static final int ACROSS = 1;

	/** What a renderer should take the mob to be carrying. */
	public static ICarriable heldObject(Mob mob) {
		ICarriable real = mob.getHeldObject();
		if (real != null || !(mob instanceof Player)) return real;
		ItemStack s = ((Player) mob).getHeldItem();
		if (s == null || !(s.getItem() instanceof ItemCarcass)) return null;
		Block<?> body = ((ItemCarcass) s.getItem()).carcassBlock();
		if (body == null) return null;
		return new CarriedBlock(mob, body, ACROSS | ((s.getMetadata() & 3) << 2), null);
	}
}
