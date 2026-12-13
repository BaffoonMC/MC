package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobCow;
import net.minecraft.core.entity.animal.MobPig;
import net.minecraft.core.entity.animal.MobSheep;

/**
 * A body is drawn as the mob it was: a stand-in of the same kind, wearing the same skin, held in the
 * final frame of the game's own death fall, and handed to that mob's ordinary renderer. So whatever the
 * dying animal looked like as it hit the ground is exactly what stays there - any mob model, any
 * texture pack - only without the red.
 */
@Environment(EnvType.CLIENT)
public class RendererCorpse extends EntityRenderer<MobCorpse> {
	private final java.util.Map<MobCorpse, Object[]> standIns = new java.util.WeakHashMap<>();

	public RendererCorpse() {
		super(0.0F);
	}

	private Mob standIn(MobCorpse c) {
		int key = c.getSkinVariant() | (c.fleeceColor() << 8) | (c.look() << 12);
		Object[] have = standIns.get(c);
		if (have != null && (Integer) have[1] == key) return (Mob) have[0];
		Mob m;
		switch (c.kind()) {
			case 1: m = new MobCow(c.world); break;
			case 2: m = new MobPig(c.world); break;
			case 3:
				MobSheep s = new MobSheep(c.world);
				s.setFleeceColor(net.minecraft.core.util.helper.DyeColor.colorFromBlockMeta(c.fleeceColor()));
				s.setSheared(!c.woolly());
				m = s;
				break;
			default:
				switch (c.sort()) {
					case 1: MobCultist cu = new MobCultist(c.world); cu.setRank(c.look()); m = cu; break;
					case 2: m = new MobBloodPriest(c.world); break;
					case 3: m = new MobDefendor(c.world); break;
					case 4: MobVillager dv = new MobVillager(c.world); dv.setSkinVariant(c.look() & 7); dv.deadSkin = c.look(); m = dv; break;
					default: m = new MobVillager(c.world); m.setSkinVariant(c.look());
				}
		}
		Corpses.markStandIn(m);
		standIns.put(c, new Object[]{m, key});
		return m;
	}

	@Override
	public void render(TessellatorGeneral t, MobCorpse c, double x, double y, double z, float yaw, float partialTick) {
		Mob m;
		try {
			m = standIn(c);
		} catch (Throwable e) {
			return;
		}
		float a = c.yRot;
		double[] f = Corpses.fallen(c.kind(), a);                       // the body's middle, measured from its feet
		m.setPos(c.x - f[0], c.y, c.z - f[1]);                           // (for its lighting)
		m.yRot = m.yRotO = m.yBodyRot = m.yBodyRotO = a;
		m.xRot = m.xRotO = 0.0F;
		m.deathTime = 20;                                                // fully fallen
		m.hurtTime = 0;
		m.tickCount = 0;
		m.walkAnimSpeed = m.walkAnimSpeedO = 0.0F;
		EntityRendererDispatcher.instance.renderEntityWithPosYaw(t, m, x - f[0], y, z - f[1], a, 1.0F);
	}
}
