package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;

/**
 * One of the Grid's shapes: a smooth sphere, cone, cube or cylinder standing on the floor (drawn rounded by
 * SmoothEntityModel). It doesn't move, can't be hurt, never leaves; it turns, very slowly, and the sphere bobs.
 */
public class MobGridShape extends Mob {
	public static final int SPHERE = 0, CONE = 1, CUBE = 2, CYLINDER = 3;
	private static final int DATA_SHAPE = 16, DATA_SIZE = 17;

	public MobGridShape(World world) {
		super(world);
		setShape(SPHERE, 1.5F);
	}

	public static float baseSize(int kind) { return kind == CONE ? 3.0F : kind == CUBE ? 2.4F : kind == CYLINDER ? 2.2F : 1.6F; }

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_SHAPE, (byte) 0, Byte.class);
		this.entityData.define(DATA_SIZE, (byte) 15, Byte.class);
	}

	public void setShape(int kind, float size) {
		this.entityData.set(DATA_SHAPE, (byte) kind);
		this.entityData.set(DATA_SIZE, (byte) Math.max(1, Math.min(120, Math.round(size * 10))));
		float s = size;
		this.setSize(s * (kind == CONE ? 0.9F : 1.0F), s);
	}

	public int shape() { return this.entityData.getByte(DATA_SHAPE) & 3; }
	public float size() { return (this.entityData.getByte(DATA_SIZE) & 255) / 10.0F; }

	@Override
	public void tick() {                                           // still: no falling, no wandering; just a slow turn
		this.xo = this.x; this.yo = this.y; this.zo = this.z;
		this.xd = this.yd = this.zd = 0;
		this.yRotO = this.yRot;
		this.yRot += shape() == CUBE ? 0.35F : 0.2F;
		this.yBodyRotO = this.yBodyRot = this.yRot;
		this.tickCount++;
	}

	@Override public boolean hurt(Entity attacker, int damage, DamageType type) { return false; }
	@Override public boolean isPushable() { return false; }
	@Override protected boolean canDespawn() { return false; }
	@Override public boolean showBoundingBoxOnHover() { return false; }

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putByte("GridShape", (byte) shape());
		tag.putFloat("GridSize", size());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		setShape(tag.getByte("GridShape"), tag.containsKey("GridSize") ? tag.getFloat("GridSize") : 1.5F);
	}
}
