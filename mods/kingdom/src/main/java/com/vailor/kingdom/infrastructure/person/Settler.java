package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.realm.Contentment;
import com.vailor.kingdom.domain.realm.Quarrel;
import com.vailor.kingdom.domain.realm.Wish;
import com.vailor.kingdom.domain.style.Grade;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Roofs;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.Decision;
import com.vailor.kingdom.domain.mind.Mind;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.mind.Situation;
import com.vailor.kingdom.domain.person.Injury;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Service;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.realm.Alarm;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.work.Snag;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.save.RealmCodecs;
import com.vailor.kingdom.infrastructure.ui.Screens;
import com.vailor.kingdom.infrastructure.ui.Texts;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A person's body. Who they are is a {@link Subject} kept by their realm; this carries out what the
 * {@link Mind} decides. Someone placed without a realm to live in is a stranger, who only looks about.
 */
public final class Settler extends PathfinderMob {
	/** How a body is held, apart from the game's own poses. */
	public enum Posture { UPRIGHT, HURT, DOZING, KNEELING }

	private static final EntityDataAccessor<String> LOOKS = SynchedEntityData.defineId(Settler.class, EntityDataSerializers.STRING);
	/** The post they hold, for what they wear to it. */
	private static final EntityDataAccessor<String> POST = SynchedEntityData.defineId(Settler.class, EntityDataSerializers.STRING);
	/** The rank they hold among those who keep watch, or nothing. */
	private static final EntityDataAccessor<String> RANK = SynchedEntityData.defineId(Settler.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> COLOUR = SynchedEntityData.defineId(Settler.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<ItemStack> BANNER = SynchedEntityData.defineId(Settler.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Byte> POSTURE = SynchedEntityData.defineId(Settler.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Optional<Component>> SPEECH =
			SynchedEntityData.defineId(Settler.class, EntityDataSerializers.OPTIONAL_COMPONENT);

	private static final int THINK_EVERY = 20;
	/** A cottage gives this much, a fine house three times as much. */
	private static final double CHEER_PER_GRADE = 0.06;
	private static final double LONELY_BELOW = 0.5;
	private static final int BLOCKED_FOR = 600;
	private static final int HEALS_EVERY = 100;
	private static final int KEEPS_COMPANY_EVERY = 1200;
	private static final int TENDED_PER_USE = 5;
	private static final double WARNS_WITHIN = 16;
	private static final int LOOKS_UP_FROM_WORK_EVERY = 1200;
	private static final int THINKS_OF_WISHES_EVERY = 100;
	private static final int SHOWS_FEELINGS = 6;
	/** Someone who has just said what they would like talks about other things for a while. */
	private static final int TELLS_AGAIN_AFTER = 1200;
	/** Running past someone this near is leaving them behind. */
	private static final double LEAVES_BEHIND_WITHIN = 12;
	private static final double STANDS_BY_WITHIN = 16;
	/** Nobody asks for the same thing over and over. */
	private static final int ASKS_EVERY = 2400;
	/** Someone lying down is low, but must be easy to click on. */
	private static final EntityDimensions LYING = EntityDimensions.scalable(1.1F, 0.6F).withEyeHeight(0.3F);

	private @Nullable UUID realm;
	private @Nullable UUID subject;
	private int bodyNumber;
	/** Only for someone without a realm. */
	private @Nullable Subject stranger;

	private Decision decision = new Decision(Activity.WANDER, Reason.NOTHING_PRESSING, null);
	private @Nullable Situation situation;
	private Senses.@Nullable Seen seen;
	private @Nullable Errand errand;
	private int held;
	private boolean thinkNow = true;
	private boolean caughtUp;
	private Vec3 gaze = Vec3.ZERO;
	private int gazesUntil;
	private boolean arriving;
	private final Map<Activity, Integer> blocked = new EnumMap<>(Activity.class);
	private @Nullable Conversation conversation;
	private @Nullable Settler helper;
	private int helpedAt;
	/** People lying hurt whom they could not get to, and how things were then. */
	private final Map<UUID, GivenUp> givenUp = new HashMap<>();
	/** Whether the town has been told that somebody cannot get to them. */
	private boolean outOfReach;
	private int lastMet = -KEEPS_COMPANY_EVERY;
	private int lastWentHungry = -THINK_EVERY;
	private final Journey journey = new Journey();
	private final Senses senses = new Senses(this);
	private final Voice voice = new Voice(this);
	private final Random dice;
	private final Gear gear = new Gear(this);
	private int handsInFrom;
	private int comesDownFrom;
	/** What they work with. Theirs until it breaks or they do something else. */
	private ItemStack tool = ItemStack.EMPTY;
	/** Goods on the way from one chest to another. */
	private final List<ItemStack> carried = new ArrayList<>();
	private @Nullable Snag snag;
	private boolean wantsToAsk;
	/** Ticks at work since they last looked who was at it beside them. */
	private int workedAlongside;
	private double spirits;
	private int spokeOfWish = -TELLS_AGAIN_AFTER;
	private int ateAt = -1000;
	private int lastAsked = -ASKS_EVERY;

	public Settler(EntityType<? extends Settler> type, Level level) {
		super(type, level);
		dice = new Random(getRandom().nextLong());
		moveControl = new SettlerMoveControl(this);
		setPersistenceRequired();
		// What they have is dropped by dropEverything, once.
		Gear.SLOTS.forEach(slot -> setDropChance(slot, 0));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 64);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new SettlerNavigation(this, level);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LOOKS, Looks.PLAIN.encode());
		builder.define(POST, "");
		builder.define(RANK, "");
		builder.define(COLOUR, "");
		builder.define(BANNER, ItemStack.EMPTY);
		builder.define(POSTURE, (byte) 0);
		builder.define(SPEECH, Optional.empty());
	}

	// ---- Who they are

	/** Makes this the body of someone in a realm. */
	public void become(UUID realmId, UUID subjectId, int number) {
		realm = realmId;
		subject = subjectId;
		bodyNumber = number;
		stranger = null;
		caughtUp = false;
		town().ifPresent(town -> town.realm().subject(subjectId).ifPresent(person -> setHealth(person.isDown() ? 1 : getMaxHealth())));
		showWhoTheyAre();
	}

	public @Nullable UUID subjectId() {
		return subject;
	}

	public int bodyNumber() {
		return bodyNumber;
	}

	public Optional<Town> town() {
		return realm == null || !(level() instanceof ServerLevel server) ? Optional.empty() : Realms.byId(server.getServer(), realm);
	}

	public Optional<Subject> subject() {
		return subject == null ? Optional.ofNullable(stranger) : town().flatMap(town -> town.realm().subject(subject));
	}

	/** Brings what others can see of them up to date. */
	public void showWhoTheyAre() {
		subject().ifPresent(person -> {
			entityData.set(LOOKS, person.looks().encode());
			entityData.set(POST, person.job() == null ? "" : person.job().post());
			entityData.set(RANK, isFighter() ? person.rank().key() : "");
			posture(person.isDown() ? Posture.HURT : posture() == Posture.HURT ? Posture.UPRIGHT : posture());
			Optional<Town> home = town();
			entityData.set(COLOUR, home.map(town -> town.realm().colour()).orElse(""));
			ItemStack banner = home.map(Town::banner).orElse(ItemStack.EMPTY);
			if (!ItemStack.matches(banner, entityData.get(BANNER))) {
				entityData.set(BANNER, banner.copy());
			}
			boolean known = home.isPresent() && home.get().realm().lore().knows(person.id(), Lore.NAME);
			Component name = known ? Component.literal(person.name().given()) : null;
			if (!Objects.equals(name, getCustomName())) {
				setCustomName(name);
			}
		});
	}

	public Looks looks() {
		return Looks.decode(entityData.get(LOOKS));
	}

	public String postWorn() {
		return entityData.get(POST);
	}

	public String rankWorn() {
		return entityData.get(RANK);
	}

	/** The realm's own banner, once there is a throne. */
	public ItemStack banner() {
		return entityData.get(BANNER);
	}

	/** The realm's colour, or nothing for a stranger. */
	public String colour() {
		return entityData.get(COLOUR);
	}

	public Posture posture() {
		return Posture.values()[Math.clamp(entityData.get(POSTURE), 0, Posture.values().length - 1)];
	}

	void posture(Posture posture) {
		entityData.set(POSTURE, (byte) posture.ordinal());
	}

	public boolean isLying() {
		return posture() == Posture.HURT || posture() == Posture.DOZING;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (POSTURE.equals(accessor)) {
			refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return isLying() ? LYING : super.getDefaultDimensions(pose);
	}

	public Optional<Component> speech() {
		return entityData.get(SPEECH);
	}

	void showSpeech(@Nullable Component text) {
		entityData.set(SPEECH, Optional.ofNullable(text));
	}

	Random random() {
		return dice;
	}

	// ---- What they are doing

	public Decision decision() {
		return decision;
	}

	@Nullable Situation situation() {
		return situation;
	}

	Senses.@Nullable Seen seen() {
		return seen;
	}

	/** Makes them think again at once, because something they count on has changed. */
	public void reconsider() {
		thinkNow = true;
	}

	/** Starts them off as someone who has just come. */
	public void arrive() {
		arriving = true;
		thinkNow = true;
	}

	public boolean isFighter() {
		return town().flatMap(town -> subject().flatMap(town::postOf)).filter(Post::fights).isPresent();
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (realm == null) {
			beStranger(level);
			return;
		}
		Town town = town().orElse(null);
		Subject person = subject().orElse(null);
		if (town == null || person == null || !town.claim(this, person)) {
			layDown(level, person);
			discard();
			return;
		}
		voice.tick();
		if (tickCount < gazesUntil && !getLookControl().isLookingAtTarget()) {
			getLookControl().setLookAt(gaze.x, gaze.y, gaze.z);
		}
		long now = town.now();
		if (!caughtUp) {
			caughtUp = true;
			person.catchUp(now, KingdomData.current().temperOf(person.personality()));
			showWhoTheyAre();
		}
		if (tickCount % THINK_EVERY == 0 && isInWall()) {
			Places.wayOut(level, blockPosition()).ifPresent(free -> teleportTo(free.getX() + 0.5, free.getY(), free.getZ() + 0.5));
		}
		if (person.isDown()) {
			lieHurt(town, person);
			return;
		}
		if (thinkNow || (tickCount + getId()) % THINK_EVERY == 0) {
			think(level, town, person, now);
		}
		if (errand != null) {
			carryOn();
		}
	}

	private void think(ServerLevel level, Town town, Subject person, long now) {
		boolean onTime = (tickCount + getId()) % THINK_EVERY == 0;
		thinkNow = false;
		blocked.values().removeIf(until -> until <= tickCount);
		Temper temper = KingdomData.current().temperOf(person.personality());
		if (onTime) {
			person.seenAt(new Subject.Whereabouts(Spots.dimension(level), Spots.of(blockPosition()), now));
			Activity spentOn = errand != null && errand.isUnderWay() ? decision.activity() : Activity.WANDER;
			boolean afraid = situation != null && situation.threat() != null && situation.threat().distance() < 10;
			double comfort = town.realm().homeOf(person).map(home -> home.survey().comfort()).orElse(0.0);
			person.live(THINK_EVERY, now, spentOn, temper, isSleeping() ? comfort : 0, afraid, person.job() == null ? null : person.job().post());
			journey.note(this, town, person, now);
			if (spentOn == Activity.WORK && (workedAlongside += THINK_EVERY) >= LOOKS_UP_FROM_WORK_EVERY) {
				workedAlongside = 0;
				Together.atWork(town, this, person);
			}
			if (spentOn == Activity.WORK && isFighter()) {
				serve(service -> service.onWatch(THINK_EVERY, level.getOverworldClockTime()));
			}
			look(person, now);
		}
		if (onTime && (tickCount + getId()) % THINKS_OF_WISHES_EVERY == 20 || seen == null) {
			spirits = Contentment.of(town.realm(), KingdomData.current().kinds(), person).spirits();
			showSpirits(level);
		}
		seen = senses.look(level, town, person, temper, blocked.keySet());
		situation = seen.situation();
		if (onTime && (tickCount + getId()) % THINKS_OF_WISHES_EVERY == 0) {
			Wishing.look(level, town, this, person);
			if (person.wish() != null && situation.rulerDistance() < 12 && !isSleeping()) {
				level.sendParticles(ParticleTypes.NOTE, getX(), getEyeY() + 0.7, getZ(), 1, 0, 0, 0, 1);
			}
		}
		Activity current = errand == null ? null : decision.activity();
		Decision next = Mind.decide(situation, current, held);
		arriving &= person.orders() == Orders.NONE;
		if (arriving && !next.activity().isUrgent()) {
			// Whatever else they feel like, someone new first comes to the hearth and looks around.
			next = new Decision(Activity.WANDER, Reason.NOTHING_PRESSING, next.notWorking());
		}
		ask();
		boolean different = next.activity() != current;
		decision = next;
		if (different) {
			begin(town, person);
		}
	}

	double spirits() {
		return spirits;
	}

	/** Now and then one can see how someone is. */
	private void showSpirits(ServerLevel level) {
		if (isSleeping() || dice.nextInt(SHOWS_FEELINGS) != 0) {
			return;
		}
		if (spirits > 0.4) {
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getEyeY() + 0.3, getZ(), 3, 0.3, 0.2, 0.3, 0);
		} else if (spirits < -0.4) {
			level.sendParticles(ParticleTypes.SMOKE, getX(), getEyeY() + 0.5, getZ(), 4, 0.15, 0.05, 0.15, 0);
		}
	}

	/** Lets the ruler know what they are missing, when the ruler is there to hear it. */
	private void ask() {
		boolean heard = situation.rulerDistance() < 10;
		if (wantsToAsk && situation.snag() != null && heard && !isSleeping() && !voice.isSpeaking() && tickCount - lastAsked >= ASKS_EVERY) {
			wantsToAsk = false;
			lastAsked = tickCount;
			say(situation.snag().why() == Reason.STORE_FULL ? "store_full" : "lacking", null);
		}
	}

	/** Small things that go on whatever they do. */
	private void look(Subject person, long now) {
		if (tickCount % HEALS_EVERY < THINK_EVERY && person.needs().food() > 0.2 && getHealth() < getMaxHealth()) {
			heal(1);
		}
		if (person.needs().food() < 0.05 && tickCount - lastWentHungry > 6000) {
			lastWentHungry = tickCount;
			person.memories().add(Memory.Kind.WENT_HUNGRY, null, "", now, 1);
		}
	}

	private void begin(Town town, Subject person) {
		stopErrand();
		held = 0;
		boolean staysUp = decision.activity() == Activity.FIGHT || decision.activity() == Activity.WORK && isArcher();
		errand = staysUp ? null : DescendErrand.from(this, town, person);
		if (errand == null && comesDown(town, person)) {
			errand = new ComeDownErrand(this, town, person);
		}
		if (errand != null) {
			// Down first. What they decided on begins on the ground.
		} else if (arriving && decision.activity() == Activity.WANDER) {
			errand = new ArriveErrand(this, town, person);
		} else {
			errand = handIn(town, person);
		}
		if (errand == null) {
			errand = Errand.of(decision.activity(), this, town, person);
		}
		errand.start();
	}

	/** Nobody rests or strolls on a roof. A builder at work, a fighter and someone who follows the ruler have their reasons. */
	private boolean comesDown(Town town, Subject person) {
		boolean hasReason = switch (decision.activity()) {
			case FIGHT, FOLLOW -> true;
			case WORK -> town.postOf(person).filter(post -> post.work().way().equals("build")).isPresent();
			default -> false;
		};
		return !hasReason && tickCount >= comesDownFrom && Roofs.isRoof((ServerLevel) level(), town, blockPosition());
	}

	/** Arms go back when they serve no longer, and worn ones go where a smith finds them once the watch is over. */
	private @Nullable Errand handIn(Town town, Subject person) {
		boolean atEase = switch (decision.activity()) {
			case WANDER, SHELTER, SLEEP, WORK -> true;
			default -> false;
		};
		if (!atEase || tickCount < handsInFrom || gear.all().isEmpty()) {
			return null;
		}
		boolean mending = decision.activity() != Activity.WORK && town.hasSmith();
		Predicate<ItemStack> which = !isFighter() ? stack -> true : stack -> !gear.fits(stack) || mending && Gear.wear(stack) > Gear.WORN;
		return gear.all().stream().anyMatch(which) ? new HandInErrand(this, town, person, which) : null;
	}

	private void carryOn() {
		held++;
		switch (errand.tick()) {
			case RUNNING -> {
			}
			case DONE -> {
				arriving &= !(errand instanceof ArriveErrand);
				stopErrand();
				thinkNow = true;
			}
			case FAILED -> {
				if (errand instanceof ComeDownErrand) {
					comesDownFrom = tickCount + BLOCKED_FOR;
				} else if (errand instanceof HandInErrand) {
					handsInFrom = tickCount + BLOCKED_FOR;
				} else {
					blocked.put(decision.activity(), tickCount + BLOCKED_FOR);
				}
				stopErrand();
				thinkNow = true;
			}
		}
	}

	private void stopErrand() {
		if (errand != null) {
			Errand stopped = errand;
			errand = null;
			stopped.stop();
			getNavigation().stop();
		}
	}

	public double pace() {
		return subject().map(person -> KingdomData.current().temperOf(person.personality()).pace()).orElse(1.0) * (1 + 0.1 * Math.min(0, spirits));
	}

	private void beStranger(ServerLevel level) {
		if (stranger == null) {
			KingdomData.current().settlers().ifPresent(settlers -> stranger = settlers.create(dice, List.of(), level.getGameTime()));
			showWhoTheyAre();
		}
		if (getNavigation().isDone() && getRandom().nextInt(160) == 0) {
			var to = LandRandomPos.getPos(this, 8, 3);
			if (to != null) {
				getNavigation().moveTo(to.x, to.y, to.z, 0.7);
			}
		}
		Player near = level.getNearestPlayer(this, 8);
		if (near != null) {
			getLookControl().setLookAt(near);
		}
		voice.tick();
	}

	// ---- Talking

	boolean say(String occasion, @Nullable Subject listener) {
		Town town = town().orElse(null);
		Subject person = subject().orElse(null);
		return town != null && person != null && voice.say(occasion, town, person, listener);
	}

	/** For trying things out: they ask at once, if there is anything they would like. */
	public boolean askForSomething() {
		Town town = town().orElseThrow();
		Subject person = subject().orElseThrow();
		return Wishing.askNow((ServerLevel) level(), town, this, person);
	}

	void thank(Wish forThis) {
		town().ifPresent(town -> subject().ifPresent(person -> voice.thank(town, person, forThis)));
	}

	/** Looks somewhere for a while, unless there is something else to look at. The game itself lets go of a look after two ticks. */
	void gazeAt(double x, double y, double z, int ticks) {
		gaze = new Vec3(x, y, z);
		gazesUntil = tickCount + ticks;
	}

	void fallSilent() {
		voice.fallSilent();
	}

	/** Whether they could say something now without talking over someone else. */
	boolean hasQuiet() {
		return town().filter(voice::hasQuiet).isPresent();
	}

	/** Someone wakes the happier for a well built home. A hovel takes nothing away. */
	void wokeAtHome(Town town, Subject person) {
		town.realm().homeOf(person).map(home -> home.survey().style()).filter(style -> style.grade() != Grade.HOVEL)
				.ifPresent(style -> person.setNeeds(person.needs().cheered(CHEER_PER_GRADE * style.grade().ordinal())));
	}

	@Nullable ShopErrand shop() {
		return errand instanceof ShopErrand shop ? shop : null;
	}

	/** @return false if they keep no shop, or it is not open */
	public boolean sellTo(ServerPlayer player) {
		return errand instanceof ShopErrand shop && shop.serve(player);
	}

	boolean isSpeaking() {
		return voice.isSpeaking();
	}

	void murmur() {
		playSound(SoundEvents.VILLAGER_AMBIENT, 0.25F, looksDeep() ? 0.75F : 1.25F);
	}

	private boolean looksDeep() {
		Looks looks = looks();
		return looks.beard() != Looks.Beard.NONE || looks.build() == Looks.Build.BROAD;
	}

	@Nullable Conversation conversation() {
		return conversation;
	}

	/** For trying things out: over nothing much, and in so many words. */
	public boolean fallOutWith(Settler other) {
		Town town = town().orElseThrow();
		Subject person = subject().orElseThrow(), them = other.subject().orElseThrow();
		return town.realm().quarrels().provoke(person.id(), them.id(), Deed.TASTE, "cooked cod", town.now()).map(quarrel -> {
			Together.fallOut(town, this, other, quarrel);
			fallSilent();
			say("quarrel_open", them);
			fume();
			other.fume();
			return true;
		}).orElse(false);
	}

	void conversation(@Nullable Conversation with) {
		conversation = with;
	}

	/** Whether another could begin a talk with them now, or is talking with them already. */
	boolean isFreeToTalkTo(Settler other) {
		if (realm == null || situation != null && situation.aloft() || isDown() || isSleeping() || isLying() || blocked.containsKey(Activity.TALK)) {
			return false;
		}
		if (conversation != null) {
			return conversation.has(other);
		}
		return switch (decision.activity()) {
			// Every neighbour who feels like a chat would keep them from the job otherwise.
			case WORK -> !(errand instanceof LabourErrand labour && (labour.isAbsorbed() || labour.hasTask() && !isLonely()));
			case WANDER, SHELTER, TALK, WAIT -> true;
			default -> false;
		};
	}

	private boolean isLonely() {
		return subject().filter(person -> person.needs().company() < LONELY_BELOW).isPresent();
	}

	/** People on their way squeeze past each other, or two of them would block a stair for good. */
	@Override
	public void push(Entity entity) {
		if (!(entity instanceof Settler other && (!getNavigation().isDone() || !other.getNavigation().isDone()))) {
			super.push(entity);
		}
	}

	/** Someone has come up to them for a talk. */
	void joinIn(Conversation with) {
		Town town = town().orElseThrow();
		Subject person = subject().orElseThrow();
		stopErrand();
		conversation = with;
		decision = new Decision(Activity.TALK, Reason.LONELY, decision.notWorking());
		held = 0;
		errand = new TalkErrand(this, town, person, with);
		errand.start();
	}

	/** Runs an order from the ruler: they answer, and do it. */
	public void askedTo(String occasion, ServerPlayer player, Runnable change) {
		getLookControl().setLookAt(player);
		say(occasion, null);
		change.run();
		reconsider();
	}

	// ---- What players do to them

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return hand == InteractionHand.MAIN_HAND ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		Town town = town().orElse(null);
		Subject person = subject().orElse(null);
		if (person == null) {
			return InteractionResult.PASS;
		}
		if (town == null) {
			voice.speak(Texts.text("stranger", person.name().full()));
			return InteractionResult.SUCCESS_SERVER;
		}
		if (person.isDown()) {
			tendedBy(serverPlayer, town, person);
			return InteractionResult.SUCCESS_SERVER;
		}
		boolean ruler = town.isRuler(serverPlayer);
		if (serverPlayer.isSecondaryUseActive() && ruler) {
			Screens.person(serverPlayer, town, this, person);
			return InteractionResult.SUCCESS_SERVER;
		}
		getLookControl().setLookAt(serverPlayer);
		ItemStack held = serverPlayer.getItemInHand(hand);
		if (Larder.isMeal(held) && offer(serverPlayer, town, person, held)) {
			return InteractionResult.SUCCESS_SERVER;
		}
		if (ruler && Wishing.takeTool(serverPlayer, town, this, person, held)) {
			return InteractionResult.SUCCESS_SERVER;
		}
		Optional<EquipmentSlot> slot = ruler && isFighter() ? gear.slotFor(held) : Optional.empty();
		if (slot.isPresent()) {
			arm(serverPlayer, held, slot.get());
			return InteractionResult.SUCCESS_SERVER;
		}
		if (ruler && isArcher() && held.is(ItemTags.ARROWS) && giveArrows(serverPlayer, held)) {
			return InteractionResult.SUCCESS_SERVER;
		}
		if (isSleeping()) {
			return InteractionResult.SUCCESS_SERVER;
		}
		boolean introduced = !ruler || town.realm().lore().knows(person.id(), Lore.NAME);
		if (introduced && sellTo(serverPlayer)) {
			return InteractionResult.SUCCESS_SERVER;
		}
		talkTo(serverPlayer, town, person);
		return InteractionResult.SUCCESS_SERVER;
	}

	/** The first thing anyone says is who they are. */
	private void talkTo(ServerPlayer player, Town town, Subject person) {
		if (!town.isRuler(player)) {
			say("stranger", null);
			return;
		}
		getNavigation().stop();
		if (!town.realm().lore().knows(person.id(), Lore.NAME)) {
			voice.speak(Texts.text("introduction", person.name().full()));
			Voice.learn(town, player, person, Lore.NAME);
			showWhoTheyAre();
			meet(player, person, 0.08);
			return;
		}
		if (town.realm().quarrels().of(person.id()).filter(quarrel -> !Together.isReady(town, quarrel)).isPresent()) {
			complain(player, town, person);
		} else if (person.wish() != null && tickCount - spokeOfWish >= TELLS_AGAIN_AFTER) {
			spokeOfWish = tickCount;
			say("wish", null);
		} else {
			say("greeting", null);
		}
		if (tickCount - lastMet >= KEEPS_COMPANY_EVERY) {
			meet(player, person, 0.05);
		}
	}

	/** The ruler hears one side of a quarrel. Having heard both of them ends it: being listened to is half of what they want. */
	private void complain(ServerPlayer player, Town town, Subject person) {
		Quarrel quarrel = town.realm().quarrels().of(person.id()).orElseThrow();
		say("quarrel_told", null);
		boolean first = !quarrel.isHeardFrom(person.id());
		boolean both = town.realm().quarrels().heardFrom(person.id());
		town.realm().subject(quarrel.otherThan(person.id())).filter(other -> first).ifPresent(other -> {
			player.sendSystemMessage(Texts.text(both ? "quarrel.heard_both" : "quarrel.hear_other", town.nameOf(person), town.nameOf(other)));
			town.body(other.id()).ifPresent(Settler::reconsider);
			reconsider();
		});
		town.changed();
	}

	private void meet(ServerPlayer player, Subject person, double warmer) {
		lastMet = tickCount;
		person.bonds().met(player.getUUID(), warmer, KingdomData.current().temperOf(person.personality()));
		person.cheer(0.1);
	}

	/** @return false if they are too full to take it */
	private boolean offer(ServerPlayer player, Town town, Subject person, ItemStack food) {
		boolean liked = Larder.likes(person.personality(), food);
		boolean disliked = Larder.dislikes(person.personality(), food);
		if (person.needs().food() > 0.92 && !liked) {
			return false;
		}
		ItemStack taken = food.copyWithCount(1);
		food.consume(1, player);
		UseRemainder bowl = taken.get(DataComponents.USE_REMAINDER);
		if (bowl != null && !player.hasInfiniteMaterials()) {
			player.handleExtraItemsCreatedOnUse(bowl.convertInto().create());
		}
		spawnItemParticles(taken, 6);
		playSound(SoundEvents.GENERIC_EAT.value(), 0.6F, 1);
		person.eat(Larder.nourishment(taken));
		var temper = KingdomData.current().temperOf(person.personality());
		person.memories().add(liked ? Memory.Kind.TREATED : Memory.Kind.FED, player.getUUID(), player.getGameProfile().name(), town.now(), 1);
		person.bonds().met(player.getUUID(), liked ? 0.12 : disliked ? 0.01 : 0.05, temper);
		say(liked ? "treated" : disliked ? "disliked_food" : "fed", null);
		if (liked) {
			sparkle();
		}
		if (town.isRuler(player) && (liked || disliked)) {
			Voice.learn(town, player, person, liked ? Lore.LIKES : Lore.DISLIKES);
		}
		town.changed();
		return true;
	}

	/** Anger others can see and hear. */
	void fume() {
		if (level() instanceof ServerLevel server) {
			server.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getEyeY() + 0.4, getZ(), 3, 0.3, 0.2, 0.3, 0);
			playSound(SoundEvents.VILLAGER_NO, 0.5F, looksDeep() ? 0.75F : 1.2F);
		}
	}

	/** Chased or fighting, and able to see what by. */
	boolean isInDanger() {
		return situation != null && situation.threat() != null && !situation.threat().untouchable()
				&& (decision.activity() == Activity.FLEE || decision.activity() == Activity.FIGHT);
	}

	/** Has something to eat in their hands, or had a moment ago. */
	public boolean isAtAMeal() {
		return errand instanceof EatErrand eat && eat.hasMeal() || tickCount - ateAt < 100;
	}

	void hasEaten() {
		ateAt = tickCount;
	}

	void sparkle() {
		if (level() instanceof ServerLevel server) {
			server.sendParticles(ParticleTypes.HEART, getX(), getEyeY() + 0.4, getZ(), 4, 0.3, 0.2, 0.3, 0);
		}
	}

	/** As many as fit in with those they have. */
	private boolean giveArrows(ServerPlayer player, ItemStack held) {
		int given = 0;
		while (given < held.getCount() && gear.addArrow(held)) {
			given++;
		}
		if (given == 0) {
			return false;
		}
		held.consume(given, player);
		playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 0.8F, 1);
		say("armed", null);
		return true;
	}

	private void arm(ServerPlayer player, ItemStack held, EquipmentSlot slot) {
		ItemStack old = gear.in(slot);
		gear.put(slot, held.copyWithCount(1));
		held.consume(1, player);
		if (!old.isEmpty()) {
			player.handleExtraItemsCreatedOnUse(old);
		}
		if (slot == EquipmentSlot.MAINHAND && !getMainHandItem().isEmpty()) {
			hold(weapon());
		}
		playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 0.8F, 1);
		say("armed", null);
	}

	/** Gives the ruler everything they were given to fight with. */
	public void disarm(ServerPlayer player) {
		gear.takeOff(stack -> true).forEach(player::handleExtraItemsCreatedOnUse);
		hold(ItemStack.EMPTY);
		reconsider();
	}

	Gear gear() {
		return gear;
	}

	/** Everything they were given to fight with. */
	public List<ItemStack> arms() {
		return gear.all();
	}

	public ItemStack weapon() {
		return gear.weapon();
	}

	/** Someone who fights from afar. */
	boolean isArcher() {
		return town().flatMap(town -> subject().flatMap(town::postOf)).filter(post -> post.fights() && post.work().way().equals("shoot")).isPresent();
	}

	// ---- What fighting does to them and their things

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		ItemStack weapon = gear.in(EquipmentSlot.MAINHAND);
		if (hit && !weapon.isEmpty() && ItemStack.isSameItem(weapon, getMainHandItem())) {
			Weapon wears = weapon.get(DataComponents.WEAPON);
			wearWeapon(level, wears == null ? 1 : wears.itemDamagePerAttack());
		}
		return hit;
	}

	void wearWeapon(ServerLevel level, int uses) {
		gear.in(EquipmentSlot.MAINHAND).hurtAndBreak(uses, level, null, broken -> onEquippedItemBroken(broken, EquipmentSlot.MAINHAND));
		if (gear.in(EquipmentSlot.MAINHAND).isEmpty()) {
			gear.put(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			hold(weapon());
		}
	}

	@Override
	public void onEquippedItemBroken(ItemStack broken, EquipmentSlot slot) {
		super.onEquippedItemBroken(broken, slot);
		town().ifPresent(town -> town.realm().ledger().used(Named.id(broken.getItem()), 1, town.now()));
		say("tool_broke", null);
	}

	@Override
	public void hurtArmor(DamageSource source, float damage) {
		doHurtEquipment(source, damage, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);
	}

	@Override
	public void hurtHelmet(DamageSource source, float damage) {
		doHurtEquipment(source, damage, EquipmentSlot.HEAD);
	}

	@Override
	public Optional<Float> applyItemBlocking(ServerLevel level, DamageSource source, float damage) {
		Optional<Float> blocked = super.applyItemBlocking(level, source, damage);
		if (blocked.filter(amount -> amount > 0).isPresent()) {
			gear.in(EquipmentSlot.OFFHAND).hurtAndBreak(1 + (int) (float) blocked.get(), this, EquipmentSlot.OFFHAND);
			playSound(SoundEvents.SHIELD_BLOCK.value(), 0.8F, 1);
		}
		return blocked;
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity victim, DamageSource source) {
		if (victim instanceof Mob mob && Peace.isMonster(mob) && isFighter()) {
			boolean chasing = mob.getTarget() instanceof Settler prey && prey != this && (prey.decision().activity() == Activity.FLEE || prey.getHealth() < prey.getMaxHealth());
			town().ifPresent(town -> town.realm().defence().note(Alarm::oneBeaten));
			serve(service -> chasing ? service.beat().rescued() : service.beat());
		}
		if (victim instanceof Mob mob && Peace.isMonster(mob)) {
			town().ifPresent(town -> town.bodies().stream().filter(other -> other != this && !other.isDown() && other.decision().activity() == Activity.FIGHT
					&& other.distanceTo(this) < STANDS_BY_WITHIN).forEach(other -> Together.share(town, this, other, Deed.STOOD_BY, 1)));
		}
		return super.killedEntity(level, victim, source);
	}

	/** Puts down something they did for the town's safety, and what it earns them. */
	private void serve(UnaryOperator<Service> deed) {
		Town town = town().orElse(null);
		Subject person = subject().orElse(null);
		if (town == null || person == null || !person.served(deed.apply(person.service()))) {
			return;
		}
		person.memories().add(Memory.Kind.PROMOTED, null, person.rank().key(), town.now(), 1);
		showWhoTheyAre();
		town.tell(Texts.text("promoted", town.nameOf(person), Texts.rank(person.rank())));
		say("promoted", null);
		sparkle();
		town.changed();
	}

	void hold(ItemStack stack) {
		setItemSlot(EquipmentSlot.MAINHAND, stack.copy());
	}

	public List<ItemStack> carried() {
		return carried;
	}

	/** Takes goods into their hands, onto what they hold of the same kind. */
	void carry(ItemStack goods) {
		for (ItemStack held : carried) {
			if (ItemStack.isSameItemSameComponents(held, goods)) {
				int more = Math.min(goods.getCount(), held.getMaxStackSize() - held.getCount());
				held.grow(more);
				goods.shrink(more);
			}
		}
		if (!goods.isEmpty()) {
			carried.add(goods);
		}
	}

	/** How many ordinary ones of an item they carry. */
	int carries(String item) {
		return carried.stream().filter(stack -> Named.isPlain(stack) && Named.id(stack.getItem()).equals(item)).mapToInt(ItemStack::getCount).sum();
	}

	public ItemStack tool() {
		return tool;
	}

	public void tool(ItemStack theirs) {
		tool = theirs;
	}

	/** Puts the tool with the goods, so it ends up in a chest again. */
	void putAwayTool() {
		if (!tool.isEmpty()) {
			ItemStack old = tool;
			tool = ItemStack.EMPTY;
			carry(old);
		}
	}

	public @Nullable Snag snag() {
		return snag;
	}

	/** Something stopped them in their work, or, with null, it is going well. */
	void snagged(@Nullable Snag by) {
		snag = by;
		wantsToAsk = by != null && by.isARequest();
	}

	/** Leaves whatever they had in their hands on the ground. */
	private void dropEverything(ServerLevel level) {
		carried.forEach(stack -> spawnAtLocation(level, stack));
		carried.clear();
		if (!tool.isEmpty()) {
			spawnAtLocation(level, tool);
			tool = ItemStack.EMPTY;
		}
		gear.takeOff(stack -> true).forEach(stack -> spawnAtLocation(level, stack));
	}

	/** An old body found after its owner was given a new one leaves its things. A mere copy has none of its own. */
	private void layDown(ServerLevel level, @Nullable Subject person) {
		if (person == null || person.body() != bodyNumber) {
			dropEverything(level);
		}
	}

	// ---- Harm

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && !isDown()) {
			subject().ifPresent(person -> resent(source, person));
			reconsider();
		}
		return hurt;
	}

	private void resent(DamageSource source, Subject person) {
		Town town = town().orElse(null);
		if (town == null) {
			return;
		}
		if (source.getEntity() instanceof Player player) {
			person.memories().add(Memory.Kind.HURT_BY, player.getUUID(), player.getGameProfile().name(), town.now(), 1);
			person.bonds().met(player.getUUID(), -0.25, KingdomData.current().temperOf(person.personality()));
			say("struck", null);
			warn(town, player);
		} else if (source.getEntity() instanceof LivingEntity) {
			person.memories().add(Memory.Kind.ATTACKED, null, "", town.now(), 0.5);
		}
	}

	/** Words come first, and so far there is nothing after them: a guard steps in and tells the player to stop. */
	private void warn(Town town, Player player) {
		town.bodies().stream().filter(guard -> guard.isFighter() && !guard.isDown() && !guard.isSleeping() && guard.distanceTo(this) <= WARNS_WITHIN
				&& guard.getSensing().hasLineOfSight(player)).min(Comparator.comparingDouble(guard -> guard.distanceTo(this))).ifPresent(guard -> {
					guard.getLookControl().setLookAt(player);
					guard.fallSilent();
					guard.say("warn", null);
				});
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return isDown() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
	}

	/** What would kill someone else leaves a person of the realm lying hurt, except what nobody survives. */
	@Override
	public void die(DamageSource source) {
		Town town = town().orElse(null);
		Subject person = subject().orElse(null);
		if (town == null || person == null) {
			super.die(source);
			return;
		}
		if (!person.isDown() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			goDown(town, person);
			return;
		}
		passAway(source, town, person);
	}

	private void goDown(Town town, Subject person) {
		setHealth(1);
		stopSleeping();
		clearFire();
		stopErrand();
		say("downed", null);
		person.goDown();
		outOfReach = false;
		town.bodies().stream().filter(other -> other != this && other.decision().activity() == Activity.FLEE && other.distanceTo(this) < LEAVES_BEHIND_WITHIN)
				.min(Comparator.comparingDouble(this::distanceTo)).ifPresent(gone ->
						town.realm().quarrels().resent(person.id(), gone.subjectId(), Deed.LEFT_BEHIND, "", town.now()));
		town.realm().defence().note(Alarm::oneDown);
		town.realm().troubled(town.now());
		town.changed();
		posture(Posture.HURT);
		forgetMe();
		town.tell(Texts.text("down", town.nameOf(person), getBlockX(), getBlockY(), getBlockZ()));
		town.bodies().forEach(Settler::reconsider);
	}

	/** Monsters turn away from someone who no longer moves. */
	private void forgetMe() {
		for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(24), mob -> mob.getTarget() == this)) {
			mob.setTarget(null);
		}
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return !isDown() && super.canBeSeenAsEnemy();
	}

	public boolean isDown() {
		return posture() == Posture.HURT;
	}

	private void lieHurt(Town town, Subject person) {
		getNavigation().stop();
		posture(Posture.HURT);
		boolean helped = helper != null && helper.isAlive() && tickCount - helpedAt < 40;
		if (!helped) {
			helper = null;
		}
		person.lieHurt(1, helped || town.ruler() == null || tickCount - tendedAt < 10);
		if (person.injury() != null && person.injury().isFatal()) {
			passAway(damageSources().generic(), town, person);
		} else if (tickCount % 40 == 0) {
			((ServerLevel) level()).sendParticles(ParticleTypes.DAMAGE_INDICATOR, getX(), getY() + 0.6, getZ(), 1, 0.2, 0.1, 0.2, 0);
		}
	}

	private int tendedAt = -100;

	private void tendedBy(ServerPlayer player, Town town, Subject person) {
		tendedAt = tickCount;
		if (person.tend(TENDED_PER_USE)) {
			standUp(town, person, player.getUUID(), player.getGameProfile().name());
			person.bonds().met(player.getUUID(), 0.4, Together.temper(person));
			return;
		}
		Injury injury = person.injury();
		player.sendSystemMessage(Texts.text("tending", town.nameOf(person), 100 * injury.tended() / Injury.CARE_NEEDED), true);
		((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.5, getZ(), 2, 0.4, 0.2, 0.4, 0);
	}

	/** Lets another person of the realm look after them. @return whether they are back on their feet */
	boolean tendedBy(Settler carer, Subject carerSubject) {
		Town town = town().orElseThrow();
		Subject person = subject().orElseThrow();
		helper = carer;
		helpedAt = tickCount;
		if (person.tend(1)) {
			standUp(town, person, carerSubject.id(), carerSubject.name().given());
			person.bonds().happened(carerSubject.id(), Deed.RESCUED, 1, Together.temper(person));
			carerSubject.bonds().happened(person.id(), Deed.RESCUED, 0.4, Together.temper(carerSubject));
			// Whatever there was between them is forgotten.
			town.realm().quarrels().between(person.id(), carerSubject.id()).ifPresentOrElse(quarrel -> Together.makeUp(town, this, carer, quarrel),
					() -> town.realm().quarrels().forgiven(person.id(), carerSubject.id()));
			Together.befriended(town, this, carer);
			if (carer.isFighter()) {
				carer.serve(Service::rescued);
			}
			carerSubject.memories().add(Memory.Kind.SAVED_SOMEONE, person.id(), person.name().given(), town.now(), 1);
			return true;
		}
		return false;
	}

	/** Keeps others from running to the same person. */
	void expects(Settler carer) {
		helper = carer;
		helpedAt = tickCount;
	}

	/** @param at where the other lay, {@code changes} how often the ground had been changed by then */
	private record GivenUp(BlockPos at, int changes) {
	}

	/** They cannot get to someone lying hurt. They say so, and leave it to others until something has changed. */
	void givesUpOn(Settler hurt, Town town) {
		givenUp.put(hurt.getUUID(), new GivenUp(hurt.blockPosition(), town.changes()));
		if (hurt.helper == this) {
			hurt.helper = null;
		}
		Subject other = hurt.subject().orElse(null);
		say("cannot_reach", other);
		if (!hurt.outOfReach && other != null) {
			hurt.outOfReach = true;
			subject().ifPresent(person -> town.tell(Texts.text("cannot_reach", town.nameOf(person), town.nameOf(other))));
		}
	}

	/** Looking again is worth it once the other lies elsewhere, or a wall has gone, or a door has moved. */
	boolean hasGivenUpOn(Settler hurt, Town town) {
		GivenUp then = givenUp.get(hurt.getUUID());
		if (then != null && (then.changes != town.changes() || then.at.distManhattan(hurt.blockPosition()) > 1)) {
			givenUp.remove(hurt.getUUID());
			return false;
		}
		return then != null;
	}

	@Nullable Settler helper() {
		return helper != null && helper.isAlive() && tickCount - helpedAt < 40 ? helper : null;
	}

	private void standUp(Town town, Subject person, UUID by, String byName) {
		posture(Posture.UPRIGHT);
		setHealth(8);
		helper = null;
		person.memories().add(Memory.Kind.SAVED, by, byName, town.now(), 1);
		say("rescued", null);
		sparkle();
		town.tell(Texts.text("up_again", town.nameOf(person)));
		town.changed();
		town.settle((ServerLevel) level());
		reconsider();
	}

	private void passAway(DamageSource source, Town town, Subject person) {
		setHealth(0);
		posture(Posture.UPRIGHT);
		if (level() instanceof ServerLevel server) {
			dropEverything(server);
		}
		super.die(source);
		town.died(person, source.type().msgId());
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PLAYER_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return isDown() ? SoundEvents.PLAYER_DEATH : SoundEvents.PLAYER_HURT;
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
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		if (!level().isClientSide()) {
			if (getNavigation() instanceof SettlerNavigation doors) {
				doors.closeEverything();
			}
			if (conversation != null) {
				conversation.end();
			}
			if (errand instanceof EatErrand meal) {
				meal.stop();
			}
		}
		super.onRemoval(reason);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (realm != null && subject != null) {
			output.store("realm", UUIDUtil.CODEC, realm);
			output.store("subject", UUIDUtil.CODEC, subject);
			output.putInt("body", bodyNumber);
		}
		if (stranger != null) {
			output.store("stranger", RealmCodecs.SUBJECT, stranger);
		}
		gear.save(output);
		if (!tool.isEmpty()) {
			output.store("tool", ItemStack.CODEC, tool);
		}
		if (!carried.isEmpty()) {
			output.store("carried", ItemStack.CODEC.listOf(), List.copyOf(carried));
		}
		output.putBoolean("arriving", arriving);
		journey.save(output);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		realm = input.read("realm", UUIDUtil.CODEC).orElse(null);
		subject = input.read("subject", UUIDUtil.CODEC).orElse(null);
		bodyNumber = input.getIntOr("body", 0);
		stranger = input.read("stranger", RealmCodecs.SUBJECT).orElse(null);
		gear.load(input);
		tool = input.read("tool", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		carried.clear();
		carried.addAll(input.read("carried", ItemStack.CODEC.listOf()).orElse(List.of()));
		arriving = input.getBooleanOr("arriving", false);
		journey.load(input);
		caughtUp = false;
		thinkNow = true;
		showWhoTheyAre();
	}

	/** Follows the ruler through a portal, or catches up when they are left behind. */
	public boolean isFollowing(UUID player) {
		return town().filter(town -> town.realm().ruler().equals(player)).isPresent()
				&& subject().filter(person -> person.orders() == Orders.FOLLOW).isPresent();
	}

	/** The building they work in. */
	Optional<Building> workplace(Town town, Subject person) {
		return person.job() == null ? Optional.empty() : town.realm().building(person.job().building());
	}

	static BlockPos pos(Spot spot) {
		return Spots.pos(spot);
	}
}
