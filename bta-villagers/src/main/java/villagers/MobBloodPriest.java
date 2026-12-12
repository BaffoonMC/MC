package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The Blood Priest: a cultist who left the ring. He walks alone, robes soaked through, and fights
 * with his bare hands at a distance - he does not come to you, he brings you to him.
 *
 *  - BOLT: flings a clot of blood from his right hand. Often.
 *  - HOOK: casts a barbed line from his left; if it lands it drags you across the ground to his feet,
 *    and he opens you up when you arrive.
 *  - FILTH: raises both arms and calls up Filth - small crawling pieces of the Sphere - to keep you busy.
 *
 * What he is doing is carried in his skin variant (0 idle, 1 bolt, 2 hook, 3 summon) so the pose shows
 * on every client. The bolts and the line themselves are drawn in particles from where he ticks.
 */
public class MobBloodPriest extends MobCultist {
	public static final int IDLE = 0, BOLT = 1, HOOK = 2, SUMMON = 3;
	private static final int BOLT_WIND = 12, HOOK_WIND = 16, SUMMON_WIND = 34;

	private int cast, castTicks;
	private int boltCd = 40, hookCd = 80, summonCd = 60;
	private final java.util.List<double[]> bolts = new java.util.ArrayList<>();   // x y z vx vy vz life

	/** 0 none, 1 flying out, 2 latched and hauling, 3 coming back empty. */
	private int hookPhase, hookTicks;
	private double hx, hy, hz, hvx, hvy, hvz;
	private Entity hooked;

	public MobBloodPriest(World world) {
		super(world);
		this.setTextureIdentifier(Villagers.MOD_ID, "cultist");
		this.setSkinVariant(IDLE);
		this.setHealthRaw(this.getMaxHealth());
	}

	@Override public int rank() { return PRIEST; }
	@Override public boolean isChanting() { return false; }             // he serves no ring
	@Override public int getMaxHealth() { return 60; }
	@Override public int getMaxSpawnedInChunk() { return 1; }           // always alone
	@Override public void setRank(int rank) {}

	/** What his hands are doing, for the renderer. */
	public int casting() { return Math.floorMod(this.getSkinVariant(), 4); }
	public boolean hookOut() { return hookPhase != 0; }

	private static double midY(Entity e) { return (e.bb.minY + e.bb.maxY) * 0.5; }

	private double handX(boolean right) { double a = Math.toRadians(this.yRot + (right ? 90 : -90)); return this.x - Math.sin(a) * 0.4 - Math.sin(Math.toRadians(this.yRot)) * 0.5; }
	private double handZ(boolean right) { double a = Math.toRadians(this.yRot + (right ? 90 : -90)); return this.z + Math.cos(a) * 0.4 + Math.cos(Math.toRadians(this.yRot)) * 0.5; }
	private double handY() { return this.bb.minY + 1.35; }

	private void setCast(int c) {
		cast = c; castTicks = 0;
		if (this.getSkinVariant() != c) this.setSkinVariant(c);
	}

	/** He holds his ground to work: no walking while his hands are busy, or while his quarry is at a good range. */
	@Override
	protected boolean isMovementCeased() {
		if (cast != IDLE || hookPhase != 0) return true;
		Entity t = this.getTarget();
		if (t != null && t.isAlive()) {
			double d = this.distanceTo(t);
			if (d > 5.0 && d < 13.0 && this.canEntityBeSeen(t)) return true;
		}
		return super.isMovementCeased();
	}

	@Override
	public void tick() {
		super.tick();
		if (this.world.isClientSide) return;
		if (boltCd > 0) boltCd--;
		if (hookCd > 0) hookCd--;
		if (summonCd > 0) summonCd--;
		tickBolts();
		tickHook();
		Entity t = this.getTarget();
		if (!this.isAlive()) return;
		if (t == null || !t.isAlive()) { if (cast != IDLE) setCast(IDLE); return; }
		this.lookAt(t, 40.0F, 40.0F);
		double d = this.distanceTo(t);
		boolean sees = this.canEntityBeSeen(t);
		if (cast == IDLE && hookPhase == 0 && sees && d < 20.0) {
			if (summonCd <= 0 && filthNear() < 3) setCast(SUMMON);
			else if (hookCd <= 0 && d > 5.0 && d < 17.0) setCast(HOOK);
			else if (boltCd <= 0 && d > 2.5) setCast(BOLT);
		}
		if (cast == IDLE) return;
		castTicks++;
		// something gathering in his hands while he winds up
		boolean right = cast == BOLT;
		for (int i = 0; i < (cast == SUMMON ? 2 : 1); i++)
			this.world.spawnParticle("reddust", handX(right || i == 1) + (this.random.nextDouble() - 0.5) * 0.3,
				handY() + (cast == SUMMON ? 1.0 : 0.0) + (this.random.nextDouble() - 0.5) * 0.3,
				handZ(right || i == 1) + (this.random.nextDouble() - 0.5) * 0.3, 0.0, 0.0, 0.0, 0, false);
		if (cast == BOLT && castTicks >= BOLT_WIND) {
			throwBolt(t);
			boltCd = 28 + this.random.nextInt(18);
			setCast(IDLE);
		} else if (cast == HOOK && castTicks >= HOOK_WIND) {
			throwHook(t);
			hookCd = 150 + this.random.nextInt(60);
			setCast(IDLE);
		} else if (cast == SUMMON && castTicks >= SUMMON_WIND) {
			callFilth();
			summonCd = 320 + this.random.nextInt(120);
			setCast(IDLE);
		}
	}

	// ---- the bolt ----

	private void throwBolt(Entity t) {
		double sx = handX(true), sy = handY(), sz = handZ(true);
		double dist = this.distanceTo(t);
		double lead = dist / 0.95;                                       // aim where it is going, a little
		double tx = t.x + t.xd * lead * 0.6, ty = midY(t) + 0.1, tz = t.z + t.zd * lead * 0.6;
		double dx = tx - sx, dy = ty - sy, dz = tz - sz;
		double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (l < 0.01) return;
		bolts.add(new double[]{sx, sy, sz, dx / l * 0.95, dy / l * 0.95, dz / l * 0.95, 40});
		this.world.playSoundAtEntity(null, this, "mob.slimeattack", 1.0F, 1.5F);
	}

	private void tickBolts() {
		for (java.util.Iterator<double[]> it = bolts.iterator(); it.hasNext(); ) {
			double[] b = it.next();
			boolean dead = false;
			for (int s = 0; s < 3 && !dead; s++) {
				b[0] += b[3] / 3; b[1] += b[4] / 3; b[2] += b[5] / 3;
				this.world.spawnParticle("reddust", b[0], b[1], b[2], 0.0, 0.0, 0.0, 0, false);
				if (s == 0) this.world.spawnParticle("reddust", b[0] + (this.random.nextDouble() - 0.5) * 0.25, b[1] + (this.random.nextDouble() - 0.5) * 0.25, b[2] + (this.random.nextDouble() - 0.5) * 0.25, 0.0, 0.0, 0.0, 0, false);
				int bx = MathHelper.floor(b[0]), by = MathHelper.floor(b[1]), bz = MathHelper.floor(b[2]);
				if (this.world.isBlockNormalCube(bx, by, bz)) { splash(b[0], b[1], b[2]); dead = true; break; }
				AABBd box = new AABBd(b[0] - 0.45, b[1] - 0.45, b[2] - 0.45, b[0] + 0.45, b[1] + 0.45, b[2] + 0.45);
				for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
					if (e instanceof MobCultist || e instanceof MobFilth || e instanceof MobSphere || !e.isAlive()) continue;
					if (!(e instanceof net.minecraft.core.entity.Mob)) continue;
					e.hurt(this, 4, DamageType.COMBAT);
					splash(b[0], b[1], b[2]);
					dead = true;
					break;
				}
			}
			if (--b[6] <= 0) dead = true;
			if (dead) it.remove();
		}
	}

	private void splash(double x, double y, double z) {
		for (int i = 0; i < 10; i++)
			this.world.spawnParticle("reddust", x + (this.random.nextDouble() - 0.5) * 0.9, y + (this.random.nextDouble() - 0.5) * 0.9, z + (this.random.nextDouble() - 0.5) * 0.9, 0.0, 0.0, 0.0, 0, false);
		this.world.playSoundAtEntity(null, this, "mob.slimeattack", 0.6F, 0.8F);
	}

	// ---- the hook ----

	private void throwHook(Entity t) {
		hx = handX(false); hy = handY(); hz = handZ(false);
		double dx = t.x - hx, dy = midY(t) - hy, dz = t.z - hz;
		double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (l < 0.01) return;
		hvx = dx / l * 1.5; hvy = dy / l * 1.5; hvz = dz / l * 1.5;
		hookPhase = 1; hookTicks = 0; hooked = null;
		this.world.playSoundAtEntity(null, this, "random.bow", 1.0F, 0.6F);
	}

	private void drawLine() {
		double sx = handX(false), sy = handY(), sz = handZ(false);
		double dx = hx - sx, dy = hy - sy, dz = hz - sz;
		double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
		int n = (int) Math.min(48, l / 0.45);
		for (int i = 0; i <= n; i++) {
			double f = n == 0 ? 1 : i / (double) n;
			double sag = Math.sin(f * Math.PI) * Math.min(0.6, l * 0.03);   // the line hangs a little
			this.world.spawnParticle("reddust", sx + dx * f, sy + dy * f - sag, sz + dz * f, 0.0, 0.0, 0.0, 0, false);
		}
		this.world.spawnParticle("smoke", hx, hy, hz, 0.0, 0.0, 0.0, 0, false);     // the barb itself, dark
	}

	private void tickHook() {
		if (hookPhase == 0) return;
		hookTicks++;
		if (!this.isAlive()) { hookPhase = 0; hooked = null; return; }
		if (hookPhase == 1) {                                             // flying out
			for (int s = 0; s < 3 && hookPhase == 1; s++) {
				hx += hvx / 3; hy += hvy / 3; hz += hvz / 3;
				if (this.world.isBlockNormalCube(MathHelper.floor(hx), MathHelper.floor(hy), MathHelper.floor(hz))) { hookPhase = 3; break; }
				AABBd box = new AABBd(hx - 0.5, hy - 0.5, hz - 0.5, hx + 0.5, hy + 0.5, hz + 0.5);
				for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
					if (!(e instanceof net.minecraft.core.entity.Mob) || e instanceof MobCultist || e instanceof MobFilth || e instanceof MobSphere || !e.isAlive()) continue;
					hooked = e; hookPhase = 2; hookTicks = 0;
					e.hurt(this, 2, DamageType.COMBAT);
					this.world.playSoundAtEntity(null, e, "random.bowhit", 1.0F, 0.6F);
					if (e instanceof Player) ((Player) e).sendStatusMessage("§4The hook is in you.");
					break;
				}
			}
			if (hookPhase == 1 && hookTicks > 14) hookPhase = 3;          // out of line
		} else if (hookPhase == 2) {                                      // hauling
			if (hooked == null || !hooked.isAlive() || hookTicks > 50) { hookPhase = 3; hooked = null; }
			else {
				hx = hooked.x; hy = midY(hooked); hz = hooked.z;
				double dx = this.x - hooked.x, dz = this.z - hooked.z;
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d < 2.4) {                                            // delivered: he opens you up
					hooked.hurt(this, 6, DamageType.COMBAT);
					this.attackTime = 20;
					hookPhase = 0; hooked = null;
					boltCd = Math.max(boltCd, 25);
					return;
				}
				double pull = 0.62;
				hooked.xd = dx / d * pull;
				hooked.zd = dz / d * pull;
				if (hookTicks == 1 || hooked.onGround) hooked.yd = 0.22;  // skipped along the ground, not carried
				hooked.fallDistance = 0;
			}
		} else {                                                          // coming back empty
			double dx = handX(false) - hx, dy = handY() - hy, dz = handZ(false) - hz;
			double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (l < 1.8 || hookTicks > 60) { hookPhase = 0; return; }
			hx += dx / l * 1.7; hy += dy / l * 1.7; hz += dz / l * 1.7;
		}
		if (hookPhase != 0) drawLine();
	}

	// ---- the filth ----

	private int filthNear() {
		AABBd box = new AABBd(this.x - 18, this.y - 8, this.z - 18, this.x + 18, this.y + 8, this.z + 18);
		return this.world.getEntitiesWithinAABB(MobFilth.class, box).size();
	}

	private void callFilth() {
		int n = 2 + this.random.nextInt(2);
		for (int i = 0; i < n; i++) {
			double a = this.random.nextDouble() * Math.PI * 2, r = 1.5 + this.random.nextDouble() * 1.5;
			MobFilth f = new MobFilth(this.world);
			f.setPos(this.x + Math.cos(a) * r, this.bb.minY + 0.2, this.z + Math.sin(a) * r);
			f.spawnInit();
			f.summoned();
			f.setTarget(this.getTarget());
			this.world.entityJoinedWorld(f);
			for (int k = 0; k < 8; k++)
				this.world.spawnParticle("reddust", f.x + (this.random.nextDouble() - 0.5) * 0.8, f.y + this.random.nextDouble() * 0.8, f.z + (this.random.nextDouble() - 0.5) * 0.8, 0.0, 0.0, 0.0, 0, false);
		}
		this.world.playSoundAtEntity(null, this, "btavillagers:heartbeat", 1.4F, 1.3F);
	}

	// ---- the rest ----

	/** He hunts any player he can see, from further off than the others. */
	@Override
	protected Entity findPlayerToAttack() {
		Player p = this.world.getClosestPlayerToEntity(this, 24.0);
		return p != null && p.getGamemode().hasHostileMobs() && this.canEntityBeSeen(p) ? p : null;
	}

	@Override
	protected void attackEntity(Entity target, float distance) {
		if (this.attackTime <= 0 && distance < 2.2F && Math.abs(target.y - this.y) < 2.0) {
			this.attackTime = 20;
			target.hurt(this, 5, DamageType.COMBAT);
		}
	}

	@Override
	public boolean interact(Player player) {
		if (!this.world.isClientSide) player.sendStatusMessage("\"I left the ring. The ring was too slow.\"");
		return true;
	}

	@Override
	public void onDeath(Entity attacker) {
		super.onDeath(attacker);
		hookPhase = 0; hooked = null; bolts.clear();
		if (!this.world.isClientSide && Flaying.sphereShard != null && this.random.nextInt(2) == 0)
			this.world.dropItem(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z), new ItemStack(Flaying.sphereShard, 1));
	}
}
