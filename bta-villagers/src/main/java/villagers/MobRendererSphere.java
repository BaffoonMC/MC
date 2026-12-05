package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * Draws the Sphere as an actual sphere: a smooth ball of rings and segments tessellated right here, wrapped in the
 * equirectangular stitched-skin map (eyes shut in skin 0, open in skin 1), with the villager nose a box on its
 * front, part of the same mesh so the face never drifts from the skin. It turns slowly, pulses like a heart, and
 * while the ritual runs it is drawn small and swells with the chant. The geo model holds one cube hidden inside
 * the ball, because the engine insists on a model; everything you see comes from here.
 */
@Environment(EnvType.CLIENT)
public class MobRendererSphere extends MobRenderer<MobSphere> {
	private static final String TEX = "/assets/btavillagers/textures/entity/sphere/";
	private static final int RINGS = 18, SEGS = 30;
	/** The sphere's map fills 228 of the texture's 256 rows; below it lies the nose's strip. */
	private static final double VMAX = 228.0 / 256.0;
	private static final float RADIUS = 1.5F;

	public MobRendererSphere() {
		super(1.2F);
		this.setModel("main", "geometry.btavillagers.sphere", 0.0D);
	}

	@Override
	public void loadEntityTexture(MobSphere mob) {
		this.renderDispatcher.textureManager.loadTexture(TEX + (mob.isRitual() ? "0" : "1") + ".png").bind();
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobSphere mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		return model;
	}

	@Override
	protected void renderAdditional(TessellatorGeneral tessellator, MobSphere mob, float partialTick) {
		super.renderAdditional(tessellator, mob, partialTick);
		this.bindTexture(TEX + (mob.isRitual() ? "0" : "1") + ".png");
		float t = mob.tickCount + partialTick;
		float grow = mob.isRitual() ? 0.08F + 0.92F * mob.growth() : 1.0F;
		float pulse = 1.0F + (mob.isRitual() ? 0.02F : 0.045F) * MathHelper.sin(t * 0.18F);
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().translate(0.0F, 1.5F, 0.0F)
			.rotateY(t * (mob.isRitual() ? 0.012F : 0.03F))
			.scale(grow * pulse);
		tessellator.startDrawingQuads();
		for (int i = 0; i < RINGS; i++) {
			double t0 = Math.PI * i / RINGS, t1 = Math.PI * (i + 1) / RINGS;
			for (int j = 0; j < SEGS; j++) {
				double p0 = Math.PI * 2 * j / SEGS, p1 = Math.PI * 2 * (j + 1) / SEGS;
				quad(tessellator, t0, p0, t0, p1, t1, p1, t1, p0);
				quad(tessellator, t1, p0, t1, p1, t0, p1, t0, p0);        // and its back, whichever way the wind blows
			}
		}
		nose(tessellator);
		tessellator.draw();
		GLRenderer.popFrame();
	}

	private static void quad(TessellatorGeneral t, double... tp) {
		for (int k = 0; k < 8; k += 2) vertex(t, tp[k], tp[k + 1]);
	}

	/** One point of the ball: its position is its own normal, its map point its angles. */
	private static void vertex(TessellatorGeneral t, double theta, double phi) {
		double x = Math.sin(theta) * Math.sin(phi), y = Math.cos(theta), z = Math.sin(theta) * Math.cos(phi);
		t.setNormal((float) x, (float) y, (float) z);
		t.addVertexWithUV(x * RADIUS, y * RADIUS, z * RADIUS, phi / (Math.PI * 2), theta / Math.PI * VMAX);
	}

	/** The nose, jutting from the front of the ball (the front faces -z, the map's u = 0.5). */
	private static void nose(TessellatorGeneral t) {
		float k = RADIUS / 24.0F;                                       // the map strip is drawn at 16 pixels a block
		float x0 = -5 * k, x1 = 5 * k, y0 = -8 * k, y1 = 6 * k, z0 = -RADIUS - 7 * k, z1 = -RADIUS + k;
		// each face: its four corners and its box-UV rectangle in the strip at (0, 230), laid out 10x14x8
		float[][] f = {
			{x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, 8, 230 + 8, 10, 14, 0, 0, -1},
			{x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 8 + 10, 230 + 8, 8, 14, 1, 0, 0},
			{x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, 0, 230 + 8, 8, 14, -1, 0, 0},
			{x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 8, 230, 10, 8, 0, 1, 0},
			{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 8 + 10, 230, 10, 8, 0, -1, 0}};
		for (float[] q : f) {
			t.setNormal(q[16], q[17], q[18]);
			double u0 = q[12] / 512.0, v0 = q[13] / 256.0, u1 = (q[12] + q[14]) / 512.0, v1 = (q[13] + q[15]) / 256.0;
			t.addVertexWithUV(q[0], q[1], q[2], u0, v0);
			t.addVertexWithUV(q[3], q[4], q[5], u1, v0);
			t.addVertexWithUV(q[6], q[7], q[8], u1, v1);
			t.addVertexWithUV(q[9], q[10], q[11], u0, v1);
			// and the same face from behind, so no winding can hide it
			t.setNormal(-q[16], -q[17], -q[18]);
			t.addVertexWithUV(q[9], q[10], q[11], u0, v1);
			t.addVertexWithUV(q[6], q[7], q[8], u1, v1);
			t.addVertexWithUV(q[3], q[4], q[5], u1, v0);
			t.addVertexWithUV(q[0], q[1], q[2], u0, v0);
		}
	}
}
