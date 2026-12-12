package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.MobFlying;
import net.minecraft.core.entity.monster.Enemy;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The Sphere: the cult's god, a ball of stitched villager flesh. Summon it (/summon btavillagers:sphere) and the
 * ritual begins: six acolytes appear in a ring around a flickering spark and chant it into being. Red power streams
 * from them while it swells through its stages - kill every chanter and the half-made god bursts; let the chant
 * finish and its eyes open.
 *
 * Awake, it hovers and pulses, invulnerable no longer: it drifts after whoever it has fixed on, strikes anything
 * it touches, and its heartbeat carries. Kill it for the Sphere's Shard.
 *
 * Its growth lives in the skin variant (synced to every watcher): 0-100 while manifesting, 101 awake.
 */
public class MobSphere extends MobFlying implements Enemy {
	public static final int AWAKE = 101;
	public static final int DYING = 134;                                 // the collapse: ~4.4s of coming apart
	/** Six chanters, about 15 seconds: each live chanter advances the ritual one step a tick. */
	private static final int TOTAL = 6 * 300;
	private static final int RING = 6;

	private int progress;
	private boolean started;
	private int lastStage;

	public MobSphere(World world) {
		super(world);
		this.setTextureIdentifier(Villagers.MOD_ID, "sphere");
		this.setSize(3.8F, 3.8F);
		this.setHealthRaw(this.getMaxHealth());
	}

	public boolean isRitual() { return this.getSkinVariant() <= 100; }

	/** Where the k-th inbound flesh clot is on its journey: 0 far out, 1 bound onto the god. The renderer draws
	 *  them by this and the client's dust bursts where they strike, so both work from the same clock. */
	public static float globPhase(int k, float t) {
		float p = t * (0.0065F + 0.0018F * (k % 3)) + k * 0.371F;
		return p - (float) Math.floor(p);
	}
	public float growth() { return Math.min(100, this.getSkinVariant()) / 100.0F; }

	@Override public int getMaxHealth() { return 100; }
	@Override protected boolean canDespawn() { return false; }
	@Override public String getLivingSound() { return null; }

	/** Awake, the god turns its face to whoever is nearest, slow and certain. */
	@Override
	protected void updateAI() {
		if (isRitual()) return;
		Player q = this.world.getClosestPlayerToEntity(this, 16.0);
		if (q == null || !q.getGamemode().hasHostileMobs()) return;
		float want = (float) Math.toDegrees(Math.atan2(q.z - this.z, q.x - this.x)) - 90.0F;
		float diff = want - this.yRot;
		while (diff > 180.0F) diff -= 360.0F;
		while (diff < -180.0F) diff += 360.0F;
		this.yRot += Math.max(-4.0F, Math.min(4.0F, diff * 0.12F));
	}

	/** Nothing wounds the Sphere while it is still being chanted into the world - stop the chanters instead. */
	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (isRitual()) return false;
		if (this.getSkinVariant() >= DYING) return false;               // already coming apart
		if (!this.world.isClientSide && this.getHealth() - damage <= 0) {
			// the killing blow does not drop it - it unknits
			this.setHealthRaw(1);
			this.setSkinVariant(DYING);
			this.dyingTicks = 0;
			this.world.playSoundAtEntity(null, this, "btavillagers:voice_death", 2.5F, 1.0F);
			return false;
		}
		boolean did = super.hurt(attacker, damage, type);
		if (did && !this.world.isClientSide) {
			int bucket = (this.getHealth() * 4 - 1) / this.getMaxHealth();
			if (bucket < lastBucket && bucket >= 0) {                    // each quarter torn off, it answers
				lastBucket = bucket;
				this.world.playSoundAtEntity(null, this, "btavillagers:voice_hurt", 2.2F,
					0.92F + this.world.rand.nextFloat() * 0.12F);
				if (bucket == 2) speak("\u00a74\u00a7oYOU CUT WHAT CANNOT BLEED DRY.");
				if (bucket == 1) speak("\u00a74\u00a7oI HAVE WORN TEN THOUSAND FACES. YOURS WILL KEEP.");
				if (bucket == 0) speak("\u00a74\u00a7oTHE STARS ARE FALLING. SO WILL YOU.");
			}
		}
		return did;
	}

	/** Four and a half seconds of coming apart, then the burst and the quiet. */
	private void tickDying() {
		this.xd = 0; this.zd = 0; this.yd = -0.002;
		dyingTicks++;
		if (dyingTicks >= 88) {
			speak("\u00a77\u00a7oThe Sphere unknits. The sky forgets it.");
			this.world.playSoundAtEntity(null, this, "btavillagers:heart_stop", 2.0F, 0.7F);
			int bx = (int) Math.floor(this.x), by = (int) Math.floor(this.y), bz = (int) Math.floor(this.z);
			if (Flaying.sphereShard != null) this.world.dropItem(bx, by, bz, new ItemStack(Flaying.sphereShard, 1));
			if (Flaying.fleshRaw != null) this.world.dropItem(bx, by, bz, new ItemStack(Flaying.fleshRaw, 6));
			this.world.dropItem(bx, by, bz, new ItemStack(net.minecraft.core.item.Items.BONE, 3));
			this.remove();
		}
	}

	private java.util.List<MobCultist> chanters() {
		AABBd box = new AABBd(this.x - 9, this.y - 5, this.z - 9, this.x + 9, this.y + 5, this.z + 9);
		java.util.List<MobCultist> out = new java.util.ArrayList<>();
		for (MobCultist c : this.world.getEntitiesWithinAABB(MobCultist.class, box))
			if (c.isAlive() && c.rank() != MobCultist.FLAYER) out.add(c);
		return out;
	}

	/** The ring of six acolytes, placed on the ground around the spark, already chanting. */
	/** Straight to the fight: no ritual, no faithful - the god is simply here, and awake. */
	public void awakenNow() {
		started = true;
		progress = TOTAL;
		lastStage = 4;
		this.setSkinVariant(AWAKE);
		this.setHealthRaw(this.getMaxHealth());
		this.world.playSoundAtEntity(null, this, "btavillagers:awaken", 2.0F, 1.0F);
		this.world.playSoundAtEntity(null, this, "btavillagers:voice_awaken", 2.5F, 1.0F);
		speak("\u00a74\u00a7lI  A M  M A D E  W H O L E");
	}

	private void gatherTheFaithful() {
		for (int i = 0; i < RING; i++) {
			double a = Math.PI * 2 * i / RING;
			double cx = this.x + Math.cos(a) * 5, cz = this.z + Math.sin(a) * 5;
			int gy = this.world.getHeightValue((int) Math.floor(cx), (int) Math.floor(cz));
			double cy = Math.abs(gy - this.y) <= 5 ? gy : this.y;
			MobCultist c = new MobCultist(this.world);
			c.moveTo(cx, cy, cz, (float) Math.toDegrees(a) + 90F, 0);
			c.spawnInit();
			c.setRank(MobCultist.ACOLYTE);
			c.setPersistent();
			this.world.entityJoinedWorld(c);
		}
	}

	@Override
	public void tick() {
		super.tick();
		// In BTA singleplayer the one world has isClientSide false, so the fx must run on whichever
		// side ticks: particles are a no-op on a dedicated server, and SphereDread is plain state.
		clientDust();
		if (this.world.isClientSide) return;
		if (this.getSkinVariant() >= DYING) { tickDying(); return; }
		if (isRitual()) {
			this.xd = 0; this.zd = 0; this.yd = 0;                      // the spark hangs where it was called
			if (!started) {
				started = true;
				gatherTheFaithful();
				this.world.playSoundAtEntity(null, this, "btavillagers:heartbeat", 1.0F, 0.5F);
				speak("\u00a78\u00a7oSomething beneath the world turns its face toward you.");
			}
			int alive = chanters().size();
			if (alive > 0) {
				progress = Math.min(TOTAL, progress + alive);
				int variant = Math.min(100, progress * 100 / TOTAL);
				int stage = variant / 25;
				if (stage > lastStage && variant < 100) {               // each quarter, the heart beats louder
					lastStage = stage;
					this.world.playSoundAtEntity(null, this, "btavillagers:heartbeat", 1.2F, 0.55F + 0.15F * stage);
				}
				if (this.tickCount % 48 == 0)
					this.world.playSoundAtEntity(null, this, "btavillagers:chant", 1.8F, 0.9F + this.world.rand.nextFloat() * 0.1F);
				if (variant != this.getSkinVariant()) this.setSkinVariant(variant);
				if (variant >= 100) {                                   // the eyes open
					this.setSkinVariant(AWAKE);
					this.setHealthRaw(this.getMaxHealth());
					this.world.playSoundAtEntity(null, this, "btavillagers:awaken", 2.0F, 1.0F);
					this.world.playSoundAtEntity(null, this, "btavillagers:voice_awaken", 2.5F, 1.0F);
					speak("\u00a74\u00a7lI  A M  M A D E  W H O L E");
				}
			} else if (this.tickCount > 60) {                           // the chant broken: the half-made god bursts
				this.world.playSoundAtEntity(null, this, "mob.slimeattack", 1.2F, 0.5F);
				int bx = (int) Math.floor(this.x), by = (int) Math.floor(this.y), bz = (int) Math.floor(this.z);
				if (Flaying.fleshRaw != null) this.world.dropItem(bx, by, bz, new ItemStack(Flaying.fleshRaw, 4));
				this.world.dropItem(bx, by, bz, new ItemStack(net.minecraft.core.item.Items.BONE, 3));
				this.remove();
			}
			return;
		}
		if (SphereCutscene.active()) {                                   // it does not hunt while it speaks
			this.xd = 0; this.zd = 0;
			this.yd = Math.sin((this.tickCount) * 0.045) * 0.02;
			return;
		}
		// awake: hover with a slow bob, drift after its quarry, strike what it touches
		this.yd = Math.sin((this.tickCount) * 0.045) * 0.02;
		Player quarry = this.world.getClosestPlayerToEntity(this, 16.0);
		if (quarry != null && !quarry.getGamemode().hasHostileMobs()) quarry = null;
		if (quarry != null) {
			double dx = quarry.x - this.x, dz = quarry.z - this.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d > 4) { this.xd += dx / d * 0.004; this.zd += dz / d * 0.004; }
			this.xd *= 0.96; this.zd *= 0.96;
			if (this.attackTime <= 0 && this.distanceTo(quarry) < 3.4F) {
				this.attackTime = 24;
				quarry.hurt(this, 6, DamageType.COMBAT);
			}
		}
		if (this.attackTime > 0) this.attackTime--;
		if (this.tickCount % 50 == 0)
			this.world.playSoundAtEntity(null, this, "btavillagers:heartbeat", 0.9F, 0.55F);
		if (this.tickCount % 420 == 137) {                               // it leaks whispers while it hunts
			this.world.playSoundAtEntity(null, this, "btavillagers:whisper", 0.8F,
				0.85F + this.world.rand.nextFloat() * 0.2F);
			if (this.world.rand.nextInt(3) == 0) speak(WHISPERS[this.world.rand.nextInt(WHISPERS.length)]);
		}
	}

	private int seenVariant = -1;
	private int dyingTicks = 0;
	private int lastBucket = 3;
	private static final String[] WHISPERS = {
		"\u00a78\u00a7oit is counting your heartbeats",
		"\u00a78\u00a7othe sky is a wound it remembers",
		"\u00a78\u00a7oyour flesh is a borrowed coat"};

	/** The god's words reach everyone close enough to be in its story. */
	private void speak(String line) {
		for (Player p : this.world.players)
			if (this.distanceTo(p) < 48.0F) p.sendMessage(line);
	}


	/** The manifestation, as those watching see it: red climbing the god in three arms, dust dragged in off the
	 *  ground, a burst wherever a clot of flesh strikes home - and when the eyes open, a ring of red and a blast. */
	private void clientDust() {
		SphereDread.poke(this);                                          // the sky and the boss bar watch through this
		int v = this.getSkinVariant();
		if (seenVariant != -1 && seenVariant < DYING && v >= DYING) SphereDread.markDying();
		if (v >= DYING) {                                                // the unknitting: dust pulled back in
			seenVariant = v;
			for (int i = 0; i < 3; i++) {
				double ang = this.world.rand.nextDouble() * Math.PI * 2, d = 2.2 + this.world.rand.nextDouble() * 2.2;
				this.world.spawnParticle("reddust", this.x + Math.cos(ang) * d,
					this.y + this.world.rand.nextDouble() * 3.6, this.z + Math.sin(ang) * d, 0.0, 0.0, 0.0, 0, false);
			}
			this.world.spawnParticle("smoke", this.x + (this.world.rand.nextDouble() - 0.5) * 2.0,
				this.y + 3.0 + this.world.rand.nextDouble(), this.z + (this.world.rand.nextDouble() - 0.5) * 2.0,
				0.0, 0.07, 0.0, 0, false);
			return;
		}
		if (seenVariant != -1 && seenVariant <= 100 && v == AWAKE) {
			SphereDread.flash();
			SphereCutscene.begin(this);                                   // "FALL."
			for (int i = 0; i < 48; i++) {
				double ang = Math.PI * 2 * i / 48;
				this.world.spawnParticle("reddust", this.x + Math.cos(ang) * 2.3, this.y + 1.9,
					this.z + Math.sin(ang) * 2.3, 0.0, 0.0, 0.0, 0, false);
			}
			for (int i = 0; i < 14; i++)
				this.world.spawnParticle("explode", this.x + (this.world.rand.nextDouble() - 0.5) * 3.5,
					this.y + this.world.rand.nextDouble() * 3.5, this.z + (this.world.rand.nextDouble() - 0.5) * 3.5,
					0.0, 0.05, 0.0, 0, false);
			this.world.spawnParticle("hugeexplosion", this.x, this.y + 1.9, this.z, 0.0, 0.0, 0.0, 0, false);
		}
		seenVariant = v;
		float s = growth();
		if (isRitual()) {
			double a = this.tickCount * 0.22;
			double r = 1.0 + 1.8 * s;
			for (int k = 0; k < 3; k++) {                                // three arms of red winding up the god
				double ang = a + k * (Math.PI * 2 / 3);
				this.world.spawnParticle("reddust", this.x + Math.cos(ang) * r,
					this.y + 0.4 + s * 2.6 * (0.5 + 0.5 * Math.sin(this.tickCount * 0.07 + k * 2.1)),
					this.z + Math.sin(ang) * r, 0.0, 0.0, 0.0, 0, false);
			}
			if (this.tickCount % 2 == 0) {                               // dust dragged in off the ground
				double ang = this.world.rand.nextDouble() * Math.PI * 2;
				double d = 4.0 + this.world.rand.nextDouble() * 1.5;
				this.world.spawnParticle("explode", this.x + Math.cos(ang) * d,
					this.y + 0.2 + this.world.rand.nextDouble() * 0.6, this.z + Math.sin(ang) * d,
					-Math.cos(ang) * 0.09, 0.03, -Math.sin(ang) * 0.09, 0, false);
			}
			float t = this.tickCount;
			for (int k = 0; k < 7; k++) {                                // a clot strikes home
				if (globPhase(k, t) < globPhase(k, t - 1.0F)) {
					double ang = k * 2.39996F + 6.0;
					double rr = 1.9 * (0.08 + 0.92 * s);
					double bx = this.x + Math.cos(ang) * rr * 0.9, bz = this.z + Math.sin(ang) * rr * 0.9;
					for (int i = 0; i < 5; i++)
						this.world.spawnParticle("reddust", bx + (this.world.rand.nextDouble() - 0.5) * 0.6,
							this.y + 1.9 + (this.world.rand.nextDouble() - 0.5) * 0.6,
							bz + (this.world.rand.nextDouble() - 0.5) * 0.6, 0.0, 0.0, 0.0, 0, false);
					this.world.spawnParticle("explode", bx, this.y + 1.9, bz, 0.0, 0.02, 0.0, 0, false);
				}
			}
		} else if (this.tickCount % 4 == 0) {
			this.world.spawnParticle("reddust", this.x + (this.world.rand.nextDouble() - 0.5) * 3,
				this.y + this.world.rand.nextDouble() * 3, this.z + (this.world.rand.nextDouble() - 0.5) * 3, 0.0, 0.0, 0.0, 0, false);
		}
	}

	/** The god comes apart: its heart stops, and among the flesh lies the Sphere's Shard. */
	@Override
	public void onDeath(Entity attacker) {
		super.onDeath(attacker);
		if (this.world.isClientSide) return;
		this.world.playSoundAtEntity(null, this, "btavillagers:heart_stop", 1.5F, 0.8F);
		int bx = (int) Math.floor(this.x), by = (int) Math.floor(this.y), bz = (int) Math.floor(this.z);
		if (Flaying.sphereShard != null) this.world.dropItem(bx, by, bz, new ItemStack(Flaying.sphereShard, 1));
		if (Flaying.fleshRaw != null) this.world.dropItem(bx, by, bz, new ItemStack(Flaying.fleshRaw, 6));
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("RitualProgress", progress);
		tag.putBoolean("RitualStarted", started);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		progress = tag.getInteger("RitualProgress");
		started = tag.getBoolean("RitualStarted");
		lastStage = Math.min(100, progress * 100 / TOTAL) / 25;
	}
}
