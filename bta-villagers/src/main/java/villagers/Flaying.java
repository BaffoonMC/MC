package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.entity.TileEntityDispatcher;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemFood;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.item.tool.ItemToolSword;
import net.minecraft.core.item.material.ToolMaterial;
import net.minecraft.core.util.collection.NamespaceID;
import net.minecraft.core.world.World;
import turniplabs.halplibe.helper.BlockBuilder;
import turniplabs.halplibe.helper.RecipeBuilder;
import turniplabs.halplibe.helper.creativeInventory.CreativeInventoryPlacement;
import turniplabs.halplibe.helper.creativeInventory.CreativeInventoryRegistry;

/**
 * The butchery half of the mod: dead villagers leave a full-size carcass you can carry,
 * hang from a meat hook, and flay with the flaying knife - skin, then flesh, then the organs,
 * down to a hanging skeleton. Bodies rot if you leave them out; ice nearby keeps them fresh.
 */
public final class Flaying {
	private Flaying() {}

	public static final String[] ORGANS = {"heart", "brain", "lungs", "liver", "stomach", "eye"};
	/** The flay stage the body must have reached before this organ can be cut out. */
	public static final int[] ORGAN_MIN_STAGE = {3, 2, 3, 3, 3, 1};
	public static final int[] ORGAN_COUNT = {1, 1, 1, 1, 1, 2};
	public static final int[] ORGAN_HEAL_RAW = {3, 2, 2, 3, 2, 1};
	public static final int[] ORGAN_HEAL_COOKED = {6, 4, 4, 6, 4, 2};

	public static Item knife, carcassItem, fleshRaw, fleshCooked, stew, defendorEgg, villagerSkin;
	public static Item cowCarcassItem, beefRaw, beefCooked;
	public static final Item[] organ = new Item[6], organCooked = new Item[6], organRotten = new Item[6];
	public static final Item[] cowOrgan = new Item[6], cowOrganCooked = new Item[6], cowOrganRotten = new Item[6];
	public static final int[] COW_ORGAN_HEAL_RAW = {4, 2, 3, 4, 3, 1};
	public static final int[] COW_ORGAN_HEAL_COOKED = {8, 4, 6, 8, 6, 2};
	public static Item pigCarcassItem;
	public static final Item[] pigOrgan = new Item[6], pigOrganCooked = new Item[6], pigOrganRotten = new Item[6];
	public static final Item[] sheepOrgan = new Item[6], sheepOrganCooked = new Item[6], sheepOrganRotten = new Item[6];
	public static final int[] SHEEP_ORGAN_HEAL_RAW = {3, 2, 2, 3, 2, 1};
	public static final int[] SHEEP_ORGAN_HEAL_COOKED = {7, 4, 5, 7, 5, 2};
	public static final int[] PIG_ORGAN_HEAL_RAW = {3, 2, 2, 3, 2, 1};
	public static final int[] PIG_ORGAN_HEAL_COOKED = {7, 4, 5, 7, 5, 2};
	public static Block<BlockLogicCarcass> pigCarcass;
	public static Block<BlockLogicCarcass> carcass;
	public static Block<BlockLogicCarcass> cowCarcass;
	public static Block<BlockLogicMeatHook> meatHook;
	public static Block<BlockLogicCauldron> cauldron;
	public static net.minecraft.core.block.Block<BlockLogicCarcassSheep> sheepCarcass;
	public static net.minecraft.core.block.Block<BlockLogicBloodSplat> bloodSplat;
	public static Item sheepCarcassItem, muttonRaw, muttonCooked, sphereEgg;
	public static Block<BlockLogicFlesh> fleshBlock, fleshEye, stitchedSkin;
	public static Block<BlockLogicFlesh> foamFlesh, foamLumen, foamEye;
	public static Block<BlockLogicFoamSkin> skinFlesh, skinBone, skinNight;
	public static Block<net.minecraft.core.block.BlockLogic> foamStar;
	public static Block<net.minecraft.core.block.BlockLogic> foamBone;
	public static Item transporter, bloodPriestEgg, filthEgg, bearerEgg, sackBearerEgg, brainswellEgg, haulerEgg, apostleEgg, spheristNote, blimpEgg, woolBlimpEgg;
	/** The blimp plan (a downed cult blimp's) and the three parts it calls for. */
	public static Item blimpPlan, blimpEnvelope, blimpGondola, blimpEngine;
	public static net.minecraft.core.world.biome.Biome foamBiome;
	public static net.minecraft.core.world.type.WorldType foamType;
	public static net.minecraft.core.world.Dimension foamDim;
	public static Block<BlockLogicFleshFace> stitchedFace;
	public static Block<BlockLogicBlender> blender;
	public static Item fleshPaste;
	public static final Item[] cultEggs = new Item[3];
	public static Item sphereShard;

	static void init() {
		TileEntityDispatcher.addMapping(TileEntityMeatHook.class, new NamespaceID(Villagers.MOD_ID, "meat_hook"));
		TileEntityDispatcher.addMapping(TileEntityBlender.class, new NamespaceID(Villagers.MOD_ID, "flesh_blender"));
	}

	static void items(int id, int blockId) {
		String M = Villagers.MOD_ID;
		knife = new ItemToolSword(M + ".flaying_knife", M + ":item/flay_flaying_knife", id, ToolMaterial.iron);
		carcassItem = new ItemCarcass(M + ".villager_carcass", M + ":item/flay_carcass", id + 1, () -> carcass);
		fleshRaw = new ItemFood(M + ".villager_flesh_raw", M + ":item/flay_raw_villager_flesh", id + 2, 2, 16, false, 8);
		fleshCooked = new ItemFood(M + ".villager_flesh_cooked", M + ":item/flay_cooked_villager_flesh", id + 3, 6, 16, false, 8);
		for (int i = 0; i < 6; i++) {
			String o = ORGANS[i];
			organ[i] = new ItemFood(M + ".villager_" + o, M + ":item/flay_villager_" + o, id + 4 + i, ORGAN_HEAL_RAW[i], 16, false, 8);
			organCooked[i] = new ItemFood(M + ".villager_" + o + "_cooked", M + ":item/flay_cooked_villager_" + o, id + 10 + i, ORGAN_HEAL_COOKED[i], 16, false, 8);
			organRotten[i] = new ItemOrganRotten(M + ".villager_" + o + "_rotten", M + ":item/flay_rotten_villager_" + o, id + 16 + i, ORGAN_HEAL_RAW[i]);
		}
		carcass = new BlockBuilder(M).setHardness(0.6F).setResistance(1.0F).setTicking(true)
			.build("villager_carcass", "flay_carcass_r0", blockId, BlockLogicCarcass::new);
		carcass.withEntity(TileEntityBody::new);                       // who the body was, carried with it (see TileEntityBody)
		TileEntityDispatcher.addMapping(TileEntityBody.class, new NamespaceID(Villagers.MOD_ID, "body"));
		meatHook = new BlockBuilder(M).setHardness(2.5F).setResistance(8.0F)
			.build("meat_hook", "meat_hook", blockId + 1, BlockLogicMeatHook::new);
		meatHook.withEntity(TileEntityMeatHook::new);
		stew = new net.minecraft.core.item.ItemSoup(M + ".hearty_stew", M + ":item/flay_hearty_stew", id + 22, 8, 16);
		cauldron = new BlockBuilder(M).setHardness(2.5F).setResistance(8.0F)
			.build("cauldron", "cauldron_side", blockId + 2, BlockLogicCauldron::new);
		// the cow line
		cowCarcassItem = new ItemCarcass(M + ".cow_carcass", M + ":item/flay_cow_carcass", id + 23, () -> cowCarcass);
		beefRaw = new ItemFood(M + ".raw_beef", M + ":item/flay_raw_beef", id + 24, 3, 16, true, 8);
		beefCooked = new ItemFood(M + ".cooked_beef", M + ":item/flay_cooked_beef", id + 25, 8, 16, true, 8);
		for (int i = 0; i < 6; i++) {
			String o = ORGANS[i];
			cowOrgan[i] = new ItemFood(M + ".cow_" + o, M + ":item/flay_cow_" + o, id + 26 + i, COW_ORGAN_HEAL_RAW[i], 16, true, 8);
			cowOrganCooked[i] = new ItemFood(M + ".cow_" + o + "_cooked", M + ":item/flay_cooked_cow_" + o, id + 32 + i, COW_ORGAN_HEAL_COOKED[i], 16, true, 8);
			cowOrganRotten[i] = new ItemOrganRotten(M + ".cow_" + o + "_rotten", M + ":item/flay_rotten_cow_" + o, id + 38 + i, COW_ORGAN_HEAL_RAW[i]);
		}
		defendorEgg = new ItemDefendorEgg(M + ".egg_defendor", M + ":item/egg_defendor", id + 44);
		cowCarcass = new BlockBuilder(M).setHardness(0.7F).setResistance(1.0F).setTicking(true)
			.build("cow_carcass", "flay_cowcarcass_r0", blockId + 3,
				b -> new BlockLogicCarcass(b, () -> cowCarcassItem, 0.72, 2, 3));
		// the pig line (its meat is the game's own porkchop)
		pigCarcassItem = new ItemCarcass(M + ".pig_carcass", M + ":item/flay_pig_carcass", id + 45, () -> pigCarcass);
		for (int i = 0; i < 6; i++) {
			String o = ORGANS[i];
			pigOrgan[i] = new ItemFood(M + ".pig_" + o, M + ":item/flay_pig_" + o, id + 46 + i, PIG_ORGAN_HEAL_RAW[i], 16, true, 8);
			pigOrganCooked[i] = new ItemFood(M + ".pig_" + o + "_cooked", M + ":item/flay_cooked_pig_" + o, id + 52 + i, PIG_ORGAN_HEAL_COOKED[i], 16, true, 8);
			pigOrganRotten[i] = new ItemOrganRotten(M + ".pig_" + o + "_rotten", M + ":item/flay_rotten_pig_" + o, id + 58 + i, PIG_ORGAN_HEAL_RAW[i]);
		}
		pigCarcass = new BlockBuilder(M).setHardness(0.6F).setResistance(1.0F).setTicking(true)
			.build("pig_carcass", "flay_pigcarcass_r0", blockId + 4,
				b -> new BlockLogicCarcass(b, () -> pigCarcassItem, 0.625, 2, 2));
		villagerSkin = new Item(M + ".villager_skin", M + ":item/flay_villager_skin", id + 64);   // what a flayed villager gives instead of leather
		// building blocks made of villager: flesh, a closed eye, sewn-together skin, and a stitched face
		net.minecraft.core.sound.BlockSound squelch = new net.minecraft.core.sound.BlockSound("mob.slime", "mob.slimeattack", 1.0F, 0.9F);
		fleshBlock = new BlockBuilder(M).setHardness(0.8F).setResistance(1.0F)
			.build("villager_flesh_block", "flesh_block", blockId + 5, BlockLogicFlesh::new);
		fleshEye = new BlockBuilder(M).setHardness(0.8F).setResistance(1.0F)
			.build("villager_flesh_eye", "flesh_eye", blockId + 6, BlockLogicFlesh::new);
		stitchedSkin = new BlockBuilder(M).setHardness(0.8F).setResistance(1.0F)
			.build("stitched_villager_skin", "flesh_stitched_skin", blockId + 7, BlockLogicFlesh::new);
		stitchedFace = new BlockBuilder(M).setHardness(0.8F).setResistance(1.0F)
			.build("stitched_villager_face", "flesh_stitched_face", blockId + 8, BlockLogicFleshFace::new);
		fleshBlock.withSound(squelch);
		fleshEye.withSound(squelch);
		stitchedSkin.withSound(squelch);
		stitchedFace.withSound(squelch);
		// the Flesh Blender: a furnace-like machine that blends carcasses, organs and meat into Flesh Paste
		fleshPaste = new ItemFood(M + ".flesh_paste", M + ":item/flay_flesh_paste", id + 65, 3, 16, false, 32);
		blender = new BlockBuilder(M).setHardness(2.5F).setResistance(8.0F)
			.build("flesh_blender", "blender_steel", blockId + 9, BlockLogicBlender::new);
		blender.withEntity(TileEntityBlender::new);
		String[] cult = {"acolyte", "flayer", "high_priest"};
		for (int i = 0; i < 3; i++)
			cultEggs[i] = new ItemCultistEgg(M + ".egg_cultist_" + cult[i], M + ":item/egg_cultist_" + cult[i], id + 66 + i, i);
		sphereShard = new Item(M + ".sphere_shard", M + ":item/flay_sphere_shard", id + 69);
		// the sheep line: the fleece comes off first, in its own colour, then the body flays like the rest.
		// these ids lie past the config's documented rows, where another mod may already sit - probe for
		// genuinely free slots instead of registering blind, and say in the log which were taken
		try {
			int i1 = freeItemId(id + 70), i2 = freeItemId(i1 + 1), i3 = freeItemId(i2 + 1);
			int b1 = freeBlockId(blockId + 10);
			if (i1 != id + 70 || b1 != blockId + 10)
				System.out.println("[btavillagers] sheep ids moved to stay clear of other mods: items "
					+ i1 + "," + i2 + "," + i3 + " block " + b1);
			sheepCarcassItem = new ItemCarcass(M + ".sheep_carcass", M + ":item/flay_sheep_carcass", i1, () -> sheepCarcass);
			muttonRaw = new ItemFood(M + ".raw_mutton", M + ":item/flay_raw_mutton", i2, 3, 16, true, 8);
			muttonCooked = new ItemFood(M + ".cooked_mutton", M + ":item/flay_cooked_mutton", i3, 7, 16, true, 8);
			sheepCarcass = new BlockBuilder(M).setHardness(0.6F).setResistance(1.0F).setTicking(true)
				.build("sheep_carcass", "flay_sheepwool_0", b1, BlockLogicCarcassSheep::new);
			sheepCarcass.withEntity(TileEntityFleece::new);
			TileEntityDispatcher.addMapping(TileEntityFleece.class, new NamespaceID(Villagers.MOD_ID, "fleece"));
			System.out.println("[btavillagers] sheep line registered: block " + b1 + ", items " + i1 + ".." + i3);
			sphereEgg = new ItemSphereEgg(M + ".egg_sphere", M + ":item/egg_sphere", freeItemId(i3 + 1));
			int next = sphereEgg.id + 1;
			for (int i = 0; i < 6; i++) {                                  // the sheep's organs, raw / cooked / rotten
				String o = ORGANS[i];
				next = freeItemId(next);
				sheepOrgan[i] = new ItemFood(M + ".sheep_" + o, M + ":item/flay_sheep_" + o, next++, SHEEP_ORGAN_HEAL_RAW[i], 16, true, 8);
				next = freeItemId(next);
				sheepOrganCooked[i] = new ItemFood(M + ".sheep_" + o + "_cooked", M + ":item/flay_cooked_sheep_" + o, next++, SHEEP_ORGAN_HEAL_COOKED[i], 16, true, 8);
				next = freeItemId(next);
				sheepOrganRotten[i] = new ItemOrganRotten(M + ".sheep_" + o + "_rotten", M + ":item/flay_rotten_sheep_" + o, next++, SHEEP_ORGAN_HEAL_RAW[i]);
			}
			System.out.println("[btavillagers] sheep organs registered up to item " + (next - 1));
			int bs = freeBlockId(b1 + 1);
			bloodSplat = new BlockBuilder(M).setHardness(0.0F).setResistance(0.0F).setTicking(true)
				.setTags(net.minecraft.core.block.tag.BlockTags.PLACE_OVERWRITES, net.minecraft.core.block.tag.BlockTags.BROKEN_BY_FLUIDS,
					net.minecraft.core.block.tag.BlockTags.NOT_IN_CREATIVE_MENU)
				.build("blood_splat", "flay_blood_splat_0", bs, BlockLogicBloodSplat::new);
			System.out.println("[btavillagers] blood splat block " + bs);
		} catch (Throwable t) {
			System.out.println("[btavillagers] SHEEP REGISTRATION FAILED: " + t);
			t.printStackTrace();
		}
		// the Foam: the Sphere's own dimension, its three native blocks, and the transporter that takes you there
		try {
			int fb = freeBlockId(blockId + 13);
			foamFlesh = new BlockBuilder(M).setHardness(0.9F).setResistance(2.0F)
				.build("foam_flesh", "foam_flesh", fb, BlockLogicFlesh::new);
			fb = freeBlockId(fb + 1);
			foamBone = new BlockBuilder(M).setHardness(1.8F).setResistance(6.0F)
				.build("foam_bone", "foam_bone", fb, b -> new net.minecraft.core.block.BlockLogic(b, net.minecraft.core.block.material.Materials.STONE));
			fb = freeBlockId(fb + 1);
			foamLumen = new BlockBuilder(M).setHardness(0.6F).setResistance(1.0F).setLuminance(15)
				.build("foam_lumen", "foam_lumen", fb, BlockLogicFlesh::new);
			foamFlesh.withSound(squelch);
			foamLumen.withSound(squelch);
			// the cells' smooth skin (three looks), and two more things that grow on it
			net.minecraft.core.data.tag.Tag<net.minecraft.core.block.Block<?>> hidden = net.minecraft.core.block.tag.BlockTags.NOT_IN_CREATIVE_MENU;
			fb = freeBlockId(fb + 1);
			skinFlesh = new BlockBuilder(M).setHardness(0.9F).setResistance(2.0F).setLightOpacity(0).setTags(hidden)
				.build("foam_skin_flesh", "foam_skin_flesh", fb, b -> new BlockLogicFoamSkin(b, net.minecraft.core.block.material.Materials.SPONGE));
			fb = freeBlockId(fb + 1);
			skinBone = new BlockBuilder(M).setHardness(1.8F).setResistance(6.0F).setLightOpacity(0).setTags(hidden)
				.build("foam_skin_bone", "foam_skin_bone", fb, b -> new BlockLogicFoamSkin(b, net.minecraft.core.block.material.Materials.STONE));
			fb = freeBlockId(fb + 1);
			skinNight = new BlockBuilder(M).setHardness(1.4F).setResistance(4.0F).setLightOpacity(0).setTags(hidden)
				.build("foam_skin_night", "foam_skin_night", fb, b -> new BlockLogicFoamSkin(b, net.minecraft.core.block.material.Materials.STONE));
			fb = freeBlockId(fb + 1);
			foamEye = new BlockBuilder(M).setHardness(0.8F).setResistance(1.0F)
				.build("foam_eye", "foam_eye", fb, BlockLogicFlesh::new);
			fb = freeBlockId(fb + 1);
			foamStar = new BlockBuilder(M).setHardness(0.6F).setResistance(1.0F).setLuminance(15)
				.build("foam_star", "foam_star", fb, b -> new net.minecraft.core.block.BlockLogic(b, net.minecraft.core.block.material.Materials.STONE));
			skinFlesh.withSound(squelch);
			foamEye.withSound(squelch);
			transporter = new ItemTransporter(M + ".sphere_transporter", M + ":item/sphere_transporter", freeItemId(id + 96));
			bloodPriestEgg = new ItemMobEgg(M + ".egg_blood_priest", M + ":item/egg_blood_priest", freeItemId(transporter.id + 1), MobBloodPriest::new);
			filthEgg = new ItemMobEgg(M + ".egg_filth", M + ":item/egg_filth", freeItemId(bloodPriestEgg.id + 1), MobFilth::new);
			bearerEgg = new ItemMobEgg(M + ".egg_bearer", M + ":item/egg_bearer", freeItemId(filthEgg.id + 1), MobBearer::new);
			apostleEgg = new ItemMobEgg(M + ".egg_apostle", M + ":item/egg_apostle", freeItemId(bearerEgg.id + 1), MobApostle::new);
			spheristNote = new ItemSpheristNote(M + ".spherist_note", M + ":item/spherist_note", freeItemId(apostleEgg.id + 1));
			blimpEgg = new ItemMobEgg(M + ".egg_blimp", M + ":item/egg_blimp", freeItemId(spheristNote.id + 1), MobBlimp::new);
			try {                                                         // the surgery kit and the operating table (see Surgery)
				int si = freeItemId(blimpEgg.id + 1), sb = freeBlockId(fb + 1);
				for (int k = 1; k < 5; k++) if (net.minecraft.core.item.Item.getItem(si + k) != null) { si = freeItemId(si + k + 1); k = 0; }
				Surgery.register(si, sb);
				System.out.println("[btavillagers] surgery: items " + si + ".." + (si + 4) + ", operating table block " + sb);
			} catch (Throwable t) {
				System.out.println("[btavillagers] SURGERY REGISTRATION FAILED: " + t);
				t.printStackTrace();
			}
			{                                                             // a blimp of your own, wool, to fly (after every id above)
				int last = blimpEgg.id;
				for (Item it : new Item[]{Surgery.sedative, Surgery.gloves, Surgery.boneSaw, Surgery.suture, Surgery.orbitoclast})
					if (it != null) last = Math.max(last, it.id);
				woolBlimpEgg = new ItemMobEgg(M + ".egg_blimp_wool", M + ":item/wool_blimp", freeItemId(last + 1),
					w -> { MobBlimp b = new MobBlimp(w); b.setOwned(); return b; });
			}
			System.out.println("[btavillagers] foam blocks " + foamFlesh.id() + "/" + foamBone.id() + "/" + foamLumen.id() + ", transporter item " + transporter.id);
			foamBiome = net.minecraft.core.world.biome.Biomes.register(M + ":foam", new BiomeFoam(M + ".foam"));
			foamType = net.minecraft.core.world.type.WorldTypes.register(M + ":foam", new WorldTypeFoam("worldType." + M + ".foam"));
			net.minecraft.core.world.Dimension dim = new net.minecraft.core.world.Dimension(M + ".foam", net.minecraft.core.world.Dimension.OVERWORLD, 1.0F, null, foamType);
			// ids must stay contiguous: the game's world-type groups walk 0..count-1 and crash on a gap
			for (int d = 3; d < 64; d++) {
				try {
					net.minecraft.core.world.Dimension.registerDimension(d, dim);
					dim.id = d;
					foamDim = dim;
					break;
				} catch (IllegalArgumentException taken) {
					// another mod has this number; try the next
				}
			}
			System.out.println("[btavillagers] Foam dimension " + (foamDim == null ? "NOT registered" : "registered as " + foamDim.id));
			try {                                                         // the Cardboard (after everything else: no id moves)
				Cardboard.register(M, blockId + 13, (woolBlimpEgg != null ? woolBlimpEgg.id : blimpEgg.id) + 1, Flaying::freeBlockId, Flaying::freeItemId);
			} catch (Throwable t) {
				System.out.println("[btavillagers] CARDBOARD REGISTRATION FAILED: " + t);
				t.printStackTrace();
			}
			try {                                                         // the blimp plan and its parts (after the Cardboard: no id moves)
				int pi = freeItemId((Cardboard.slip != null ? Cardboard.slip.id : woolBlimpEgg.id) + 1);
				blimpPlan = new ItemBlimpPlan(M + ".blimp_plan", M + ":item/blimp_plan", pi);
				blimpEnvelope = new Item(M + ".blimp_envelope", M + ":item/blimp_envelope", freeItemId(pi + 1));
				blimpGondola = new Item(M + ".blimp_gondola", M + ":item/blimp_gondola", freeItemId(blimpEnvelope.id + 1));
				blimpEngine = new Item(M + ".blimp_engine", M + ":item/blimp_engine", freeItemId(blimpGondola.id + 1));
				blimpEngine.setMaxStackSize(16);
				System.out.println("[btavillagers] blimp plan " + blimpPlan.id + ", parts " + blimpEnvelope.id + ".." + blimpEngine.id);
			} catch (Throwable t) {
				System.out.println("[btavillagers] BLIMP PLAN REGISTRATION FAILED: " + t);
				t.printStackTrace();
			}
			try {                                                         // the Grid (after everything else: no id moves)
				Grid.register(M, (Cardboard.boxPortal != null ? Cardboard.boxPortal.id() : blockId + 20) + 1,
					(blimpEngine != null ? blimpEngine.id : woolBlimpEgg.id) + 1, Flaying::freeBlockId, Flaying::freeItemId);
			} catch (Throwable t) {
				System.out.println("[btavillagers] GRID REGISTRATION FAILED: " + t);
				t.printStackTrace();
			}
			try {                                                         // the Cardboard's big-box blocks (after the Grid: no id moves)
				if (Grid.floorXZ != null) Cardboard.registerMore(M, Grid.floorXZ.id() + 1, Flaying::freeBlockId);
			} catch (Throwable t) {
				System.out.println("[btavillagers] CARDBOARD BLOCKS FAILED: " + t);
				t.printStackTrace();
			}
			try {                                                         // the Hauler (after everything else: no id moves)
				haulerEgg = new ItemMobEgg(M + ".egg_hauler", M + ":item/egg_hauler",
					freeItemId((Grid.glasses != null ? Grid.glasses.id : blimpEngine != null ? blimpEngine.id : woolBlimpEgg.id) + 1), MobHauler::new);
				System.out.println("[btavillagers] hauler egg " + haulerEgg.id);
				sackBearerEgg = new ItemMobEgg(M + ".egg_sack_bearer", M + ":item/egg_sack_bearer", freeItemId(haulerEgg.id + 1), MobSackBearer::new);
				System.out.println("[btavillagers] sack bearer egg " + sackBearerEgg.id);
				brainswellEgg = new ItemMobEgg(M + ".egg_brainswell", M + ":item/egg_brainswell", freeItemId(sackBearerEgg.id + 1), MobBrainswell::new);
			} catch (Throwable t) {
				System.out.println("[btavillagers] HAULER REGISTRATION FAILED: " + t);
				t.printStackTrace();
			}
		} catch (Throwable t) {
			System.out.println("[btavillagers] FOAM REGISTRATION FAILED: " + t);
			t.printStackTrace();
		}
	}

	/** The first item id at or after start with nothing in it. */
	private static int freeItemId(int start) {
		int i = start;
		while (i < 32000 && net.minecraft.core.item.Item.getItem(i) != null) i++;
		return i;
	}

	private static int freeBlockId(int start) {
		// the block table holds an air placeholder in every empty slot, never null - a taken slot
		// is one whose block is not air (checking null would spin to the end of the world)
		int i = start;
		while (i < 16000) {
			net.minecraft.core.block.Block<?> blk = net.minecraft.core.block.Blocks.getBlock(i);
			boolean free = blk == null || "tile.air".equals(blk.getKey());
			if (free && net.minecraft.core.item.Item.getItem(i) == null) return i;
			i++;
		}
		return start;
	}

	/** What the Flesh Blender makes of things. */
	private static void blends() {
		TileEntityBlender.add(carcassItem, new ItemStack(fleshPaste, 8));
		TileEntityBlender.add(cowCarcassItem, new ItemStack(fleshPaste, 10));
		TileEntityBlender.add(pigCarcassItem, new ItemStack(fleshPaste, 6));
		TileEntityBlender.add(sheepCarcassItem, new ItemStack(fleshPaste, 6));
		for (Item meat : new Item[]{fleshRaw, beefRaw, Items.FOOD_PORKCHOP_RAW, Items.FOOD_FISH_RAW, muttonRaw})
			TileEntityBlender.add(meat, new ItemStack(fleshPaste, 1));
		for (int i = 0; i < ORGANS.length; i++) {
			TileEntityBlender.add(organ[i], new ItemStack(fleshPaste, 1));
			TileEntityBlender.add(cowOrgan[i], new ItemStack(fleshPaste, 1));
			TileEntityBlender.add(pigOrgan[i], new ItemStack(fleshPaste, 1));
			if (sheepOrgan[i] != null) TileEntityBlender.add(sheepOrgan[i], new ItemStack(fleshPaste, 1));
		}
		TileEntityBlender.add(Items.BONE, new ItemStack(Items.DYE, 4, 15));          // bones grind down to bone meal
	}

	static void recipes() {
		blends();                                                  // here, not with the items: the game's own items exist by now
		String M = Villagers.MOD_ID;
		RecipeBuilder.Shapeless(M).addInput(Items.INGOT_IRON).addInput(Items.INGOT_IRON).addInput(Items.STICK)
			.create("flaying_knife", new ItemStack(knife, 1));
		RecipeBuilder.Shapeless(M).addInput(Items.INGOT_IRON).addInput(Items.INGOT_IRON).addInput(Items.INGOT_IRON)
			.addInput(net.minecraft.core.block.Blocks.FENCE_PLANKS_OAK)
			.create("meat_hook", new ItemStack(meatHook, 1));
		RecipeBuilder.Shaped(M, "i i", "i i", "iii").addInput('i', Items.INGOT_IRON)
			.create("cauldron", new ItemStack(cauldron, 1));
		RecipeBuilder.Furnace(M).setInput(fleshRaw).create("villager_flesh_cooked", new ItemStack(fleshCooked, 1));
		Item eye = organ[5];
		RecipeBuilder.Shaped(M, "ggg", "gig", "sRs").addInput('g', net.minecraft.core.block.Blocks.GLASS).addInput('i', Items.INGOT_IRON)
			.addInput('s', Items.INGOT_STEEL).addInput('R', Items.DUST_REDSTONE).create("flesh_blender", new ItemStack(blender, 1));
		RecipeBuilder.Shaped(M, "ppp", "ppp", "ppp").addInput('p', fleshPaste).create("villager_flesh_block_from_paste", new ItemStack(fleshBlock, 1));
		if (Grid.glasses != null)                                     // 3D glasses: a red lens, a cyan one, a paper frame
			RecipeBuilder.Shaped(M, "p p", "rpc").addInput('p', Items.PAPER).addInput('r', new ItemStack(Items.DYE, 1, 1)).addInput('c', new ItemStack(Items.DYE, 1, 6))
				.create("glasses_3d", new ItemStack(Grid.glasses, 1));
		if (Cardboard.boxPortal != null)                              // the box portal: an open box of paper, a purple dye in the bottom
			RecipeBuilder.Shaped(M, "p p", "pdp", "ppp").addInput('p', Items.PAPER).addInput('d', new ItemStack(Items.DYE, 1, 5))
				.create("box_portal", new ItemStack(Cardboard.boxPortal, 1));
		if (blimpPlan != null && woolBlimpEgg != null) {             // a blimp of your own, from the cult's plan (it stays on the bench)
			RecipeBuilder.Shaped(M, "www", "wsw", "www").addInput('w', net.minecraft.core.block.Blocks.WOOL).addInput('s', Items.STRING)
				.create("blimp_envelope", new ItemStack(blimpEnvelope, 1));
			RecipeBuilder.Shaped(M, "plp", "ppp").addInput('p', net.minecraft.core.block.Blocks.PLANKS_OAK).addInput('l', Items.LEATHER)
				.create("blimp_gondola", new ItemStack(blimpGondola, 1));
			RecipeBuilder.Shaped(M, "sis", "iRi", "sis").addInput('s', Items.INGOT_STEEL).addInput('i', Items.INGOT_IRON).addInput('R', Items.DUST_REDSTONE)
				.create("blimp_engine", new ItemStack(blimpEngine, 1));
			RecipeBuilder.Shaped(M, "lel", "sPs", "mgs").addInput('l', Items.LEATHER).addInput('e', blimpEnvelope).addInput('s', Items.STRING)
				.addInput('P', blimpPlan).addInput('m', blimpEngine).addInput('g', blimpGondola)
				.create("wool_blimp", new ItemStack(woolBlimpEgg, 1));
		}
		RecipeBuilder.Shaped(M, "fff", "fff", "fff").addInput('f', fleshRaw)
			.create("villager_flesh_block", new ItemStack(fleshBlock, 1));
		RecipeBuilder.Shapeless(M).addInput(fleshBlock).create("villager_flesh_from_block", new ItemStack(fleshRaw, 9));
		RecipeBuilder.Shapeless(M).addInput(fleshBlock).addInput(eye).create("villager_flesh_eye", new ItemStack(fleshEye, 1));
		RecipeBuilder.Shapeless(M).addInput(villagerSkin).addInput(villagerSkin).addInput(villagerSkin).addInput(villagerSkin).addInput(Items.STRING)
			.create("stitched_villager_skin", new ItemStack(stitchedSkin, 1));
		RecipeBuilder.Shapeless(M).addInput(stitchedSkin).addInput(eye).addInput(eye).addInput(Items.STRING)
			.create("stitched_villager_face", new ItemStack(stitchedFace, 1));
		RecipeBuilder.Furnace(M).setInput(beefRaw).create("beef_cooked", new ItemStack(beefCooked, 1));
		RecipeBuilder.Furnace(M).setInput(muttonRaw).create("mutton_cooked", new ItemStack(muttonCooked, 1));
		for (int i = 0; i < 6; i++) {
			RecipeBuilder.Furnace(M).setInput(organ[i]).create("villager_" + ORGANS[i] + "_cooked", new ItemStack(organCooked[i], 1));
			RecipeBuilder.Furnace(M).setInput(cowOrgan[i]).create("cow_" + ORGANS[i] + "_cooked", new ItemStack(cowOrganCooked[i], 1));
			RecipeBuilder.Furnace(M).setInput(pigOrgan[i]).create("pig_" + ORGANS[i] + "_cooked", new ItemStack(pigOrganCooked[i], 1));
			if (sheepOrgan[i] != null)
				RecipeBuilder.Furnace(M).setInput(sheepOrgan[i]).create("sheep_" + ORGANS[i] + "_cooked", new ItemStack(sheepOrganCooked[i], 1));
		}
		// everything in one run of the creative menu, right after the iron sword;
		// all anchored to the same vanilla item, registered in reverse so they come out in order
		// (like the spawn eggs: placements chained to not-yet-placed mod items get dropped)
		java.util.List<net.minecraft.core.item.IItemConvertible> line = new java.util.ArrayList<>();
		java.util.Collections.addAll(line, knife, carcassItem, cowCarcassItem, pigCarcassItem, sheepCarcassItem, meatHook, carcass, cowCarcass, pigCarcass,
			sheepCarcass, cauldron, villagerSkin, fleshBlock, fleshEye, stitchedSkin, stitchedFace, blender, Surgery.table, Surgery.sedative, Surgery.gloves, Surgery.boneSaw, Surgery.suture, Surgery.orbitoclast, fleshPaste, cultEggs[0], cultEggs[1], cultEggs[2],
			sphereEgg, sphereShard, transporter, bloodPriestEgg, brainswellEgg, filthEgg, bearerEgg, sackBearerEgg, haulerEgg, apostleEgg, blimpEgg, woolBlimpEgg, blimpPlan, blimpEnvelope, blimpGondola, blimpEngine, spheristNote, foamFlesh, foamBone, foamLumen, foamEye, foamStar, Cardboard.slip, Cardboard.boxTan, Cardboard.boxLight, Cardboard.boxPink, Cardboard.boxLabel, Cardboard.plain, Cardboard.boxPortal, Cardboard.cardTan, Cardboard.cardKraft, Cardboard.cardWhite, Cardboard.tape, Cardboard.printUp, Cardboard.printFragile, Cardboard.peanuts, Cardboard.cream, Cardboard.sand, Cardboard.blush, Cardboard.grey, Cardboard.creamEdge, Cardboard.step, Cardboard.label, Cardboard.upGreen, Cardboard.haze, Grid.glasses, stew, fleshRaw, fleshCooked, beefRaw, beefCooked, muttonRaw, muttonCooked);
		java.util.Collections.addAll(line, organ);
		java.util.Collections.addAll(line, organCooked);
		java.util.Collections.addAll(line, organRotten);
		java.util.Collections.addAll(line, cowOrgan);
		java.util.Collections.addAll(line, cowOrganCooked);
		java.util.Collections.addAll(line, cowOrganRotten);
		java.util.Collections.addAll(line, pigOrgan);
		java.util.Collections.addAll(line, pigOrganCooked);
		java.util.Collections.addAll(line, pigOrganRotten);
		java.util.Collections.addAll(line, sheepOrgan);
		java.util.Collections.addAll(line, sheepOrganCooked);
		java.util.Collections.addAll(line, sheepOrganRotten);
		line.add(defendorEgg);
		for (int i = line.size() - 1; i >= 0; i--) {
			if (line.get(i) == null) continue;
			CreativeInventoryRegistry.INSTANCE.register(line.get(i), new CreativeInventoryPlacement.After(() -> Items.TOOL_SWORD_IRON));
		}
	}

	/** Where a dead body lands: the death spot, or the nearest open block just above or below it. */
	static void placeBody(World w, double ex, double ey, double ez, float yaw, Block<?> blockToPlace, Item itemFallback) {
		int x = (int) Math.floor(ex), z = (int) Math.floor(ez), y0 = (int) Math.floor(ey);
		int facing = ((int) Math.floor((yaw * 4.0F / 360.0F) + 0.5)) & 3;
		for (int dy : new int[]{0, 1, -1, -2, -3}) {
			int y = y0 + dy;
			if (y < 1 || y > w.getHeightBlocks() - 2) continue;
			if (w.getBlockId(x, y, z) != 0) continue;
			if (w.getBlockId(x, y - 1, z) == 0) continue;
			w.setBlockAndMetadataWithNotify(x, y, z, blockToPlace.id(), facing);
			return;
		}
		System.out.println("[btavillagers] placeBody found no spot at " + x + "," + y0 + "," + z + " - dropping item form");
		w.dropItem(x, y0, z, new ItemStack(itemFallback, 1));
	}

	static void placeCarcass(World w, double ex, double ey, double ez, float yaw) {
		placeBody(w, ex, ey, ez, yaw, carcass, carcassItem);
	}

	public static void placeCowCarcass(World w, double ex, double ey, double ez, float yaw) {
		placeBody(w, ex, ey, ez, yaw, cowCarcass, cowCarcassItem);
	}

	public static void placePigCarcass(World w, double ex, double ey, double ez, float yaw) {
		placeBody(w, ex, ey, ez, yaw, pigCarcass, pigCarcassItem);
	}

	public static void placeSheepCarcass(World w, double ex, double ey, double ez, float yaw, int color, boolean woolly) {
		System.out.println("[btavillagers] sheep died at " + ex + "," + ey + "," + ez + " color=" + color + " woolly=" + woolly
			+ " block=" + (sheepCarcass == null ? "NULL" : sheepCarcass.id()));
		placeBody(w, ex, ey, ez, yaw, sheepCarcass, sheepCarcassItem);
		int x = (int) Math.floor(ex), z = (int) Math.floor(ez), y0 = (int) Math.floor(ey);
		for (int dy : new int[]{0, 1, -1, -2, -3}) {                     // find where placeBody put it, dress the fleece
			net.minecraft.core.block.entity.TileEntity t = w.getTileEntity(x, y0 + dy, z);
			if (t != null) System.out.println("[btavillagers] tile at dy=" + dy + ": " + t.getClass().getSimpleName()
				+ " blockId=" + w.getBlockId(x, y0 + dy, z));
			if (t instanceof TileEntityFleece) {
				((TileEntityFleece) t).color = color & 15;
				((TileEntityFleece) t).woolly = woolly;
				t.setChanged();
				w.markBlockNeedsUpdate(x, y0 + dy, z);
				return;
			}
		}
	}

	/** Which body a carcass block is: 0 villager, 1 cow, 2 pig; -1 if it isn't one. */
	// which way a body lies or hangs, from the yaw of whoever sets it down. The models disagree on which
	// way is "forward" (the villager's are built head/face the other way round), so each kind has an offset:
	// on the ground the head points away from you, laid out in front of you; on a hook the face looks back at you
	private static final int[] GROUND_OFF = {2, 0, 0, 0};
	private static final int[] HOOK_OFF = {2, 0, 0, 0};

	public static int groundFacing(int kind, float yaw) {
		return (((int) Math.floor(yaw * 4.0F / 360.0F + 0.5)) + (kind >= 0 && kind < GROUND_OFF.length ? GROUND_OFF[kind] : 0)) & 3;
	}

	public static int hookFacing(int kind, float yaw) {
		return (((int) Math.floor(yaw * 4.0F / 360.0F + 0.5)) + (kind >= 0 && kind < HOOK_OFF.length ? HOOK_OFF[kind] : 0)) & 3;
	}

	public static int kindOf(net.minecraft.core.block.Block<?> b) {
		return b == null ? -1 : b == carcass ? 0 : b == cowCarcass ? 1 : b == pigCarcass ? 2 : b == sheepCarcass ? 3 : -1;
	}

	public static net.minecraft.core.block.Block<?> carcassBlockOf(int kind) { return kind == 1 ? cowCarcass : kind == 2 ? pigCarcass : kind == 3 ? sheepCarcass : carcass; }

	/** The carcass the player has in their arms, or null. */
	public static net.minecraft.core.block.motion.CarriedBlock carriedCarcass(net.minecraft.core.entity.player.Player p) {
		net.minecraft.core.world.ICarriable c = p == null ? null : p.getHeldObject();
		if (c instanceof net.minecraft.core.block.motion.CarriedBlock && kindOf(((net.minecraft.core.block.motion.CarriedBlock) c).block()) >= 0)
			return (net.minecraft.core.block.motion.CarriedBlock) c;
		return null;
	}

	/** Puts a carcass of this kind and rot in the player's arms (the inventory locks until it's put down). */
	public static void carry(net.minecraft.core.entity.player.Player p, int kind, int rot, int facing) {
		p.setHeldObject(new net.minecraft.core.block.motion.CarriedBlock(p, carcassBlockOf(kind), (facing & 3) | ((rot & 3) << 2), null));
	}

	/** What hangs on a hook of this kind: 0 villager, 1 cow, 2 pig. */
	public static Item carcassOf(int kind) { return kind == 1 ? cowCarcassItem : kind == 2 ? pigCarcassItem : kind == 3 ? sheepCarcassItem : carcassItem; }
	public static Item meatOf(int kind) { return kind == 1 ? beefRaw : kind == 2 ? Items.FOOD_PORKCHOP_RAW : kind == 3 ? muttonRaw : fleshRaw; }
	public static Item[] organsOf(int kind) { return kind == 1 ? cowOrgan : kind == 2 ? pigOrgan : kind == 3 ? (sheepOrgan[0] != null ? sheepOrgan : cowOrgan) : organ; }
	public static Item[] rottenOrgansOf(int kind) { return kind == 1 ? cowOrganRotten : kind == 2 ? pigOrganRotten : kind == 3 ? (sheepOrganRotten[0] != null ? sheepOrganRotten : cowOrganRotten) : organRotten; }
}
