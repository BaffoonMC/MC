package villagers;

import net.minecraft.core.world.biome.Biome;

/** The Foam's one biome. Nothing from the surface is born here. */
public class BiomeFoam extends Biome {
	public BiomeFoam(String key) {
		super(key);
		spawnableMonsterList.clear();
		spawnableCreatureList.clear();
		spawnableWaterCreatureList.clear();
		spawnableAmbientCreatureList.clear();
	}
}
