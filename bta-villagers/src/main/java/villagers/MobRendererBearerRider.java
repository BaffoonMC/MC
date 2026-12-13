package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.entity.Mob;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Bearer's rider is drawn as any acolyte - same model, same robe - but seated for the saddle: upright,
 * legs reaching forward along the seat, both fists out in front holding the reins (which
 * are part of the Bearer's own model and end in his hands). Off the Bearer he is an ordinary acolyte again.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBearerRider extends MobRendererCultist {
	private static final float ARM = (float) Math.toRadians(-55.0), LEG = (float) Math.toRadians(-84.0), SPREAD = (float) Math.toRadians(4.0);
	private static final float ARM_IN = (float) Math.toRadians(0.0);    // fists straight out over the reins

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
		MobBearer b = (MobBearer) mob.vehicle;                            // his fists go where the reins are drawn (see MobBearer.riderArm)
		if (ra != null) { ra.rotX = -Math.toRadians(b.riderArm(-1, partialTick)); ra.rotY = -ARM_IN; ra.rotZ = 0; }
		if (la != null) { la.rotX = -Math.toRadians(b.riderArm(1, partialTick)); la.rotY = ARM_IN; la.rotZ = 0; }
		// legs reaching forward along the seat, drooping a little, boots side by side; turned out about the
		// vertical (+rotY swings the right foot to his right), as the game's own riding pose does
		if (rl != null) { rl.rotX = LEG; rl.rotY = SPREAD; rl.rotZ = 0; }
		if (ll != null) { ll.rotX = LEG; ll.rotY = -SPREAD; ll.rotZ = 0; }
		return model;
	}
}
