package villagers;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.core.item.Item;
import turniplabs.halplibe.event.defs.ClientEvents;
import turniplabs.halplibe.util.dependency.Key;

public class VillagersClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		VanillaTextures.findInBackground();
		ClientEvents.AFTER_CLIENT_START.listen(Key.of(Villagers.MOD_ID), () -> {
			try { net.minecraft.client.sound.SoundRepository.namespaceAdded(Villagers.MOD_ID); }
			catch (Throwable t) { Villagers.LOG.warn("Villagers: couldn't load the mod's sounds: {}", t.toString()); }
			try {                                                                       // the Cardboard's lilac haze
				if (Cardboard.type != null)
					net.minecraft.client.render.worldtype.WorldTypeFXDispatcher.getInstance().addDispatch(Cardboard.type, new WorldTypeFXCardboard(Cardboard.type));
				if (Grid.type != null)
					net.minecraft.client.render.worldtype.WorldTypeFXDispatcher.getInstance().addDispatch(Grid.type, new WorldTypeFXGrid(Grid.type));
			} catch (Throwable t) { Villagers.LOG.warn("Villagers: no sky effects for the Cardboard: {}", t.toString()); }
		});
		ClientEvents.ENTITY_RENDERER_RELOAD.listen(Key.of(Villagers.MOD_ID), d -> {
			d.assignRenderer(MobVillager.class, new MobRendererVillager());
			d.assignRenderer(MobDefendor.class, new MobRendererDefendor());
			d.assignRenderer(MobCultist.class, new MobRendererCultist());
			d.assignRenderer(MobSphere.class, new MobRendererSphere());
			d.assignRenderer(MobBloodPriest.class, new MobRendererBloodPriest());
			d.assignRenderer(MobFilth.class, new MobRendererFilth());
			d.assignRenderer(MobCorpse.class, new RendererCorpse());
			d.assignRenderer(MobBearer.class, new MobRendererBearer());
			d.assignRenderer(MobImpaled.class, new RendererImpaled());
			d.assignRenderer(MobBearerRider.class, new MobRendererBearerRider());
			d.assignRenderer(MobApostle.class, new MobRendererApostle());
			d.assignRenderer(MobBlimp.class, new MobRendererBlimp());
			d.assignRenderer(MobGridShape.class, new MobRendererGridShape());
			d.assignRenderer(MobBungee.class, new MobRendererBungee());
			d.assignRenderer(MobHauler.class, new MobRendererHauler());
			d.assignRenderer(MobSackBearer.class, new MobRendererSackBearer());
			d.assignRenderer(MobThrownHead.class, new MobRendererThrownHead());
			d.assignRenderer(MobBrainswell.class, new MobRendererBrainswell());
		});
		ClientEvents.BLOCK_MODEL_RELOAD.listen(Key.of(Villagers.MOD_ID), d -> {
			if (Villagers.fermenter != null) d.addDispatch(new BlockModelFermenter(Villagers.fermenter, Villagers.MOD_ID + ":block/fermenter/"));
			String flay = Villagers.MOD_ID + ":block/flay/";
			if (Flaying.carcass != null) d.addDispatch(new BlockModelCarcass(Flaying.carcass, flay, "carcass"));
			if (Flaying.cowCarcass != null) d.addDispatch(new BlockModelCarcass(Flaying.cowCarcass, flay, "cowcarcass"));
			if (Flaying.pigCarcass != null) d.addDispatch(new BlockModelCarcass(Flaying.pigCarcass, flay, "pigcarcass"));
			if (Flaying.meatHook != null) d.addDispatch(new BlockModelMeatHook(Flaying.meatHook, flay));
			if (Flaying.cauldron != null) d.addDispatch(new BlockModelCauldron(Flaying.cauldron, Villagers.MOD_ID + ":block/cauldron/"));
			if (Flaying.sheepCarcass != null) d.addDispatch(new BlockModelCarcassSheep(Flaying.sheepCarcass, Villagers.MOD_ID + ":block/flay/"));
			if (Flaying.bloodSplat != null) d.addDispatch(new BlockModelBloodSplat(Flaying.bloodSplat, Villagers.MOD_ID + ":block/flay/"));
			String flesh = Villagers.MOD_ID + ":block/flesh/";
			if (Flaying.fleshBlock != null) d.addDispatch(new BlockModelGeneric<>(Flaying.fleshBlock, BlockModelDispatcher.loadDataModel(flesh + "block")));
			if (Flaying.fleshEye != null) d.addDispatch(new BlockModelGeneric<>(Flaying.fleshEye, BlockModelDispatcher.loadDataModel(flesh + "eye")));
			if (Flaying.stitchedSkin != null) d.addDispatch(new BlockModelGeneric<>(Flaying.stitchedSkin, BlockModelDispatcher.loadDataModel(flesh + "skin")));
			if (Flaying.stitchedFace != null) d.addDispatch(new BlockModelFleshFace(Flaying.stitchedFace, flesh));
			String foam = Villagers.MOD_ID + ":block/foam/";
			// the Foam's own blocks are balls; the inside of its cells is a smooth sphere
			if (Flaying.foamFlesh != null) d.addDispatch(new BlockModelOrb<>(Flaying.foamFlesh, BlockModelDispatcher.loadDataModel(foam + "flesh")));
			if (Flaying.foamBone != null) d.addDispatch(new BlockModelOrb<>(Flaying.foamBone, BlockModelDispatcher.loadDataModel(foam + "bone")));
			if (Flaying.foamLumen != null) d.addDispatch(new BlockModelOrb<>(Flaying.foamLumen, BlockModelDispatcher.loadDataModel(foam + "lumen")));
			if (Flaying.foamEye != null) d.addDispatch(new BlockModelOrb<>(Flaying.foamEye, BlockModelDispatcher.loadDataModel(foam + "eye")));
			if (Flaying.foamStar != null) d.addDispatch(new BlockModelOrb<>(Flaying.foamStar, BlockModelDispatcher.loadDataModel(foam + "star")));
			if (Flaying.skinFlesh != null) d.addDispatch(new BlockModelFoamSkin(Flaying.skinFlesh, BlockModelDispatcher.loadDataModel(foam + "skin_flesh")));
			if (Flaying.skinBone != null) d.addDispatch(new BlockModelFoamSkin(Flaying.skinBone, BlockModelDispatcher.loadDataModel(foam + "skin_bone")));
			if (Flaying.skinNight != null) d.addDispatch(new BlockModelFoamSkin(Flaying.skinNight, BlockModelDispatcher.loadDataModel(foam + "skin_night")));
			String card = Villagers.MOD_ID + ":block/cardboard/";
			if (Cardboard.boxTan != null) {
				d.addDispatch(new BlockModelGeneric<>(Cardboard.boxTan, BlockModelDispatcher.loadDataModel(card + "box_tan")));
				d.addDispatch(new BlockModelGeneric<>(Cardboard.boxLight, BlockModelDispatcher.loadDataModel(card + "box_light")));
				d.addDispatch(new BlockModelGeneric<>(Cardboard.boxPink, BlockModelDispatcher.loadDataModel(card + "box_pink")));
				d.addDispatch(new BlockModelGeneric<>(Cardboard.boxLabel, BlockModelDispatcher.loadDataModel(card + "box_label")));
				d.addDispatch(new BlockModelGeneric<>(Cardboard.plain, BlockModelDispatcher.loadDataModel(card + "plain")));
				if (Cardboard.boxPortal != null) d.addDispatch(new BlockModelGeneric<>(Cardboard.boxPortal, BlockModelDispatcher.loadDataModel(card + "box_portal")));
				Object[][] more = {{Cardboard.cardTan, "card_tan"}, {Cardboard.cardKraft, "card_kraft"}, {Cardboard.cardWhite, "card_white"}, {Cardboard.tape, "packing_tape"},
					{Cardboard.printUp, "print_up"}, {Cardboard.printFragile, "print_fragile"}, {Cardboard.peanuts, "packing_peanuts"},
					{Cardboard.cream, "card_cream"}, {Cardboard.creamEdge, "card_cream_edge"}, {Cardboard.sand, "card_sand"}, {Cardboard.sandEdge, "card_sand_edge"},
					{Cardboard.blush, "card_blush"}, {Cardboard.blushEdge, "card_blush_edge"}, {Cardboard.grey, "card_grey"}, {Cardboard.greyEdge, "card_grey_edge"},
					{Cardboard.step, "card_step"}, {Cardboard.label, "card_label"}, {Cardboard.upGreen, "card_print_up_green"}, {Cardboard.haze, "purple_haze"}};
				for (Object[] m : more)
					if (m[0] != null) d.addDispatch(new BlockModelGeneric<>((net.minecraft.core.block.Block<?>) m[0], BlockModelDispatcher.loadDataModel(card + m[1])));
			}
			if (Grid.floor != null) {
				String g = Villagers.MOD_ID + ":block/grid/";
				d.addDispatch(new BlockModelGeneric<>(Grid.floor, BlockModelDispatcher.loadDataModel(g + "grid_floor")));
				d.addDispatch(new BlockModelGeneric<>(Grid.floorX, BlockModelDispatcher.loadDataModel(g + "grid_floor_x")));
				d.addDispatch(new BlockModelGeneric<>(Grid.floorZ, BlockModelDispatcher.loadDataModel(g + "grid_floor_z")));
				d.addDispatch(new BlockModelGeneric<>(Grid.floorXZ, BlockModelDispatcher.loadDataModel(g + "grid_floor_xz")));
			}
			if (Flaying.blender != null) d.addDispatch(new BlockModelBlender(Flaying.blender, Villagers.MOD_ID + ":block/blender/"));
			if (Surgery.table != null) d.addDispatch(new BlockModelOperatingTable(Surgery.table, Villagers.MOD_ID + ":block/surgery/"));
		});
		ClientEvents.ITEM_MODEL_RELOAD.listen(Key.of(Villagers.MOD_ID), d -> {
			for (Item egg : Villagers.eggs) if (egg != null) d.addDispatch(new ItemModelStandard(egg));
			if (Villagers.heart != null) d.addDispatch(new ItemModelStandard(Villagers.heart));
			if (Villagers.rottenMeat != null) d.addDispatch(new ItemModelStandard(Villagers.rottenMeat));
			for (Item it : new Item[]{Flaying.knife, Flaying.carcassItem, Flaying.fleshRaw, Flaying.fleshCooked, Flaying.stew, Flaying.cowCarcassItem, Flaying.beefRaw, Flaying.beefCooked, Flaying.pigCarcassItem, Flaying.sheepCarcassItem, Flaying.muttonRaw, Flaying.muttonCooked, Flaying.defendorEgg, Flaying.villagerSkin, Flaying.fleshPaste, Flaying.cultEggs[0], Flaying.cultEggs[1], Flaying.cultEggs[2], Flaying.sphereEgg, Flaying.sphereShard, Flaying.transporter, Flaying.bloodPriestEgg, Flaying.filthEgg, Flaying.bearerEgg, Flaying.sackBearerEgg, Flaying.brainswellEgg, Flaying.haulerEgg, Flaying.apostleEgg, Flaying.blimpEgg, Flaying.woolBlimpEgg, Flaying.blimpPlan, Flaying.blimpEnvelope, Flaying.blimpGondola, Flaying.blimpEngine, Grid.glasses, Cardboard.slip, Flaying.spheristNote, Surgery.sedative, Surgery.gloves, Surgery.boneSaw, Surgery.suture, Surgery.orbitoclast})
				if (it != null) d.addDispatch(new ItemModelStandard(it));
			for (int i = 0; i < 6; i++) {
				for (Item it : new Item[]{Flaying.organ[i], Flaying.organCooked[i], Flaying.organRotten[i],
						Flaying.cowOrgan[i], Flaying.cowOrganCooked[i], Flaying.cowOrganRotten[i],
						Flaying.pigOrgan[i], Flaying.pigOrganCooked[i], Flaying.pigOrganRotten[i],
						Flaying.sheepOrgan[i], Flaying.sheepOrganCooked[i], Flaying.sheepOrganRotten[i]})
					if (it != null) d.addDispatch(new ItemModelStandard(it));
			}
		});
	}
}
