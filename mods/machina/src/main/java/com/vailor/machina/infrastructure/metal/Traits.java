package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Momentum;
import com.vailor.machina.domain.metal.Plating;
import com.vailor.machina.domain.metal.Trait;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.effect.ServerMobEffectEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** What the metals do to the world around those who hold and wear them. */
final class Traits {
	private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
	private static final Identifier MOMENTUM = MachinaMod.id("momentum");
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	/** Who digs with red copper. Nobody else is in here. */
	private static final Map<ServerPlayer, Digging> DIGGING = new WeakHashMap<>();
	private static boolean shortening;

	private static final class Digging {
		private final Momentum momentum = new Momentum();
		private double shown;
	}

	private Traits() {
	}

	static void register() {
		ServerMobEffectEvents.ALLOW_ADD.register((effect, wearer, context) -> shorten(effect, wearer));
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			if (player instanceof ServerPlayer digger && TraitItem.of(player.getMainHandItem()) == Trait.MOMENTUM) {
				DIGGING.computeIfAbsent(digger, d -> new Digging());
			}
			return InteractionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> DIGGING.entrySet().removeIf(entry -> dig(entry.getKey(), entry.getValue())));
		ServerLivingEntityEvents.AFTER_DEATH.register(Traits::reward);
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> find(context, drops));
	}

	private static boolean shorten(MobEffectInstance effect, LivingEntity wearer) {
		if (shortening || !(effect.is(MobEffects.WITHER) || effect.is(MobEffects.POISON))) {
			return true;
		}
		int pieces = 0;
		int coated = 0;
		for (EquipmentSlot slot : WORN) {
			pieces += TraitItem.of(wearer.getItemBySlot(slot)).shortens() ? 1 : 0;
			coated += Coats.shortens(wearer.getItemBySlot(slot)) ? 1 : 0;
		}
		int left = Plating.shortened(Trait.shortened(effect.getDuration(), pieces), coated);
		if (left == effect.getDuration()) {
			return true;
		}
		shortening = true;
		try {
			wearer.addEffect(new MobEffectInstance(effect.getEffect(), left, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(),
					effect.showIcon()));
		} finally {
			shortening = false;
		}
		return false;
	}

	/** Whoever digs swings the arm all the time. The speed is an attribute, which the game itself tells the client. @return whether it is over */
	private static boolean dig(ServerPlayer player, Digging digging) {
		boolean holds = TraitItem.of(player.getMainHandItem()) == Trait.MOMENTUM && !player.isRemoved();
		digging.momentum.tick(holds && player.isSwinging());
		boolean over = !holds || digging.momentum.atRest();
		double bonus = over ? 0 : digging.momentum.bonus();
		if (bonus != digging.shown) {
			digging.shown = bonus;
			AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
			if (speed != null) {
				speed.removeModifier(MOMENTUM);
				if (bonus > 0) {
					speed.addTransientModifier(new AttributeModifier(MOMENTUM, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
				}
			}
		}
		return over;
	}

	/** More experience from monsters slain with blue gold. */
	private static void reward(LivingEntity victim, DamageSource source) {
		if (source.getEntity() instanceof Player killer && victim instanceof Enemy && victim.level() instanceof ServerLevel level
				&& source.getWeaponItem() != null && TraitItem.of(source.getWeaponItem()) == Trait.LORE && victim.shouldDropExperience()
				&& !victim.wasExperienceConsumed() && level.getGameRules().get(GameRules.MOB_DROPS)) {
			int more = Trait.moreExperience(victim.getExperienceReward(level, killer));
			if (more > 0) {
				ExperienceOrb.award(level, victim.position(), more);
			}
		}
	}

	/** More of what emerald silver mines and slays, but never a block that could be placed and mined again. */
	private static void find(LootContext context, List<ItemStack> drops) {
		if (!isLucky(context)) {
			return;
		}
		BlockState mined = context.getOptional(LootContextParams.BLOCK_STATE);
		for (ItemStack drop : drops) {
			// Redstone dust and the like are blocks too, but no ore comes of them.
			boolean block = drop.getItem() instanceof BlockItem item && (mined == null || item.getBlock() == mined.getBlock()
					|| item.getBlock().defaultBlockState().is(ORES) || item.getBlock().defaultBlockState().isSolidRender());
			if (!block && drop.getCount() < drop.getMaxStackSize() && context.getRandom().nextInt(Trait.LUCKY_ONE_IN) == 0) {
				drop.grow(1);
			}
		}
	}

	private static boolean isLucky(LootContext context) {
		BlockState mined = context.getOptional(LootContextParams.BLOCK_STATE);
		if (mined != null) {
			return mined.is(ORES) && context.getOptional(LootContextParams.TOOL) instanceof ItemStack tool && TraitItem.of(tool) == Trait.LUCK
					&& EnchantmentHelper.getItemEnchantmentLevel(
							context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), tool) == 0;
		}
		DamageSource source = context.getOptional(LootContextParams.DAMAGE_SOURCE);
		return source != null && context.getOptional(LootContextParams.THIS_ENTITY) instanceof Mob && source.getEntity() instanceof Player
				&& source.getWeaponItem() != null && TraitItem.of(source.getWeaponItem()) == Trait.LUCK;
	}
}
