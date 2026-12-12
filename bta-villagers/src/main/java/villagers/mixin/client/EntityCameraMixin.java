package villagers.mixin.client;

import net.minecraft.client.render.camera.EntityCamera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import villagers.SphereCutscene;

/** The Sphere's cutscene takes the lens: pushes it in on the god's face, and drops it when the player kneels. */
@Mixin(EntityCamera.class)
public abstract class EntityCameraMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void vil$zoom(CallbackInfoReturnable<Double> cir) {
		float f = SphereCutscene.fov();
		if (f != 1.0F) cir.setReturnValue(cir.getReturnValue() * f);
	}

	@Inject(method = "getY(F)D", at = @At("RETURN"), cancellable = true)
	private void vil$kneel(float partialTick, CallbackInfoReturnable<Double> cir) {
		float k = SphereCutscene.kneel();
		if (k > 0.0F) cir.setReturnValue(cir.getReturnValue() - 0.75 * k);
	}
}
