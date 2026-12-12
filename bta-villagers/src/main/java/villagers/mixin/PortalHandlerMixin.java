package villagers.mixin;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.helper.DyeColor;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.PortalHandler;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.Travel;

/** The Foam has no portal block, so the vanilla "find or build a portal" step is swapped for our own landing. */
@Mixin(PortalHandler.class)
public abstract class PortalHandlerMixin {
	@Inject(method = "teleportEntity", at = @At("HEAD"), cancellable = true)
	private void btavillagers$foamArrival(World world, Entity entity, DyeColor color, Dimension from, Dimension to, CallbackInfo ci) {
		if (Travel.arrive(world, entity, from, to)) ci.cancel();
	}
}
