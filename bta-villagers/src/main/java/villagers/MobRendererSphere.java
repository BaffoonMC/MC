package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * Draws the Sphere as an actual sphere: a smooth ball of rings and segments tessellated right here, wrapped in
 * the equirectangular flesh map (every eye bruised shut in skin 0; open, bloodshot and glaring in skin 1, the maw
 * agape), with the villager nose a box on its front, part of the same mesh so the face never drifts from the
 * skin. It turns slowly, and breathes - the pulse runs through all three axes slightly out of step, so the flesh
 * heaves rather than throbs. While the ritual runs it is drawn small and swells with the chant; the moment it
 * wakes, five eye-orbs bud off and circle it and five veined tendrils unfurl and sway beneath it, each drawn from
 * its own little map below the main one. The geo model holds one cube hidden inside the ball, because the engine
 * insists on a model; everything you see comes from here.
 */
@Environment(EnvType.CLIENT)
public class MobRendererSphere extends MobRenderer<MobSphere> {
	private static final String TEX = "/assets/btavillagers/textures/entity/sphere/";
	private static final int RINGS = 18, SEGS = 30;
	/** The sphere's map fills 228 of the texture's 256 rows; below it lie the nose, orb and tendril strips. */
	private static final double VMAX = 228.0 / 256.0;
	private static final float RADIUS = 1.9F;
	private static final int ORBS = 5, TENDRILS = 5, SEGMENTS = 6, GLOBS = 7;

	public MobRendererSphere() {
		super(1.2F);
		this.setModel("main", "geometry.btavillagers.sphere", 0.0D);
	}

	/** Which face it wears this instant: sealed through the ritual; awake it works its jaw, and now and then it blinks. */
	private static int face(MobSphere mob) {
		if (mob.isRitual()) return 0;
		if (mob.tickCount % 110 < 5) return 3;                                  // the blink
		return MathHelper.sin(mob.tickCount * 0.045F) > 0.45F ? 2 : 1;          // the jaw, slowly working
	}

	@Override
	public void loadEntityTexture(MobSphere mob) {
		this.renderDispatcher.textureManager.loadTexture(TEX + face(mob) + ".png").bind();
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
		this.bindTexture(TEX + face(mob) + ".png");
		float t = mob.tickCount + partialTick;
		boolean ritual = mob.isRitual();
		float grow = ritual ? 0.08F + 0.92F * mob.growth() : 1.0F;
		float beat = ritual ? 0.045F : 0.05F;
		float ss = ritual ? MathHelper.sin(t * 0.08F) : 0.0F;
		float slam = 0.10F * ss * ss * ss * ss * ss * ss;                        // a slow deep swell-and-slam as it feeds
		// preRenderTransform leaves the frame in model units (1/16 block); return to block units once, here
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().scale(16.0F, 16.0F, 16.0F);
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().translate(0.0F, RADIUS, 0.0F)
			.rotateY(ritual ? t * 0.012F : 0.0F)                                 // awake it turns itself, to face you
			.scale(grow * (1.0F + slam + beat * MathHelper.sin(t * 0.18F)),
				grow * (1.0F + slam + beat * MathHelper.sin(t * 0.18F + 1.1F)),  // it breathes, not just throbs
				grow * (1.0F + slam + beat * MathHelper.sin(t * 0.18F + 2.3F)));
		tessellator.startDrawingQuads();
		ball(tessellator, RINGS, SEGS, RADIUS, 0.0, 0.0, 1.0, VMAX);
		nose(tessellator);
		tessellator.draw();
		GLRenderer.popFrame();
		if (ritual) {
			// the fusion: clots of flesh stream in from all sides, stretched along their flight,
			// each with a smaller clot trailing it, spiralling down onto the half-made god
			for (int k = 0; k < GLOBS; k++) {
				for (int trail = 0; trail < 2; trail++) {
					float p = MobSphere.globPhase(k, t - trail * 7.0F);
					if (trail == 1 && p > 0.93F) continue;                       // the tail never runs ahead of its clot
					float ease = p * p * (3.0F - 2.0F * p);
					float dist = 5.4F * (1.0F - ease) + RADIUS * 0.55F * grow;
					float ang = k * 2.39996F + p * 6.0F;
					float gy = 0.45F + (RADIUS - 0.45F) * ease + MathHelper.sin(p * 9.0F + k) * 0.35F * (1.0F - ease);
					float size = (0.26F + 0.09F * (k % 3)) * (1.0F - 0.55F * ease) * (trail == 0 ? 1.0F : 0.55F);
					GLRenderer.pushFrame();
					GLRenderer.modelM4f().translate(MathHelper.cos(ang) * dist, gy, MathHelper.sin(ang) * dist)
						.rotateY(-ang).scale(1.35F, 0.8F, 0.8F);                 // drawn out toward the thing pulling it
					tessellator.startDrawingQuads();
					ball(tessellator, 6, 8, size, 200 / 512.0, 230 / 256.0, 264 / 512.0, 246 / 256.0);
					tessellator.draw();
					GLRenderer.popFrame();
				}
			}
			if (grow > 0.55F) {
				// its limbs come before its waking: half-formed tendrils thrash under the swelling ball
				float formed = (grow - 0.55F) / 0.45F;
				int segs = 1 + (int) (formed * (SEGMENTS - 1));
				for (int k = 0; k < 3; k++) {
					float root = k * 2.0944F + 1.0F;
					float rx = MathHelper.cos(root) * RADIUS * 0.45F * grow, rz = MathHelper.sin(root) * RADIUS * 0.45F * grow;
					for (int sgm = 0; sgm < segs; sgm++) {
						float sway = (sgm + 1) * 0.22F * MathHelper.sin(t * 0.16F + k * 2.1F + sgm * 0.7F);     // frantic, unfinished
						float swayZ = (sgm + 1) * 0.18F * MathHelper.sin(t * 0.13F + k * 1.7F + sgm * 0.6F + 1.3F);
						GLRenderer.pushFrame();
						GLRenderer.modelM4f().translate(rx + sway, RADIUS - RADIUS * grow * 0.5F - sgm * 0.30F, rz + swayZ);
						tessellator.startDrawingQuads();
						ball(tessellator, 6, 8, (0.34 - sgm * 0.05) * formed + 0.06, 200 / 512.0, 230 / 256.0, 264 / 512.0, 246 / 256.0);
						tessellator.draw();
						GLRenderer.popFrame();
					}
				}
			}
		}
		if (!ritual) {
			// the god's court: eye-orbs circling it, tendrils trailing and swaying under it
			for (int k = 0; k < ORBS; k++) {
				float ang = t * (0.028F + 0.007F * k) + k * ((float) Math.PI * 2 / ORBS);
				float orad = 2.9F + 0.14F * k;
				float ox = MathHelper.cos(ang) * orad, oz = MathHelper.sin(ang) * orad;
				float oy = RADIUS + MathHelper.sin(ang) * (0.35F + 0.3F * (k % 3))       // each on its own tilted ring
					+ MathHelper.sin(t * 0.05F + k * 1.7F) * 0.25F;
				GLRenderer.pushFrame();
				GLRenderer.modelM4f().translate(ox, oy, oz).rotateY(-ang + (float) Math.PI / 2);   // its eye swept outward
				tessellator.startDrawingQuads();
				ball(tessellator, 8, 10, 0.42, 64 / 512.0, 230 / 256.0, 192 / 512.0, 254 / 256.0);
				tessellator.draw();
				GLRenderer.popFrame();
			}
			for (int k = 0; k < TENDRILS; k++) {
				float root = k * ((float) Math.PI * 2 / TENDRILS) + 0.5F;
				float rx = MathHelper.cos(root) * RADIUS * 0.45F, rz = MathHelper.sin(root) * RADIUS * 0.45F;
				for (int sgm = 0; sgm < SEGMENTS; sgm++) {
					float curl = sgm * sgm * 0.014F * MathHelper.sin(t * 0.09F + k * 1.26F + 2.0F);   // the tips curl and uncurl
					float sway = (sgm + 1) * 0.16F * MathHelper.sin(t * 0.07F + k * 1.26F + sgm * 0.55F) + curl;
					float swayZ = (sgm + 1) * 0.13F * MathHelper.sin(t * 0.055F + k * 1.9F + sgm * 0.5F + 1.3F) + curl * 0.7F;
					GLRenderer.pushFrame();
					GLRenderer.modelM4f().translate(rx + sway, RADIUS * 0.35F - sgm * 0.32F, rz + swayZ);
					tessellator.startDrawingQuads();
					ball(tessellator, 6, 8, 0.40 - sgm * 0.052, 200 / 512.0, 230 / 256.0, 264 / 512.0, 246 / 256.0);
					tessellator.draw();
					GLRenderer.popFrame();
				}
			}
		}
		GLRenderer.popFrame();                                           // the block-units frame
	}

	/** A ball of rings and segments, every quad both windings, its map drawn from the given window. */
	private static void ball(TessellatorGeneral t, int rings, int segs, double radius, double u0, double v0, double u1, double v1) {
		for (int i = 0; i < rings; i++) {
			double t0 = Math.PI * i / rings, t1 = Math.PI * (i + 1) / rings;
			for (int j = 0; j < segs; j++) {
				double p0 = Math.PI * 2 * j / segs, p1 = Math.PI * 2 * (j + 1) / segs;
				quad(t, radius, u0, v0, u1, v1, t0, p0, t0, p1, t1, p1, t1, p0);
				quad(t, radius, u0, v0, u1, v1, t1, p0, t1, p1, t0, p1, t0, p0);
			}
		}
	}

	private static void quad(TessellatorGeneral t, double radius, double u0, double v0, double u1, double v1, double... tp) {
		for (int k = 0; k < 8; k += 2) {
			double theta = tp[k], phi = tp[k + 1];
			double x = Math.sin(theta) * Math.sin(phi), y = Math.cos(theta), z = Math.sin(theta) * Math.cos(phi);
			t.setNormal((float) x, (float) y, (float) z);
			t.addVertexWithUV(x * radius, y * radius, z * radius,
				u0 + (u1 - u0) * (phi / (Math.PI * 2)), v0 + (v1 - v0) * (theta / Math.PI));
		}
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
