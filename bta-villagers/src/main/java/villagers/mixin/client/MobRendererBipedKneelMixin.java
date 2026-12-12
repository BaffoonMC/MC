package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;
import villagers.SphereCutscene;

/** Seen from outside, the player the Sphere commands goes down on both knees, head bowed, arms slack. */
@Mixin(MobRendererBiped.class)
public abstract class MobRendererBipedKneelMixin {
	@Inject(method = "setupAnimations", at = @At("RETURN"))
	private void vil$kneel(Mob mob, StaticEntityModel in, float partialTick, int layer, CallbackInfoReturnable<StaticEntityModel> cir) {
		float k = SphereCutscene.kneel();
		if (k <= 0.0F || mob != Minecraft.getMinecraft().thePlayer) return;
		StaticEntityModel model = cir.getReturnValue();
		if (model == null) return;
		BoneTransform waist = model.getTransform("waist"), head = model.getTransform("head"), torso = model.getTransform("torso");
		BoneTransform rl = model.getTransform("rightLeg"), ll = model.getTransform("leftLeg");
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		if (waist != null) waist.posY -= 9.5 * k;                 // the whole body comes down onto the shins
		if (rl != null) { rl.rotX = 1.5 * k; rl.rotZ = 0.06 * k; } // legs folded back along the ground
		if (ll != null) { ll.rotX = 1.5 * k; ll.rotZ = -0.06 * k; }
		if (torso != null) torso.rotX += 0.22 * k;                // slumped
		if (head != null) head.rotX += 0.55 * k;                  // bowed
		if (ra != null) { ra.rotX = ra.rotX * (1 - k) + 0.12 * k; ra.rotZ = 0.08 * k; }
		if (la != null) { la.rotX = la.rotX * (1 - k) + 0.12 * k; la.rotZ = -0.08 * k; }
	}
}
