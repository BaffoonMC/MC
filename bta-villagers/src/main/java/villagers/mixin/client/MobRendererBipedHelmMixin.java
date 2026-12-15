package villagers.mixin.client;

import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;
import villagers.MobBlimp;

/**
 * Flying your own blimp, you hold its wheel: both arms reaching forward and a little down to its rim, one hand
 * rising and the other dipping as you steer it round; and your head turns no further than a neck would.
 */
@Mixin(MobRendererBiped.class)
public abstract class MobRendererBipedHelmMixin {
	@Inject(method = "setupAnimations", at = @At("RETURN"))
	private void vil$helm(Mob mob, StaticEntityModel in, float partialTick, int layer, CallbackInfoReturnable<StaticEntityModel> cir) {
		if (!(mob.vehicle instanceof MobBlimp) || !((MobBlimp) mob.vehicle).owned()) return;
		StaticEntityModel model = cir.getReturnValue();
		if (model == null) return;
		MobBlimp b = (MobBlimp) mob.vehicle;
		float steer = (b.bankO + (b.bank - b.bankO) * partialTick) * 1.4F;
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		if (ra != null) { ra.rotX = -1.32 - steer; ra.rotY = 0.0; ra.rotZ = 0.0; }
		if (la != null) { la.rotX = -1.32 + steer; la.rotY = 0.0; la.rotZ = 0.0; }
		// your head turns with your view, but only so far: past about sixty degrees either way it stops, as a neck would
		// (your body is held facing the wheel, so it can't turn to follow; and nothing else stops it)
		BoneTransform head = model.getTransform("head");
		if (head != null) head.rotY = Math.max(-1.05, Math.min(1.05, head.rotY));
	}
}
