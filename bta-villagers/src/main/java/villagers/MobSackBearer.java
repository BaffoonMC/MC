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
 * Sack Bearers: more of the cult's stitched giants, made like the Bearer (tools/sack_bearer_art.py) but each to its
 * own shape, a great sack on its back where the Bearer has its saddle and no one riding it:
 *  - the Hunchback, bent double under its sack, dragging its fists - it pounds the ground with both;
 *  - the Stout, short and enormously broad, and the Lanky, tall and thin - both bring a stake down like the Bearer.
 * Each wears one of the Bearer's four heads, and the two with stakes carry one of four heads on them.
 *
 * Its form, head and trophy ride in synced bytes; bit 0 of the skin variant tells the renderer it is winding up.
 */
public class MobSackBearer extends MobMonster {
	public static final int FORMS = 3, HEADS = 4, TROPHIES = 4;
	public static final int HUNCHBACK = 0, STOUT = 1, LANKY = 2;
	private static final int DATA_FORM = 16, DATA_HEAD = 17, DATA_TROPHY = 18;
	private static final float[][] SIZE = {{2.0F, 2.8F}, {2.4F, 3.3F}, {1.4F, 4.4F}};
	private static final int WIND = 14;
	private int slam, sizedFor = -1;
	private int lastStride = Integer.MIN_VALUE;

	public MobSackBearer(World world) {
		super(world);
		this.entityData.set(DATA_FORM, (byte) this.random.nextInt(FORMS));
		this.entityData.set(DATA_HEAD, (byte) this.random.nextInt(HEADS));
		this.entityData.set(DATA_TROPHY, (byte) this.random.nextInt(TROPHIES));
		fitSize();
		this.footSize = 1.0F;
		this.muteStepSounds = true;
		this.moveSpeed = 0.55F;
		this.attackStrength = 9;
		this.setHealthRaw(this.getMaxHealth());
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_FORM, (byte) 0, Byte.class);
		this.entityData.define(DATA_HEAD, (byte) 0, Byte.class);
		this.entityData.define(DATA_TROPHY, (byte) 0, Byte.class);
	}

	public int form() { return Math.floorMod(this.entityData.getByte(DATA_FORM), FORMS); }
	public int headVariant() { return Math.floorMod(this.entityData.getByte(DATA_HEAD), HEADS); }
	public int trophy() { return form() == HUNCHBACK ? 0 : Math.floorMod(this.entityData.getByte(DATA_TROPHY), TROPHIES); }
	public boolean windingUp() { return (this.getSkinVariant() & 1) != 0; }

	private void fitSize() {
		int f = form();
		if (f != sizedFor) { sizedFor = f; this.setSize(SIZE[f][0], SIZE[f][1]); }
	}

	@Override public int getMaxHealth() { return form() == STOUT ? 150 : form() == LANKY ? 100 : 120; }
	@Override protected boolean canDespawn() { return false; }
	@Override public int getMaxSpawnedInChunk() { return 1; }
	// the Bearer's own voice (spliced from real ravager sounds)
	@Override public String getLivingSound() { return this.getHealth() < 40 ? "btavillagers:bearer_lowhp" : "btavillagers:bearer_idle"; }
	@Override protected String getHurtSound() { return "btavillagers:bearer_hurt"; }
	@Override protected String getDeathSound() { return "btavillagers:bearer_death"; }
	@Override protected float getSoundVolume() { return 1.4F; }
	@Override public int getAmbientSoundInterval() { return 110; }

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
		// a footstep each time a foot comes down (BearerGait: twice a stride)
		int stride = MathHelper.floor(this.walkAnimPos * 0.45F / (float) Math.PI);
		if (stride != lastStride) {
			if (lastStride != Integer.MIN_VALUE && this.walkAnimSpeed > 0.12F && this.onGround)
				this.world.playSoundAtEntity(null, this, "btavillagers:bearer_step", 0.7F + this.walkAnimSpeed * 0.6F, (form() == LANKY ? 1.1F : 0.9F) + this.random.nextFloat() * 0.2F);
			lastStride = stride;
		}
		this.moveSpeed = form() == LANKY ? 0.7F : form() == STOUT ? 0.45F : 0.55F;
		if (slam > 0) {
			Entity t = this.getTarget();
			if (t != null) this.lookAt(t, 30.0F, 30.0F);
			if (++slam >= WIND) doSlam();
		}
		int v = slam > 0 ? 1 : 0;
		if (this.getSkinVariant() != v) this.setSkinVariant(v);
	}

	@Override
	protected void attackEntity(Entity target, float distance) {
		float reach = form() == LANKY ? 4.6F : 3.8F;
		if (slam == 0 && this.attackTime <= 0 && distance < reach && Math.abs(target.y - this.y) < 3.0) {
			slam = 1;
			this.attackTime = 40;
			this.world.playSoundAtEntity(null, this, "btavillagers:bearer_slam_raise", 1.4F, 1.0F);
		}
	}

	/** The stake - or the Hunchback's two fists - comes down on whatever is in front of it. */
	private void doSlam() {
		slam = 0;
		double reach = form() == LANKY ? 2.8 : 2.1;
		double a = Math.toRadians(this.yBodyRot);
		double px = this.x - Math.sin(a) * reach, pz = this.z + Math.cos(a) * reach;
		AABBd box = new AABBd(px - 1.8, this.y - 1, pz - 1.8, px + 1.8, this.y + 3, pz + 1.8);
		for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
			if (!(e instanceof Mob) || !e.isAlive()) continue;
			if (e instanceof MobCultist || e instanceof MobFilth || e instanceof MobBearer || e instanceof MobBearerRider
				|| e instanceof MobHauler || e instanceof MobSackBearer) continue;
			e.hurt(this, e == this.getTarget() ? this.attackStrength : 5, DamageType.COMBAT);
			double dx = e.x - this.x, dz = e.z - this.z, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
			e.xd += dx / d * 0.7; e.zd += dz / d * 0.7; e.yd += 0.45;
		}
		for (int i = 0; i < 20; i++)
			this.world.spawnParticle(i % 3 == 0 ? "reddust" : "smoke", px + (this.random.nextDouble() - 0.5) * 2.2, this.y + 0.1, pz + (this.random.nextDouble() - 0.5) * 2.2, 0, 0.05, 0, 0, false);
		this.world.playSoundAtEntity(null, this, "btavillagers:bearer_slam", 1.8F, form() == STOUT ? 0.85F : 1.0F);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("Form", form());
		tag.putInt("Head", headVariant());
		tag.putInt("Trophy", Math.floorMod(this.entityData.getByte(DATA_TROPHY), TROPHIES));
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.containsKey("Form")) this.entityData.set(DATA_FORM, (byte) Math.floorMod(tag.getInteger("Form"), FORMS));
		if (tag.containsKey("Head")) this.entityData.set(DATA_HEAD, (byte) Math.floorMod(tag.getInteger("Head"), HEADS));
		if (tag.containsKey("Trophy")) this.entityData.set(DATA_TROPHY, (byte) Math.floorMod(tag.getInteger("Trophy"), TROPHIES));
		fitSize();
		slam = 0;
	}
}
