package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.util.helper.MathHelper;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The bungee acolyte: an acolyte coming out of the blimp's trapdoor feet first and tumbling over, then upside down on its rope - arms reaching down as it drops, wrapped round
 * whoever it has as it is hauled up - with the rope running up to the blimp, and, while it marks you, the red sigil
 * on the ground below. He wears the snatcher's look (snatcher.geo.json, snatcher.png: tools/snatcher_art.py), on
 * his rope or off it.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBungee extends MobRendererCultist {
	private static final String TEX = "/assets/btavillagers/textures/entity/bungee.png";
	private static final float PI = (float) Math.PI;

	private static final String SKIN = "/assets/btavillagers/textures/entity/snatcher.png";

	public MobRendererBungee() {
		super();
		this.setModel("snatcher", "geometry.btavillagers.snatcher", 0.0D);
	}

	private static MobBungee bungee(MobCultist mob) { return mob instanceof MobBungee ? (MobBungee) mob : null; }

	/** The snatcher: robe dyed burlap, straps, gloves, a sack on his back for whoever he takes. */
	@Override
	protected StaticEntityModel getActiveModel(MobCultist mob) {
		return mob instanceof MobBungee ? this.getModel("snatcher") : super.getActiveModel(mob);
	}

	@Override
	public void loadEntityTexture(MobCultist mob) {
		if (mob instanceof MobBungee) this.renderDispatcher.textureManager.loadTexture(SKIN).bind();
		else super.loadEntityTexture(mob);
	}

	@Override
	public void render(TessellatorGeneral t, MobCultist mob, double x, double y, double z, float yaw, float partialTick) {
		MobBungee b = bungee(mob);
		if (b == null || !b.attached()) { super.render(t, mob, x, y, z, yaw, partialTick); return; }
		if (b.showing() && !BungeeGrip.viewerHeldBy(b)) super.render(t, mob, x, y, z, yaw, partialTick);   // (held, in first person: his grip instead)          // marking, it waits out of sight till the trapdoor's open
		extras(t, b, x, y, z, partialTick);
	}

	/** Upside down: turned end over end about its middle, so it hangs in the same space, its head at the bottom. */
	@Override
	protected void preRenderTransform(MobCultist mob, double x, double y, double z, float yaw, float partialTick) {
		super.preRenderTransform(mob, x, y, z, yaw, partialTick);
		MobBungee b = bungee(mob);
		if (b != null && b.attached()) {
			float f = b.tumble(partialTick); f = f * f * (3.0F - 2.0F * f);           // out of the hatch feet first, turning over
			GLRenderer.modelM4f().translate(0.0F, 17.0F, 0.0F).rotateZ(PI * f).translate(0.0F, -17.0F, 0.0F);
		}
	}

	private static void show(StaticEntityModel model, String bone, boolean visible) {
		BoneTransform bt = model.getTransform(bone);
		if (bt != null) bt.visible = visible;
	}

	@Override
	protected StaticEntityModel setupAnimations(MobCultist mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		MobBungee b = bungee(mob);
		if (b == null || !b.attached()) return model;
		float t = mob.tickCount + partialTick;
		boolean holding = mob.passenger != null;
		show(model, "arms", false);
		show(model, "rightArm", true);
		show(model, "leftArm", true);
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		BoneTransform rl = model.getTransform("rightLeg"), ll = model.getTransform("leftLeg"), head = model.getTransform("head");
		// arms up over its head - which, hung upside down, is down at you; spread and grasping as it drops, closed round you after
		float reach = holding ? -PI + 0.55F : -PI + 0.12F + MathHelper.sin(t * 0.5F) * 0.06F;
		float spread = holding ? 0.55F : 0.28F + MathHelper.sin(t * 0.4F) * 0.08F;
		if (ra != null) { ra.rotX = reach; ra.rotY = 0.0F; ra.rotZ = -spread; }
		if (la != null) { la.rotX = reach; la.rotY = 0.0F; la.rotZ = spread; }
		if (rl != null) { rl.rotX = 0.0F; rl.rotY = 0.0F; rl.rotZ = 0.05F; }   // ankles bound together in the harness
		if (ll != null) { ll.rotX = 0.0F; ll.rotY = 0.0F; ll.rotZ = -0.05F; }
		if (head != null) head.rotX = -0.35F;                                  // looking down at you
		return model;
	}

	/** The rope up to the gondola, and the mark on the ground. */
	private void extras(TessellatorGeneral t, MobBungee b, double x, double y, double z, float partialTick) {
		double ey = b.yo + (b.y - b.yo) * partialTick;
		int s = b.state();
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().translate((float) x, (float) y, (float) z);
		this.bindTexture(TEX);
		if (s != MobBungee.MARK) {                                             // the rope, from its ankles up to the trapdoor
			float f = b.tumble(partialTick); f = f * f * (3.0F - 2.0F * f);
			float half = (float) MobBungee.LENGTH * 0.5F;
			float bottom = half - half * MathHelper.cos(PI * f) - 0.1F, top = (float) (b.ropeTop() - ey);
			t.startDrawingQuads();
			for (float y0 = bottom; y0 < top; y0 += 1.0F) rope(t, y0, Math.min(top, y0 + 1.0F), 0.05F);
			t.draw();
		}
		if (s == MobBungee.MARK || s == MobBungee.DROP || s == MobBungee.GRAB) {   // the sigil, pulsing
			float tt = b.tickCount + partialTick;
			float r = 1.15F + 0.06F * MathHelper.sin(tt * 0.6F), gy = (float) (b.groundY() - ey) + 0.035F;
			double u0 = 16 / 64.0, v0 = 0.0, u1 = 1.0, v1 = 48 / 64.0;
			GLRenderer.enableState(State.BLEND);
			GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
			GLRenderer.setDepthMask(false);
			t.startDrawingQuads();
			t.setNormal(0.0F, 1.0F, 0.0F);
			t.addVertexWithUV(-r, gy, -r, u0, v0); t.addVertexWithUV(-r, gy, r, u0, v1); t.addVertexWithUV(r, gy, r, u1, v1); t.addVertexWithUV(r, gy, -r, u1, v0);
			t.addVertexWithUV(r, gy, -r, u1, v0); t.addVertexWithUV(r, gy, r, u1, v1); t.addVertexWithUV(-r, gy, r, u0, v1); t.addVertexWithUV(-r, gy, -r, u0, v0);
			t.draw();
			GLRenderer.setDepthMask(true);
			GLRenderer.disableState(State.BLEND);
		}
		GLRenderer.popFrame();
	}

	/** One block of rope: two crossed strips, both sides. */
	private static void rope(TessellatorGeneral t, float y0, float y1, float w) {
		double u0 = 0.0, u1 = 4 / 64.0, v0 = 0.0, v1 = (y1 - y0) * 16 / 64.0;
		t.setNormal(0.0F, 0.0F, 1.0F);
		t.addVertexWithUV(-w, y1, 0, u0, v0); t.addVertexWithUV(w, y1, 0, u1, v0); t.addVertexWithUV(w, y0, 0, u1, v1); t.addVertexWithUV(-w, y0, 0, u0, v1);
		t.addVertexWithUV(-w, y0, 0, u0, v1); t.addVertexWithUV(w, y0, 0, u1, v1); t.addVertexWithUV(w, y1, 0, u1, v0); t.addVertexWithUV(-w, y1, 0, u0, v0);
		t.setNormal(1.0F, 0.0F, 0.0F);
		t.addVertexWithUV(0, y1, -w, u0, v0); t.addVertexWithUV(0, y1, w, u1, v0); t.addVertexWithUV(0, y0, w, u1, v1); t.addVertexWithUV(0, y0, -w, u0, v1);
		t.addVertexWithUV(0, y0, -w, u0, v1); t.addVertexWithUV(0, y0, w, u1, v1); t.addVertexWithUV(0, y1, w, u1, v0); t.addVertexWithUV(0, y1, -w, u0, v0);
	}

	@Override
	public AABBdc entityViewBox(MobCultist mob) {
		MobBungee b = bungee(mob);
		if (b == null || !b.attached()) return super.entityViewBox(mob);
		return new AABBd(mob.x - 1.3, Math.min(mob.y, b.groundY()) - 0.2, mob.z - 1.3, mob.x + 1.3, Math.max(mob.y + 2.2, b.ropeTop()) + 0.2, mob.z + 1.3);
	}
}
