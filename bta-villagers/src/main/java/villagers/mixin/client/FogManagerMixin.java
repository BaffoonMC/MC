package villagers.mixin.client;

import net.minecraft.client.render.FogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import villagers.VillageDread;

/** Near an abandoned village the fog closes in until you can see perhaps forty-odd blocks: roofs and stakes loom out of it. */
@Mixin(FogManager.class)
public abstract class FogManagerMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void btavillagers$villageFog(int mode, float a, float b, FogManager.FogState in, CallbackInfoReturnable<FogManager.FogState> cir) {
		float k = VillageDread.level();
		if (k <= 0.002F) return;
		FogManager.FogState st = cir.getReturnValue();
		if (st == null || st.fogMode != FogManager.FogState.Mode.LINEAR) return;     // leave water, lava and blindness alone
		float end = Math.min(st.fogEnd, 44.0F), start = Math.min(st.fogStart, 6.0F);
		st.fogEnd += (end - st.fogEnd) * k;
		st.fogStart += (start - st.fogStart) * k;
	}
}
