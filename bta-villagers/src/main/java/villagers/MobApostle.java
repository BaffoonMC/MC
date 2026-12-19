package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.monster.MobMonster;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The Apostle: a cult elder half again an acolyte's height, leading a few acolytes through the night. In his
 * right hand a hooked staff; in his left a plank with a dead villager roped to it, held out in front of him.
 *
 *  - Anything that hits him from the front hits the body instead. It soaks it up, getting bloodier and more
 *    torn (four states), until it rips off the plank and drops as a corpse you can carry away.
 *  - Bare, he is faster and goes for a new one: a corpse on the ground, a body off a stake, or a villager he
 *    kills for it. Clearing the bodies away first leaves him nothing to take.
 *  - Behind or beside him, the shield does nothing.
 *  - He strikes with the staff, shoves the body into you (heavy knockback), and hooks you from a few blocks
 *    off and drags you in. With acolytes about, he lifts the body high over his head and they rally to him -
 *    but while it is up there, his front is open.
 *
 * State for the renderer: skin variant bits 0-2 the body's trade (villager skin), 3-4 its state, 5 whether he
 * has one; synced byte 16 his action (bit 0 winding up a shove, 1 shoving, 2 raising the hook, 3 hooking, 4 body
 * raised, 5 striking).
 */
public class MobApostle extends MobMonster {
	private static final int DATA_ACT = 16, DATA_GUARD = 17, DATA_ARROWS = 18;
	/** Where he holds the plank: in the middle, up over his face, down low, lowered to peek over it, or sagging, spent. */
	public static final int MID = 0, HIGH = 1, LOW = 2, PEEK = 3, TIRED = 4;
	/** How high up him each guard covers (blocks above his feet), from the front. */
	private static final double[][] COVER = {{0.2, 2.5}, {1.45, 3.75}, {0.0, 2.2}, {0.0, 2.2}, {0.0, 2.2}};   // PEEK and TIRED drop the plank as LOW does
	private static final int REACT = 6, PEEK_TIME = 16, TIRED_TIME = 40, STREAK_TO_TIRE = 4, MAX_ARROWS = 8;
	private int guard = MID, want = MID, wantFor, peek, peekCd = 60, tired, streak, streakDecay;
	private static final int SHIELD_HP = 36, BASH_WIND = 10, HOOK_WIND = 12, RAISE_TIME = 50;
	private int shieldHp = SHIELD_HP, bash, bashCd = 40, hook, hookCd = 100, raise, raiseCd = 300, strike, seekCheck;
	private boolean groupMade;
	/** Who he was fighting before he went to get a new body: he comes back to them. */
	private Entity quarry;

	public MobApostle(World world) {
		super(world);
		this.setSize(1.0F, 3.4F);
		this.footSize = 1.0F;
		this.moveSpeed = 0.5F;
		this.attackStrength = 7;
		this.setShield(true, this.random.nextInt(5), 0);
		this.setHealthRaw(this.getMaxHealth());
	}

	@Override public int getMaxHealth() { return 90; }
	@Override public int getMaxSpawnedInChunk() { return 1; }
	// the cult's voice, deeper
	@Override public String getLivingSound() { return null; }          // silent, like a beta mob - one low sound when he sees you
	private int spotCd;
	@Override protected String getHurtSound() { return "btavillagers:cultist_hurt"; }
	@Override protected String getDeathSound() { return "btavillagers:cultist_death"; }
	@Override protected float getPitchModifier() { return 0.62F + this.random.nextFloat() * 0.08F; }
	@Override protected float getSoundVolume() { return 1.4F; }

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_ACT, (byte) 0, Byte.class);
		this.entityData.define(DATA_GUARD, (byte) 0, Byte.class);
		this.entityData.define(DATA_ARROWS, (byte) 0, Byte.class);
	}

	// ---- state ----
	public boolean hasShield() { return (this.getSkinVariant() & 32) != 0; }
	public int trade() { return Math.min(4, this.getSkinVariant() & 7); }
	public int shieldState() { return (this.getSkinVariant() >> 3) & 3; }
	private int act() { return this.entityData.getByte(DATA_ACT) & 0xFF; }
	public boolean bashWinding() { return (act() & 1) != 0; }
	public boolean bashing() { return (act() & 2) != 0; }
	public boolean hookWinding() { return (act() & 4) != 0; }
	public boolean hooking() { return (act() & 8) != 0; }
	public boolean raised() { return (act() & 16) != 0; }
	public boolean striking() { return (act() & 32) != 0; }
	/** MID, HIGH, LOW, PEEK or TIRED, for the renderer. */
	public int guard() { return Math.min(TIRED, this.entityData.getByte(DATA_GUARD) & 7); }
	/** How many arrows are stuck in the body on his plank. */
	public int stuckArrows() { return Math.min(MAX_ARROWS, this.entityData.getByte(DATA_ARROWS) & 15); }
	private void setArrows(int n) { if (stuckArrows() != n) this.entityData.set(DATA_ARROWS, (byte) n); }

	private void setShield(boolean has, int trade, int state) {
		if (!has || !hasShield()) setArrows(0);                            // a new body, or none: no arrows in it
		int v = (Math.min(4, Math.max(0, trade)) & 7) | ((state & 3) << 3) | (has ? 32 : 0);
		if (this.getSkinVariant() != v) this.setSkinVariant(v);
	}

	/** At night, now and then, never in a village the cult has already emptied. */
	@Override
	public boolean canSpawnHere() {
		if (this.random.nextInt(5) != 0 || this.world.isDaytime() || !super.canSpawnHere()) return false;
		VillagePlan v = VillageGen.nearestAbandoned(this.world, MathHelper.floor(this.x), MathHelper.floor(this.z));
		return v == null || Math.abs(v.centerX() - this.x) > 90 || Math.abs(v.centerZ() - this.z) > 90;
	}

	/** He resists being shoved about, as big as he is. */
	@Override
	public void knockBack(Entity attacker, int damage, double dx, double dz) {
		double d = Math.sqrt(dx * dx + dz * dz);
		if (d < 1.0E-4) return;
		this.xd -= dx / d * 0.12;
		this.zd -= dz / d * 0.12;
	}

	// ---- the shield ----

	/** Whether something at (x, z) is in front of him, where the body is. */
	private boolean inFront(double x, double z) {
		double dx = x - this.x, dz = z - this.z, d = Math.sqrt(dx * dx + dz * dz);
		if (d < 1.0E-3) return true;
		double yaw = Math.toRadians(this.yBodyRot);
		return (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / d > 0.3;   // within about 70 degrees of straight ahead
	}

	/** The arrow that is hitting him now, if this hurt comes from one (it has not moved on yet). */
	private net.minecraft.core.entity.projectile.ProjectileArrow arrowFrom(Entity attacker) {
		AABBd box = new AABBd(this.x - 2.5, this.y - 1, this.z - 2.5, this.x + 2.5, this.y + 4.5, this.z + 2.5);
		net.minecraft.core.entity.projectile.ProjectileArrow best = null;
		double bd = Double.MAX_VALUE;
		for (net.minecraft.core.entity.projectile.ProjectileArrow a : this.world.getEntitiesWithinAABB(net.minecraft.core.entity.projectile.ProjectileArrow.class, box)) {
			if (!a.isAlive() || a.isGrounded() || (attacker != null && a.owner != attacker)) continue;
			double d = this.distanceToSqr(a);
			if (d < bd) { bd = d; best = a; }
		}
		return best;
	}

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (attacker instanceof MobCultist) return false;
		net.minecraft.core.entity.projectile.ProjectileArrow arrow = this.world.isClientSide ? null : arrowFrom(attacker);
		boolean front = attacker != null && inFront(arrow != null ? arrow.x - arrow.xd * 3 : attacker.x, arrow != null ? arrow.z - arrow.zd * 3 : attacker.z);
		if (arrow != null && hasShield() && !raised() && front) {
			double at = arrow.y - this.y;
			double[] cover = COVER[guard];
			if (at >= cover[0] && at <= cover[1]) {                       // into the body on the plank: it stays there
				arrow.remove();
				setArrows(Math.min(MAX_ARROWS, stuckArrows() + 1));
				shieldHp -= Math.max(2, damage * 3 / 2);
				if (++streak >= STREAK_TO_TIRE && tired == 0) { tired = TIRED_TIME; streak = 0; peek = 0; setGuard(TIRED); }
				streakDecay = 40;
				this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 1.1F, 1.0F + this.random.nextFloat() * 0.3F);
				if (attacker instanceof Player || attacker instanceof net.minecraft.core.entity.Mob) this.setTarget(attacker);
				if (shieldHp <= 0) tearOff(attacker);
				else setShield(true, trade(), Math.min(3, (SHIELD_HP - shieldHp) * 4 / SHIELD_HP));
				return false;
			}
			// past the plank: a shot to the head hurts him twice over
			if (at > cover[1] && at > 2.65) {
				this.world.playSoundAtEntity(null, this, "btavillagers:cultist_hurt", 1.8F, 0.45F);
				return super.hurt(attacker, damage * 2, type);
			}
			return super.hurt(attacker, damage, type);
		}
		if (!this.world.isClientSide && hasShield() && !raised() && tired == 0 && attacker != null && arrow == null
			&& (type == DamageType.COMBAT || type == DamageType.GENERIC || type == DamageType.BLAST) && front) {
			shieldHp -= Math.max(1, damage);
			this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 1.0F, 0.9F + this.random.nextFloat() * 0.25F);
			double yaw = Math.toRadians(this.yBodyRot);
			for (int i = 0; i < 6; i++)
				this.world.spawnParticle("reddust", this.x - Math.sin(yaw) * 0.9 + (this.random.nextDouble() - 0.5) * 0.8, this.y + 0.8 + this.random.nextDouble() * 1.4,
					this.z + Math.cos(yaw) * 0.9 + (this.random.nextDouble() - 0.5) * 0.8, 0, 0, 0, 0, false);
			if (attacker instanceof Player || attacker instanceof net.minecraft.core.entity.Mob) this.setTarget(attacker);
			if (shieldHp <= 0) tearOff(attacker);
			else setShield(true, trade(), Math.min(3, (SHIELD_HP - shieldHp) * 4 / SHIELD_HP));
			return false;
		}
		return super.hurt(attacker, damage, type);
	}

	/** The body comes away from the plank and falls in front of him. */
	private void tearOff(Entity by) {
		double yaw = Math.toRadians(this.yBodyRot);
		float fall = this.yBodyRot + 180.0F;
		double[] f = Corpses.fallen(0, fall);
		MobCorpse.lay(this.world, 0, this.x - Math.sin(yaw) * 1.4 + f[0], this.y, this.z + Math.cos(yaw) * 1.4 + f[1], fall,
			shieldState() >= 2 ? 2 : 1, 0, false, 0, trade());
		this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 1.3F, 0.7F);
		this.world.playSoundAtEntity(null, this, "btavillagers:cultist_hurt", 1.6F, 0.5F);
		setShield(false, trade(), 0);
		shieldHp = 0;
		raise = 0;
		if (by != null) quarry = by;
	}

	/** A new body for the plank. */
	private void takeBody(int trade, int state) {
		setShield(true, trade, state);
		shieldHp = SHIELD_HP - state * SHIELD_HP / 4;
		this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 1.2F, 0.8F);
		this.world.playSoundAtEntity(null, this, "btavillagers:cultist_idle", 1.5F, 0.55F);
		Entity q = quarry;
		quarry = null;
		this.setTarget(q != null && q.isAlive() ? q : null);
	}

	/** Bare, he looks for a body: one lying about, one on a stake, or a villager to make one of. */
	private Entity findBody() {
		AABBd box = new AABBd(this.x - 20, this.y - 6, this.z - 20, this.x + 20, this.y + 6, this.z + 20);
		Entity best = null;
		double bd = Double.MAX_VALUE;
		for (MobCorpse c : this.world.getEntitiesWithinAABB(MobCorpse.class, box)) {
			if (!c.isAlive() || c.kind() != 0 || (c.sort() != 0 && c.sort() != 4)) continue;
			double d = this.distanceToSqr(c);
			if (d < bd) { bd = d; best = c; }
		}
		for (MobImpaled s : this.world.getEntitiesWithinAABB(MobImpaled.class, box)) {
			if (!s.isAlive() || s.bare()) continue;
			double d = this.distanceToSqr(s) + 16.0;                     // a little more trouble to get down
			if (d < bd) { bd = d; best = s; }
		}
		if (best != null) return best;
		for (MobVillager v : this.world.getEntitiesWithinAABB(MobVillager.class, box)) {
			if (!v.isAlive() || v instanceof MobCultist) continue;
			double d = this.distanceToSqr(v);
			if (d < bd) { bd = d; best = v; }
		}
		return best;
	}

	private static boolean isBody(Entity e) {
		return e instanceof MobCorpse || e instanceof MobImpaled || (e instanceof MobVillager && !(e instanceof MobCultist));
	}

	// ---- fighting ----

	@Override
	protected Entity findPlayerToAttack() {
		Player p = this.world.getClosestPlayerToEntity(this, 20.0);
		p = p != null && p.getGamemode().hasHostileMobs() && this.canEntityBeSeen(p) ? p : null;
		if (p != null && spotCd <= 0) {                                    // he has seen you
			this.world.playSoundAtEntity(null, this, "btavillagers:cultist_idle", 1.6F, 0.4F);
			spotCd = 400;
		}
		return p;
	}

	@Override
	protected boolean isMovementCeased() {
		return raise > 0 || (bash > 0 && bash <= BASH_WIND) || (hook > 0 && hook <= HOOK_WIND) || super.isMovementCeased();
	}

	@Override
	protected void attackEntity(Entity target, float distance) {
		if (isBody(target)) {                                              // reached the body he was after
			if (distance > 2.4F || this.world.isClientSide) return;
			if (target instanceof MobCorpse) {
				MobCorpse c = (MobCorpse) target;
				int trade = c.sort() == 4 ? Math.min(4, c.look() & 7) : Math.floorMod(c.look(), 5);
				c.remove();
				takeBody(trade, Math.min(2, c.rot()));
			} else if (target instanceof MobImpaled) {
				MobImpaled s = (MobImpaled) target;
				s.setSkinVariant(s.getSkinVariant() | 16);              // pulled off the stake, the stake left bare
				this.world.playSoundAtEntity(null, s, "btavillagers:body_thud", 1.0F, 1.1F);
				takeBody(Math.min(4, s.face()), 1);
			} else if (this.attackTime <= 0) {                              // a living villager: not for long
				this.attackTime = 20;
				startStrike();
				target.hurt(this, 14, DamageType.COMBAT);
				if (!target.isAlive()) this.setTarget(null);               // and next time round he picks up what it left
			}
			return;
		}
		if (raise > 0 || bash > 0 || hook > 0) return;
		if (hasShield() && bashCd <= 0 && distance < 3.0F && inFront(target.x, target.z)) {
			bash = 1;
			this.world.playSoundAtEntity(null, this, "btavillagers:cultist_idle", 1.4F, 0.5F);
			return;
		}
		if (this.attackTime <= 0 && distance < 3.2F && Math.abs(target.y - this.y) < 2.5) {
			this.attackTime = 26;
			startStrike();
			target.hurt(this, this.attackStrength, DamageType.COMBAT);
		}
	}

	private void startStrike() { strike = 8; }

	private void knock(Entity e, double force, double up) {
		double dx = e.x - this.x, dz = e.z - this.z, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
		e.xd += dx / d * force;
		e.zd += dz / d * force;
		e.yd = Math.max(e.yd, up);
	}

	@Override
	public void tick() {
		if (spotCd > 0 && this.getTarget() == null) spotCd--;
		super.tick();
		if (this.world.isClientSide) return;
		if (!groupMade) { groupMade = true; if (this.random.nextInt(4) != 0) makeGroup(); }
		this.moveSpeed = hasShield() ? 0.5F : 0.85F;
		if (bashCd > 0) bashCd--;
		if (hookCd > 0) hookCd--;
		if (raiseCd > 0) raiseCd--;
		if (strike > 0) strike--;
		Entity t = this.getTarget();
		// bare: go and get a body (keeping hold of who he was fighting)
		if (!hasShield() && --seekCheck <= 0) {
			seekCheck = 10;
			if (t == null || !isBody(t) || !t.isAlive() || (t instanceof MobImpaled && ((MobImpaled) t).bare())) {
				Entity b = findBody();
				if (b != null) {
					if (t != null && !isBody(t)) quarry = t;
					this.setTarget(b);
					t = b;
				}
			}
		}
		boolean fighting = t != null && t.isAlive() && !isBody(t);
		// the shove: winds up behind the body, then drives it into you
		if (bash > 0) {
			bash++;
			if (bash == BASH_WIND + 1) {
				if (fighting && this.distanceTo(t) < 3.6F && hasShield() && inFront(t.x, t.z)) {
					t.hurt(this, 9, DamageType.COMBAT);
					knock(t, 1.6, 0.45);
					this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 1.4F, 0.6F);
				}
			}
			if (bash > BASH_WIND + 8) { bash = 0; bashCd = 60 + this.random.nextInt(40); }
		}
		// the hook: the staff comes up, then reaches out and drags you in
		if (hook == 0 && raise == 0 && bash == 0 && hookCd <= 0 && fighting && this.onGround) {
			float d = this.distanceTo(t);
			if (d > 4.5F && d < 10.0F && Math.abs(t.y - this.y) < 3.0 && this.canEntityBeSeen(t) && this.random.nextInt(18) == 0) {
				hook = 1;
				this.world.playSoundAtEntity(null, this, "btavillagers:cultist_idle", 1.5F, 0.6F);
			}
		}
		if (hook > 0) {
			hook++;
			if (fighting) this.lookAt(t, 30.0F, 30.0F);
			if (hook == HOOK_WIND + 1 && fighting && this.distanceTo(t) < 11.0F && this.canEntityBeSeen(t)) {
				double dx = this.x - t.x, dz = this.z - t.z, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
				double pull = Math.min(1.5, 0.35 + d * 0.13);
				t.xd = dx / d * pull; t.zd = dz / d * pull; t.yd = 0.38;
				t.hurt(this, 3, DamageType.COMBAT);
				this.world.playSoundAtEntity(null, this, "btavillagers:rider_whip", 1.3F, 0.7F);
				bashCd = 0;                                                    // and the shove is waiting for you
			}
			if (hook > HOOK_WIND + 10) { hook = 0; hookCd = 140 + this.random.nextInt(80); }
		}
		// the raised body: the acolytes rally to it
		if (raise == 0 && hook == 0 && bash == 0 && raiseCd <= 0 && hasShield() && fighting && this.random.nextInt(40) == 0 && acolytesNear() >= 2) {
			raise = 1;
			this.world.playSoundAtEntity(null, this, "btavillagers:cultist_idle", 2.0F, 0.45F);
		}
		if (raise > 0) {
			raise++;
			if (raise % 10 == 0) rally(t);
			if (raise > RAISE_TIME || !hasShield()) { raise = 0; raiseCd = 400 + this.random.nextInt(200); }
		}
		tickGuard(fighting ? t : null);
		int a = (bash > 0 && bash <= BASH_WIND ? 1 : 0) | (bash > BASH_WIND ? 2 : 0) | (hook > 0 && hook <= HOOK_WIND ? 4 : 0)
			| (hook > HOOK_WIND ? 8 : 0) | (raise > 0 ? 16 : 0) | (strike > 0 ? 32 : 0);
		if (act() != a) this.entityData.set(DATA_ACT, (byte) a);
	}

	private void setGuard(int g) {
		guard = g;
		if ((this.entityData.getByte(DATA_GUARD) & 7) != g) this.entityData.set(DATA_GUARD, (byte) g);
	}

	/**
	 * Where he holds the plank. He watches where you aim your bow - at his face, his body or his legs - and a moment
	 * later the plank is there. Now and then he lowers it to look over it, and his face is open. Block too many arrows
	 * in a row and his arm gives out for a moment: the plank sags, and most of him is open.
	 */
	private void tickGuard(Entity t) {
		if (streakDecay > 0 && --streakDecay == 0) streak = Math.max(0, streak - 1);
		if (peekCd > 0) peekCd--;
		if (!hasShield()) { tired = 0; peek = 0; setGuard(MID); return; }
		if (tired > 0) { if (--tired == 0) setGuard(MID); else setGuard(TIRED); return; }
		if (peek > 0) {
			if (--peek == 0) { peekCd = 60 + this.random.nextInt(50); setGuard(MID); }
			else setGuard(PEEK);
			return;
		}
		int w = MID;
		if (t instanceof Player) {
			Player p = (Player) t;
			net.minecraft.core.item.ItemStack held = p.getHeldItem();
			if (held != null && held.getItem() instanceof net.minecraft.core.item.ItemBow) {
				double ex = p.x, ey = p.bb.minY + 1.62, ez = p.z;
				double yaw = Math.toRadians(p.yRot), pitch = Math.toRadians(p.xRot);   // where the player is looking
				double dx = -Math.sin(yaw) * Math.cos(pitch), dy = -Math.sin(pitch), dz = Math.cos(yaw) * Math.cos(pitch);
				double hx = this.x - ex, hz = this.z - ez, dd = dx * dx + dz * dz;
				if (dd > 1.0E-4) {
					double k = (hx * dx + hz * dz) / dd;
					double mx = ex + dx * k - this.x, mz = ez + dz * k - this.z;
					if (k > 0 && mx * mx + mz * mz < 2.0) {                   // aiming at him: where?
						double at = ey + dy * k - this.y;
						w = at > 2.4 ? HIGH : at < 0.9 ? LOW : MID;
					}
				}
			}
			if (w == MID && guard == MID && peekCd <= 0 && this.distanceTo(t) > 4.0F && this.random.nextInt(20) == 0) {
				peek = PEEK_TIME;
				setGuard(PEEK);
				return;
			}
		}
		if (w != want) { want = w; wantFor = 0; }
		if (want != guard && ++wantFor >= REACT) setGuard(want);           // a moment to react
	}

	private java.util.List<MobCultist> acolytes() {
		AABBd box = new AABBd(this.x - 14, this.y - 6, this.z - 14, this.x + 14, this.y + 6, this.z + 14);
		return this.world.getEntitiesWithinAABB(MobCultist.class, box);
	}

	private int acolytesNear() {
		int n = 0;
		for (MobCultist c : acolytes()) if (c.isAlive() && !(c instanceof MobBearerRider)) n++;
		return n;
	}

	private void rally(Entity t) {
		for (MobCultist c : acolytes()) {
			if (!c.isAlive()) continue;
			if (t != null) c.setTarget(t);
			c.heal(2);
			for (int i = 0; i < 4; i++) {                                  // red motes from the body to each of them
				double k = this.random.nextDouble();
				this.world.spawnParticle("reddust", this.x + (c.x - this.x) * k, this.y + 4.0 + (c.y + 1.4 - this.y - 4.0) * k, this.z + (c.z - this.z) * k, 0, 0, 0, 0, false);
			}
		}
	}

	/** Out of the night with a few acolytes at his back. */
	private boolean persistentSpawn;
	public void setPersistent() { persistentSpawn = true; }
	@Override protected boolean canDespawn() { return !persistentSpawn; }

	private void makeGroup() {
		int n = 2 + this.random.nextInt(2);
		for (int i = 0; i < n; i++) {
			MobCultist c = new MobCultist(this.world);
			c.setRank(MobCultist.ACOLYTE);
			double a = this.random.nextDouble() * Math.PI * 2.0;
			c.setPos(this.x + Math.cos(a) * 2.0, this.y, this.z + Math.sin(a) * 2.0);
			c.yRot = this.yRot;
			if (persistentSpawn) c.setPersistent();
			this.world.entityJoinedWorld(c);
		}
	}

	@Override
	public void onDeath(Entity attacker) {
		if (!this.world.isClientSide && hasShield()) tearOff(null);       // the body comes down with him
		super.onDeath(attacker);
	}

	@Override
	protected void dropDeathItems() {
		int x = MathHelper.floor(this.x), y = MathHelper.floor(this.y), z = MathHelper.floor(this.z);
		this.world.dropItem(x, y, z, new ItemStack(Items.BONE, 2 + this.random.nextInt(3)));
		this.world.dropItem(x, y, z, new ItemStack(Items.STICK, 2 + this.random.nextInt(2)));
		if (Flaying.sphereShard != null && this.random.nextInt(2) == 0) this.world.dropItem(x, y, z, new ItemStack(Flaying.sphereShard, 1));
		ItemStack note = ItemSpheristNote.random(this.random);              // he always has one on him
		if (note != null) this.world.dropItem(x, y, z, note);
	}

	@Override
	public boolean interact(Player player) {
		if (!this.world.isClientSide) player.sendStatusMessage("\"Every one of them carries the word for me.\"");
		return true;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("ApostleShield", hasShield());
		tag.putInt("ApostleTrade", trade());
		tag.putInt("ApostleShieldHp", shieldHp);
		tag.putBoolean("ApostleGroup", groupMade);
		tag.putBoolean("ApostleKeep", persistentSpawn);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		groupMade = tag.getBoolean("ApostleGroup");
		persistentSpawn = tag.getBoolean("ApostleKeep");
		shieldHp = tag.containsKey("ApostleShieldHp") ? tag.getInteger("ApostleShieldHp") : SHIELD_HP;
		boolean has = !tag.containsKey("ApostleShield") || tag.getBoolean("ApostleShield");
		setShield(has, tag.getInteger("ApostleTrade"), has ? Math.min(3, Math.max(0, (SHIELD_HP - shieldHp) * 4 / SHIELD_HP)) : 0);
	}
}
