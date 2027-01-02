package com.vailor.stonewake.infrastructure.clay;

import com.vailor.core.game.LandRights;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.clay.Leads;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.StonewakeSounds;
import com.vailor.stonewake.infrastructure.base.FollowOwnerGoal;
import com.vailor.stonewake.infrastructure.base.GuardGolem;
import com.vailor.stonewake.infrastructure.base.Stores;
import com.vailor.stonewake.infrastructure.base.StrikeGoal;
import com.vailor.stonewake.infrastructure.base.WatchGoal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Broad hands that lead animals and keep the peace.
 *
 * <p>A lead is either coiled on its shoulder and counted here, or it is a real one at an animal, or an item.
 * It only ever changes from one to the other in {@link #leash}, {@link #release} and {@link #coil}.
 */
public final class ClayGolem extends GuardGolem {
	private static final EntityDataAccessor<Integer> DATA_LEADS = SynchedEntityData.defineId(ClayGolem.class, EntityDataSerializers.INT);
	private static final int SHUNS_CHESTS_FOR = 1200;
	/** A lead tears at 12. */
	private static final double LEFT_BEHIND = 10;
	private static final FollowOwnerGoal.Pace PACE = new FollowOwnerGoal.Pace(6, 3.3, 9, 1.2, 1.6);
	private static final int TUGS_EVERY = 40;
	private static final double TUGS_FROM = 4;
	private static final int CALM_FOR = 600;
	/** Where its right hand is, to the side, up and ahead, in parts of its own width and height. */
	private static final Vec3 HAND = new Vec3(0.55, 0.25, 0.1);

	private final Animals animals = new Animals(this);
	private final Gates gates = new Gates(this);
	private final Shepherd shepherd = new Shepherd(this);
	private final Map<BlockPos, Long> chestsShunned = new HashMap<>();
	private final Stores stores = new Stores(this, new LandRights(), pos -> chestsShunned.getOrDefault(pos, 0L) > level().getGameTime());
	/** Made before any field is set, so this must not have a value of its own. */
	private LeadGoal leading;

	public ClayGolem(EntityType<? extends ClayGolem> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		// With a blow of 5 a zombie keeps a third of a point after four of them, and two zombies are too many for it.
		return createAttributes(40, 0.22)
				.add(Attributes.ATTACK_DAMAGE, 6);
	}

	/** No more than the clay it was built from. */
	@Override
	protected int piecesToMend() {
		return 4;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_LEADS, 0);
	}

	@Override
	public FollowOwnerGoal.Pace pace() {
		return PACE;
	}

	@Override
	protected void addWork() {
		super.addWork();
		leading = new LeadGoal(this);
		goalSelector.addGoal(FIRST_WORK, new StrikeGoal(this));
		goalSelector.addGoal(FIRST_WORK + 1, leading);
		targetSelector.addGoal(1, new WatchGoal(this));
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new Gates.Navigation(this, level);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		gates.tick(level);
		if (tickCount % 5 == 0 && onGround()) {
			led().stream().filter(one -> distanceTo(one) > LEFT_BEHIND).forEach(this::pullAlong);
			led().forEach(ClayGolem::calm);
			if (tickCount % TUGS_EVERY == 0) {
				// So that one that has sat down gets up.
				led().stream().filter(one -> distanceTo(one) > TUGS_FROM).forEach(Leashable::onElasticLeashPull);
			}
		}
	}

	@Override
	protected void orderChanged() {
		if (order() == Order.FOLLOW) {
			leading.gather();
		} else {
			leading.lookAgain();
		}
	}

	/** Never out of its own gate for nothing: its animals would come along. */
	@Override
	public void stroll(Vec3 to) {
		if (animals.isHome(to)) {
			super.stroll(to);
		}
	}

	@Override
	public String doing() {
		return super.doing() + (animals.isHome(this) ? "" : ", outside");
	}

	Animals animals() {
		return animals;
	}

	Gates gates() {
		return gates;
	}

	Shepherd shepherd() {
		return shepherd;
	}

	/** Whether one of them brings this animal through a gate right now. */
	public static boolean isCallingIn(Entity one) {
		return Shepherd.guides(one);
	}

	Stores stores() {
		return stores;
	}

	void shunChest(BlockPos pos) {
		chestsShunned.put(pos, level().getGameTime() + SHUNS_CHESTS_FOR);
	}

	// ---- Leads

	/** How many leads it has coiled on its shoulder, up to 4. */
	public int leads() {
		return entityData.get(DATA_LEADS);
	}

	/** The animals that hang on its leads. */
	public List<Mob> led() {
		return Leashable.leashableLeashedTo(this).stream().filter(Mob.class::isInstance).map(Mob.class::cast).toList();
	}

	/** Takes leads. What it has no room for falls down. */
	void coil(int more) {
		int room = Math.max(0, Leads.MOST - leads());
		entityData.set(DATA_LEADS, leads() + Math.min(more, room));
		if (more > room && level() instanceof ServerLevel level) {
			spawnAtLocation(level, new ItemStack(Items.LEAD, more - room));
		}
	}

	void leash(Mob one) {
		if (leads() > 0 && !one.mayBeLeashed()) {
			entityData.set(DATA_LEADS, leads() - 1);
			one.setLeashedTo(this, true);
		}
	}

	void release(Mob one) {
		if (one.getLeashHolder() == this) {
			one.removeLeash();
			coil(1);
		}
	}

	/**
	 * Where nothing drops, the game would let the leads of the dead vanish. An animal that goes through a portal by itself
	 * is no such case: it still has its lead there, and loses it on the ground a little later.
	 */
	@Override
	public void notifyLeasheeRemoved(Leashable one) {
		super.notifyLeasheeRemoved(one);
		if (!(level() instanceof ServerLevel level) || !(one instanceof Entity animal) || level.getGameRules().get(GameRules.ENTITY_DROPS)
				|| animal.canInteractWithLevel() && canInteractWithLevel() || animal.getRemovalReason() == Entity.RemovalReason.CHANGED_DIMENSION) {
			return;
		}
		if (canInteractWithLevel()) {
			coil(1);
		} else {
			animal.spawnAtLocation(level, Items.LEAD);
		}
	}

	/** One that cannot keep up, or not through a gate, is suddenly there again, before its lead tears. */
	void pullAlong(Mob one) {
		if (level().noCollision(one, one.getBoundingBox().move(position().subtract(one.position())))) {
			one.teleportTo(getX(), getY(), getZ());
			one.getNavigation().stop();
		}
	}

	/** Its own flock does not hold it up. A camel that sits in its way is wide. */
	@Override
	public void push(Entity other) {
		if (!leads(other)) {
			super.push(other);
		}
	}

	@Override
	protected void doPush(Entity other) {
		if (!leads(other)) {
			super.doPush(other);
		}
	}

	private boolean leads(Entity other) {
		return other instanceof Mob one && one.getLeashHolder() == this;
	}

	/** A goat on its lead does not leap, or it would hang over the fence. */
	private static void calm(Mob one) {
		one.getBrain().setMemory(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS, CALM_FOR);
	}

	@Override
	public List<Entity> letGo() {
		List<Mob> led = led();
		led.forEach(Leashable::removeLeash);
		return List.copyOf(led);
	}

	@Override
	public void takeUp(List<Entity> company, @Nullable ServerLevel from) {
		for (Entity one : company) {
			Entity arrived = from == null ? one
					: one.teleport(new TeleportTransition((ServerLevel) level(), position(), Vec3.ZERO, one.getYRot(), one.getXRot(), TeleportTransition.DO_NOTHING));
			if (arrived instanceof Mob animal && !animal.mayBeLeashed()) {
				animal.setLeashedTo(this, true);
			} else {
				coil(1);
			}
		}
	}

	/** A lead in the hand is for the golem. Whoever wants to lead the golem itself crouches. */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		ItemStack held = player.getItemInHand(hand);
		if (!isAlive() || getOwnerReference() != null && !isOwnedBy(player) || getLeashHolder() == player) {
			return super.interact(player, hand, location);
		}
		if (held.is(Items.LEAD) && !player.isSecondaryUseActive()) {
			if (player instanceof ServerPlayer asked) {
				if (leads() + led().size() >= Leads.MOST) {
					asked.sendOverlayMessage(says("full"));
				} else {
					coil(1);
					held.consume(1, player);
					playSound(SoundEvents.LEAD_TIED, 1, 1);
					leading.lookAgain();
				}
			}
			return InteractionResult.SUCCESS;
		}
		InteractionResult result = super.interact(player, hand, location);
		if (!result.consumesAction() && hand == InteractionHand.MAIN_HAND && held.isEmpty() && player.isSecondaryUseActive() && leads() > 0) {
			giveBack(player);
			return InteractionResult.SUCCESS;
		}
		return result;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		// Crouching with an empty hand asks for the leads.
		boolean asksForLeads = hand == InteractionHand.MAIN_HAND && player.isSecondaryUseActive() && player.getItemInHand(hand).isEmpty() && leads() > 0
				&& (getOwnerReference() == null || isOwnedBy(player));
		return asksForLeads ? InteractionResult.PASS : super.mobInteract(player, hand);
	}

	private void giveBack(Player player) {
		if (level().isClientSide()) {
			return;
		}
		ItemStack leads = new ItemStack(Items.LEAD, leads());
		entityData.set(DATA_LEADS, 0);
		player.getInventory().placeItemBackInInventory(leads, Prediction.SERVER_ONLY);
		playSound(SoundEvents.LEAD_UNTIED, 1, 1);
	}

	/** Its right hand. */
	@Override
	public Vec3 getRopeHoldPosition(float partialTicks) {
		float yaw = Mth.rotLerp(partialTicks, yBodyRotO, yBodyRot) * Mth.DEG_TO_RAD;
		double side = getBbWidth() * HAND.x, ahead = getBbWidth() * HAND.z;
		return getPosition(partialTicks).add(-Mth.cos(yaw) * side - Mth.sin(yaw) * ahead, getBbHeight() * HAND.y, -Mth.sin(yaw) * side + Mth.cos(yaw) * ahead);
	}

	// ---- Fighting

	@Override
	protected boolean isGuarded(LivingEntity one) {
		return one == this || one instanceof AbstractVillager || one.getType() == StonewakeContent.HAY_GOLEM || order() == Order.FOLLOW && one == ownerHere();
	}

	@Override
	protected double goes() {
		return 24;
	}

	@Override
	protected SoundEvent swingSound() {
		return StonewakeSounds.CLAY_GOLEM_SWING;
	}

	@Override
	public boolean isPrey() {
		return true;
	}

	// ---- Its end, and saving

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		if (leads() > 0) {
			spawnAtLocation(level, new ItemStack(Items.LEAD, leads()));
			entityData.set(DATA_LEADS, 0);
		}
		gates.closeAll(level);
	}

	@Override
	protected StonewakeSounds.Voice voice() {
		return StonewakeSounds.CLAY_GOLEM;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("leads", leads());
		output.store("open_gates", BlockPos.CODEC.listOf(), gates.opened());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		entityData.set(DATA_LEADS, Math.clamp(input.getIntOr("leads", 0), 0, Leads.MOST));
		gates.remember(input.read("open_gates", BlockPos.CODEC.listOf()).orElse(List.of()));
	}
}
