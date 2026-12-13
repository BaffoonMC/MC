package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.motion.CarriedBlock;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobSheep;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;

/**
 * A body, lying exactly where and how it fell - not a block, so it is never squared to the grid.
 * It is the dead mob itself, still: drawn as that mob in the last frame of the game's own death fall.
 * It drops under gravity, rots (unless it lies against ice), can be fleeced if it is a woolly sheep,
 * is hacked apart by three blows, and is picked up with two empty hands - at which point it is the
 * same carried carcass as ever, for the meat hook.
 *
 * It is a Mob only so the game saves it, sends it to clients and lets it be clicked like any creature;
 * it has no mind and cannot be hurt in the ordinary way. What it is rides in its one synced byte:
 * kind (bits 0-1: 0 villager-born, 1 cow, 2 pig, 3 sheep), rot (2-3), woolly (4), villager sort (5-7:
 * 0 villager, 1 cultist, 2 Blood Priest, 3 Defendor, 4 a villager taken down off a stake - look is its staked skin).
 */
public class MobCorpse extends Mob {
	/** Not in the byte (no room): exact in singleplayer and in the save, default on a remote client. */
	private int color;
	/** Its own synced byte: the face, rank or staked skin it wore - so every client draws the body as the mob it was. */
	private static final int DATA_LOOK = 16;
	private int blows;

	public MobCorpse(World world) {
		super(world);
		this.setSize(0.9F, 0.5F);
		this.setHealthRaw(this.getMaxHealth());
		this.fireImmune = true;
	}

	public int kind() { return this.getSkinVariant() & 3; }
	public int rot() { return (this.getSkinVariant() >> 2) & 3; }
	public boolean woolly() { return (this.getSkinVariant() & 16) != 0; }
	public int sort() { return (this.getSkinVariant() >> 5) & 7; }
	public int fleeceColor() { return color; }
	/** The skin the living mob wore (a villager's face and trade, a cultist's rank). */
	public int look() { return this.entityData.getByte(DATA_LOOK) & 0xFF; }
	private void setLook(int look) { this.entityData.set(DATA_LOOK, (byte) look); }

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_LOOK, (byte) 0, Byte.class);
	}

	private void set(int kind, int rot, boolean woolly, int sort) {
		this.setSkinVariant((kind & 3) | ((rot & 3) << 2) | (woolly ? 16 : 0) | ((sort & 7) << 5));
		float[][] size = {{0.9F, 0.35F}, {1.0F, 0.7F}, {0.9F, 0.55F}, {0.9F, 0.6F}};
		this.setSize(size[kind & 3][0], size[kind & 3][1]);
	}

	/** Lays a body in the world. (x, z) is the middle of the lying body; yaw is the way the mob was facing. */
	public static MobCorpse lay(World w, int kind, double x, double y, double z, float yaw, int rot, int color, boolean woolly, int sort, int look) {
		MobCorpse c = new MobCorpse(w);
		c.set(kind, rot, woolly, sort);
		c.color = color & 15;
		c.setLook(look);
		c.setPos(x, y, z);
		c.yRot = c.yRotO = c.yBodyRot = c.yBodyRotO = yaw;
		w.entityJoinedWorld(c);
		return c;
	}

	/** The body a dying mob leaves: same place, same angle, same face. */
	public static MobCorpse of(Mob m) {
		int kind = Corpses.kindOf(m);
		if (kind < 0) return null;
		double[] f = Corpses.fallen(kind, m.yBodyRot);
		int sort = m instanceof MobBloodPriest ? 2 : m instanceof MobCultist ? 1 : m instanceof MobDefendor ? 3 : 0;
		int look = sort == 1 ? ((MobCultist) m).rank() : m.getSkinVariant();
		boolean woolly = kind == 3 && !((MobSheep) m).getSheared();
		int color = kind == 3 ? ((MobSheep) m).getFleeceColor().blockMeta : 0;
		return lay(m.world, kind, m.x + f[0], m.y, m.z + f[1], m.yBodyRot, 0, color, woolly, sort, look);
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
		this.yBodyRot = this.yBodyRotO = this.yRot;                    // it lies as it fell; nothing turns it
		this.xd = 0; this.zd = 0;
		if (this.world.isClientSide) return;
		int rot = rot();
		if (rot >= 2 && this.random.nextInt(40) == 0)                    // flies, more or less
			this.world.spawnParticle("smoke", this.x + (this.random.nextDouble() - 0.5) * 0.8, this.y + 0.5, this.z + (this.random.nextDouble() - 0.5) * 0.8, 0.0, 0.02, 0.0, 0, false);
		if (this.random.nextInt(1200 * 9) != 0 || preserved()) return;   // the carried body's pace: about nine minutes a stage
		if (rot < 3) { set(kind(), rot + 1, woolly(), sort()); return; }
		this.world.dropItem(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z), new ItemStack(Items.BONE, 1 + this.random.nextInt(3)));
		this.remove();
	}

	/** Ice under or beside it keeps it. */
	private boolean preserved() {
		int ice = Blocks.ICE.id(), x = MathHelper.floor(this.x), y = MathHelper.floor(this.y + 0.1), z = MathHelper.floor(this.z);
		World w = this.world;
		return w.getBlockId(x, y - 1, z) == ice || w.getBlockId(x + 1, y, z) == ice || w.getBlockId(x - 1, y, z) == ice
			|| w.getBlockId(x, y, z + 1) == ice || w.getBlockId(x, y, z - 1) == ice;
	}

	@Override
	public boolean interact(Player p) {
		ItemStack held = p.getHeldItem();
		boolean blade = held != null && (held.getItem() == Flaying.knife || held.getItem() instanceof net.minecraft.core.item.tool.ItemToolShears);
		if (kind() == 3 && woolly()) {
			if (!blade) return false;                                    // too much wool in the way to carry it
			if (this.world.isClientSide) return true;
			set(3, rot(), false, sort());                                // the fleece comes off first, in its own colour
			this.world.dropItem(MathHelper.floor(this.x), MathHelper.floor(this.y) + 1, MathHelper.floor(this.z),
				new ItemStack(Blocks.WOOL, 2 + this.random.nextInt(2), color));
			return true;
		}
		if (p.getHeldObject() != null || held != null) return false;     // a body takes both hands, and they must be empty
		if (this.world.isClientSide) return true;
		int kind = kind();
		TileEntity te = null;
		if (kind == 3) {
			TileEntityFleece f = new TileEntityFleece();
			f.color = color; f.woolly = false;
			te = f;
		}
		else if (kind == 0) te = new TileEntityBody(sort(), look());        // its face goes with it
		CarriedBlock carried = new CarriedBlock(p, Flaying.carcassBlockOf(kind), rot() << 2, te);
		if (te != null) te.carriedBlock = carried;                      // as the game's own pick-up does: placing it back reads this
		p.setHeldObject(carried);
		this.world.playSoundAtEntity(null, this, "mob.slimeattack", 0.6F, 0.8F);
		this.remove();
		return true;
	}

	/** Nothing wounds the dead; but a player who keeps hitting one hacks it apart for a little meat and bone. */
	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (this.world.isClientSide || !(attacker instanceof Player)) return false;
		for (int i = 0; i < 5; i++)
			this.world.spawnParticle("reddust", this.x + (this.random.nextDouble() - 0.5) * 0.8, this.y + 0.3 + this.random.nextDouble() * 0.3, this.z + (this.random.nextDouble() - 0.5) * 0.8, 0.0, 0.0, 0.0, 0, false);
		this.world.playSoundAtEntity(null, this, "mob.slimeattack", 0.7F, 1.0F);
		if (++blows < 3) return false;
		int x = MathHelper.floor(this.x), y = MathHelper.floor(this.y), z = MathHelper.floor(this.z);
		int kind = kind();
		if (kind == 3 && woolly()) this.world.dropItem(x, y, z, new ItemStack(Blocks.WOOL, 2, color));
		if (Flaying.meatOf(kind) != null) this.world.dropItem(x, y, z, new ItemStack(Flaying.meatOf(kind), 2));
		this.world.dropItem(x, y, z, new ItemStack(Items.BONE, 1));
		this.remove();
		return false;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("CorpseState", this.getSkinVariant());
		tag.putInt("CorpseColor", color);
		tag.putInt("CorpseLook", look());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		int s = tag.getInteger("CorpseState");
		set(s & 3, (s >> 2) & 3, (s & 16) != 0, (s >> 5) & 7);
		color = tag.getInteger("CorpseColor");
		setLook(tag.getInteger("CorpseLook"));
	}
}
