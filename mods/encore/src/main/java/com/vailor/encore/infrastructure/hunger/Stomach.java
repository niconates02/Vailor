package com.vailor.encore.infrastructure.hunger;

import com.mojang.logging.LogUtils;
import com.vailor.encore.domain.hunger.HungerLife;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Everything a great hunger swallowed by itself. It keeps it all whole, and all of it comes back when it is gone. */
public final class Stomach {
	private static final Logger LOGGER = LogUtils.getLogger();

	private final List<ItemStack> things = new ArrayList<>();
	private final List<CompoundTag> creatures = new ArrayList<>();
	/** Where it last stood on firm, dry ground: over a void or in lava, things come back there. */
	private @Nullable GlobalPos firm;

	public List<ItemStack> things() {
		return List.copyOf(things);
	}

	public int creatures() {
		return creatures.size();
	}

	boolean hasRoomForACreature() {
		return creatures.size() < HungerLife.CREATURES;
	}

	boolean hasRoomFor(ItemStack thing) {
		return things.size() < HungerLife.PILES || room(thing) >= thing.getCount();
	}

	private int room(ItemStack thing) {
		return things.stream().filter(pile -> ItemStack.isSameItemSameComponents(pile, thing)).mapToInt(pile -> pile.getMaxStackSize() - pile.getCount()).sum();
	}

	void swallow(ItemStack thing) {
		ItemStack rest = thing;
		for (ItemStack pile : things) {
			if (ItemStack.isSameItemSameComponents(pile, rest)) {
				int more = Math.min(rest.getCount(), pile.getMaxStackSize() - pile.getCount());
				pile.grow(more);
				rest.shrink(more);
			}
		}
		if (!rest.isEmpty()) {
			things.add(rest);
		}
	}

	/** Takes the creature out of the world as it is, to put the very same one back. */
	void swallow(Mob creature) {
		TagValueOutput output = TagValueOutput.createWithContext(new ProblemReporter.ScopedCollector(creature.problemPath(), LOGGER), creature.registryAccess());
		if (creature.save(output)) {
			creatures.add(output.buildResult());
			creature.discard();
		}
	}

	void remember(GreatHunger hunger) {
		if (hunger.tickCount % 10 == 0 && hunger.onGround() && !hunger.isInLava() && isDry(hunger.level(), hunger.blockPosition())) {
			firm = GlobalPos.of(hunger.level().dimension(), hunger.blockPosition());
		}
	}

	private static boolean isDry(Level level, BlockPos pos) {
		return !level.getFluidState(pos).is(FluidTags.LAVA) && !level.getFluidState(pos.below()).is(FluidTags.LAVA)
				&& !(level.getBlockState(pos).getBlock() instanceof BaseFireBlock);
	}

	/** Puts everything back into the world, somewhere it stays whole. */
	void empty(ServerLevel level, GreatHunger hunger) {
		if (things.isEmpty() && creatures.isEmpty()) {
			return;
		}
		BlockPos spot = firm != null && firm.dimension().equals(level.dimension()) && isDry(level, firm.pos()) ? firm.pos() : hunger.blockPosition();
		// Asked for, as the place may have been left behind long ago.
		level.getChunk(spot);
		boolean floats = !isDry(level, spot) || spot.getY() < level.getMinY();
		Vec3 at = new Vec3(spot.getX() + 0.5, Math.max(spot.getY(), level.getMinY() + 1) + 0.2, spot.getZ() + 0.5);
		for (ItemStack thing : things) {
			ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, thing);
			item.setDefaultPickUpDelay();
			item.setPermanentlyInvulnerable(true);
			if (floats) {
				item.setNoGravity(true);
				item.setDeltaMovement(Vec3.ZERO);
			}
			level.addFreshEntity(item);
		}
		for (CompoundTag creature : creatures) {
			Entity back = EntityType.loadEntityRecursive(creature, level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true), loaded -> {
				loaded.snapTo(at.x, at.y, at.z, loaded.getYRot(), loaded.getXRot());
				loaded.setDeltaMovement(Vec3.ZERO);
				loaded.fallDistance = 0;
				return loaded;
			});
			if (back == null || !level.addFreshEntity(back)) {
				LOGGER.warn("A great hunger could not give back a creature: {}", creature.getString("id").orElse("?"));
			}
		}
		things.clear();
		creatures.clear();
		level.playSound(null, spot, EncoreSounds.GREAT_HUNGER_BURP, SoundSource.NEUTRAL, 1.2F, 0.8F);
	}

	void save(ValueOutput output) {
		ValueOutput.TypedOutputList<ItemStack> piles = output.list("swallowed_things", ItemStack.CODEC);
		things.forEach(piles::add);
		ValueOutput.TypedOutputList<CompoundTag> alive = output.list("swallowed_creatures", CompoundTag.CODEC);
		creatures.forEach(alive::add);
		output.storeNullable("firm_ground", GlobalPos.CODEC, firm);
	}

	void load(ValueInput input) {
		things.clear();
		creatures.clear();
		input.listOrEmpty("swallowed_things", ItemStack.CODEC).forEach(things::add);
		input.listOrEmpty("swallowed_creatures", CompoundTag.CODEC).forEach(creatures::add);
		firm = input.read("firm_ground", GlobalPos.CODEC).orElse(null);
	}
}
