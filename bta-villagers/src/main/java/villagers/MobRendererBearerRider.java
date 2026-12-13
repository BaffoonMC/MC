package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.entity.Mob;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Bearer's rider is drawn as any acolyte - same model, same robe - but seated for the saddle: upright,
 * legs hanging astride either side of a narrow seat, both fists out in front holding the reins (which
 * are part of the Bearer's own model and end in his hands). Off the Bearer he is an ordinary acolyte again.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBearerRider extends MobRendererCultist {
	private static final float ARM = (float) Math.toRadians(-55.0), LEG = (float) Math.toRadians(-15.0), SPREAD = (float) Math.toRadians(47.0);
	private static final float ARM_IN = (float) Math.toRadians(20.0);   // fists drawn in together, reins running between his knees

	private static void show(StaticEntityModel model, String bone, boolean visible) {
		BoneTransform t = model.getTransform(bone);
		if (t != null) t.visible = visible;
	}

	@Override
	protected StaticEntityModel setupAnimations(MobCultist mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		if (!(mob instanceof MobBearerRider) || !((MobBearerRider) mob).riding()) return model;
		show(model, "arms", false);
		show(model, "rightArm", true);
		show(model, "leftArm", true);
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		BoneTransform rl = model.getTransform("rightLeg"), ll = model.getTransform("leftLeg");
		if (ra != null) { ra.rotX = ARM; ra.rotY = -ARM_IN; ra.rotZ = 0; }
		if (la != null) { la.rotX = ARM; la.rotY = ARM_IN; la.rotZ = 0; }
		// astride: legs hanging down either side of the narrow seat, a little forward, splayed out over the
		// Bearer's shoulders. Dragonfly's +rotZ swings the right leg out to his right.
		if (rl != null) { rl.rotX = LEG; rl.rotY = 0; rl.rotZ = SPREAD; }
		if (ll != null) { ll.rotX = LEG; ll.rotY = 0; ll.rotZ = -SPREAD; }
		return model;
	}
}
