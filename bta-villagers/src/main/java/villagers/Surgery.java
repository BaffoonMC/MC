package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import turniplabs.halplibe.helper.BlockBuilder;
import turniplabs.halplibe.helper.RecipeBuilder;

/**
 * Villager surgery. Put a villager under with the Sedative (three minutes), click the Operating Table with it lying
 * near and you lift it on and strap it down; then, with Surgical Gloves on you (in your inventory), click the table
 * again to operate (ScreenSurgery):
 *  - Open the skull (Bone Saw, a Suture): pick a frayed link in its front lobe and stitch it - it wakes in a new
 *    trade. Slip three times and you're into the core: it dies on the table.
 *  - Through the eye (the Orbitoclast): tap it in to the right depth, sweep it across. Done right it wakes Hollow:
 *    it never flinches or looks at you, it follows whoever did it (click it to make it wait, again to follow), it
 *    won't trade, and it wears bruised eyes for a week. Too deep and it dies; not deep enough, or swept short, and
 *    nothing changes - except that it remembers you, and won't deal with you again.
 */
public final class Surgery {
	public static Item sedative, gloves, boneSaw, suture, orbitoclast;
	public static Block<BlockLogicOperatingTable> table;
	public static final int SEDATION = 20 * 180;

	private Surgery() {}

	static int register(int id, int blockId) {
		String M = Villagers.MOD_ID;
		sedative = new Item(M + ".surgery_sedative", M + ":item/surgery_sedative", id).setMaxStackSize(16);
		gloves = new Item(M + ".surgery_gloves", M + ":item/surgery_gloves", id + 1).setMaxStackSize(1);
		boneSaw = new ItemSurgeryTool(M + ".surgery_bone_saw", M + ":item/surgery_bone_saw", id + 2, 24);
		suture = new Item(M + ".surgery_suture", M + ":item/surgery_suture", id + 3);
		orbitoclast = new ItemSurgeryTool(M + ".surgery_orbitoclast", M + ":item/surgery_orbitoclast", id + 4, 24);
		table = new BlockBuilder(M).setHardness(2.0F).setResistance(6.0F)
			.build("operating_table", "surgery/table_steel", blockId, BlockLogicOperatingTable::new);
		return id + 5;
	}

	static void recipes() {
		String M = Villagers.MOD_ID;
		RecipeBuilder.Shapeless(M).addInput(Blocks.GLASS).addInput(Blocks.MUSHROOM_RED).addInput(Blocks.MUSHROOM_BROWN)
			.create("surgery_sedative", new ItemStack(sedative, 2));
		RecipeBuilder.Shapeless(M).addInput(Items.LEATHER).addInput(Items.LEATHER).addInput(Items.SLIMEBALL)
			.create("surgery_gloves", new ItemStack(gloves, 1));
		RecipeBuilder.Shapeless(M).addInput(Items.INGOT_IRON).addInput(Items.INGOT_IRON).addInput(Items.BONE).addInput(Items.STICK)
			.create("surgery_bone_saw", new ItemStack(boneSaw, 1));
		RecipeBuilder.Shapeless(M).addInput(Items.STRING).addInput(Items.INGOT_IRON)
			.create("surgery_suture", new ItemStack(suture, 4));
		RecipeBuilder.Shapeless(M).addInput(Items.INGOT_IRON).addInput(Items.STICK).addInput(Items.FLINT)
			.create("surgery_orbitoclast", new ItemStack(orbitoclast, 1));
		RecipeBuilder.Shaped(M, "www", "i i").addInput('w', Blocks.WOOL).addInput('i', Items.INGOT_IRON)
			.create("operating_table", new ItemStack(table, 1));
	}

	public static boolean has(Player p, Item it) { return slot(p, it) >= 0; }

	public static int slot(Player p, Item it) {
		ItemStack[] inv = p.inventory.mainInventory;
		for (int i = 0; i < inv.length; i++) if (inv[i] != null && inv[i].getItem() == it && inv[i].stackSize > 0) return i;
		return -1;
	}

	/** What the player brings to the table: 1 saw, 2 suture, 4 orbitoclast. */
	public static int tools(Player p) {
		return (has(p, boneSaw) ? 1 : 0) | (has(p, suture) ? 2 : 0) | (has(p, orbitoclast) ? 4 : 0);
	}

	public static void useUp(Player p, Item it) {
		int i = slot(p, it);
		if (i < 0) return;
		ItemStack s = p.inventory.mainInventory[i];
		if (it.getMaxDamage() > 0) {
			s.damageItem(1, p);
			if (s.stackSize <= 0) p.inventory.setItem(i, null);
		} else {
			if (--s.stackSize <= 0) p.inventory.setItem(i, null);
		}
		p.inventory.setChanged();
	}
}
