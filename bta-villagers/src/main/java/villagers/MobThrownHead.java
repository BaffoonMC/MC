package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * A dead villager's head, pulled out of a Hunchback's sack (MobSackBearer) and thrown. It tumbles through the air
 * (falling as anything thrown does) and hits whatever it meets hard, with a spray of blood; or it lands, rolls to a
 * stop and lies there staring for a while before it is gone. Which head it is rides in byte 16 (the four heads the
 * Bearers carry; drawn from thrown_head/N.png); byte 17 is set once it has landed.
 */
public class MobThrownHead extends Mob {
	private static final int DATA_HEAD = 16, DATA_LANDED = 17;
	private Mob thrower;
	private int life, lying;
	/** Its own way through the air: a thrown thing slows far less than a creature walking does. */
	private double vx, vz;

	public MobThrownHead(World world) {
		super(world);
		this.setSize(0.5F, 0.55F);
		this.heightOffset = 0.0F;
		this.setHealthRaw(this.getMaxHealth());
	}

	public static MobThrownHead thrown(World world, Mob by, int head, double x, double y, double z, double xd, double yd, double zd) {
		MobThrownHead h = new MobThrownHead(world);
		h.thrower = by;
		h.entityData.set(DATA_HEAD, (byte) head);
		h.moveTo(x, y, z, by.yRot, 0.0F);
		h.xd = xd; h.yd = yd; h.zd = zd; h.vx = xd; h.vz = zd;
		return h;
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_HEAD, (byte) 0, Byte.class);
		this.entityData.define(DATA_LANDED, (byte) 0, Byte.class);
	}

	public int head() { return Math.floorMod(this.entityData.getByte(DATA_HEAD), 4); }
	public boolean landed() { return this.entityData.getByte(DATA_LANDED) != 0; }
	public int age() { return this.tickCount; }

	@Override public int getMaxHealth() { return 1; }
	@Override protected boolean canDespawn() { return true; }
	@Override protected void updateAI() {}
	@Override public boolean isPushable() { return false; }
	@Override public void push(Entity other) {}
	@Override public void knockBack(Entity e, int damage, double dx, double dz) {}
	@Override protected void causeFallDamage(float distance) {}
	@Override public String getLivingSound() { return null; }
	@Override protected String getHurtSound() { return null; }
	@Override protected String getDeathSound() { return null; }
	@Override protected void dropDeathItems() {}
	@Override public boolean hurt(Entity attacker, int damage, DamageType type) { return false; }
	@Override public boolean interact(Player p) { return false; }

	@Override
	public void tick() {
		boolean flying = !this.world.isClientSide && !landed();
		if (flying) { this.xd = vx; this.zd = vz; }
		super.tick();                                                     // flies and falls as a thrown thing does
		if (flying) { vx *= 0.99; vz *= 0.99; }
		if (this.world.isClientSide) return;
		life++;
		if (!landed()) {
			AABBd box = new AABBd(this.x - 0.45, this.y - 0.1, this.z - 0.45, this.x + 0.45, this.y + 0.65, this.z + 0.45);
			for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
				if (!(e instanceof Mob) || !e.isAlive() || e == thrower || e instanceof MobThrownHead) continue;
				if (e instanceof MobCultist || e instanceof MobFilth || e instanceof MobBearer || e instanceof MobBearerRider
					|| e instanceof MobHauler || e instanceof MobSackBearer) continue;
				e.hurt(thrower != null ? thrower : this, 5, DamageType.COMBAT);
				double l = Math.max(0.05, Math.sqrt(this.xd * this.xd + this.zd * this.zd));
				e.xd += this.xd / l * 0.5; e.zd += this.zd / l * 0.5; e.yd += 0.25;
				splat(14);
				this.world.playSoundAtEntity(null, this, "btavillagers:bearer_slam", 0.9F, 1.6F);
				this.remove();
				return;
			}
			if (this.onGround || this.horizontalCollision) {                // down: a wet thud, and it rolls to a stop
				this.entityData.set(DATA_LANDED, (byte) 1);
				splat(6);
				this.world.playSoundAtEntity(null, this, "btavillagers:bearer_step", 0.8F, 1.5F);
			}
			if (life > 100) this.remove();
		} else if (++lying > 140) {
			splat(4);
			this.remove();
		}
	}

	private void splat(int n) {
		for (int i = 0; i < n; i++)
			this.world.spawnParticle("reddust", this.x + (this.random.nextDouble() - 0.5) * 0.8, this.y + this.random.nextDouble() * 0.6,
				this.z + (this.random.nextDouble() - 0.5) * 0.8, 0.0, 0.0, 0.0, 0, false);
	}

	// a thrown head is not kept: one left lying when the world is saved is gone when it is loaded
	@Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); }
	@Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); lying = 1000; }
}
