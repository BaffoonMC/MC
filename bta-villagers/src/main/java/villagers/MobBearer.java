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

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_TROPHY, (byte) 0, Byte.class);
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

	/** Steered, it hunts players; berserk, it hunts whatever is nearest. */
	@Override
	protected Entity findPlayerToAttack() {
		if (!berserk) {
			Player p = this.world.getClosestPlayerToEntity(this, 20.0);
			return p != null && p.getGamemode().hasHostileMobs() && this.canEntityBeSeen(p) ? p : null;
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
