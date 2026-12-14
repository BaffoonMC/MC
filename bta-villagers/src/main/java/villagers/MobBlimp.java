package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.MobFlying;
import net.minecraft.core.entity.monster.Enemy;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The cult's blimp (tools/blimp_art.py): a balloon of sewn hides with a gondola slung under it, an acolyte at the bow.
 * It comes out at night and drifts high over the land, slow, the propeller beating. When it finds you - or, failing
 * you, a villager - it works its way overhead and drops a bungee acolyte (MobBungee) to take you: first a red sigil on
 * the ground where it means to come down; the jumper, sat at the back of the gondola with his rope, gets up and stands
 * over the trapdoor in its floor as it swings open, and goes through it. Step off the mark and it grabs nothing. A roof over your head
 * keeps it off you altogether.
 *
 * Shoot it down: hurt badly it starts to sink, smoking, and when it dies the balloon bursts and the gondola comes down,
 * the pilot tumbling out. Fire does it double harm.
 */
public class MobBlimp extends MobFlying implements Enemy {
	private static final double CRUISE = 18.0, MAX_SPEED = 0.16;
	private static final int DATA_HATCH = 16, DATA_JUMPER = 17;
	/** Where the jumper is: sat on the back bench, up and stood over the hatch, or gone (he's the bungee now). */
	public static final int SEATED = 0, STANDING = 1, GONE = 2;
	/** Client side: how far open the trapdoor is (0 shut, 1 open), and how far up the jumper is (0 sat, 1 stood). */
	public float hatch, hatchO, up, upO;
	private int lastJumper;
	/** The trapdoor's middle, behind the gondola's middle (blocks). */
	private static final double HATCH_BACK = 2.0 / 16.0;
	private Entity target;
	private MobBungee bungee;
	private int retarget, bungeeCd = 120, wanderT;
	private double wanderX, wanderZ;
	private boolean lifted, persistentSpawn;

	public MobBlimp(World world) {
		super(world);
		this.setSize(3.0F, 5.4F);
		this.setHealthRaw(this.getMaxHealth());
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_HATCH, (byte) 0, Byte.class);
		this.entityData.define(DATA_JUMPER, (byte) SEATED, Byte.class);
	}

	public int jumper() { return this.entityData.getByte(DATA_JUMPER); }

	public boolean hatchOpen() { return this.entityData.getByte(DATA_HATCH) != 0; }

	@Override public int getMaxHealth() { return 44; }
	@Override public int getMaxSpawnedInChunk() { return 1; }
	@Override public String getLivingSound() { return "btavillagers:blimp_hum"; }
	@Override protected String getHurtSound() { return "btavillagers:body_thud"; }
	@Override protected String getDeathSound() { return "btavillagers:cultist_death"; }
	@Override protected float getSoundVolume() { return 2.0F; }
	@Override public void knockBack(Entity attacker, int damage, double dx, double dz) {}
	@Override public boolean isPushable() { return false; }

	public void setPersistent() { persistentSpawn = true; }
	@Override protected boolean canDespawn() { return !persistentSpawn && bungee == null; }
	public boolean sinking() { return this.getHealth() <= this.getMaxHealth() / 4; }

	/** At night, now and then, under open sky, and never two in the same stretch of sky. */
	@Override
	public boolean canSpawnHere() {
		if (this.random.nextInt(8) != 0 || this.world.isDaytime()) return false;
		int x = MathHelper.floor(this.x), y = MathHelper.floor(this.y), z = MathHelper.floor(this.z);
		if (!this.world.canBlockSeeTheSky(x, y, z)) return false;
		AABBd box = new AABBd(this.x - 100, 0, this.z - 100, this.x + 100, 256, this.z + 100);
		if (!this.world.getEntitiesWithinAABB(MobBlimp.class, box).isEmpty()) return false;
		return super.canSpawnHere();
	}

	private double groundBelow() {
		return this.world.getHeightValue(MathHelper.floor(this.x), MathHelper.floor(this.z));
	}

	@Override
	public void tick() {
		super.tick();
		hatchO = hatch;                                                   // the trapdoor swings: open fast, shut a little slower
		hatch = hatchOpen() ? Math.min(1.0F, hatch + 0.2F) : Math.max(0.0F, hatch - 0.14F);
		int j = jumper();
		if (lastJumper == GONE && j != GONE) up = 1.0F;                  // back aboard, stood at the hatch: he goes and sits down
		lastJumper = j;
		upO = up;
		up = j == SEATED ? Math.max(0.0F, up - 0.07F) : Math.min(1.0F, up + 0.09F);
		if (this.world.isClientSide) return;
		int want = bungee == null ? SEATED
			: bungee.state() == MobBungee.MARK && bungee.stateTime() < MobBungee.MARK_TIME - 30 ? SEATED
			: bungee.showing() ? GONE : STANDING;
		if (want != j) this.entityData.set(DATA_JUMPER, (byte) want);
		boolean open = bungee != null && (bungee.state() != MobBungee.MARK || bungee.stateTime() >= MobBungee.MARK_TIME - 16);
		if (open != hatchOpen()) {
			this.entityData.set(DATA_HATCH, (byte) (open ? 1 : 0));
			this.world.playSoundAtEntity(null, this, open ? "random.door_open" : "random.door_close", 1.4F, 0.6F);
		}
		if (!lifted) {                                                   // spawned on the ground: up to where it flies
			lifted = true;
			if (this.y < groundBelow() + CRUISE - 2) this.setPos(this.x, Math.min(240.0, groundBelow() + CRUISE), this.z);
		}
		if (sinking() && this.tickCount % 3 == 0)
			this.world.spawnParticle("largesmoke", this.x + (this.random.nextDouble() - 0.5) * 2.0, this.y + 4.0, this.z + (this.random.nextDouble() - 0.5) * 2.0, 0, 0.05, 0, 0, false);
		if (bungee != null && (!bungee.isAlive() || bungee.removed)) bungee = null;
	}

	@Override
	protected void updateAI() {
		this.tryToDespawn();
		if (bungeeCd > 0) bungeeCd--;
		if (--retarget <= 0) { retarget = 20; pickTarget(); }
		double ground = groundBelow();
		double tx, tz, ty;
		if (bungee != null) {                                             // holding still, the trapdoor right over the mark
			double yaw = Math.toRadians(this.yRot);
			double hx = bungee.x - HATCH_BACK * Math.sin(yaw) - this.x, hz = bungee.z + HATCH_BACK * Math.cos(yaw) - this.z;
			this.xd = Math.max(-0.12, Math.min(0.12, hx * 0.1)); this.zd = Math.max(-0.12, Math.min(0.12, hz * 0.1));
			this.yd *= 0.8;
			this.yBodyRot = this.yRot;
			return;
		} else if (target != null) {
			tx = target.x; tz = target.z; ty = Math.max(ground + CRUISE, target.y + 14.0);
		} else {
			if (--wanderT <= 0 || Math.abs(wanderX - this.x) + Math.abs(wanderZ - this.z) < 4) {
				wanderT = 300 + this.random.nextInt(200);
				wanderX = this.x + (this.random.nextDouble() - 0.5) * 80.0;
				wanderZ = this.z + (this.random.nextDouble() - 0.5) * 80.0;
			}
			tx = wanderX; tz = wanderZ; ty = ground + CRUISE;
		}
		if (sinking()) ty = Math.min(ty, this.y - 1.0);                    // losing height, smoking
		double dx = tx - this.x, dz = tz - this.z, dy = ty - this.y, dh = Math.sqrt(dx * dx + dz * dz);
		double top = target != null ? MAX_SPEED : MAX_SPEED * 0.55;
		if (dh > 0.6) { this.xd += dx / dh * top * 0.09; this.zd += dz / dh * top * 0.09; }
		else { this.xd *= 0.8; this.zd *= 0.8; }
		double hs = Math.sqrt(this.xd * this.xd + this.zd * this.zd);
		if (hs > top) { this.xd *= top / hs; this.zd *= top / hs; }
		this.yd += Math.max(-0.012, Math.min(0.012, dy * 0.004));
		this.yd = Math.max(-0.12, Math.min(0.12, this.yd));
		if (hs > 0.02) {                                                  // the bow turns slowly into the way it is going
			float want = (float) (Math.atan2(this.zd, this.xd) * 180.0 / Math.PI) - 90.0F;
			float diff = MathHelper.wrapDegrees(want - this.yRot);
			this.yRot += Math.max(-2.5F, Math.min(2.5F, diff));
		}
		this.yBodyRot = this.yRot;
		if (target != null && bungee == null && bungeeCd <= 0 && dh < 3.5 && !sinking()) dropBungee();
	}

	/** You, if you're near and it can see you; else a villager; else nobody. */
	private void pickTarget() {
		if (target != null && (!target.isAlive() || target.removed || horiz(target) > 64.0)) target = null;
		Player p = this.world.getClosestPlayerToEntity(this, 56.0);
		if (p != null && p.isAlive() && p.getGamemode().hasHostileMobs() && horiz(p) < 48.0) { target = p; return; }
		if (target instanceof Player) target = null;
		if (target != null) return;
		AABBd box = new AABBd(this.x - 40, this.y - 40, this.z - 40, this.x + 40, this.y + 8, this.z + 40);
		double best = Double.MAX_VALUE;
		for (MobVillager v : this.world.getEntitiesWithinAABB(MobVillager.class, box)) {
			if (!v.isAlive() || v instanceof MobCultist || v.vehicle != null) continue;
			double d = horiz(v);
			if (d < best) { best = d; target = v; }
		}
	}

	private double horiz(Entity e) { double dx = e.x - this.x, dz = e.z - this.z; return Math.sqrt(dx * dx + dz * dz); }

	/** Whether there's open air all the way down from the gondola to above its head: a roof keeps it off you. */
	private boolean clearDown(Entity t) {
		int x = MathHelper.floor(t.x), z = MathHelper.floor(t.z);
		for (int y = MathHelper.floor(t.bb.maxY) + 1; y < MathHelper.floor(this.y); y++)
			if (!this.world.isAirBlock(x, y, z)) return false;
		return true;
	}

	private void dropBungee() {
		if (!target.onGround || !clearDown(target)) { bungeeCd = 40; return; }
		double groundY = target.bb.minY;
		MobBungee b = new MobBungee(this.world);
		b.hangFrom(this, target, target.x, target.z, groundY, this.y - 0.1);
		this.world.entityJoinedWorld(b);
		bungee = b;
		bungeeCd = 260 + this.random.nextInt(160);
	}

	/** The bungee is back aboard (or lost). */
	void bungeeDone(MobBungee b) { if (bungee == b) bungee = null; }

	/** It lifts a little as his weight leaves it, and settles again. */
	void lurch(double dy) { this.yd += dy; }

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (attacker instanceof MobCultist || attacker instanceof MobBlimp) return false;
		if (type == DamageType.FIRE) damage *= 2;                          // hides and tar: it burns
		if (type == DamageType.FALL) return false;
		return super.hurt(attacker, damage, type);
	}

	@Override
	public void onDeath(Entity attacker) {
		if (!this.world.isClientSide) {
			if (bungee != null) bungee.cut();
			// the balloon bursts; the pilot tumbles out of the gondola
			this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 2.5F, 0.5F);
			for (int i = 0; i < 24; i++)
				this.world.spawnParticle(i % 3 == 0 ? "explode" : "largesmoke", this.x + (this.random.nextDouble() - 0.5) * 4.0, this.y + 2.5 + this.random.nextDouble() * 3.0,
					this.z + (this.random.nextDouble() - 0.5) * 4.0, 0, 0.1, 0, 0, false);
			MobCultist pilot = new MobCultist(this.world);
			pilot.setRank(MobCultist.ACOLYTE);
			pilot.setPos(this.x, this.y + 0.5, this.z);
			pilot.xd = (this.random.nextDouble() - 0.5) * 0.4; pilot.zd = (this.random.nextDouble() - 0.5) * 0.4;
			if (persistentSpawn) pilot.setPersistent();
			this.world.entityJoinedWorld(pilot);
		}
		super.onDeath(attacker);
	}

	@Override
	protected void dropDeathItems() {
		int x = MathHelper.floor(this.x), y = MathHelper.floor(this.y), z = MathHelper.floor(this.z);
		this.world.dropItem(x, y, z, new ItemStack(Items.LEATHER, 3 + this.random.nextInt(4)));
		this.world.dropItem(x, y, z, new ItemStack(Items.STRING, 2 + this.random.nextInt(4)));
		if (Flaying.villagerSkin != null && this.random.nextInt(2) == 0) this.world.dropItem(x, y, z, new ItemStack(Flaying.villagerSkin, 1 + this.random.nextInt(2)));
		if (Flaying.sphereShard != null && this.random.nextInt(3) == 0) this.world.dropItem(x, y, z, new ItemStack(Flaying.sphereShard, 1));
		ItemStack note = ItemSpheristNote.random(this.random);
		if (note != null) this.world.dropItem(x, y, z, note);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("BlimpKeep", persistentSpawn);
		tag.putBoolean("BlimpLifted", lifted);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		persistentSpawn = tag.getBoolean("BlimpKeep");
		lifted = tag.getBoolean("BlimpLifted");
	}
}
