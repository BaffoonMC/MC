package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The Brainswell: an acolyte the Sphere has filled until its skull split, a brain twice the width of its head bulging
 * out of the top (tools/brain_acolyte_art.py). It keeps its distance; to attack it clutches its temples while a
 * blister on its brain swells, throbbing faster and faster, until it pops - a spray of brain flung at you, a few
 * clots at once. When it dies its whole brain bursts, splattering anyone close by.
 *
 * Its state rides in the skin variant for the renderer: 0 idle, 1 swelling, 2 just popped (the blister spent).
 */
public class MobBrainswell extends MobCultist {
	public static final int IDLE = 0, SWELL = 1, POPPED = 2;
	private static final int SWELL_TIME = 26, POPPED_TIME = 24;
	private int state, stateTicks, cooldown = 40;
	private final java.util.List<double[]> clots = new java.util.ArrayList<>();   // x y z vx vy vz life
	private boolean burst;

	public MobBrainswell(World world) {
		super(world);
		this.setTextureIdentifier(Villagers.MOD_ID, "cultist");
		this.setSize(0.6F, 2.55F);
		this.setSkinVariant(IDLE);
		this.setHealthRaw(this.getMaxHealth());
	}

	@Override public int rank() { return PRIEST; }                      // as hostile as a High Priest
	@Override public boolean isChanting() { return false; }
	@Override public int getMaxHealth() { return 26; }
	@Override public void setRank(int rank) {}

	public int brainState() { return Math.floorMod(this.getSkinVariant(), 3); }

	private void setState(int s) {
		state = s; stateTicks = 0;
		if (this.getSkinVariant() != s) this.setSkinVariant(s);
	}

	/** It stands its ground while it swells, and while its quarry is at a good range. */
	@Override
	protected boolean isMovementCeased() {
		if (state == SWELL) return true;
		Entity t = this.getTarget();
		if (t != null && t.isAlive()) {
			double d = this.distanceTo(t);
			if (d > 4.0 && d < 11.0 && this.canEntityBeSeen(t)) return true;
		}
		return super.isMovementCeased();
	}

	private double brainY() { return this.bb.minY + 2.25; }

	@Override
	public void tick() {
		super.tick();
		if (this.world.isClientSide) return;
		tickClots();
		if (cooldown > 0) cooldown--;
		stateTicks++;
		Entity t = this.getTarget();
		if (state == POPPED && stateTicks >= POPPED_TIME) setState(IDLE);
		if (state == IDLE) {
			if (cooldown <= 0 && t != null && t.isAlive() && this.canEntityBeSeen(t) && this.distanceTo(t) < 16.0) {
				setState(SWELL);
				this.world.playSoundAtEntity(null, this, "btavillagers:cultist_hurt", 0.9F, 0.6F);
			}
			return;
		}
		if (state == SWELL) {
			if (t != null) this.lookAt(t, 40.0F, 40.0F);
			// it throbs, faster as it fills: a wet squelch on each beat
			int beat = Math.max(3, 9 - stateTicks / 4);
			if (stateTicks % beat == 0) this.world.playSoundAtEntity(null, this, "mob.slime", 0.5F + stateTicks * 0.02F, 0.5F + stateTicks * 0.025F);
			if (this.random.nextInt(3) == 0)
				this.world.spawnParticle("reddust", this.x + (this.random.nextDouble() - 0.5) * 0.8, brainY() + this.random.nextDouble() * 0.4, this.z + (this.random.nextDouble() - 0.5) * 0.8, 0, 0, 0, 0, false);
			if (stateTicks >= SWELL_TIME) {
				if (t != null && t.isAlive()) pop(t);
				cooldown = 50 + this.random.nextInt(40);
				setState(POPPED);
			}
		}
	}

	/** The blister bursts: a handful of clots flung at its quarry, spreading as they go. */
	private void pop(Entity t) {
		double sx = this.x, sy = brainY() + 0.4, sz = this.z;
		double ty = (t.bb.minY + t.bb.maxY) * 0.5;
		for (int i = 0; i < 5; i++) {
			double dx = t.x - sx + (this.random.nextDouble() - 0.5) * 1.6, dz = t.z - sz + (this.random.nextDouble() - 0.5) * 1.6;
			double h = Math.sqrt(dx * dx + dz * dz), speed = 0.7 + this.random.nextDouble() * 0.15;
			double time = Math.max(3.0, h / speed);
			double vy = (ty - sy) / time + 0.025 * time;                      // a shallow arc (it falls 0.05 a tick)
			clots.add(new double[]{sx, sy, sz, dx / time, vy, dz / time, 40});
		}
		splatter(sx, sy, sz, 18);
		this.world.playSoundAtEntity(null, this, "item.pickup", 1.4F, 0.35F);   // the pop
		this.world.playSoundAtEntity(null, this, "mob.slimeattack", 1.2F, 0.7F);
	}

	private void tickClots() {
		for (java.util.Iterator<double[]> it = clots.iterator(); it.hasNext(); ) {
			double[] b = it.next();
			boolean dead = false;
			for (int s = 0; s < 2 && !dead; s++) {
				b[0] += b[3] / 2; b[1] += b[4] / 2; b[2] += b[5] / 2;
				this.world.spawnParticle(s == 0 ? "reddust" : "snowballpoof", b[0], b[1], b[2], 0.0, 0.0, 0.0, 0, false);
				int bx = MathHelper.floor(b[0]), by = MathHelper.floor(b[1]), bz = MathHelper.floor(b[2]);
				if (this.world.isBlockNormalCube(bx, by, bz)) { splatter(b[0], b[1], b[2], 6); dead = true; break; }
				AABBd box = new AABBd(b[0] - 0.4, b[1] - 0.4, b[2] - 0.4, b[0] + 0.4, b[1] + 0.4, b[2] + 0.4);
				for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
					if (!friendOrNothing(e)) {
						e.hurt(this, 2, DamageType.COMBAT);
						splatter(b[0], b[1], b[2], 6);
						dead = true;
						break;
					}
				}
			}
			b[4] -= 0.05;
			if (--b[6] <= 0) dead = true;
			if (dead) it.remove();
		}
	}

	private static boolean friendOrNothing(Entity e) {
		return !(e instanceof net.minecraft.core.entity.Mob) || !e.isAlive() || e instanceof MobCultist || e instanceof MobFilth
			|| e instanceof MobSphere || e instanceof MobBearer || e instanceof MobBearerRider || e instanceof MobHauler
			|| e instanceof MobSackBearer || e instanceof MobThrownHead;
	}

	private void splatter(double x, double y, double z, int n) {
		for (int i = 0; i < n; i++)
			this.world.spawnParticle(i % 3 == 0 ? "snowballpoof" : "reddust", x + (this.random.nextDouble() - 0.5) * 0.9,
				y + (this.random.nextDouble() - 0.5) * 0.9, z + (this.random.nextDouble() - 0.5) * 0.9, 0.0, 0.0, 0.0, 0, false);
	}

	/** Killed, its brain bursts: everything close by is splattered and knocked back. */
	@Override
	public void onDeath(Entity attacker) {
		if (!this.world.isClientSide && !burst) {
			burst = true;
			double y = brainY();
			splatter(this.x, y, this.z, 40);
			AABBd box = new AABBd(this.x - 2.5, this.y - 1, this.z - 2.5, this.x + 2.5, this.y + 3, this.z + 2.5);
			for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
				if (friendOrNothing(e)) continue;
				e.hurt(this, 4, DamageType.COMBAT);
				double dx = e.x - this.x, dz = e.z - this.z, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
				e.xd += dx / d * 0.6; e.zd += dz / d * 0.6; e.yd += 0.3;
			}
			this.world.playSoundAtEntity(null, this, "item.pickup", 2.0F, 0.25F);
			this.world.playSoundAtEntity(null, this, "random.explode", 0.6F, 1.7F);
			this.world.playSoundAtEntity(null, this, "mob.slime", 1.5F, 0.5F);
		}
		super.onDeath(attacker);
	}
}
