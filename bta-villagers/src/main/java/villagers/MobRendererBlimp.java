package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.client.render.TextureManager;
import net.minecraft.client.render.texture.Texture;
import net.minecraft.client.render.texture.TextureBuffered;
import org.joml.primitives.AABBd;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import org.joml.primitives.AABBdc;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The cult's blimp (tools/blimp_art.py): the propeller turning at the stern - faster with speed, backwards to brake -
 * the balloon leaning into its turns and the gondola swinging under it like a weight on a string, the gondola swaying a little under the
 * balloon, the wheel turning under the pilot's hands, his head turning to look down over the side; the jumper on the
 * back bench, getting up to stand over the trapdoor when it's his turn, and gone while he's down on the rope. Sinking, it lists and the propeller labours.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBlimp extends MobRenderer<MobBlimp> {
	private static final String[] PILOT = {"pilot", "pilotHead", "pilotRArm", "pilotLArm", "pilotRLeg", "pilotLLeg"};
	private static final String[] JUMPER = {"jumper", "jumperHead", "jumperRArm", "jumperLArm", "jumperRLeg", "jumperLLeg"};

	public MobRendererBlimp() {
		super(2.0F);
		this.setModel("main", "geometry.btavillagers.blimp", 0.0D);
	}

	@Override
	protected void preRenderTransform(MobBlimp mob, double x, double y, double z, float yaw, float partialTick) {
		super.preRenderTransform(mob, x, y, z, yaw, partialTick);
		float c = mob.crashO + (mob.crash - mob.crashO) * partialTick;
		if (c > 0.0F) {                                                            // falling nose down, over on its side
			float k = c * c * (3.0F - 2.0F * c);
			GLRenderer.modelM4f().translate(0.0F, 40.0F, 0.0F).rotateX(-0.45F * k).rotateZ(0.3F * k).translate(0.0F, -40.0F, 0.0F);
		}
	}

	@Override
	public void loadEntityTexture(MobBlimp mob) {
		if (mob.owned()) {
			Texture t = woolWithChest();
			if (t != null && t.bind()) return;
		}
		this.renderDispatcher.textureManager.loadTexture(mob.owned() ? "/assets/btavillagers/textures/entity/blimp_wool.png" : "/assets/btavillagers/textures/entity/blimp.png").bind();
	}

	// ---------------------------------------------------------------- the chest, in the game's own chest textures
	private static final String CHEST_DIR = "/assets/minecraft/textures/block/chest/planks/";
	/** Where its faces go on the sheet (tools/blimp_art.py CHEST_UV): the body's box, then the lid's. */
	private static final int BODY_U = 0, BODY_V = 512, LID_U = 0, LID_V = 544;
	private static TextureBuffered woolChest;
	private static boolean woolChestTried;

	/**
	 * Your blimp's sheet with the chest at the back painted in the game's own chest textures (its top, side and
	 * front, read through the texture packs, so it's the chest you see everywhere else), made once. The game's
	 * pixels never leave the game: they're read from it here, at run time. If they can't be had, the sheet's own
	 * stand-in chest is drawn instead.
	 */
	private Texture woolWithChest() {
		if (woolChestTried) return woolChest;
		woolChestTried = true;
		try {
			TextureManager tm = this.renderDispatcher.textureManager;
			BufferedImage out = withChest(tm::getImage);
			if (out == null) return null;
			TextureBuffered t = tm.loadBufferedTexture(out);
			t.init();
			woolChest = t;
		} catch (Throwable e) {
			woolChest = null;
		}
		return woolChest;
	}

	/** The wool sheet with the chest's faces painted in from the game's chest textures, or null if any can't be read. */
	static BufferedImage withChest(java.util.function.Function<String, BufferedImage> get) {
		BufferedImage base = get.apply("/assets/btavillagers/textures/entity/blimp_wool.png");
		BufferedImage top = face(get.apply(CHEST_DIR + "top.png")), side = face(get.apply(CHEST_DIR + "side.png")),
			front = face(get.apply(CHEST_DIR + "front.png"));
		if (base == null || top == null || side == null || front == null) return null;
		BufferedImage inside = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);   // looking in: its rim, dark within
		Graphics2D gi = inside.createGraphics(); gi.drawImage(top, 0, 0, null); gi.dispose();
		for (int y = 1; y < 15; y++) for (int x = 1; x < 15; x++) inside.setRGB(x, y, 0xFF16100A);
		BufferedImage out = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.drawImage(base, 0, 0, null);
		box(g, BODY_U, BODY_V, 9, 7, inside, top, side, front);          // the body: the lower nine rows of the sides
		box(g, LID_U, LID_V, 7, 0, top, top, side, front);                // the lid: the top seven (the seam, and the latch whole)
		g.dispose();
		return out;
	}

	/** A face at 16 x 16 (a texture pack's may be finer). */
	private static BufferedImage face(BufferedImage im) {
		if (im == null) return null;
		BufferedImage f = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = f.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		g.drawImage(im, 0, 0, 16, 16, null); g.dispose();
		return f;
	}

	/** One 16-wide box's faces, as box UV lays them out: top and bottom, then east, north (its front), west, south. */
	private static void box(Graphics2D g, int u, int v, int h, int row0, BufferedImage up, BufferedImage down, BufferedImage side, BufferedImage front) {
		g.setComposite(AlphaComposite.Src);
		g.drawImage(up, u + 16, v, null);
		g.drawImage(down, u + 32, v, null);
		BufferedImage[] round = {side, front, side, side};
		for (int k = 0; k < 4; k++) g.drawImage(round[k].getSubimage(0, row0, 16, h), u + 16 * k, v + 16, null);
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobBlimp mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		float t = mob.tickCount + partialTick;
		boolean sink = mob.sinking();
		BoneTransform prop = model.getTransform("propeller"), gondola = model.getTransform("gondola"), balloon = model.getTransform("balloon");
		BoneTransform head = model.getTransform("pilotHead"), helm = model.getTransform("helm");
		float bank = mob.bankO + (mob.bank - mob.bankO) * partialTick, swing = mob.swingO + (mob.swing - mob.swingO) * partialTick;
		if (prop != null) prop.rotZ = mob.propO + (mob.prop - mob.propO) * partialTick;      // faster the faster it goes; backwards to brake
		// the balloon leans into a turn; the gondola, hung from it by its ropes (a child of the balloon, pivoting where the
		// ropes go up into it, so they never come away), swings out further, and swings back as it speeds up and forward
		// as it slows, like a weight on a string; when the balloon lists as it sinks the gondola still hangs near plumb
		if (gondola != null) {
			gondola.rotZ = bank * 0.9F + MathHelper.sin(t * 0.035F) * 0.035F - (sink ? 0.13F : 0.0F);
			gondola.rotX = -swing * 1.3F + MathHelper.sin(t * 0.027F + 1.0F) * 0.02F;
		}
		if (balloon != null) {
			balloon.rotZ = bank * 0.6F + (sink ? 0.18F : 0.0F) + MathHelper.sin(t * 0.02F) * 0.015F;
			balloon.rotX = swing * 0.3F;
		}
		// the tail: the rudder turns with the steering, its trailing edge to the inside of the turn (the way the balloon
		// leans); the elevators lift as it climbs and dip as it comes down
		BoneTransform rudder = model.getTransform("rudder");
		if (rudder != null) rudder.rotY = -bank * 1.6F + MathHelper.sin(t * 0.05F) * 0.03F;
		float climb = mob.climbO + (mob.climb - mob.climbO) * partialTick;
		for (String n : new String[] {"elevatorR", "elevatorL"}) {
			BoneTransform e = model.getTransform(n);
			if (e != null) e.rotX = -climb * 1.2F;
		}
		// shot down: the balloon folds in on itself and lolls over, the gondola swinging up the other way under it
		float c = mob.crashO + (mob.crash - mob.crashO) * partialTick;
		if (c > 0.0F) {
			float k = c * c * (3.0F - 2.0F * c), sq = 1.0F - 0.5F * k, wide = 1.0F + 0.25F * k;
			if (balloon != null) {
				balloon.scaleY = sq; balloon.scaleX = wide; balloon.scaleZ = 1.0F - 0.12F * k;
				balloon.rotZ += 0.55F * k + MathHelper.sin(t * 0.4F) * 0.06F * k;      // flapping as it goes
			}
			if (gondola != null) {                                                 // (undo the fold on the gondola)
				gondola.scaleY = 1.0F / sq; gondola.scaleX = 1.0F / wide; gondola.scaleZ = 1.0F / (1.0F - 0.12F * k);
				gondola.rotZ -= 0.9F * k; gondola.rotX += 0.25F * k;
			}
		}
		if (head != null) { head.rotY = MathHelper.sin(t * 0.013F) * 0.6F; head.rotX = 0.35F; }   // peering down over the side
		BoneTransform hatch = model.getTransform("hatch");
		if (hatch != null) {                                                                  // the trapdoor, swung down on its hinge
			float h = mob.hatchO + (mob.hatch - mob.hatchO) * partialTick;
			hatch.rotZ = -1.45F * h * h * (3.0F - 2.0F * h);
		}
		// the jumper: sat on the back bench with his rope, glancing about; up and stood over the hatch when it's his turn
		boolean here = mob.jumper() != MobBlimp.GONE;
		for (String n : JUMPER) { BoneTransform b = model.getTransform(n); if (b != null) b.visible = here; }
		BoneTransform jb = model.getTransform("jumper");
		if (jb != null && here) {
			float u = mob.upO + (mob.up - mob.upO) * partialTick; u = u * u * (3.0F - 2.0F * u);
			jb.scaleX = jb.scaleY = jb.scaleZ = 0.9375;                                      // the acolytes' size, as the bungee he becomes
			jb.posY = -6.0 * (1.0F - u); jb.posZ = 10.5 * (1.0F - u);
			BoneTransform rl = model.getTransform("jumperRLeg"), ll = model.getTransform("jumperLLeg");
			BoneTransform ra = model.getTransform("jumperRArm"), la = model.getTransform("jumperLArm"), jh = model.getTransform("jumperHead");
			if (rl != null) rl.rotX = -1.5F * (1.0F - u);
			if (ll != null) ll.rotX = -1.5F * (1.0F - u);
			if (ra != null) { ra.rotX = -0.65F * (1.0F - u) - 0.15F * u; ra.rotZ = 0.1F * (1.0F - u); }
			if (la != null) { la.rotX = -0.65F * (1.0F - u) - 0.15F * u; la.rotZ = -0.1F * (1.0F - u); }
			if (jh != null) { jh.rotY = MathHelper.sin(t * 0.017F + 2.0F) * 0.7F * (1.0F - u); jh.rotX = 0.15F + 0.5F * u; }
		}
		if (helm != null) helm.rotZ = MathHelper.sin(t * 0.021F) * 0.5F;                         // a hand on the wheel, steering
		// yours, with a chest put in: the chest where the bench was, its lid up while you're looking in
		boolean chest = mob.owned() && mob.hasChest();
		BoneTransform bench = model.getTransform("bench"), cb = model.getTransform("chest"), cl = model.getTransform("chestLid");
		if (bench != null) bench.visible = !chest;
		if (cb != null) cb.visible = chest;
		if (cl != null) {
			cl.visible = chest;
			float l = mob.lidO + (mob.lid - mob.lidO) * partialTick;
			cl.rotX = -1.15F * l * l * (3.0F - 2.0F * l);
		}
		if (mob.owned()) {                                                                        // yours: you're at the wheel
			BoneTransform root = model.getTransform("root");
			if (root != null) root.posY = 2.0;                                                    // its keel on the ground, not in it
			for (String n : PILOT) { BoneTransform b = model.getTransform(n); if (b != null) b.visible = false; }
			if (helm != null) helm.rotZ = -bank * 3.0F;                                          // turned the way you steer
			// and the gondola held level under the balloon (they hang from the same point: undo the balloon's lean on
			// it), so the seat you're in never swings away from you; the balloon still leans into the turns
			if (gondola != null && balloon != null && c <= 0.0F) { gondola.rotZ = -balloon.rotZ; gondola.rotX = -balloon.rotX; }
		}
		return model;
	}

	@Override
	public AABBdc entityViewBox(MobBlimp mob) {
		return new AABBd(mob.x - 5.0, mob.y - 1.5, mob.z - 5.0, mob.x + 5.0, mob.y + 6.5, mob.z + 5.0);
	}
}
