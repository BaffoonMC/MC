package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/** Filth is drawn the way the Sphere is - a real ball in the god's own waking face - only fist-sized, and it scuttles. */
@Environment(EnvType.CLIENT)
public class MobRendererFilth extends MobRenderer<MobFilth> {
	private static final String TEX = "/assets/btavillagers/textures/entity/sphere/1.png";
	private static final double VMAX = 228.0 / 256.0;
	private static final float RADIUS = 0.34F;

	public MobRendererFilth() {
		super(0.3F);
		this.setModel("main", "geometry.btavillagers.sphere", 0.0D);
	}

	@Override
	public void loadEntityTexture(MobFilth mob) {
		this.renderDispatcher.textureManager.loadTexture(TEX).bind();
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobFilth mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		return model;
	}

	@Override
	protected void renderAdditional(TessellatorGeneral t, MobFilth mob, float partialTick) {
		super.renderAdditional(t, mob, partialTick);
		this.bindTexture(TEX);
		float time = mob.tickCount + partialTick + mob.id * 3.7F;
		float squash = 0.12F * MathHelper.sin(time * 0.55F);             // it moves by clenching
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().scale(16.0F, 16.0F, 16.0F);                // model units -> block units
		GLRenderer.modelM4f().translate(0.0F, RADIUS * (1.0F - squash), 0.0F).scale(1.0F + squash * 0.6F, 1.0F - squash, 1.0F + squash * 0.6F);
		t.startDrawingQuads();
		int rings = 9, segs = 14;
		for (int i = 0; i < rings; i++) {
			double t0 = Math.PI * i / rings, t1 = Math.PI * (i + 1) / rings;
			for (int j = 0; j < segs; j++) {
				double p0 = Math.PI * 2 * j / segs, p1 = Math.PI * 2 * (j + 1) / segs;
				vert(t, t0, p0); vert(t, t0, p1); vert(t, t1, p1); vert(t, t1, p0);
				vert(t, t1, p0); vert(t, t1, p1); vert(t, t0, p1); vert(t, t0, p0);
			}
		}
		t.draw();
		GLRenderer.popFrame();
	}

	private static void vert(TessellatorGeneral t, double theta, double phi) {
		double x = Math.sin(theta) * Math.sin(phi), y = Math.cos(theta), z = Math.sin(theta) * Math.cos(phi);
		t.setNormal((float) x, (float) y, (float) z);
		t.addVertexWithUV(x * RADIUS, y * RADIUS, z * RADIUS, phi / (Math.PI * 2), VMAX * (theta / Math.PI));
	}
}
