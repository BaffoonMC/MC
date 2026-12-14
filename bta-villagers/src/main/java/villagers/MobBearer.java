package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.monster.MobMonster;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The Bearer: a hunched giant the cult sewed together out of what it took from the villages, wearing two
 * men's faces and carrying a third on a stake. A cultist rides it in a saddle on its back - a separate,
 * ordinary-sized mob ({@link MobBearerRider}), so each has its own hitbox and each can die first:
 *  - shoot the rider down and the Bearer has no one to steer it: it goes berserk, faster, striking at
 *    anything near it, cultists included;
 *  - drop the Bearer and the rider is thrown, stunned for a moment, then fights on foot.
 *
 * It slams with the stake (a wind-up you can see, then a blow that hits everything in front of it), and
 * charges when its rider whips it.
 *
 * State for the renderer rides in the skin variant: bit 0 winding up a slam, bit 1 berserk, bit 2 charging.
 */
public class MobBearer extends MobMonster {
	/** Where the rider's feet go so his hips sit on the saddle: up from the Bearer's feet, and forward of its
	 *  middle (blocks; computed in tools/bearer_art.py as RIDER_FEET, the acolyte being drawn at 0.9375). */
	public static final double SEAT_UP = 45.946 / 16.0, SEAT_FWD = 6.871 / 16.0;   // rider feet above ours, standing still (BearerGait has the moving seat)
	private double sxPrev, syPrev, szPrev, sxNow, syNow, szNow;
	private boolean seatKnown;
	private final BearerGait gait = new BearerGait();
	private static final int SLAM_WIND = 14;

	private boolean riderMade, hasRider, berserk;
	/** Which head it was made with (0 patchwork of two men, 1 stitched villager, 2 nailed sack, 3 executioner's hood). */
	private int head;
	/** What it carries on its stake (0 hollow-eyed head, 1 carcass head, 2 bagged head, 3 rotting head, 4 two heads), in its own synced byte. */
	private static final int DATA_TROPHY = 16;
	/** Counts the rider's lashes (synced), so every side sees each one land. */
	private static final int DATA_WHIP = 17;

	// ---- how it is steered and where its head goes (looks only; worked out on every side from synced state) ----
	// The Bearer is blind under its hood or sack: the rider does the looking, and steers it by the reins. He draws
	// the rein on the side he wants to go; its head is yanked round that way and the body comes round after it.
	// Lashed, its head jerks up. Charging, both heads go down into it; levelling the stake, both lock onto you.
	// With no one in the saddle the reins hang slack and its head sways and searches.
	private float lastBody = Float.NaN, turn;
	private float pullR, pullL, pullRO, pullLO;                         // how far each of his fists is drawn back, 0..1
	private float headYaw, headPitch, headYawO, headPitchO;             // degrees, from straight ahead
	private float whip = -1.0F, whipO = -1.0F;                          // ticks since his last lash landed in hand, -1 none
	private int lastWhip = -1, jerk;
	private float jerkYaw;
	private int riderMissing, slam, charge;
	// the spear lunge: it levels the stake at you, draws back, then drives itself forward behind it
	private static final int LUNGE_WIND = 16, LUNGE_THRUST = 8, LUNGE_RECOVER = 18;
	private int lunge, lungeCd = 120;
	private double lungeDx, lungeDz;
	private boolean lungeHit;
	private int lastStride = Integer.MIN_VALUE;

	public MobBearer(World world) {
		super(world);
		this.setSize(2.0F, 2.9F);
		this.footSize = 1.0F;                                             // it steps over a block like it isn't there
		this.muteStepSounds = true;                                       // its own steps, on its own footfalls (see tick)
		this.moveSpeed = 0.55F;
		this.head = this.random.nextInt(4);                              // each one sewn together differently
		this.entityData.set(DATA_TROPHY, (byte) this.random.nextInt(5)); // and each with its own trophy
		this.attackStrength = 9;
		this.setHealthRaw(this.getMaxHealth());
	}

	@Override public int getMaxHealth() { return 140; }
	@Override protected boolean canDespawn() { return false; }
	@Override public int getMaxSpawnedInChunk() { return 1; }
	// its own voice (tools/bearer_sound.py): breathing through the stitches - snarling once berserk, bubbling when nearly dead
	@Override public String getLivingSound() {
		return berserk ? "btavillagers:bearer_berserk" : this.getHealth() < 40 ? "btavillagers:bearer_lowhp" : "btavillagers:bearer_idle";
	}
	@Override protected String getHurtSound() { return "btavillagers:bearer_hurt"; }
	@Override protected String getDeathSound() { return "btavillagers:bearer_death"; }
	@Override protected float getSoundVolume() { return 1.4F; }
	@Override public int getAmbientSoundInterval() { return 110; }

	/** Rarer than the other cultists: three in four places it could appear, it doesn't. */
	@Override
	public boolean canSpawnHere() {
		return this.random.nextInt(4) == 0 && super.canSpawnHere();
	}

	public boolean isBerserk() { return berserk; }
	public boolean windingUp() { return (this.getSkinVariant() & 1) != 0; }
	public boolean charging() { return (this.getSkinVariant() & 4) != 0; }
	public boolean berserkLook() { return (this.getSkinVariant() & 2) != 0; }
	public boolean lungeAiming() { return (this.getSkinVariant() & 8) != 0; }
	public boolean lungeThrusting() { return (this.getSkinVariant() & 16) != 0; }
	public boolean lungeRecovering() { return (this.getSkinVariant() & 32) != 0; }
	public int headVariant() { return (this.getSkinVariant() >> 6) & 3; }
	public int trophy() { return Math.min(4, this.entityData.getByte(DATA_TROPHY) & 0xFF); }

	/** The rider lashes it with the reins. */
	public void whipped() { this.entityData.set(DATA_WHIP, (byte) (this.entityData.getByte(DATA_WHIP) + 1)); }

	private static float clamp(float v, float lo, float hi) { return v < lo ? lo : v > hi ? hi : v; }
	private static float wrapDeg(float a) { a %= 360.0F; if (a >= 180.0F) a -= 360.0F; if (a < -180.0F) a += 360.0F; return a; }

	private void steer() {
		pullRO = pullR; pullLO = pullL; headYawO = headYaw; headPitchO = headPitch; whipO = whip;
		float body = this.yBodyRot;
		float dt = Float.isNaN(lastBody) ? 0.0F : wrapDeg(body - lastBody);
		lastBody = body;
		turn += (dt - turn) * 0.3F;                                       // how fast it is coming round (+ to its right)
		int w = this.entityData.getByte(DATA_WHIP) & 0xFF;
		if (w != lastWhip) { if (lastWhip >= 0) whip = 0.0F; lastWhip = w; }
		else if (whip >= 0.0F) whip = whip + 1.0F > 16.0F ? -1.0F : whip + 1.0F;
		if (whip >= 0.0F && whipO < 0.0F) whipO = whip;
		float wantYaw, wantPitch, ease;
		if (this.passenger instanceof MobBearerRider) {
			// he draws the rein on the side he is turning it to, and a little toward whatever he is watching
			float s = clamp(clamp(turn / 5.0F, -1.0F, 1.0F) * 0.85F + clamp(((MobBearerRider) this.passenger).lookYaw() / 55.0F, -1.0F, 1.0F) * 0.3F, -1.0F, 1.0F);
			pullR += (Math.max(0.0F, s) - pullR) * 0.4F;
			pullL += (Math.max(0.0F, -s) - pullL) * 0.4F;
			wantYaw = (pullR - pullL) * 40.0F;                              // its head goes where the rein drags it
			wantPitch = -(pullR + pullL) * 9.0F;                            // ...chin hauled up by it
			if (charging()) wantPitch += 24.0F;                             // head down into the run
			if (windingUp()) wantPitch -= 14.0F;
			ease = 0.3F;
		} else {
			pullR *= 0.8F; pullL *= 0.8F;
			// no one steering: it sways its head side to side, listening, and now and then jerks it round at nothing
			float t = this.tickCount;
			if (jerk > 0) jerk--;
			else if (this.random.nextInt(70) == 0) { jerk = 12 + this.random.nextInt(14); jerkYaw = (this.random.nextFloat() * 2.0F - 1.0F) * 65.0F; }
			wantYaw = jerk > 0 ? jerkYaw : 48.0F * MathHelper.sin(t * 0.035F) + 16.0F * MathHelper.sin(t * 0.11F + 1.3F);
			wantPitch = -8.0F + 10.0F * MathHelper.sin(t * 0.05F + 0.4F);
			ease = jerk > 0 ? 0.45F : 0.1F;
		}
		headYaw += (clamp(wantYaw, -65.0F, 65.0F) - headYaw) * ease;
		headPitch += (clamp(wantPitch, -30.0F, 35.0F) - headPitch) * ease;
	}

	private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
	/** Its head, degrees from straight ahead (+ to its right; + pitch down). */
	public float headYaw(float pt) { return lerp(headYawO, headYaw, pt); }
	public float headPitch(float pt) { return lerp(headPitchO, headPitch, pt); }
	/** Ticks since the rider's last lash began, or -1. */
	public float whip(float pt) { return whip < 0.0F ? -1.0F : whipO < 0.0F ? whip : lerp(whipO, whip, pt); }

	/**
	 * How far forward the rider's arm on that side (-1 right, +1 left) is held, in degrees (55 at rest, fists
	 * out over the reins): drawn back as he pulls that rein; the right one goes up over his head and cracks
	 * the reins down for a lash. Both renderers ask, so his fist and the rein's end stay together.
	 */
	public float riderArm(int side, float pt) {
		float a = 55.0F - 32.0F * (side < 0 ? lerp(pullRO, pullR, pt) : lerp(pullLO, pullL, pt));
		float w = whip(pt);
		if (side < 0 && w >= 0.0F) {
			if (w < 4.0F) { float u = w / 4.0F; u = u * u * (3.0F - 2.0F * u); a += (150.0F - a) * u; }   // up over his head...
			else if (w < 5.5F) a = 150.0F - (150.0F - 22.0F) * (w - 4.0F) / 1.5F;                          // ...cracked down...
			else if (w < 14.0F) a = 22.0F + (a - 22.0F) * (w - 5.5F) / 8.5F;                               // ...and back to the reins
		}
		return a;
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_TROPHY, (byte) 0, Byte.class);
		this.entityData.define(DATA_WHIP, (byte) 0, Byte.class);
	}

	// ---- the rider ----

	private void makeRider() {
		MobBearerRider r = new MobBearerRider(this.world);
		r.setPos(this.x, this.y + SEAT_UP, this.z);
		r.yRot = this.yRot;
		r.spawnInit();
		this.world.entityJoinedWorld(r);
		r.startRiding(this);
		hasRider = true;
	}

	/** Works out where the saddle is now, keeping where it was last tick, so the rider can be drawn moving
	 *  exactly as the Bearer moves - no lag, no slide, whichever of the two the game happens to tick first. */
	private void updateSeat() {
		double a = Math.toRadians(this.yBodyRot);
		// the saddle rides the heaving back: the same gait the renderer draws the body with
		BearerGait g = gait.set(this.walkAnimPos, this.walkAnimSpeed, this.tickCount);
		double up = g.riderUp(), fwd = g.riderForward();
		double nx = this.x - Math.sin(a) * fwd, ny = this.y + up, nz = this.z + Math.cos(a) * fwd;
		if (!seatKnown) { sxNow = nx; syNow = ny; szNow = nz; seatKnown = true; }
		sxPrev = sxNow; syPrev = syNow; szPrev = szNow;
		sxNow = nx; syNow = ny; szNow = nz;
	}

	/** Puts a rider in the saddle: this tick's seat as his position, last tick's as where he was coming from. */
	public void seat(Entity p) {
		if (!seatKnown) updateSeat();
		p.xo = sxPrev; p.yo = syPrev; p.zo = szPrev;
		p.setPos(sxNow, syNow, szNow);
		p.xd = p.yd = p.zd = 0;
		p.fallDistance = 0;
		if (p instanceof Mob) {
			((Mob) p).yBodyRot = this.yBodyRot;                           // he sits facing where it walks
			((Mob) p).yBodyRotO = this.yBodyRotO;
		}
		if (p instanceof MobBearerRider) ((MobBearerRider) p).followBody(this.yBodyRot);
	}

	@Override
	public void positionRider() {
		if (this.passenger != null) seat(this.passenger);
	}

	@Override public boolean isPushable() { return true; }
	@Override public void push(Entity other) { if (other != this.passenger) super.push(other); }

	/** Hits make it stagger, never fly: a fraction of the usual shove, and no hop off the ground. */
	@Override
	public void knockBack(Entity attacker, int damage, double dx, double dz) {
		double d = Math.sqrt(dx * dx + dz * dz);
		if (d < 1.0E-4) return;
		this.xd -= dx / d * 0.05;
		this.zd -= dz / d * 0.05;
	}

	/** Bodies bumping into it barely move it - it is the one doing the shoving. */
	@Override
	public void push(double x, double y, double z) {
		super.push(x * 0.1, y * 0.1, z * 0.1);
	}

	@Override public double getRideHeight() { return SEAT_UP; }

	/** Its rider is dead: nothing holds the chain now. */
	public void riderDied() {
		if (!hasRider) return;
		hasRider = false;
		berserk = true;
		this.world.playSoundAtEntity(null, this, "btavillagers:bearer_rider_lost", 2.0F, 1.0F);
		for (int i = 0; i < 20; i++)
			this.world.spawnParticle("reddust", this.x + (this.random.nextDouble() - 0.5) * 2, this.y + 2 + this.random.nextDouble(), this.z + (this.random.nextDouble() - 0.5) * 2, 0, 0, 0, 0, false);
	}

	/** The rider's whip: run it down. */
	public void charge(Entity target) {
		if (berserk || this.passenger == null || lunge > 0) return;
		this.setTarget(target);
		charge = 50;
		this.world.playSoundAtEntity(null, this, "btavillagers:bearer_bellow", 1.6F, 1.0F);
	}

	// ---- life ----

	@Override
	public void tick() {
		super.tick();
		updateSeat();
		if (this.passenger != null) seat(this.passenger);
		steer();
		if (this.world.isClientSide) return;
		if (!riderMade) { riderMade = true; makeRider(); }
		else if (hasRider && this.passenger == null && this.isAlive()) {
			// after a reload the rider is back in the world but no longer in the saddle: put him back
			AABBd box = new AABBd(this.x - 8, this.y - 4, this.z - 8, this.x + 8, this.y + 6, this.z + 8);
			for (MobBearerRider r : this.world.getEntitiesWithinAABB(MobBearerRider.class, box))
				if (r.isAlive() && r.vehicle == null && r.wantsMount()) { r.startRiding(this); break; }
			if (this.passenger == null && ++riderMissing > 100) { riderMissing = 0; makeRider(); }
		}
		// a footstep each time a foot comes down in the walk animation (BearerGait: the legs peak twice a stride)
		int stride = MathHelper.floor(this.walkAnimPos * 0.45F / (float) Math.PI);
		if (stride != lastStride) {
			if (lastStride != Integer.MIN_VALUE && this.walkAnimSpeed > 0.12F && this.onGround)
				this.world.playSoundAtEntity(null, this, "btavillagers:bearer_step", 0.7F + this.walkAnimSpeed * 0.6F, 0.9F + this.random.nextFloat() * 0.2F);
			lastStride = stride;
		}
		if (charge > 0) charge--;
		if (!berserk && this.tickCount % 20 == 0 && this.getTarget() instanceof MobVillager && slam == 0 && lunge == 0) {
			Player near = this.world.getClosestPlayerToEntity(this, 10.0);           // busy with a villager, but you walked up
			if (near != null && near.getGamemode().hasHostileMobs() && this.canEntityBeSeen(near)) this.setTarget(near);
		}
		this.moveSpeed = berserk ? 0.85F : charge > 0 ? 1.3F : 0.55F;
		if (slam > 0 && ++slam >= SLAM_WIND) doSlam();
		Entity t = this.getTarget();
		if (charge > 0 && t != null && t.isAlive() && this.distanceTo(t) < 2.6F) {        // run into it at full tilt
			t.hurt(this, 10, DamageType.COMBAT);
			knock(t, 1.4, 0.5);
			charge = 0;
		}
		if (lungeCd > 0) lungeCd--;
		if (lunge == 0 && lungeCd <= 0 && slam == 0 && charge == 0 && t != null && t.isAlive() && this.onGround) {
			float d = this.distanceTo(t);
			if (d > 4.5F && d < 9.5F && Math.abs(t.y - this.y) < 2.5 && this.canEntityBeSeen(t) && this.random.nextInt(30) == 0) {
				lunge = 1;
				lungeHit = false;
				this.world.playSoundAtEntity(null, this, "btavillagers:bearer_lunge_aim", 1.6F, 1.0F);   // the cue to get out of the way
			}
		}
		if (lunge > 0) tickLunge(t);
		int lw = lunge > 0 && lunge <= LUNGE_WIND ? 8 : 0;
		int lt = lunge > LUNGE_WIND && lunge <= LUNGE_WIND + LUNGE_THRUST ? 16 : 0;
		int lr = lunge > LUNGE_WIND + LUNGE_THRUST ? 32 : 0;
		int v = (slam > 0 ? 1 : 0) | (berserk ? 2 : 0) | (charge > 0 ? 4 : 0) | lw | lt | lr | (head & 3) << 6;
		if (this.getSkinVariant() != v) this.setSkinVariant(v);
	}

	/**
	 * The lunge. Aiming, it turns to face you and plants itself, stake levelled (the renderer draws it); then it
	 * throws itself forward a few blocks behind the stake, and whatever the stake's length passes through is run
	 * through - once; then it stands a moment, overbalanced and open.
	 */
	private void tickLunge(Entity t) {
		lunge++;
		if (lunge <= LUNGE_WIND) {
			if (t != null) {
				float want = (float) Math.toDegrees(Math.atan2(t.z - this.z, t.x - this.x)) - 90.0F;
				float d = want - this.yRot;
				while (d < -180.0F) d += 360.0F;
				while (d >= 180.0F) d -= 360.0F;
				this.yRot += Math.max(-14.0F, Math.min(14.0F, d));
				this.yBodyRot = this.yRot;
			}
			this.xd *= 0.2; this.zd *= 0.2;
			double a = Math.toRadians(this.yRot);
			lungeDx = -Math.sin(a); lungeDz = Math.cos(a);
		} else if (lunge <= LUNGE_WIND + LUNGE_THRUST) {
			if (lunge == LUNGE_WIND + 1) this.world.playSoundAtEntity(null, this, "btavillagers:bearer_lunge_thrust", 1.8F, 1.0F);
			if (lunge <= LUNGE_WIND + 4) { this.xd = lungeDx * 0.85; this.zd = lungeDz * 0.85; }   // about four blocks
			this.yBodyRot = this.yRot;
			if (!lungeHit) spear();
		} else if (lunge <= LUNGE_WIND + LUNGE_THRUST + LUNGE_RECOVER) {
			this.xd *= 0.4; this.zd *= 0.4;
		} else {
			lunge = 0;
			lungeCd = 160 + this.random.nextInt(140);
		}
	}

	/** Runs the length of the levelled stake - from just past its fist to the head on the end - for anything in its way. */
	private void spear() {
		double x0 = this.x + lungeDx * 1.4, z0 = this.z + lungeDz * 1.4, x1 = this.x + lungeDx * 5.4, z1 = this.z + lungeDz * 5.4;
		AABBd box = new AABBd(Math.min(x0, x1) - 1.2, this.y, Math.min(z0, z1) - 1.2, Math.max(x0, x1) + 1.2, this.y + 3.0, Math.max(z0, z1) + 1.2);
		for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
			if (!(e instanceof Mob) || !e.isAlive() || e == this.passenger || e instanceof MobCorpse) continue;
			if (!berserk && (e instanceof MobCultist || e instanceof MobFilth)) continue;
			// distance from the stake's line, in the flat
			double vx = x1 - x0, vz = z1 - z0, wx = e.x - x0, wz = e.z - z0;
			double u = Math.max(0.0, Math.min(1.0, (wx * vx + wz * vz) / (vx * vx + vz * vz)));
			double px = x0 + vx * u - e.x, pz = z0 + vz * u - e.z;
			if (Math.sqrt(px * px + pz * pz) > 0.7 + e.bbWidth * 0.5) continue;
			e.hurt(this, 12, DamageType.COMBAT);
			e.xd += lungeDx * 1.3; e.zd += lungeDz * 1.3; e.yd += 0.4;
			for (int i = 0; i < 12; i++)
				this.world.spawnParticle("reddust", e.x + (this.random.nextDouble() - 0.5), e.y + 1.0 + this.random.nextDouble() * 0.6, e.z + (this.random.nextDouble() - 0.5), 0, 0, 0, 0, false);
			this.world.playSoundAtEntity(null, this, "btavillagers:bearer_lunge_hit", 1.6F, 1.0F);
			if (this.passenger instanceof MobBearerRider)                // the man on top whoops at it
				this.world.playSoundAtEntity(null, (Entity) this.passenger, "btavillagers:rider_cheer", 1.3F, 1.0F);
			lungeHit = true;
			return;
		}
	}

	@Override
	protected boolean isMovementCeased() {
		return lunge > 0 || super.isMovementCeased();            // it moves itself while it lunges
	}

	private void knock(Entity e, double force, double up) {
		double dx = e.x - this.x, dz = e.z - this.z, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
		e.xd += dx / d * force; e.zd += dz / d * force; e.yd += up;
	}

	@Override
	protected void attackEntity(Entity target, float distance) {
		if (slam == 0 && lunge == 0 && this.attackTime <= 0 && distance < 4.2F && Math.abs(target.y - this.y) < 3.0) {
			slam = 1;
			this.attackTime = 40;
			this.world.playSoundAtEntity(null, this, "btavillagers:bearer_slam_raise", 1.4F, 1.0F);
		}
	}

	/** The stake comes down on whatever is in front of it. */
	private void doSlam() {
		slam = 0;
		double a = Math.toRadians(this.yBodyRot);
		double px = this.x - Math.sin(a) * 2.2, pz = this.z + Math.cos(a) * 2.2;
		AABBd box = new AABBd(px - 2.0, this.y - 1, pz - 2.0, px + 2.0, this.y + 3, pz + 2.0);
		for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
			if (!(e instanceof Mob) || !e.isAlive() || e == this.passenger) continue;
			if (!berserk && (e instanceof MobCultist || e instanceof MobFilth)) continue;
			e.hurt(this, e == this.getTarget() ? this.attackStrength : 5, DamageType.COMBAT);
			knock(e, 0.7, 0.45);
		}
		for (int i = 0; i < 24; i++)
			this.world.spawnParticle(i % 3 == 0 ? "reddust" : "smoke", px + (this.random.nextDouble() - 0.5) * 2.4, this.y + 0.1, pz + (this.random.nextDouble() - 0.5) * 2.4, 0, 0.05, 0, 0, false);
		this.world.playSoundAtEntity(null, this, "btavillagers:bearer_slam", 1.8F, 1.0F);
	}

	/**
	 * Steered, it hunts players and villagers - the cult's raids come for the village too (not cultists, not filth):
	 * whichever is nearest, though a player close by always comes first. Berserk, it hunts whatever is nearest.
	 */
	@Override
	protected Entity findPlayerToAttack() {
		if (!berserk) {
			Player p = this.world.getClosestPlayerToEntity(this, 20.0);
			if (p != null && (!p.getGamemode().hasHostileMobs() || !this.canEntityBeSeen(p))) p = null;
			if (p != null && this.distanceTo(p) < 10.0F) return p;
			Entity best = p;
			double bd = p != null ? this.distanceTo(p) : 20.0;
			AABBd box = new AABBd(this.x - 20, this.y - 6, this.z - 20, this.x + 20, this.y + 6, this.z + 20);
			for (MobVillager v : this.world.getEntitiesWithinAABB(MobVillager.class, box)) {
				if (v instanceof MobCultist || !v.isAlive() || !this.canEntityBeSeen(v)) continue;
				double d = this.distanceTo(v);
				if (d < bd) { bd = d; best = v; }
			}
			return best;
		}
		AABBd box = new AABBd(this.x - 16, this.y - 6, this.z - 16, this.x + 16, this.y + 6, this.z + 16);
		Entity best = null;
		double bd = Double.MAX_VALUE;
		for (Mob m : this.world.getEntitiesWithinAABB(Mob.class, box)) {
			if (m == this || m instanceof MobCorpse || !m.isAlive() || !this.canEntityBeSeen(m)) continue;
			if (m instanceof Player && !((Player) m).getGamemode().hasHostileMobs()) continue;
			double d = this.distanceTo(m);
			if (d < bd) { bd = d; best = m; }
		}
		return best;
	}

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (!berserk && (attacker instanceof MobCultist || attacker instanceof MobFilth)) return false;
		if (attacker != null && attacker == this.passenger) return false;
		boolean hit = super.hurt(attacker, damage, type);
		if (hit && damage >= 6 && !this.world.isClientSide) this.world.playSoundAtEntity(null, this, "btavillagers:bearer_stitch", 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
		return hit;
	}

	@Override
	public void onDeath(Entity attacker) {
		Entity p = this.passenger;
		super.onDeath(attacker);
		if (!this.world.isClientSide && p instanceof MobBearerRider) {
			this.ejectRider();
			((MobBearerRider) p).thrown(this);
		}
	}

	@Override
	protected void dropDeathItems() {
		int x = MathHelper.floor(this.x), y = MathHelper.floor(this.y), z = MathHelper.floor(this.z);
		this.world.dropItem(x, y, z, new ItemStack(Items.LEATHER, 3 + this.random.nextInt(3)));
		this.world.dropItem(x, y, z, new ItemStack(Items.BONE, 2 + this.random.nextInt(3)));
		if (Flaying.fleshRaw != null) this.world.dropItem(x, y, z, new ItemStack(Flaying.fleshRaw, 4 + this.random.nextInt(4)));
		if (Flaying.sphereShard != null && this.random.nextInt(2) == 0) this.world.dropItem(x, y, z, new ItemStack(Flaying.sphereShard, 1));
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("RiderMade", riderMade);
		tag.putBoolean("HasRider", hasRider);
		tag.putBoolean("Berserk", berserk);
		tag.putInt("Head", head);
		tag.putInt("Trophy", trophy());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		riderMade = tag.getBoolean("RiderMade");
		hasRider = tag.getBoolean("HasRider");
		berserk = tag.getBoolean("Berserk");
		if (tag.containsKey("Head")) head = tag.getInteger("Head") & 3;   // older Bearers keep the head they are given now
		if (tag.containsKey("Trophy")) this.entityData.set(DATA_TROPHY, (byte) Math.min(4, tag.getInteger("Trophy")));
	}
}
