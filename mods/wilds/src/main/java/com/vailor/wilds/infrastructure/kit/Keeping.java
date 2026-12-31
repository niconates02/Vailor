package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.pets.Mood;
import com.vailor.wilds.domain.pets.Order;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A pet's life with its owner: its orders, its bed and its mood. Every {@link WildAnimal} that can be
 * won over and is not ridden has one; see {@link WildAnimal#isPet}. Server only.
 */
public final class Keeping {
	/** Blocks it strays from its home. */
	public static final int HOME_RANGE = 12;
	/** Carried further than this from home, it lives where it ended up. */
	private static final double CARRIED_OFF = 64;
	/** From this far it goes back to the bed it knows. */
	private static final double KNOWS_THE_WAY = 32;
	static final int LOOKS_FOR_BED_WITHIN = 12;
	private static final int LOOKS_FOR_BED_UP_TO = 4;
	private static final double OTHER_PETS = 48;
	static final int SHARE_A_BED = 4;
	private static final double OWNER_NEAR = 10;
	private static final int CHECKS_EVERY = 20;
	private static final int WELCOME = 600;
	private static final int A_PAT = 1200;
	private static final int A_TREAT = 2400;
	static final TagKey<Block> BEDS = AnimalType.blockTag("pet_beds");

	private final WildAnimal pet;
	private @Nullable BlockPos home;
	private @Nullable BlockPos bed;
	private boolean sentToBed;
	private Mood mood = Mood.ordinary(0);

	Keeping(WildAnimal pet) {
		this.pet = pet;
	}

	private long now() {
		return pet.level().getGameTime();
	}

	// ---- Orders ----

	public Order order() {
		return pet.isOrderedToSit() ? Order.SIT : home != null ? Order.STAY_HOME : Order.FOLLOW;
	}

	public void order(Order order) {
		pet.setOrderedToSit(order == Order.SIT);
		pet.getNavigation().stop();
		pet.setTarget(null);
		home = null;
		sentToBed = false;
		pet.clearHome();
		if (order == Order.STAY_HOME) {
			if (!isBed(bed) || !bed.closerToCenterThan(pet.position(), KNOWS_THE_WAY)) {
				bed = findBed();
			}
			home = bed == null ? pet.blockPosition() : bed;
			sentToBed = bed != null;
			keepHome();
		}
	}

	/** Its owner clicked: on to the next order, and a line that says which. */
	public void nextOrder(ServerPlayer owner) {
		order(order().next());
		String told = switch (order()) {
			case FOLLOW -> "follows";
			case SIT -> "sits";
			case STAY_HOME -> bed == null ? "stays_here" : "stays_by_bed";
		};
		owner.sendOverlayMessage(Component.translatable("vailor_wilds.pet." + told, pet.getDisplayName()));
	}

	/** Whether it lives around a home of its own now. */
	boolean keepHome() {
		if (home == null) {
			return false;
		}
		if (pet.isLeashed() || pet.isPassenger()) {
			pet.clearHome();
			return true;
		}
		if (!home.closerToCenterThan(pet.position(), CARRIED_OFF)) {
			home = pet.blockPosition();
		}
		pet.setHomeTo(home, HOME_RANGE);
		return true;
	}

	// ---- Bed ----

	/** The bed it sleeps in, while that still stands. */
	public @Nullable BlockPos bed() {
		if (bed != null && pet.level().isLoaded(bed) && !isBed(bed)) {
			bed = null;
			sentToBed = false;
		}
		return bed;
	}

	private boolean isBed(@Nullable BlockPos pos) {
		return pos != null && pet.level().isLoaded(pos) && pet.level().getBlockState(pos).is(pet.beds());
	}

	/** Searches some thousand blocks, so only when told to or now and then at bedtime. */
	private @Nullable BlockPos findBed() {
		return Nearby.closest(pet.blockPosition(), LOOKS_FOR_BED_WITHIN, LOOKS_FOR_BED_UP_TO, pos -> isBed(pos) && isFree(pos));
	}

	private boolean isFree(BlockPos pos) {
		int room = pet.level().getBlockState(pos).getBlock() instanceof PetHome house ? house.room() : pet.sharesBed() ? SHARE_A_BED : 1;
		return ownersOf(pos, OTHER_PETS) < room;
	}

	/** Other pets that call it their bed, as far as they are near. */
	private int ownersOf(BlockPos pos, double within) {
		return sleepersOf(pet.level(), pos, within, pet).size();
	}

	private static List<WildAnimal> sleepersOf(Level level, BlockPos pos, double within, @Nullable WildAnimal except) {
		return level.getEntitiesOfClass(WildAnimal.class, new AABB(pos).inflate(within),
				other -> other != except && other.isPet() && pos.equals(other.keeping().bed));
	}

	/** The pets whose bed this is and that are in it now. */
	public static List<WildAnimal> inside(Level level, BlockPos pos) {
		return sleepersOf(level, pos, 0, null).stream().filter(pet -> pet.blockPosition().equals(pos)).toList();
	}

	/** Whether the pets that live in this bed leave room for another. */
	public static boolean hasRoom(Level level, BlockPos pos, PetHome house) {
		return sleepersOf(level, pos, OTHER_PETS, null).size() < house.room();
	}

	/** Its own place in a {@link PetHome}, or null in any other bed. */
	@Nullable Vec3 place() {
		if (bed == null || !(pet.level().getBlockState(bed).getBlock() instanceof PetHome house)) {
			return null;
		}
		List<WildAnimal> others = sleepersOf(pet.level(), bed, 1, pet);
		int index = (int) others.stream().filter(other -> other.getUUID().compareTo(pet.getUUID()) < 0).count();
		return house.place(pet.level().getBlockState(bed), bed, index, others.size() + 1);
	}

	/** Whether it is behind the shut door of its own home. Server only. */
	public boolean isShutIn() {
		return bed != null && pet.isTame() && bed.equals(pet.blockPosition()) && bed() != null
				&& pet.level().getBlockState(bed).getBlock() instanceof PetHome house && house.isShut(pet.level().getBlockState(bed));
	}

	/** Its owner put it into this bed: it lives here from now on. */
	public void settleIn(BlockPos bed) {
		this.bed = bed.immutable();
		order(Order.STAY_HOME);
		sentToBed = false;
	}

	/** Whether another one lies in its bed too, or is about to. */
	boolean hasBedfellows() {
		return bed != null && ownersOf(bed, 1) > 0;
	}

	/** Looks for a free bed if it has none. */
	void chooseBed() {
		if (bed() == null) {
			bed = findBed();
		}
	}

	/** On its way to bed because it was told to, whatever the hour. */
	boolean isSentToBed() {
		return sentToBed;
	}

	void arrived() {
		sentToBed = false;
	}

	// ---- Mood ----

	public boolean isCheerful() {
		return mood.isCheerful(now());
	}

	public void pleased(int ticks) {
		mood = mood.pleased(now(), ticks);
	}

	void patted() {
		pleased(A_PAT);
	}

	void treated() {
		pleased(A_TREAT);
	}

	void won() {
		mood = Mood.ordinary(now());
		treated();
	}

	void tick(ServerLevel level) {
		if (pet.tickCount % CHECKS_EVERY != 0) {
			return;
		}
		LivingEntity owner = pet.getOwner();
		if (owner != null && owner.isAlive() && owner.level() == level && pet.distanceTo(owner) < OWNER_NEAR) {
			if (mood.isReunion(now())) {
				pleased(WELCOME);
				pet.playAmbientSound();
			}
			mood = mood.seesOwner(now());
		}
		if (pet.getVehicle() instanceof AbstractBoat boat && pet.comesAlong() && owner != null && !boat.hasPassenger(owner)) {
			pet.stopRiding();
		}
		pet.setCheerful(isCheerful());
	}

	// ---- Saving ----

	void save(ValueOutput output) {
		output.storeNullable("PetHome", BlockPos.CODEC, home);
		output.storeNullable("PetBed", BlockPos.CODEC, bed);
		output.putLong("CheerfulUntil", mood.cheerfulUntil());
		output.putLong("OwnerSeen", mood.ownerSeen());
	}

	void load(ValueInput input) {
		home = input.read("PetHome", BlockPos.CODEC).orElse(null);
		bed = input.read("PetBed", BlockPos.CODEC).orElse(null);
		mood = new Mood(input.getLongOr("CheerfulUntil", 0), input.getLongOr("OwnerSeen", now()));
	}
}
