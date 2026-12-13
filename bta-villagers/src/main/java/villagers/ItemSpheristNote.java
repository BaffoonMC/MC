package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

/**
 * A note from the Spherists: a scrap of parchment the cult leaves about - on its dead, in the chests of villages it
 * has emptied, in its acolytes' robes. Use it to read it. Its damage value says which note it is (SpheristNotes).
 */
public class ItemSpheristNote extends Item {
	public ItemSpheristNote(String key, String texture, int id) {
		super(key, texture, id);
		setMaxStackSize(1);
		setHasSubtypes(true);
	}

	/** A random note, to leave lying about. */
	public static ItemStack random(java.util.Random r) {
		return Flaying.spheristNote == null ? null : new ItemStack(Flaying.spheristNote, 1, r.nextInt(SpheristNotes.count()));
	}

	@Override
	public ItemStack onUse(ItemStack stack, World world, Player player) {
		if (!turniplabs.halplibe.helper.EnvironmentHelper.isServerEnvironment())          // the screen is client-side; a dedicated server just lets it be used
			ClientHooks.openNote(Math.floorMod(stack.getMetadata(), SpheristNotes.count()));
		return stack;
	}
}
