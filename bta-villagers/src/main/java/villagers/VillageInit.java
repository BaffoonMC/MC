package villagers;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.net.command.CommandManager;

/** Village generation's start-up: registers /locate village. (The villages themselves come from ChunkDecoratorOverworldMixin.) */
public class VillageInit implements ModInitializer {
	@Override
	public void onInitialize() {
		CommandManager.registerCommand(VillageCommands::register);
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobCultist.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "cultist"), MobCultist::new, "entity.btavillagers.cultist.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobSphere.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "sphere"), MobSphere::new, "entity.btavillagers.sphere.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobBloodPriest.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "blood_priest"), MobBloodPriest::new, "entity.btavillagers.blood_priest.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobFilth.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "filth"), MobFilth::new, "entity.btavillagers.filth.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobCorpse.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "corpse"), MobCorpse::new, "entity.btavillagers.corpse.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobImpaled.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "impaled"), MobImpaled::new, "entity.btavillagers.impaled.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobBearer.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "bearer"), MobBearer::new, "entity.btavillagers.bearer.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobBearerRider.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "bearer_rider"), MobBearerRider::new, "entity.btavillagers.bearer_rider.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobApostle.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "apostle"), MobApostle::new, "entity.btavillagers.apostle.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobBlimp.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "blimp"), MobBlimp::new, "entity.btavillagers.blimp.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobBungee.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "bungee"), MobBungee::new, "entity.btavillagers.bungee.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobGridShape.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "grid_shape"), MobGridShape::new, "entity.btavillagers.grid_shape.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobHauler.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "hauler"), MobHauler::new, "entity.btavillagers.hauler.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobSackBearer.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "sack_bearer"), MobSackBearer::new, "entity.btavillagers.sack_bearer.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobThrownHead.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "thrown_head"), MobThrownHead::new, "entity.btavillagers.thrown_head.name");
		net.minecraft.core.entity.EntityDispatcher.getInstance().addMapping(MobBrainswell.class,
			new net.minecraft.core.util.collection.NamespaceID(Villagers.MOD_ID, "brainswell"), MobBrainswell::new, "entity.btavillagers.brainswell.name");
		cultSpawns();
		Villagers.LOG.info("Villagers: " + VillagePieces.all().size() + " village pieces ready.");
	}

	/** Cultists gather at night across the overworld: a rare monster, in small groups. */
	private static void cultSpawns() {
		int added = 0;
		for (java.lang.reflect.Field f : net.minecraft.core.world.biome.Biomes.class.getFields()) {
			if (!f.getName().startsWith("OVERWORLD_") || !java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
			try {
				Object o = f.get(null);
				if (!(o instanceof net.minecraft.core.world.biome.Biome)) continue;
				java.util.List<net.minecraft.core.entity.SpawnListEntry> list =
					((net.minecraft.core.world.biome.Biome) o).getSpawnableList(net.minecraft.core.enums.MobCategory.MONSTER);
				if (list == null || list.isEmpty()) continue;           // no monsters here (mushroom isles and the like)
				list.add(new net.minecraft.core.entity.SpawnListEntry(MobCultist.class, 3));
				list.add(new net.minecraft.core.entity.SpawnListEntry(MobBloodPriest.class, 1));   // rare, and always alone
				list.add(new net.minecraft.core.entity.SpawnListEntry(MobBrainswell.class, 1));    // rare
				list.add(new net.minecraft.core.entity.SpawnListEntry(MobBearer.class, 1));        // rarer still (see canSpawnHere), never without its rider
				list.add(new net.minecraft.core.entity.SpawnListEntry(MobApostle.class, 1));       // rare, with a few acolytes at his back
				list.add(new net.minecraft.core.entity.SpawnListEntry(MobBlimp.class, 1));         // rare, high up, one to a stretch of sky
				added++;
			} catch (Throwable t) {
				Villagers.LOG.warn("Villagers: couldn't add cultists to " + f.getName() + ": " + t);
			}
		}
		Villagers.LOG.info("Villagers: cultists gather at night in " + added + " biomes.");
	}
}
