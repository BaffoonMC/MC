package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.IItemHolding;
import net.minecraft.core.entity.monster.Enemy;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * A cultist of the Sphere: a villager in a red hood. Three ranks, by skin variant:
 * 0 Acolyte - plain robe, harmless unless the cult is attacked;
 * 1 Flayer - a long dark coat, arms raised, the flaying knife in hand; hunts players and villagers alike;
 * 2 High Priest - gold-trimmed, eyes burning, the Sphere floating over him; hostile and tough.
 * They come out at night in small groups, and strike one and the whole group turns on you. They are still villagers
 * underneath: one that dies leaves a carcass. The Defendor doesn't protect them - but he'll come for a Flayer that
 * cuts down a villager.
 */
public class MobCultist extends MobVillager implements Enemy, IItemHolding {
	public static final int ACOLYTE = 0, FLAYER = 1, PRIEST = 2;
	public static final String[] RANKS = {"Acolyte", "Flayer", "High Priest"};

	/** Spawned from an egg (or named): stays. Out of the night on its own: fades away like any monster. */
	private boolean persistent;

	public MobCultist(World world) {
		super(world);
		this.setTextureIdentifier(Villagers.MOD_ID, "cultist");
		int r = this.random.nextInt(20);
		this.setSkinVariant(r < 10 ? ACOLYTE : r < 17 ? FLAYER : PRIEST);
		this.setHealthRaw(this.getMaxHealth());
	}

	public int rank() { return Math.floorMod(this.getSkinVariant(), 3); }

	// the ritual it serves, if one is near: refreshed every half second, on both sides, for the AI and the renderer
	private MobSphere ritual;
	private int ritualCheck;

	// the cult's own voice (every rank, the Bearer's rider and the Blood Priest too); quiet mid-chant - the chorus is its voice then
	@Override public String getLivingSound() { return isChanting() ? null : "btavillagers:cultist_idle"; }
	@Override protected String getHurtSound() { return "btavillagers:cultist_hurt"; }
	@Override protected String getDeathSound() { return "btavillagers:cultist_death"; }

	/** Whether this cultist is chanting a Sphere into the world (Flayers guard; they don't chant). */
	public boolean isChanting() { return rank() != FLAYER && ritual != null; }

	public MobSphere chantingAt() { return ritual; }

	@Override
	public void tick() {
		super.tick();
		if (--ritualCheck <= 0) {
			ritualCheck = 10;
			ritual = null;
			org.joml.primitives.AABBd box = new org.joml.primitives.AABBd(this.x - 10, this.y - 6, this.z - 10, this.x + 10, this.y + 6, this.z + 10);
			double best = Double.MAX_VALUE;
			for (MobSphere s : this.world.getEntitiesWithinAABB(MobSphere.class, box)) {
				double d = this.distanceToSqr(s);
				if (s.isAlive() && s.isRitual() && d < best) { best = d; ritual = s; }
			}
		}
		if (!this.world.isClientSide && isChanting() && (this.tickCount + Math.floorMod(this.id, 9) * 7) % 56 == 0)
			this.world.playSoundAtEntity(null, this, "btavillagers:chant", 1.0F, 0.8F + this.world.rand.nextFloat() * 0.35F);   // its own voice in the chorus
		if (isChanting() && this.tickCount % 3 == 0) {                    // particles no-op on a dedicated server
			// its devotion made visible: red motes drifting from its hands to the growing god
			double t = this.world.rand.nextDouble();
			double sx = this.x + (ritual.x - this.x) * t, sy = this.y + 1.6 + (ritual.y + 1.2 - this.y - 1.6) * t, sz = this.z + (ritual.z - this.z) * t;
			this.world.spawnParticle("reddust", sx, sy, sz, 0.0, 0.0, 0.0, 0, false);
		}
	}

	/** Mid-chant it neither walks nor fights back: the ritual is everything. */
	@Override
	protected boolean isMovementCeased() { return super.isMovementCeased() || isChanting(); }

	/** The Flayer's knife, drawn in his hand like a vindicator's axe. */
	private ItemStack knife;

	@Override
	public ItemStack getHeldItem() {
		if (rank() != FLAYER || Flaying.knife == null) return null;
		if (knife == null) knife = new ItemStack(Flaying.knife, 1);
		return knife;
	}

	@Override public void setHeldItem(ItemStack stack) {}
	@Override public boolean isLeftHanded() { return false; }

	/** Wanders and watches like a villager - but with a quarry it keeps its eyes on it, and mid-chant only the god matters. */
	@Override
	protected void updateAI() {
		super.updateAI();
		if (isChanting()) {
			this.setTarget(null);
			this.lookAt(ritual, 30.0F, 30.0F);
			return;
		}
		Entity target = this.getTarget();
		if (target != null && target.isAlive()) this.lookAt(target, 30.0F, 30.0F);
	}

	public void setRank(int rank) { this.setSkinVariant(rank); this.setHealthRaw(this.getMaxHealth()); }

	public void setPersistent() { persistent = true; }

	/** Now and then one carries a note from the cult. */
	@Override
	protected void dropDeathItems() {
		super.dropDeathItems();
		if (this.random.nextInt(8) == 0) {
			net.minecraft.core.item.ItemStack note = ItemSpheristNote.random(this.random);
			if (note != null) this.world.dropItem(net.minecraft.core.util.helper.MathHelper.floor(this.x), net.minecraft.core.util.helper.MathHelper.floor(this.y), net.minecraft.core.util.helper.MathHelper.floor(this.z), note);
		}
	}

	@Override public int getMaxHealth() { return rank() == PRIEST ? 30 : rank() == FLAYER ? 22 : 16; }
	@Override protected boolean canDespawn() { return !persistent; }

	/** Only in the dark: they gather at night. */
	@Override
	public boolean canSpawnHere() {
		return !this.world.isDaytime() && super.canSpawnHere();
	}

	@Override
	public boolean interact(Player player) {
		if (!this.world.isClientSide)
			player.sendStatusMessage(rank() == PRIEST ? "\"The Sphere sees you.\"" : rank() == FLAYER ? "The Flayer only stares." : "The acolyte mutters a prayer to the Sphere.");
		return true;
	}

	/** Flayers and priests go for the nearest player (not in creative), and Flayers for villagers too. */
	@Override
	protected Entity findPlayerToAttack() {
		if (isChanting() || rank() == ACOLYTE) return null;
		Player p = this.world.getClosestPlayerToEntity(this, 16.0);
		if (p != null && p.getGamemode().hasHostileMobs() && this.canEntityBeSeen(p)) return p;
		if (rank() == FLAYER) {
			AABBd box = new AABBd(this.x - 12, this.y - 4, this.z - 12, this.x + 12, this.y + 4, this.z + 12);
			for (MobVillager v : this.world.getEntitiesWithinAABB(MobVillager.class, box))
				if (!(v instanceof MobCultist) && v.isAlive() && this.canEntityBeSeen(v)) return v;
		}
		return null;
	}

	@Override
	protected void attackEntity(Entity target, float distance) {
		if (this.attackTime <= 0 && distance < 2.0F && Math.abs(target.y - this.y) < 1.8) {
			this.attackTime = 20;
			target.hurt(this, rank() == FLAYER ? 5 : rank() == PRIEST ? 4 : 2, DamageType.COMBAT);
		}
	}

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		boolean did = super.hurt(attacker, damage, type);
		this.vilLastAttacker = null;                          // the Defendor won't take a cultist's side
		this.vilLastAttackerTicks = 0;
		if (did && attacker != null && attacker != this && !this.world.isClientSide && !(attacker instanceof MobCultist)) {
			AABBd box = new AABBd(this.x - 16, this.y - 6, this.z - 16, this.x + 16, this.y + 6, this.z + 16);
			for (MobCultist c : this.world.getEntitiesWithinAABB(MobCultist.class, box)) c.setTarget(attacker);   // the whole group turns
		}
		return did;
	}

	@Override
	public void onDeath(Entity attacker) {
		super.onDeath(attacker);                              // the villager underneath leaves a carcass
		if (!this.world.isClientSide && rank() == FLAYER && this.world.rand.nextInt(8) == 0 && Flaying.knife != null)
			this.world.dropItem((int) Math.floor(this.x), (int) Math.floor(this.y), (int) Math.floor(this.z), new ItemStack(Flaying.knife, 1));
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("CultPersistent", persistent);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		persistent = tag.getBoolean("CultPersistent");
	}
}
