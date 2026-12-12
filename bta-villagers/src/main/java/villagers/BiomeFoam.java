package villagers;

import net.minecraft.core.world.biome.Biome;

/** The Foam's one biome. Nothing from the surface is born here - only Filth, and the odd Blood Priest. */
public class BiomeFoam extends Biome {
	public BiomeFoam(String key) {
		super(key);
		spawnableMonsterList.clear();
		spawnableCreatureList.clear();
		spawnableWaterCreatureList.clear();
		spawnableAmbientCreatureList.clear();
		// what does live here: loose pieces of the god, and now and then the priest who went looking for it
		spawnableMonsterList.add(new net.minecraft.core.entity.SpawnListEntry(MobFilth.class, 8));
		spawnableMonsterList.add(new net.minecraft.core.entity.SpawnListEntry(MobBloodPriest.class, 1));
	}
}
