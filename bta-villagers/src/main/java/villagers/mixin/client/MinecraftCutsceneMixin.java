package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.SphereCutscene;

/** No swinging, placing or using while the Sphere has hold of you. */
@Mixin(Minecraft.class)
public abstract class MinecraftCutsceneMixin {
	@Inject(method = "clickMouse", at = @At("HEAD"), cancellable = true)
	private void vil$noClicks(int button, boolean a, boolean b, CallbackInfo ci) {
		if (SphereCutscene.locked()) ci.cancel();
	}
}
