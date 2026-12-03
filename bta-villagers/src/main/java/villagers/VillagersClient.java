package villagers;

import net.fabricmc.api.ClientModInitializer;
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
		});
		ClientEvents.ENTITY_RENDERER_RELOAD.listen(Key.of(Villagers.MOD_ID), d -> d.assignRenderer(MobVillager.class, new MobRendererVillager()));
		ClientEvents.BLOCK_MODEL_RELOAD.listen(Key.of(Villagers.MOD_ID), d -> {
			if (Villagers.fermenter != null) d.addDispatch(new BlockModelFermenter(Villagers.fermenter, Villagers.MOD_ID + ":block/fermenter/"));
			String flay = Villagers.MOD_ID + ":block/flay/";
			if (Flaying.carcass != null) d.addDispatch(new BlockModelCarcass(Flaying.carcass, flay));
			if (Flaying.meatHook != null) d.addDispatch(new BlockModelMeatHook(Flaying.meatHook, flay));
			if (Flaying.cauldron != null) d.addDispatch(new BlockModelCauldron(Flaying.cauldron, Villagers.MOD_ID + ":block/cauldron/"));
		});
		ClientEvents.ITEM_MODEL_RELOAD.listen(Key.of(Villagers.MOD_ID), d -> {
			for (Item egg : Villagers.eggs) if (egg != null) d.addDispatch(new ItemModelStandard(egg));
			if (Villagers.heart != null) d.addDispatch(new ItemModelStandard(Villagers.heart));
			if (Villagers.rottenMeat != null) d.addDispatch(new ItemModelStandard(Villagers.rottenMeat));
			for (Item it : new Item[]{Flaying.knife, Flaying.carcassItem, Flaying.fleshRaw, Flaying.fleshCooked, Flaying.stew})
				if (it != null) d.addDispatch(new ItemModelStandard(it));
			for (int i = 0; i < 6; i++) {
				if (Flaying.organ[i] != null) d.addDispatch(new ItemModelStandard(Flaying.organ[i]));
				if (Flaying.organCooked[i] != null) d.addDispatch(new ItemModelStandard(Flaying.organCooked[i]));
				if (Flaying.organRotten[i] != null) d.addDispatch(new ItemModelStandard(Flaying.organRotten[i]));
			}
		});
	}
}
