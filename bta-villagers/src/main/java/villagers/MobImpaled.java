package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;

/**
 * A villager impaled on a stake: what the cult leaves standing along the streets of a village it has emptied.
 * Two poses - run through and out of the back, or out of the mouth - on any of the five villager faces.
 *
 * It is a Mob only so it saves, syncs and can be struck (like MobCorpse); it has no mind and does not move.
 * Three blows knock the body off the stake: it falls as an ordinary corpse and the bare stake stays planted
 * until it too is knocked down (dropping sticks). Everything rides in the synced byte: face (bits 0-2), pose
 * (bit 3: 0 back, 1 mouth), bare stake (bit 4).
 */
public class MobImpaled extends net.minecraft.core.entity.Mob {
	private int blows;

	public MobImpaled(World world) {
		super(world);
		this.setSize(0.5F, 3.0F);
		this.setHealthRaw(this.getMaxHealth());
		this.fireImmune = true;
	}

	public int face() { return this.getSkinVariant() & 7; }
	public boolean throughMouth() { return (this.getSkinVariant() & 8) != 0; }
	public boolean bare() { return (this.getSkinVariant() & 16) != 0; }

	/** Plants one: (x, y, z) is the foot of the stake; yaw the way the body faces. */
	public static MobImpaled plant(World w, double x, double y, double z, float yaw, int face, boolean mouth) {
		MobImpaled m = new MobImpaled(w);
		m.setSkinVariant((face & 7) | (mouth ? 8 : 0));
		m.setPos(x, y, z);
		m.yRot = m.yRotO = m.yBodyRot = m.yBodyRotO = yaw;
		w.entityJoinedWorld(m);
		return m;
	}

	@Override public int getMaxHealth() { return 20; }
	@Override protected boolean canDespawn() { return false; }
	@Override protected void updateAI() {}
	@Override protected boolean isMovementBlocked() { return true; }
	@Override public boolean isPushable() { return false; }
	@Override public void push(Entity other) {}
	@Override public void push(double x, double y, double z) {}
	@Override public void knockBack(Entity e, int damage, double dx, double dz) {}
	@Override protected void causeFallDamage(float distance) {}
	@Override public boolean canBreatheUnderwater() { return true; }
	@Override public String getLivingSound() { return null; }
	@Override protected String getHurtSound() { return null; }
	@Override protected String getDeathSound() { return null; }
	@Override protected void dropDeathItems() {}

	@Override
	public void tick() {
		super.tick();
		this.yBodyRot = this.yBodyRotO = this.yRotO = this.yRot;      // nothing turns it
		this.xd = 0; this.zd = 0;
		if (!this.world.isClientSide && !bare() && this.random.nextInt(110) == 0)  // and you can hear them
			this.world.playSoundAtEntity(null, this, "btavillagers:village_flies", 0.35F, 0.9F + this.random.nextFloat() * 0.2F);
		if (!this.world.isClientSide && !bare() && this.random.nextInt(60) == 0)   // flies
			this.world.spawnParticle("smoke", this.x + (this.random.nextDouble() - 0.5) * 0.6, this.y + 1.6 + this.random.nextDouble() * 0.6, this.z + (this.random.nextDouble() - 0.5) * 0.6, 0.0, 0.02, 0.0, 0, false);
	}

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (this.world.isClientSide || !(attacker instanceof Player)) return false;
		this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 0.8F, bare() ? 1.6F : 1.1F);
		if (++blows < 3) return false;
		blows = 0;
		int x = MathHelper.floor(this.x), y = MathHelper.floor(this.y), z = MathHelper.floor(this.z);
		if (bare()) {                                                 // the stake comes down
			this.world.dropItem(x, y, z, new ItemStack(Items.STICK, 2 + this.random.nextInt(2)));
			this.remove();
			return false;
		}
		// the body slides off and lies at the foot of the stake, face as it was
		float yaw = this.yRot;
		double[] f = Corpses.fallen(0, yaw);
		MobCorpse.lay(this.world, 0, this.x + f[0], this.y, this.z + f[1], yaw, 1, 0, false, 4, face() | (throughMouth() ? 8 : 0));   // same skin, same blood
		this.setSkinVariant(this.getSkinVariant() | 16);
		if (this.random.nextInt(3) == 0) {                              // a note was pinned to it
			ItemStack note = ItemSpheristNote.random(this.random);
			if (note != null) this.world.dropItem(x, y, z, note);
		}
		return false;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("Impaled", this.getSkinVariant());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.setSkinVariant(tag.getInteger("Impaled"));
	}
}
