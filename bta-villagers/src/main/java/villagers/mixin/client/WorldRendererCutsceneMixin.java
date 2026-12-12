package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.SphereCutscene;

/** Every frame, before anything is drawn, the cutscene gets to aim the player's eyes. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererCutsceneMixin {
	@Inject(method = "updateCameraAndRender", at = @At("HEAD"))
	private void vil$aim(float partialTick, CallbackInfo ci) {
		if (!SphereCutscene.active()) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null && mc.thePlayer != null && mc.currentWorld != null) SphereCutscene.frame(mc.thePlayer);
	}
}
