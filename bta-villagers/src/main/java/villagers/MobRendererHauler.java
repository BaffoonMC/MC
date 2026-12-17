package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Hauler's heavy four-legged walk (diagonal legs together), its body rolling a little over its legs and its
 * head nodding with each step; it turns its head (and, less, its neck) to look about, and breathes with its jaw.
 * Ramming, its head goes down while it squares up, then comes up hard with its mouth open.
 */
@Environment(EnvType.CLIENT)
public class MobRendererHauler extends MobRenderer<MobHauler> {
	/** How far down its head is from the ram (radians, + down), eased per mob; and when it was last drawn. */
	private static final java.util.Map<Integer, double[]> RAM = new java.util.WeakHashMap<>();

	public MobRendererHauler() {
		super(1.3F);
		this.setModel("main", "geometry.btavillagers.hauler", 0.0D);
	}

	@Override
	public void loadEntityTexture(MobHauler mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/hauler_" + mob.kind() + ".png").bind();
	}

	@Override
	public AABBdc entityViewBox(MobHauler mob) {                          // its head reaches well past its feet
		return new AABBd(mob.x - 2.4, mob.y - 0.2, mob.z - 2.4, mob.x + 2.4, mob.y + 3.3, mob.z + 2.4);
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobHauler mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		float limb = this.getLimbSwing(mob, partialTick), amt = Math.min(1.0F, this.getLimbYaw(mob, partialTick));
		float t = mob.tickCount + partialTick;
		float c = MathHelper.cos(limb * 0.6662F), s = MathHelper.sin(limb * 0.6662F);
		// diagonal pairs swing together, front and back a half-stride apart
		set(model, "rightFrontLeg", c * 0.9F * amt);
		set(model, "leftHindLeg", c * 0.9F * amt);
		set(model, "leftFrontLeg", -c * 0.9F * amt);
		set(model, "rightHindLeg", -c * 0.9F * amt);
		BoneTransform body = model.getTransform("body"), neck = model.getTransform("neck");
		BoneTransform head = model.getTransform("head"), jaw = model.getTransform("jaw");
		if (body != null) {                                               // rolling over whichever legs are planted
			body.rotZ = s * 0.05F * amt;
			body.rotX = MathHelper.sin(limb * 0.6662F * 2.0F) * 0.02F * amt;
		}
		// the ram: head down while it lines up, then up through you; eased so it never snaps
		double[] r = RAM.computeIfAbsent(mob.id, k -> new double[]{0.0, System.nanoTime()});
		long now = System.nanoTime();
		double dt = Math.min(0.1, (now - (long) r[1]) / 1.0E9);
		r[1] = now;
		double want = mob.lowering() ? 0.6 : mob.ramming() ? -0.55 : 0.0;
		double rate = mob.ramming() ? 22.0 : mob.lowering() ? 5.0 : 4.0;
		r[0] += (want - r[0]) * Math.min(1.0, dt * rate);
		float yaw = this.getHeadYaw(mob, partialTick) - this.getBodyYaw(mob, partialTick);
		yaw = Math.max(-0.9F, Math.min(0.9F, yaw));
		float pitch = Math.max(-0.4F, Math.min(0.5F, this.getHeadPitch(mob, partialTick)));
		float nod = MathHelper.sin(limb * 0.6662F * 2.0F + 0.6F) * 0.06F * amt + MathHelper.sin(t * 0.07F) * 0.02F;
		if (neck != null) { neck.rotY = yaw * 0.35F; neck.rotX = (float) r[0] * 0.4F; }
		if (head != null) {
			head.rotY = yaw * 0.65F;
			head.rotX = pitch * 0.6F + nod + (float) r[0] * 0.6F;
		}
		if (jaw != null) {                                                // breathing; gaping as it rams
			float breathe = 0.04F + 0.04F * MathHelper.sin(t * 0.09F);
			jaw.rotX = breathe + (mob.ramming() ? 0.38F : mob.lowering() ? 0.12F : 0.0F);
		}
		return model;
	}

	private static void set(StaticEntityModel model, String bone, float rotX) {
		BoneTransform b = model.getTransform(bone);
		if (b != null) { b.rotX = rotX; b.rotY = 0; b.rotZ = 0; }
	}
}
