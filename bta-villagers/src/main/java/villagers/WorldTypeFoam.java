package villagers;

import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;
import net.minecraft.core.world.biome.provider.BiomeProvider;
import net.minecraft.core.world.biome.provider.BiomeProviderSingleBiome;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.type.WorldType;

/** The Foam: sealed above and below, no sky, never fully dark - the flesh itself gives off a little light. */
public class WorldTypeFoam extends WorldType {

	public WorldTypeFoam(String languageKey) {
		super(Properties.of(languageKey).brightnessRamp(lightRamp()).withCeiling().bounds(0, 255, 0));
	}

	/** Same curve the Nether uses, with a higher floor so unlit flesh is a dim red, not black. */
	private static float[] lightRamp() {
		float[] ramp = new float[32];
		float min = 0.22F;
		for (int i = 0; i <= 15; i++) {
			float f = 1.0F - i / 15.0F;
			ramp[i] = (1.0F - f) / (f * 3.0F + 1.0F) * (1.0F - min) + min;
		}
		for (int i = 16; i < 32; i++) ramp[i] = 1.0F;
		return ramp;
	}

	private static Biome biome() {
		return Flaying.foamBiome != null ? Flaying.foamBiome : Biomes.NETHER_LEGACY_HELL;
	}

	@Override
	public BiomeProvider createBiomeProvider(World world) {
		return new BiomeProviderSingleBiome(world, biome(), 0.5, 0.5, 0.5);
	}

	@Override
	public Biome[] allBiomes() {
		return new Biome[]{biome()};
	}

	@Override
	public ChunkGenerator createChunkGenerator(World world) {
		return new ChunkGeneratorFoam(world);
	}

	@Override
	public boolean isValidSpawn(World world, int x, int y, int z) {
		return true;
	}

	@Override
	public float getCelestialAngle(World world, long tick, float partialTick) {
		return 0.5F;
	}

	@Override
	public int getSkyDarken(World world, long tick, float partialTick) {
		return 11;
	}
}
