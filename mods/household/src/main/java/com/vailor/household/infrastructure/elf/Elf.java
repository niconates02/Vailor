package com.vailor.household.infrastructure.elf;

import com.mojang.serialization.Codec;
import com.vailor.core.game.Journeys;
import com.vailor.household.domain.Base;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.domain.elf.Comfort;
import com.vailor.household.domain.elf.Day;
import com.vailor.household.domain.elf.Family;
import com.vailor.household.domain.elf.Kind;
import com.vailor.household.domain.elf.Looks;
import com.vailor.household.domain.elf.Names;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.domain.elf.Voice;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.domain.talk.Request;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.HouseholdTags;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.band.Land;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Items;
import com.vailor.household.infrastructure.goods.Rights;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import com.vailor.household.infrastructure.slip.SlipItem;
import com.vailor.household.infrastructure.ui.Words;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A small person. In the wild it goes its own ways; with shackles on its ankles it lives in a cupboard and keeps the house going. */
public final class Elf extends PathfinderMob implements ContainerUser {
	private static final EntityDataAccessor<Integer> LOOKS = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.INT);
	/** From 0 to 1, for its ears. */
	private static final EntityDataAccessor<Float> MOOD = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.BOOLEAN);
	/** About to step through the air. */
	private static final EntityDataAccessor<Boolean> GATHERING = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<ItemStack> LANTERN = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Boolean> SITTING = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.BOOLEAN);
	/** On its back, as they carry it who live nowhere. */
	private static final EntityDataAccessor<Boolean> PACK = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> SHACKLES = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<ItemStack> SHOWN = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Optional<Component>> SPEECH = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.OPTIONAL_COMPONENT);
	/** All there is to say about its work, for whoever has its screen open. */
	private static final EntityDataAccessor<Optional<Component>> REPORT = SynchedEntityData.defineId(Elf.class, EntityDataSerializers.OPTIONAL_COMPONENT);

	public static final int SLIPS = 6;
	private static final EntityDimensions CURLED_UP = EntityDimensions.scalable(0.5F, 0.55F).withEyeHeight(0.4F);
	private static final int LIVES_EVERY = 20;
	private static final int BREATHER = 4;
	private static final int LOOKS_AGAIN_AFTER = 50;
	private static final int TRIES_AGAIN_AFTER = 120;
	private static final int REMEMBERS_FOR = 1200;
	private static final int HEALS_EVERY = 100;
	private static final double SPEAKS_WITHIN = 7;
	/** Closer than this, two of them would talk over each other. */
	private static final double IN_EACH_OTHERS_WAY = 6;
	private static final int SAYS_FOR = 100;
	private static final double STAYS_BY_NOOK = 5;
	private static final double KNOWS_NAMES_WITHIN = 48;

	/** Whose house elf it is. A wild one is nobody's. */
	private @Nullable Rights rights;
	/** The very ones that were put on it. */
	private ItemStack shackles = ItemStack.EMPTY;
	private boolean clinks;
	/** Where its nook is, or was. The middle of its base either way. */
	private @Nullable BlockPos home;
	/** The world that is in. The same place in another one means nothing. */
	private @Nullable ResourceKey<Level> homeWorld;
	private boolean housed;
	private Spirits spirits = Spirits.NEW_HERE;
	private Comfort comfort = Comfort.NONE;
	private final Bag bag = new Bag(this::showBag);
	private final SimpleContainer slips = new SimpleContainer(SLIPS) {
		@Override
		public void setChanged() {
			super.setChanged();
			readSlips();
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	};
	private final Duty[] slots = new Duty[SLIPS];
	private List<Duty> duties = List.of();

	private @Nullable Job job;
	private @Nullable Fetching fetching;
	private final Lantern lamp = new Lantern(this);
	private final Company company = new Company(this);
	private final Wandering wandering = new Wandering(this);
	private final Growing growing = new Growing(this);
	private final Courting courting = new Courting(this);
	private Wish wish = Wish.WORK;
	private boolean picksUp;
	private int nextDuty;
	private int thinksAt;
	private long saysUntil;
	/** Since when it has had something to say and let another talk, or -1. */
	private long waitsSince = -1;
	private int triesBagAt;
	private @Nullable Snag stuck;
	private @Nullable BlockPos openLid;
	private @Nullable Player visitor;
	private final Map<BlockPos, Integer> noWayTo = new HashMap<>();

	public Elf(EntityType<? extends Elf> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		if (getNavigation() instanceof GroundPathNavigation feet) {
			feet.setCanOpenDoors(true);
		}
		// Not all at once, when a house full of them is loaded.
		ambientSoundTime = -random.nextInt(Voice.SILENCE, Voice.MOST_REST);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 48)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new OpenDoorGoal(this, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(LOOKS, Looks.PLAIN.encode());
		data.define(MOOD, 1F);
		data.define(ASLEEP, false);
		data.define(GATHERING, false);
		data.define(LANTERN, ItemStack.EMPTY);
		data.define(SHACKLES, false);
		data.define(SITTING, false);
		data.define(PACK, true);
		data.define(SHOWN, ItemStack.EMPTY);
		data.define(SPEECH, Optional.empty());
		data.define(REPORT, Optional.empty());
	}

	// ---- Who it is

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		if (getCustomName() == null) {
			becomeSomebody(Land.kindAt(level.getLevel(), blockPosition()), level.getEntitiesOfClass(Elf.class, getBoundingBox().inflate(KNOWS_NAMES_WITHIN)).stream().map(Elf::getPlainTextName).toList());
		}
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	private void becomeSomebody(Kind kind, Collection<String> namesTaken) {
		RandomGenerator dice = RandomGenerator.of("L64X128MixRandom");
		looks(Looks.any(kind, dice));
		setCustomName(Component.literal(Names.any(dice, namesTaken)));
	}

	// ---- What its cave has taught it

	/** Who lives in the deep dark walks without a sound. */
	@Override
	public boolean dampensVibrations() {
		return looks().kind() == Kind.SCULK || super.dampensVibrations();
	}

	@Override
	public boolean canFreeze() {
		return looks().kind() != Kind.ICE && super.canFreeze();
	}

	// ---- The shackles on its ankles

	public boolean wearsShackles() {
		return entityData.get(SHACKLES);
	}

	/** In the house of its parents, and with something of each. */
	void isBornTo(Elf one, Elf other, Collection<String> namesTaken) {
		RandomGenerator dice = RandomGenerator.of("L64X128MixRandom");
		looks(Looks.childOf(one.looks(), other.looks(), dice));
		setCustomName(Component.literal(Names.childOf(one.getPlainTextName(), other.getPlainTextName(), dice, namesTaken)));
		belongTo(one.rights, ItemStack.EMPTY);
		home = one.home;
		homeWorld = one.homeWorld;
		growing.begin(one, other);
		takeItsSize();
	}

	private void takeItsSize() {
		getAttribute(Attributes.SCALE).setBaseValue(isYoung() ? Family.SIZE : 1);
		refreshDimensions();
	}

	public boolean isYoung() {
		return growing.isYoung();
	}

	Courting courting() {
		return courting;
	}

	/** Where it lives, or was born, if that is in this world. */
	BlockPos homeOrHere() {
		return home == null || isAbroad() ? blockPosition() : home;
	}

	private void belongTo(@Nullable Rights owner, ItemStack now) {
		rights = owner;
		entityData.set(PACK, owner == null);
		shackles = now;
		entityData.set(SHACKLES, !now.isEmpty());
	}

	/** From now on it is this player's house elf. It comes along until it is shown a nook. */
	public void putShacklesOn(Player player, ItemStack pair) {
		if (level() instanceof ServerLevel level) {
			wake(level);
		}
		if (level() instanceof ServerLevel level && rights == null) {
			wandering.isCaught(level, player.position());
		}
		wandering.stop();
		wandering.goOn(null);
		boolean isBornHere = isOwnedBy(player);
		belongTo(new Rights(player.getUUID(), player.getGameProfile().name()), pair);
		wish(Wish.FOLLOW);
		if (!isBornHere) {
			spirits(spirits.caught());
		}
		playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.8F, 1.5F);
	}

	/** Off they come. What it carried for the household stays here, and it goes as it came. */
	void letGo(ServerLevel level, Player player) {
		if (!isOwnedBy(player) || !wearsShackles()) {
			return;
		}
		wake(level);
		stopWork();
		company.stop();
		leaveNook(level);
		putDownAll(level);
		ItemStack pair = shackles;
		belongTo(null, ItemStack.EMPTY);
		player.getInventory().placeItemBackInInventory(pair, Prediction.PREDICTED);
		home = null;
		homeWorld = null;
		housed = false;
		wish = Wish.WORK;
		picksUp = false;
		stuck = null;
		wandering.setFree(level, player.position());
		playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.8F, 1.1F);
	}

	private void putDownAll(ServerLevel level) {
		bag.spill(stack -> spawnAtLocation(level, stack));
		spawnAtLocation(level, lamp.giveBack());
		slips.removeAllItems().forEach(stack -> spawnAtLocation(level, stack));
	}

	/** However far away that is, or nobody else could ever live there. */
	private void leaveNook(ServerLevel level) {
		ServerLevel there = homeLevel(level);
		if (housed && home != null && there != null && there.getBlockEntity(home) instanceof NookBlockEntity nook) {
			nook.leave(getUUID());
		}
	}

	/** Whether it wants a nook, and may be given one. */
	public boolean needsNook() {
		return isAlive() && wearsShackles() && (!housed || home != null && !isAbroad() && level().isLoaded(home) && nook().isEmpty());
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		super.playStepSound(pos, state);
		clinks = !clinks;
		if (clinks && wearsShackles()) {
			playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.07F, 1.7F + random.nextFloat() * 0.2F);
		}
	}

	/** @param nook a nook in this world that already counts it as the one who lives there */
	public void liveAt(BlockPos nook) {
		if (isAbroad()) {
			// The chests it had something from, or for, are in the world it lived in before.
			bag.forgetWays();
		}
		home = nook.immutable();
		homeWorld = level().dimension();
		housed = true;
		noWayTo.clear();
		wish(Wish.WORK);
	}

	public Looks looks() {
		return Looks.decode(entityData.get(LOOKS));
	}

	public void looks(Looks looks) {
		entityData.set(LOOKS, looks.encode());
	}

	public Optional<Rights> rights() {
		return Optional.ofNullable(rights);
	}

	public boolean isOwnedBy(Player player) {
		return rights != null && rights.player().equals(player.getUUID());
	}

	/** Its nook, if that is there and loaded. */
	public Optional<NookBlockEntity> nook() {
		return housed && home != null && !isAbroad() && level().isLoaded(home) && level().getBlockEntity(home) instanceof NookBlockEntity nook && getUUID().equals(nook.occupant())
				? Optional.of(nook) : Optional.empty();
	}

	public Base base() {
		return new Base(Spots.of(homeOrHere()));
	}

	/** Whether it is in another world than its nook. There it has no base, and nowhere to walk home to. */
	public boolean isAbroad() {
		return home != null && homeWorld != level().dimension();
	}

	private @Nullable ServerLevel homeLevel(ServerLevel level) {
		return homeWorld == null ? null : level.getServer().getLevel(homeWorld);
	}

	/** Whether a place in this world is on the ground around its nook. */
	boolean looksAfter(BlockPos pos) {
		return !isAbroad() && base().contains(Spots.of(pos));
	}

	/** Whether this is its nook, loaded or not, and wherever the elf is. */
	public boolean livesAt(NookBlockEntity nook) {
		return housed && nook.getBlockPos().equals(home) && nook.getLevel() != null && nook.getLevel().dimension() == homeWorld;
	}

	public Spirits spirits() {
		return spirits;
	}

	public void spirits(Spirits now) {
		spirits = now;
		entityData.set(MOOD, (float) now.mood());
	}

	public Comfort comfort() {
		return comfort;
	}

	// ---- What it was asked

	public Wish wish() {
		return wish;
	}

	/** Without a nook in this world there is no work: it stays with its householder. */
	public void wish(Wish asked) {
		Wish now = asked == Wish.WORK && (!housed || isAbroad()) && rights != null ? Wish.FOLLOW : asked;
		if (now != wish) {
			stopWork();
			company.stop();
			if (level() instanceof ServerLevel level) {
				wake(level);
			}
			wish = now;
			stuck = null;
			thinksAt = 0;
		}
	}

	public boolean picksUp() {
		return picksUp;
	}

	// ---- On journeys

	/** Whether it goes where its householder goes. */
	boolean follows() {
		return isAlive() && wearsShackles() && wish == Wish.FOLLOW;
	}

	/** Whether it can leave this very moment. */
	boolean comesAlong() {
		return follows() && !isPassenger() && !isLeashed() && !isAsleep();
	}

	/** Whether it stands there, and neither its feet nor its magic get it to a place. */
	boolean hasNoWayTo(BlockPos pos) {
		if (!onGround() && !isInLiquid() || housed && looksAfter(blockPosition()) && looksAfter(pos)) {
			return false;
		}
		Path way = getNavigation().createPath(pos, 1);
		return way == null || !way.canReach();
	}

	/** With its householder. In another world it is a new elf that arrives, with all this one has saved. */
	@Nullable Elf goAlong(ServerLevel to, Vec3 feet) {
		stopWork();
		company.stop();
		pop((ServerLevel) level());
		// The land there may still be loading. The ticket keeps it, or a second journey soon after would leave the elf behind.
		if (teleport(new TeleportTransition(to, feet, Vec3.ZERO, getYRot(), 0, Set.of(), TeleportTransition.PLACE_PORTAL_TICKET)) instanceof Elf arrived) {
			arrived.resetFallDistance();
			arrived.pop(to);
			return arrived;
		}
		return null;
	}

	/** A house elf steps into no portal by itself. It would be there before its householder, or without them, or come out elsewhere. */
	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return rights == null && super.canUsePortal(ignorePassenger);
	}

	/** Whether it picks up what its householder throws down, while it is with them. */
	public void picksUp(boolean now) {
		picksUp = now;
	}

	/** @return false if there is no such thing where it may look, or it is not at home */
	public boolean fetch(Request request) {
		if (rights == null || !housed || !looksAfter(blockPosition()) || bag.freePlaces() == 0) {
			return false;
		}
		stopWork();
		fetching = Fetching.look(this, request);
		if (fetching != null && level() instanceof ServerLevel level) {
			wake(level);
		}
		return fetching != null;
	}

	public Wandering wandering() {
		return wandering;
	}

	public boolean hasPack() {
		return entityData.get(PACK);
	}

	boolean holdsLight() {
		return lamp.isLit();
	}

	Lantern lamp() {
		return lamp;
	}

	void holdsUp(ItemStack lantern) {
		if (!ItemStack.matches(lantern, entityData.get(LANTERN))) {
			entityData.set(LANTERN, lantern.copy());
		}
	}

	/** The one in its hand, or nothing. */
	public ItemStack lantern() {
		return entityData.get(LANTERN);
	}

	public boolean isHoused() {
		return housed;
	}

	public float mood() {
		return entityData.get(MOOD);
	}

	public boolean isAsleep() {
		return entityData.get(ASLEEP);
	}

	public boolean isGathering() {
		return entityData.get(GATHERING);
	}

	public ItemStack shown() {
		return entityData.get(SHOWN);
	}

	public Optional<Component> speech() {
		return entityData.get(SPEECH);
	}

	public Optional<Component> report() {
		return entityData.get(REPORT);
	}

	// ---- What it has

	public Bag bag() {
		return bag;
	}

	private void showBag() {
		ItemStack first = bag.loads().stream().findFirst().map(Bag.Load::stack).orElse(ItemStack.EMPTY);
		if (!ItemStack.matches(first, entityData.get(SHOWN))) {
			entityData.set(SHOWN, first.copy());
		}
	}

	/** For what the bag would not hold after all. It lies at the elf's feet then, and is not lost. */
	void keep(ItemStack left) {
		if (!left.isEmpty() && level() instanceof ServerLevel server) {
			spawnAtLocation(server, left);
		}
	}

	public Container slips() {
		return slips;
	}

	public List<Duty> duties() {
		return duties;
	}

	private void readSlips() {
		var now = new ArrayList<Duty>();
		for (int i = 0; i < SLIPS; i++) {
			ItemStack slip = slips.getItem(i);
			if (slip.isEmpty()) {
				slots[i] = null;
			} else if (slots[i] == null || !slots[i].isFor(slip)) {
				slots[i] = new Duty(slip);
			}
			if (slots[i] != null) {
				now.add(slots[i]);
			}
		}
		duties = List.copyOf(now);
	}

	/** @return false if it has its hands full already */
	public boolean takeSlip(ItemStack slip) {
		for (int i = 0; i < SLIPS; i++) {
			if (slips.getItem(i).isEmpty()) {
				slips.setItem(i, slip.split(1));
				thinksAt = 0;
				return true;
			}
		}
		return false;
	}

	/** Chests it may take from for any chore. */
	List<Place> larder() {
		return duties.stream().filter(duty -> duty.chore().kind() == Chore.Kind.LARDER && isNear(duty.chore())).flatMap(duty -> duty.chore().from().stream()).toList();
	}

	/** How many of a thing a chore allows at a place, or 0. */
	int mostAt(Place place) {
		return duties.stream().map(Duty::chore).filter(chore -> (chore.kind() == Chore.Kind.CARRY || chore.kind() == Chore.Kind.TEND) && chore.most() > 0 && chore.target() != null && chore.target().isAt(place))
				.mapToInt(Chore::most).findFirst().orElse(0);
	}

	private boolean isNear(Chore chore) {
		return chore.world().equals(Spots.world(level())) && chore.tooFarFrom(base()) == null;
	}

	void stuckWith(@Nullable Snag why) {
		stuck = why;
	}

	/** What stops it, the worst thing first, or null if all is well. */
	public @Nullable Snag snag() {
		if (stuck != null) {
			return stuck;
		}
		return duties.stream().map(Duty::snag).filter(snag -> snag != null && snag.why().isTrouble()).findFirst().orElse(null);
	}

	// ---- Its day

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % LIVES_EVERY == 0 || tickCount <= 1) {
			live(level);
		}
		lamp.tick(level);
		if (rights == null) {
			wandering.tick(level);
			return;
		}
		if (!wearsShackles()) {
			growing.tick(level);
			return;
		}
		if (visitor != null) {
			getNavigation().stop();
			getLookControl().setLookAt(visitor);
			return;
		}
		if (isAsleep()) {
			if (!isNapTime(level) || nook().isEmpty()) {
				wake(level);
			}
			return;
		}
		if (fetching != null) {
			if (!fetching.tick(rights.player())) {
				fetching.stop();
				fetching = null;
				triesBagAt = 0;
			}
			return;
		}
		if (courting.tick(level)) {
			stopWork();
			return;
		}
		if (wish != Wish.WORK) {
			company.tick(level, rights.player());
			return;
		}
		if (job != null) {
			carryOn();
		} else if (tickCount >= thinksAt) {
			think(level);
		}
	}

	private void live(ServerLevel level) {
		if (housed && home != null && !isAbroad() && level.isLoaded(home) && nook().isEmpty()) {
			housed = false;
			wish(wish);
		}
		if (growing.olderBy(LIVES_EVERY)) {
			takeItsSize();
			Growing.celebrate(level, this);
		}
		courting.passes(LIVES_EVERY);
		if (!wearsShackles()) {
			// Outdoors it looks after itself, and at home its parents do.
			if (tickCount % HEALS_EVERY < LIVES_EVERY) {
				heal(1);
			}
			return;
		}
		comfort = nook().map(nook -> nook.comfort(level)).orElse(housed ? comfort : Comfort.NONE);
		spirits(spirits.after(LIVES_EVERY, isAsleep()).livingIn(comfort));
		if (tickCount % HEALS_EVERY < LIVES_EVERY && getHealth() < getMaxHealth() && spirits.food() > 0.2) {
			heal(1);
		}
		nook().ifPresent(nook -> nook.calls(getPlainTextName()));
		noWayTo.values().removeIf(until -> until <= tickCount);
		speak(level);
		if (isAsleep()) {
			level.sendParticles(ParticleTypes.SNEEZE, getX(), getY() + 0.7, getZ(), 1, 0.1, 0.05, 0.1, 0);
		} else if (random.nextInt(40) == 0) {
			level.sendParticles(spirits.mood() > 0.6 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SMOKE, getX(), getY() + 1.1, getZ(), 2, 0.15, 0.1, 0.15, 0);
		}
	}

	private boolean isNapTime(ServerLevel level) {
		return Day.isNapTime(level.getOverworldClockTime(), getUUID().hashCode());
	}

	private void think(ServerLevel level) {
		thinksAt = tickCount + BREATHER;
		if (!bag.isEmpty() && tickCount >= triesBagAt) {
			stuck = null;
			triesBagAt = tickCount + TRIES_AGAIN_AFTER;
			if (begin(PutAway.look(this))) {
				return;
			}
		}
		if (bag.isEmpty()) {
			stuck = null;
		}
		NookBlockEntity nook = nook().orElse(null);
		if (nook != null) {
			if (spirits.wantsToEat() && nook.hasMeal()) {
				begin(new Job(this, null, "eating").then(nook.place(), 30, this::eat));
				return;
			}
			if (isNapTime(level)) {
				begin(new Job(this, null, "going_to_bed").then(nook.place(), 10, this::lieDown));
				return;
			}
		}
		if (stuck != null) {
			// With full hands there is no working.
			return;
		}
		for (int i = 0; i < duties.size(); i++) {
			Duty duty = duties.get(Math.floorMod(nextDuty + i, duties.size()));
			if (duty.isDue(tickCount)) {
				duty.restUntil(tickCount + LOOKS_AGAIN_AFTER + random.nextInt(LOOKS_AGAIN_AFTER));
				if (begin(look(duty))) {
					duty.restUntil(tickCount);
					nextDuty = Math.floorMod(nextDuty + i + 1, duties.size());
					return;
				}
			}
		}
		idle(level);
	}

	private @Nullable Job look(Duty duty) {
		Chore chore = duty.chore();
		if (!isNear(chore)) {
			duty.snag(new Snag(Snag.Why.TOO_FAR, chore.tooFarFrom(base())));
			return null;
		}
		if (chore.kind() == Chore.Kind.LARDER) {
			duty.snag(null);
			return null;
		}
		for (Place place : Stream.concat(chore.from().stream(), Stream.ofNullable(chore.target())).toList()) {
			Snag trouble = Goods.trouble((ServerLevel) level(), rights, place);
			if (trouble != null) {
				duty.snag(trouble);
				return null;
			}
		}
		return switch (chore.kind()) {
			case CARRY -> Carrying.look(this, duty);
			case TEND -> Tending.look(this, duty);
			case FARM -> Farming.look(this, duty);
			case STOCK -> Crafting.look(this, duty);
			case LARDER -> null;
		};
	}

	private boolean begin(@Nullable Job next) {
		job = next;
		return next != null;
	}

	private void carryOn() {
		Job.Status status = job.tick();
		if (status == Job.Status.RUNNING) {
			return;
		}
		Job ended = job;
		stopWork();
		thinksAt = tickCount + BREATHER;
		if (status == Job.Status.FAILED && ended.duty != null) {
			ended.duty.snag(ended.failure());
			ended.duty.restUntil(tickCount + TRIES_AGAIN_AFTER);
		}
	}

	private void stopWork() {
		if (job != null) {
			job.stop();
			job = null;
			triesBagAt = 0;
		}
		if (fetching != null) {
			fetching.stop();
			fetching = null;
		}
	}

	/** Whatever it is called that it does. */
	public String doing() {
		return isAsleep() ? "asleep" : fetching != null ? "fetching" : wish != Wish.WORK ? "with_you" : job != null ? job.doing : "idle";
	}

	/** Nothing to do: it stays about its nook. */
	private void idle(ServerLevel level) {
		thinksAt = tickCount + 10;
		if (home == null || isAbroad()) {
			return;
		}
		if (!looksAfter(blockPosition())) {
			// Out here it has no magic, and has to walk, as far as it can see each time.
			if (getNavigation().isDone()) {
				getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.2);
			}
			return;
		}
		if (distanceToSqr(Vec3.atBottomCenterOf(home)) > STAYS_BY_NOOK * STAYS_BY_NOOK) {
			nook().ifPresent(nook -> begin(new Job(this, null, "idle").then(nook.place(), 1, () -> { })));
			return;
		}
		if (random.nextInt(12) == 0 && getNavigation().isDone()) {
			BlockPos somewhere = home.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
			if (Standing.feet(level, somewhere) != null) {
				getNavigation().moveTo(somewhere.getX() + 0.5, somewhere.getY(), somewhere.getZ() + 0.5, 0.6);
			}
		}
		Player near = level.getNearestPlayer(this, 6);
		if (near != null) {
			getLookControl().setLookAt(near);
		}
	}

	private void eat() {
		nook().ifPresent(nook -> {
			ItemStack meal = nook.takeMeal();
			if (!meal.isEmpty()) {
				ItemStack dish = feed(meal);
				nook.put(dish);
				keep(bag.add(dish, null, null));
			}
		});
	}

	/** @return the empty dish, if it came in one */
	ItemStack feed(ItemStack meal) {
		UseRemainder dish = meal.get(DataComponents.USE_REMAINDER);
		spirits(spirits.fed(Items.nutrition(meal)));
		playSound(SoundEvents.GENERIC_EAT.value(), 0.6F, 1.5F);
		return dish == null ? ItemStack.EMPTY : dish.convertInto().create();
	}

	public boolean isSitting() {
		return entityData.get(SITTING);
	}

	void sits(boolean now) {
		if (now != isSitting()) {
			entityData.set(SITTING, now);
		}
	}

	/** Where it is, outdoors. */
	void liesDown() {
		getNavigation().stop();
		entityData.set(ASLEEP, true);
	}

	void facesTo(Vec3 there) {
		float turned = (float) Math.toDegrees(Math.atan2(there.z - getZ(), there.x - getX())) - 90;
		setYRot(turned);
		setYBodyRot(turned);
		setYHeadRot(turned);
	}

	private void lieDown() {
		nook().ifPresent(nook -> {
			Vec3 inside = nook.inside();
			getNavigation().stop();
			snapTo(inside.x, inside.y, inside.z, nook.facing(), 0);
			setYBodyRot(nook.facing());
			setYHeadRot(nook.facing());
			setDeltaMovement(Vec3.ZERO);
			entityData.set(ASLEEP, true);
		});
	}

	/** Gets up, in front of its nook if there is room. */
	void wake(ServerLevel level) {
		if (!isAsleep()) {
			return;
		}
		entityData.set(ASLEEP, false);
		nook().map(NookBlockEntity::front).map(front -> Standing.feet(level, front)).ifPresent(feet -> snapTo(feet.x, feet.y, feet.z, getYRot(), 0));
		thinksAt = tickCount + BREATHER;
	}

	/** Says what is wrong as long as somebody is there to hear it. */
	private void speak(ServerLevel level) {
		Snag snag = snag();
		boolean heard = !isAsleep() && visitor == null && level.getNearestPlayer(this, SPEAKS_WITHIN) != null;
		Optional<Component> line = !heard || rights == null ? Optional.empty() : snag != null && wish == Wish.WORK ? Optional.of(Words.snag(level, snag)) : job == null ? Words.trouble(this) : Optional.empty();
		if (line.isEmpty()) {
			waitsSince = -1;
		} else if (!mayTalk(level)) {
			line = Optional.empty();
		}
		if (!line.equals(entityData.get(SPEECH))) {
			entityData.set(SPEECH, line);
		}
		if (visitor != null) {
			entityData.set(REPORT, Optional.of(Words.report(level, this)));
		}
	}

	/** They take turns: one at a time, and whoever has waited longest is next. */
	private boolean mayTalk(ServerLevel level) {
		long now = level.getGameTime();
		List<Elf> near = level.getEntitiesOfClass(Elf.class, getBoundingBox().inflate(IN_EACH_OTHERS_WAY), other -> other != this && other.isAlive() && distanceTo(other) <= IN_EACH_OTHERS_WAY);
		if (speech().isPresent()) {
			// Two who were talking when they met: the one who began first goes on.
			boolean interrupts = near.stream().anyMatch(other -> other.speech().isPresent() && (other.saysUntil < saysUntil || other.saysUntil == saysUntil && other.getId() < getId()));
			if (!interrupts && (now < saysUntil || near.stream().noneMatch(other -> other.waitsSince >= 0))) {
				return true;
			}
			waitsSince = now;
			return false;
		}
		waitsSince = waitsSince < 0 ? now : waitsSince;
		if (near.stream().anyMatch(other -> other.speech().isPresent() || other.waitsSince >= 0 && other.waitsSince < waitsSince)) {
			return false;
		}
		waitsSince = -1;
		saysUntil = now + SAYS_FOR;
		return true;
	}

	// ---- Getting about

	boolean remembersNoWayTo(BlockPos stand) {
		return noWayTo.containsKey(stand);
	}

	void rememberNoWayTo(BlockPos stand) {
		noWayTo.put(stand.immutable(), tickCount + REMEMBERS_FOR);
	}

	void gathers(boolean now) {
		if (now != isGathering()) {
			entityData.set(GATHERING, now);
		}
	}

	/** The step through the air itself. */
	void stepTo(ServerLevel level, Vec3 feet) {
		pop(level);
		stopRiding();
		snapTo(feet.x, feet.y, feet.z, getYRot(), getXRot());
		setDeltaMovement(Vec3.ZERO);
		fallDistance = 0;
		pop(level);
	}

	private void pop(ServerLevel level) {
		level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 7, 0.2, 0.25, 0.2, 0.02);
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, getSoundSource(), 0.7F, 0.7F + random.nextFloat() * 0.2F);
	}

	void open(Place place) {
		closeLid();
		BlockPos pos = Spots.pos(place);
		if (level().getBlockEntity(pos) instanceof Container container && !(level().getBlockEntity(pos) instanceof NookBlockEntity)) {
			openLid = pos;
			container.startOpen(this);
		}
	}

	void closeLid() {
		if (openLid != null) {
			BlockPos pos = openLid;
			openLid = null;
			if (level().isLoaded(pos) && level().getBlockEntity(pos) instanceof Container container) {
				container.stopOpen(this);
			}
		}
	}

	@Override
	public boolean hasContainerOpen(ContainerOpenersCounter container, BlockPos pos) {
		return pos.equals(openLid);
	}

	@Override
	public double getContainerInteractionRange() {
		return 3;
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return isAsleep() ? CURLED_UP : super.getDefaultDimensions(pose);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (ASLEEP.equals(accessor)) {
			refreshDimensions();
		}
	}

	@Override
	public boolean isPushable() {
		return !isAsleep() && super.isPushable();
	}

	// ---- People

	/** The game itself sees to name tags, and before anything else. */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 where) {
		ItemStack held = player.getItemInHand(hand);
		boolean names = held.is(net.minecraft.world.item.Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME);
		if (names && rights != null && !isOwnedBy(player)) {
			return InteractionResult.PASS;
		}
		InteractionResult result = super.interact(player, hand, where);
		if (names && result.consumesAction() && !level().isClientSide()) {
			wandering.named();
		}
		return result;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (!(player instanceof ServerPlayer someone) || !(level() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack held = player.getItemInHand(hand);
		if (held.is(HouseholdTags.COURTING_FOOD) && isOwnedBy(player) && !courting.isAtIt() && (wearsShackles() || isYoung())) {
			treat(level, someone, held);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (Items.isMeal(held) && spirits.food() < 0.95) {
			ItemStack dish = feed(held.consumeAndReturn(1, player));
			if (!dish.isEmpty() && !player.hasInfiniteMaterials()) {
				player.getInventory().placeItemBackInInventory(dish, Prediction.PREDICTED);
			}
			wandering.trust();
			level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.1, getZ(), 3, 0.2, 0.1, 0.2, 0);
		} else if (held.is(HouseholdTags.LANTERNS) && !isYoung() && (rights == null || isOwnedBy(player)) && !lamp.isLike(held)) {
			takeLantern(level, someone, held);
		} else if (rights != null && !isOwnedBy(player)) {
			someone.sendOverlayMessage(Words.text("not_yours", getName()));
		} else if (isYoung()) {
			someone.sendOverlayMessage(Words.text("elf.too_young", getName()));
		} else if (!wearsShackles()) {
			boolean puts = held.is(HouseholdContent.SHACKLES), born = rights != null;
			if (puts) {
				putShacklesOn(player, held.consumeAndReturn(1, player));
			}
			someone.sendOverlayMessage(Words.text(puts ? "elf.caught" : born ? "elf.grown" : "stranger", getName()));
		} else if (held.is(HouseholdContent.CHORE_SLIP)) {
			receive(someone, held);
		} else {
			wake(level);
			ElfMenu.open(someone, this, held.isEmpty() && player.isSecondaryUseActive() && wearsShackles());
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	/** The one it had comes back. A wild one trusts whoever gives it a light. */
	private void takeLantern(ServerLevel level, ServerPlayer player, ItemStack held) {
		wake(level);
		ItemStack before = lamp.take(held.consumeAndReturn(1, player));
		if (!before.isEmpty()) {
			player.getInventory().placeItemBackInInventory(before, Prediction.PREDICTED);
		}
		if (rights == null) {
			wandering.trust();
			level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.1, getZ(), 3, 0.2, 0.1, 0.2, 0);
		}
		Blocks.LANTERN.defaultBlockState().getSounds(level).placeSound().ifPresent(sound -> playSound(sound.value(), 0.6F, 1.3F));
		player.sendOverlayMessage(Words.text("elf.takes_lantern", getName()));
	}

	/** Two who are both given some court. A young one grows a little faster by it. */
	private void treat(ServerLevel level, ServerPlayer player, ItemStack held) {
		Family.No no = isYoung() ? null : courting.objection(level);
		if (no != null) {
			player.sendOverlayMessage(Words.text("elf.no." + no.name().toLowerCase(Locale.ROOT), getName()));
			return;
		}
		ItemStack dish = feed(held.consumeAndReturn(1, player));
		if (!dish.isEmpty() && !player.hasInfiniteMaterials()) {
			player.getInventory().placeItemBackInInventory(dish, Prediction.PREDICTED);
		}
		if (isYoung()) {
			growing.treat();
		} else {
			wake(level);
			courting.begin(level);
		}
		level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.1, getZ(), 5, 0.3, 0.2, 0.3, 0);
	}

	private void receive(ServerPlayer player, ItemStack held) {
		Chore chore = SlipItem.read(held);
		if (!housed) {
			player.sendOverlayMessage(Words.text("elf.says.no_nook", getName()));
		} else if (!chore.isComplete()) {
			player.sendOverlayMessage(Words.missing(chore));
		} else if (!isNear(chore)) {
			player.sendOverlayMessage(Words.text("elf.too_far", getName()));
		} else if (!takeSlip(held)) {
			player.sendOverlayMessage(Words.text("elf.enough_slips", getName()));
		} else {
			player.sendOverlayMessage(Words.text("elf.takes_slip", getName()));
			playSound(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 0.7F, 1.6F);
			if (random.nextInt(Voice.ANSWERS) == 0) {
				playSound(sound(Voice.Noise.JOB), 0.5F, getVoicePitch());
			}
		}
	}

	void visit(@Nullable Player by) {
		visitor = by;
		if (by == null) {
			entityData.set(REPORT, Optional.empty());
			thinksAt = 0;
		} else if (level() instanceof ServerLevel level) {
			stopWork();
			entityData.set(REPORT, Optional.of(Words.report(level, this)));
		}
	}

	// ---- Harm

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && rights == null) {
			Vec3 from = source.getSourcePosition() == null ? position() : source.getSourcePosition();
			wandering.takeFright(from);
			wandering.warnTheOthers(level, from);
		}
		if (hurt && isAlive()) {
			wake(level);
			stopWork();
			if (rights != null && home != null && wish == Wish.WORK) {
				nook().ifPresent(nook -> begin(new Job(this, null, "hiding").then(nook.place(), 60, () -> { })));
			}
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		boolean was = isRemoved() || isDeadOrDying() && deathTime > 0;
		super.die(source);
		if (!was && level() instanceof ServerLevel level) {
			leaveNook(level);
			ServerPlayer player = rights == null ? null : level.getServer().getPlayerList().getPlayer(rights.player());
			if (player != null) {
				player.sendSystemMessage(getCombatTracker().getDeathMessage());
			}
		}
	}

	/** All it had is left where it was: its bag, its lantern, the slips and the shackles. */
	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		putDownAll(level);
		spawnAtLocation(level, shackles);
		belongTo(rights, ItemStack.EMPTY);
	}

	/** Falling out of the world would take somebody's goods with it. */
	@Override
	protected void onBelowWorld() {
		ServerLevel there = level() instanceof ServerLevel level ? homeLevel(level) : null;
		if (home == null || there == null || home.getY() <= there.getMinY()) {
			super.onBelowWorld();
		} else if (there == level() && there.isLoaded(home)) {
			stepTo(there, Vec3.atBottomCenterOf(home.above()));
		} else {
			there.getChunk(home);
			ServerPlayer householder = rights == null ? null : there.getServer().getPlayerList().getPlayer(rights.player());
			if (householder != null) {
				householder.sendSystemMessage(Words.text("elf.back_home", getName()));
			}
			goAlong(there, Vec3.atBottomCenterOf(home.above()));
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return sound(Voice.Noise.HURT);
	}

	@Override
	protected SoundEvent getDeathSound() {
		return sound(Voice.Noise.DEATH);
	}

	private SoundEvent sound(Voice.Noise noise) {
		return ElfSounds.of(Voice.of(getUUID()), noise);
	}

	@Override
	public float getVoicePitch() {
		return Voice.pitch(getUUID(), isYoung()) + (random.nextFloat() - 0.5F) * 0.06F;
	}

	@Override
	public int getAmbientSoundInterval() {
		return Voice.LEAST_REST;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isAsleep() || isGathering() ? null : sound(Voice.mood(mood(), RandomGenerator.of("L64X128MixRandom")));
	}

	/** Softly, and then not again for a long while. Whoever is near keeps quiet for a bit as well. */
	@Override
	public void playAmbientSound() {
		SoundEvent said = getAmbientSound();
		ambientSoundTime = -random.nextInt(Voice.LEAST_REST, Voice.MOST_REST + 1);
		if (said != null && !level().isClientSide()) {
			playSound(said, 0.45F, getVoicePitch());
			for (Elf other : level().getEntitiesOfClass(Elf.class, getBoundingBox().inflate(Voice.HEARD), one -> one != this && one.ambientSoundTime > -Voice.SILENCE)) {
				other.ambientSoundTime = -random.nextInt(Voice.SILENCE, 2 * Voice.SILENCE);
			}
		}
	}

	// ---- Staying in the world

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean requiresCustomPersistence() {
		return true;
	}

	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		if (!level().isClientSide()) {
			stopWork();
			closeLid();
		}
		if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
			Journeys.leftBehind(ElvesComeAlong.ELVES, this);
		}
		super.onRemoval(reason);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("looks", looks().encode());
		if (rights != null) {
			output.store("owner", UUIDUtil.CODEC, rights.player());
			output.putString("owner_name", rights.name());
			output.store("shackles", ItemStack.OPTIONAL_CODEC, shackles);
		}
		if (home != null) {
			output.store("nook", BlockPos.CODEC, home);
			output.storeNullable("nook_world", Level.RESOURCE_KEY_CODEC, homeWorld);
			output.putBoolean("housed", housed);
			output.store("comfort", Codec.BOOL.listOf(), List.of(comfort.roofed(), comfort.lit(), comfort.roomInFront()));
		}
		output.putDouble("food", spirits.food());
		output.putDouble("rest", spirits.rest());
		output.putBoolean("asleep", isAsleep());
		output.putBoolean("sitting", isSitting());
		wandering.save(output);
		growing.save(output);
		courting.save(output);
		output.putInt("wish", wish.ordinal());
		output.putBoolean("picks_up", picksUp);
		bag.save(output);
		lamp.save(output);
		var written = new ArrayList<ItemStack>();
		for (int i = 0; i < SLIPS; i++) {
			if (!slips.getItem(i).isEmpty()) {
				written.add(slips.getItem(i).copy());
			}
		}
		output.store("slips", ItemStack.CODEC.listOf(), written);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		looks(Looks.decode(input.getIntOr("looks", looks().encode())));
		// Who kept house before there were shackles has them on now.
		Rights owner = input.read("owner", UUIDUtil.CODEC).map(id -> new Rights(id, input.getStringOr("owner_name", ""))).orElse(null);
		belongTo(owner, owner == null ? ItemStack.EMPTY : input.read("shackles", ItemStack.OPTIONAL_CODEC).orElseGet(() -> new ItemStack(HouseholdContent.SHACKLES)));
		wandering.load(input);
		growing.load(input);
		courting.load(input);
		takeItsSize();
		entityData.set(SITTING, input.getBooleanOr("sitting", false));
		home = input.read("nook", BlockPos.CODEC).orElse(null);
		// Earlier it was not written down, and taken to be wherever the elf was.
		homeWorld = home == null ? null : input.read("nook_world", Level.RESOURCE_KEY_CODEC).orElse(level().dimension());
		housed = home != null && input.getBooleanOr("housed", false);
		comfort = input.read("comfort", Codec.BOOL.listOf()).filter(saved -> saved.size() == 3).map(saved -> new Comfort(saved.get(0), saved.get(1), saved.get(2))).orElse(Comfort.NONE);
		spirits(new Spirits(input.getDoubleOr("food", Spirits.NEW_HERE.food()), input.getDoubleOr("rest", Spirits.NEW_HERE.rest()), Spirits.NEW_HERE.home()));
		entityData.set(ASLEEP, input.getBooleanOr("asleep", false));
		wish = Wish.values()[Math.clamp(input.getIntOr("wish", 0), 0, Wish.values().length - 1)];
		if (rights != null && (!housed || isAbroad()) && wish == Wish.WORK) {
			wish = Wish.FOLLOW;
		}
		picksUp = input.getBooleanOr("picks_up", false);
		bag.load(input);
		lamp.load(input);
		showBag();
		slips.clearContent();
		List<ItemStack> written = input.read("slips", ItemStack.CODEC.listOf()).orElse(List.of());
		for (int i = 0; i < Math.min(SLIPS, written.size()); i++) {
			slips.setItem(i, written.get(i));
		}
		readSlips();
	}
}
