package villagers.mixin;

import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.chunk.perlin.overworld.ChunkDecoratorOverworld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.VillageGen;

/** Once an overworld chunk has its trees, ores and the rest, builds any part of a village that stands in it. */
@Mixin(ChunkDecoratorOverworld.class)
public class ChunkDecoratorOverworldMixin {
	@Inject(method = "decorate", at = @At("TAIL"))
	private void vil$village(Chunk chunk, CallbackInfo ci) {
		VillageGen.decorate(chunk);
	}
}
