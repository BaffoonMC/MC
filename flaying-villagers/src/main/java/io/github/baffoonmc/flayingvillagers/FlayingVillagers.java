package io.github.baffoonmc.flayingvillagers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

public final class FlayingVillagers implements ModInitializer {
	public static final String MOD_ID = "flaying_villagers";

	/** How long a carcass lasts before it rots away: 6000 ticks = 5 minutes. */
	public static final int DECAY_TICKS = 6000;

	/** Mobs that leave a carcass (villagers and wandering traders by default; editable with a data pack). */
	public static final TagKey<EntityType<?>> FLAYABLE = TagKey.create(Registries.ENTITY_TYPE, id("flayable"));

	/** Items that can butcher a carcass (all swords by default; editable with a data pack). */
	public static final TagKey<Item> BUTCHERING_TOOLS = TagKey.create(Registries.ITEM, id("butchering_tools"));

	public static final ResourceKey<Block> VILLAGER_CARCASS_KEY = ResourceKey.create(Registries.BLOCK, id("villager_carcass"));

	public static final Block VILLAGER_CARCASS = Registry.register(
			BuiltInRegistries.BLOCK,
			VILLAGER_CARCASS_KEY,
			new VillagerCarcassBlock(BlockBehaviour.Properties.of()
					.setId(VILLAGER_CARCASS_KEY)
					// Can't be mined in survival: the only way to get the loot is butchering it with a sword.
					.strength(-1.0F, 3600000.0F)
					.noOcclusion()));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ServerLivingEntityEvents.AFTER_DEATH.register(FlayingVillagers::onDeath);
	}

	private static void onDeath(LivingEntity entity, DamageSource source) {
		if (!entity.is(FLAYABLE) || entity.isBaby()) {
			return;
		}

		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}

		BlockPos pos = findSpot(level, entity.blockPosition());

		if (pos == null) {
			return;
		}

		BlockState carcass = VILLAGER_CARCASS.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, entity.getDirection());

		level.setBlock(pos, carcass, Block.UPDATE_ALL);
		level.scheduleTick(pos, VILLAGER_CARCASS, DECAY_TICKS);
	}

	/**
	 * Finds a free spot with something under it near where the mob died. Works on paths, farmland,
	 * slabs, stairs, carpet, snow and grass, and drops down a few blocks if it died in mid-air.
	 */
	private static BlockPos findSpot(ServerLevel level, BlockPos start) {
		BlockPos[] candidates = {start, start.above(), start.below(), start.below(2), start.below(3)};

		for (BlockPos pos : candidates) {
			BlockPos below = pos.below();

			if (level.getBlockState(pos).canBeReplaced()
					&& level.getFluidState(pos).isEmpty()
					&& !level.getBlockState(below).canBeReplaced()) {
				return pos;
			}
		}

		return null;
	}
}
