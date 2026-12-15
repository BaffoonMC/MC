package villagers;

import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;
import net.minecraft.core.world.biome.provider.BiomeProvider;
import net.minecraft.core.world.biome.provider.BiomeProviderSingleBiome;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.type.WorldType;

/** The Cardboard: open to a purple sky, always the same soft light, no floor - fall off and you're gone. */
public class WorldTypeCardboard extends WorldType {
	public WorldTypeCardboard(String languageKey) {
		super(Properties.of(languageKey).brightnessRamp(net.minecraft.core.world.type.overworld.WorldTypeOverworld.createLightRamp())
			.withNoFloor().withNoAurora().bounds(0, 255, 0));   // (the lighting table must be set: the game has none to fall back on)
	}

	private static Biome biome() { return Cardboard.biome != null ? Cardboard.biome : Biomes.OVERWORLD_PLAINS; }

	@Override public BiomeProvider createBiomeProvider(World world) { return new BiomeProviderSingleBiome(world, biome(), 0.5, 0.5, 0.5); }
	@Override public Biome[] allBiomes() { return new Biome[]{biome()}; }
	@Override public ChunkGenerator createChunkGenerator(World world) { return new ChunkGeneratorCardboard(world); }
	@Override public boolean isValidSpawn(World world, int x, int y, int z) { return true; }
	@Override public float getCelestialAngle(World world, long tick, float partialTick) { return 0.0F; }
	@Override public int getSkyDarken(World world, long tick, float partialTick) { return 0; }
}
