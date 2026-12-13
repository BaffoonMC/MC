package villagers.mixin.client;

import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.world.WorldClient;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import villagers.SphereDread;

/** While an awakened Sphere is near, the sky bleeds red and the fog follows - slowly, over seconds. */
@Mixin(WorldClient.class)
public abstract class WorldClientMixin {

	@Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
	private void btavillagers$dreadSky(ICamera camera, float partialTick, CallbackInfoReturnable<Vector3fc> cir) {
		if (villagers.Flaying.foamDim != null && ((net.minecraft.core.world.World) (Object) this).dimension == villagers.Flaying.foamDim) {
			cir.setReturnValue(new Vector3f(0.09F, 0.012F, 0.02F));   // inside the Foam there is no sky, only red dark
			return;
		}
		float vk = villagers.VillageDread.level() * 0.45F;               // an abandoned village: a low, colourless overcast
		if (vk > 0.002F && cir.getReturnValue() != null) {
			Vector3fc v = cir.getReturnValue();
			cir.setReturnValue(new Vector3f(v.x() + (0.33F - v.x()) * vk, v.y() + (0.35F - v.y()) * vk, v.z() + (0.34F - v.z()) * vk));
		}
		float k = SphereDread.level() * 0.9F;
		if (k <= 0.002F) return;
		Vector3fc c = cir.getReturnValue();
		if (c == null) return;
		cir.setReturnValue(new Vector3f(
			c.x() + (0.46F - c.x()) * k,
			c.y() + (0.03F - c.y()) * k,
			c.z() + (0.05F - c.z()) * k));
	}

	@Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
	private void btavillagers$dreadFog(ICamera camera, float partialTick, CallbackInfoReturnable<Vector3fc> cir) {
		if (villagers.Flaying.foamDim != null && ((net.minecraft.core.world.World) (Object) this).dimension == villagers.Flaying.foamDim) {
			cir.setReturnValue(new Vector3f(0.13F, 0.02F, 0.03F));   // inside the Foam there is no sky, only red dark
			return;
		}
		float vk = villagers.VillageDread.level() * 0.55F;               // the fog there: grey, faintly sick green
		if (vk > 0.002F && cir.getReturnValue() != null) {
			Vector3fc v = cir.getReturnValue();
			cir.setReturnValue(new Vector3f(v.x() + (0.40F - v.x()) * vk, v.y() + (0.43F - v.y()) * vk, v.z() + (0.39F - v.z()) * vk));
		}
		float k = SphereDread.level() * 0.85F;
		if (k <= 0.002F) return;
		Vector3fc c = cir.getReturnValue();
		if (c == null) return;
		cir.setReturnValue(new Vector3f(
			c.x() + (0.38F - c.x()) * k,
			c.y() + (0.06F - c.y()) * k,
			c.z() + (0.07F - c.z()) * k));
	}
}
