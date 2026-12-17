package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.monster.MobMonster;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The Hauler (working name): the cult's other beast of burden, four-legged, hulking and golem-like, its head hung
 * low in front with a heavy nose (tools/hauler_art.py). It carries a big sack roped onto its back and wears a harness
 * collar with rings for reins - for the rider it will carry later; for now it goes about alone. Each one is made of
 * something: corpse flesh, mossy stone, fired clay, riveted iron or root-bound mud; and each has one of four forms:
 * the Hauler itself, the Brute (an ape-like knuckle-walker), the Crawler (low and wide as a tortoise) or the
 * Strider (tall on long legs). Both ride in synced bytes.
 *
 * It fights by ramming: it drops its head (a wind-up you can see), then drives it up and through whatever is in
 * front of it, throwing it back and into the air. It leaves the cult's own alone.
 *
 * State for the renderer rides in the skin variant: bit 0 lowering its head, bit 1 ramming.
 */
public class MobHauler extends MobMonster {
	private static final int RAM_WIND = 12, RAM_HIT = RAM_WIND + 1, RAM_END = RAM_WIND + 9;
	/** What it is made of: 0 flesh, 1 stone, 2 clay, 3 iron, 4 mud. */
	public static final int KINDS = 5;
	private static final int DATA_KIND = 16;
	/** Its shape: 0 Hauler, 1 Brute, 2 Crawler, 3 Strider; and each one's hitbox (width, height). */
	public static final int FORMS = 4;
	private static final int DATA_FORM = 17;
	private static final float[][] SIZE = {{1.9F, 2.4F}, {2.0F, 2.5F}, {2.0F, 1.8F}, {1.4F, 3.3F}};
	private int sizedFor = -1;
	private int ram;
	private int lastStride = Integer.MIN_VALUE;

	public MobHauler(World world) {
		super(world);
		this.footSize = 1.0F;                                             // it steps up a block without breaking stride
		this.muteStepSounds = true;                                       // its own steps, on its own footfalls (see tick)
		this.moveSpeed = 0.6F;
		this.attackStrength = 8;
		this.entityData.set(DATA_KIND, (byte) this.random.nextInt(KINDS));
		this.entityData.set(DATA_FORM, (byte) this.random.nextInt(FORMS));
		fitSize();
		this.setHealthRaw(this.getMaxHealth());
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_KIND, (byte) 0, Byte.class);
		this.entityData.define(DATA_FORM, (byte) 0, Byte.class);
	}

	public int form() { return Math.floorMod(this.entityData.getByte(DATA_FORM), FORMS); }

	private void fitSize() {
		int f = form();
		if (f != sizedFor) { sizedFor = f; this.setSize(SIZE[f][0], SIZE[f][1]); }
	}

	public int kind() { return Math.floorMod(this.entityData.getByte(DATA_KIND), KINDS); }

	@Override public int getMaxHealth() { return 100; }
	@Override protected boolean canDespawn() { return false; }
	@Override public int getMaxSpawnedInChunk() { return 1; }
	// for now it shares the Bearer's voice (spliced from real ravager sounds)
	@Override public String getLivingSound() { return this.getHealth() < 30 ? "btavillagers:bearer_lowhp" : "btavillagers:bearer_idle"; }
	@Override protected String getHurtSound() { return "btavillagers:bearer_hurt"; }
	@Override protected String getDeathSound() { return "btavillagers:bearer_death"; }
	@Override protected float getSoundVolume() { return 1.3F; }
	@Override public int getAmbientSoundInterval() { return 120; }

	public boolean lowering() { return (this.getSkinVariant() & 1) != 0; }
	public boolean ramming() { return (this.getSkinVariant() & 2) != 0; }

	/** Knockback hardly moves it. */
	@Override
	public void knockBack(Entity attacker, int damage, double dx, double dz) {
		double xd = this.xd, yd = this.yd, zd = this.zd;
		super.knockBack(attacker, damage, dx, dz);
		this.xd = xd + (this.xd - xd) * 0.2; this.yd = yd + (this.yd - yd) * 0.3; this.zd = zd + (this.zd - zd) * 0.2;
	}

	@Override
	public void tick() {
		fitSize();                                                        // (the client learns its form after it is made)
		super.tick();
		if (this.world.isClientSide) return;
		// a footstep each time a foot comes down (two to a stride of the walk animation)
		int stride = MathHelper.floor(this.walkAnimPos * 0.6662F / (float) Math.PI);
		if (stride != lastStride) {
			if (lastStride != Integer.MIN_VALUE && this.walkAnimSpeed > 0.12F && this.onGround)
				this.world.playSoundAtEntity(null, this, "btavillagers:bearer_step", 0.6F + this.walkAnimSpeed * 0.5F, 1.05F + this.random.nextFloat() * 0.2F);
			lastStride = stride;
		}
		if (ram > 0) {
			ram++;
			Entity t = this.getTarget();
			if (t != null && ram < RAM_WIND) this.lookAt(t, 30.0F, 30.0F);  // squares up to you while its head goes down
			if (ram == RAM_HIT) doRam();
			if (ram >= RAM_END) ram = 0;
		}
		int v = (ram > 0 && ram < RAM_HIT ? 1 : 0) | (ram >= RAM_HIT ? 2 : 0);
		if (this.getSkinVariant() != v) this.setSkinVariant(v);
	}

	@Override
	protected void attackEntity(Entity target, float distance) {
		if (ram == 0 && this.attackTime <= 0 && distance < 3.4F && Math.abs(target.y - this.y) < 2.5) {
			ram = 1;
			this.attackTime = 34;
			this.world.playSoundAtEntity(null, this, "btavillagers:bearer_slam_raise", 1.2F, 1.15F);
		}
	}

	/** Its head comes up through whatever is in front of it. */
	private void doRam() {
		double a = Math.toRadians(this.yBodyRot);
		double px = this.x - Math.sin(a) * 1.9, pz = this.z + Math.cos(a) * 1.9;
		AABBd box = new AABBd(px - 1.4, this.y - 0.5, pz - 1.4, px + 1.4, this.y + 2.6, pz + 1.4);
		boolean hit = false;
		for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
			if (!(e instanceof Mob) || !e.isAlive()) continue;
			if (e instanceof MobCultist || e instanceof MobFilth || e instanceof MobBearer || e instanceof MobBearerRider) continue;
			e.hurt(this, e == this.getTarget() ? this.attackStrength : 5, DamageType.COMBAT);
			double dx = e.x - this.x, dz = e.z - this.z, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
			e.xd += dx / d * 1.1; e.zd += dz / d * 1.1; e.yd += 0.55;
			hit = true;
		}
		this.world.playSoundAtEntity(null, this, "btavillagers:bearer_slam", hit ? 1.4F : 0.8F, 1.2F);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("Kind", kind());
		tag.putInt("Form", form());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.containsKey("Kind")) this.entityData.set(DATA_KIND, (byte) Math.floorMod(tag.getInteger("Kind"), KINDS));
		this.entityData.set(DATA_FORM, (byte) (tag.containsKey("Form") ? Math.floorMod(tag.getInteger("Form"), FORMS) : 0));
		fitSize();
		ram = 0;
	}
}
