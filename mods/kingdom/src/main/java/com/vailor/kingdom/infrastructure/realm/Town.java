package com.vailor.kingdom.infrastructure.realm;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Alarm;
import com.vailor.kingdom.domain.realm.Arrivals;
import com.vailor.kingdom.domain.realm.Contentment;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Passing;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.domain.realm.Stewardship;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.block.HearthstoneBlock;
import com.vailor.kingdom.infrastructure.building.Charters;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.building.Surveys;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.person.ShopFront;
import com.vailor.kingdom.infrastructure.save.RealmStore;
import com.vailor.kingdom.infrastructure.ui.Texts;
import com.vailor.kingdom.infrastructure.work.Repairs;
import com.vailor.kingdom.infrastructure.work.Rights;
import com.vailor.kingdom.infrastructure.work.Stores;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A realm while the server runs: looks after its buildings, its newcomers and its people's bodies. */
public final class Town {
	private static final int LOOK_EVERY = 20;
	private static final int DISTURBED_AFTER = 4;
	private static final int NEWCOMERS_EVERY = 100;
	private static final int BODIES_EVERY = 20;
	private static final int SHOPS_EVERY = 40;
	/** A body that should be here but is not gets this long to turn up. */
	private static final int MISSING_FOR = 100;
	private static final int STORES_SEEN_FOR = 40;
	private static final int LAST_MEAL_MATTERS_FOR = 6000;
	/** Someone left behind far away finds their own way home after this long. */
	private static final int STRANDED_FOR = 5 * 60 * 20;

	private final MinecraftServer server;
	private final Realm realm;
	private final Map<UUID, Settler> bodies = new HashMap<>();
	private final Map<UUID, Integer> missing = new HashMap<>();
	private final Map<UUID, Long> disturbed = new HashMap<>();
	/** Counts what was built, broken, opened and shut here. */
	private int changes;
	/** What players changed in or near a building since it was last looked at. */
	private final Map<UUID, Set<Spot>> touched = new HashMap<>();
	/** Places someone is about to work on, so two people do not go for the same one. */
	private final Map<BlockPos, Settler> taken = new HashMap<>();
	private int nextBuilding;
	private @Nullable UUID hadTheLastMeal;
	private long lastMealAt;
	/** The day the ruler was last told that people sleep on the ground. */
	private long toldAboutBedsOn = -1;
	private final ShopFront shops = new ShopFront();
	private @Nullable Stores stores;
	private ItemStack banner = ItemStack.EMPTY;
	private long storesFrom;
	/** What the ruler was last told that keeps people without work. */
	private @Nullable Component toldIsWrong;

	Town(MinecraftServer server, Realm realm) {
		this.server = server;
		this.realm = realm;
	}

	public Realm realm() {
		return realm;
	}

	public MinecraftServer server() {
		return server;
	}

	/** Every realm shares one game clock, so times in different dimensions can be compared. */
	public long now() {
		return server.overworld().getGameTime();
	}

	public @Nullable ServerLevel level() {
		return Spots.level(server, realm.dimension());
	}

	public BlockPos hearth() {
		return Spots.pos(realm.hearth());
	}

	public boolean isRuler(ServerPlayer player) {
		return player.getUUID().equals(realm.ruler());
	}

	public @Nullable ServerPlayer ruler() {
		return server.getPlayerList().getPlayer(realm.ruler());
	}

	public void changed() {
		RealmStore.of(server).setDirty();
	}

	void tick() {
		ServerLevel level = level();
		if (level == null) {
			return;
		}
		long now = now();
		int phase = Math.floorMod(now + realm.id().hashCode(), 20_000);
		Feasting.tick(level, this, now);
		if (!disturbed.isEmpty()) {
			lookAtDisturbed(level, now);
		}
		if (phase % LOOK_EVERY == 0) {
			checkHearth(level);
			lookAtNextBuilding(level);
			if (realm.population() > 0) {
				changed();
			}
		}
		if (phase % BODIES_EVERY == 7) {
			checkBodies(now);
			long day = Math.floorDiv(level.getOverworldClockTime(), 24000L);
			if (day != toldAboutBedsOn && ruler() != null) {
				sleepingRough().ifPresent(message -> {
					toldAboutBedsOn = day;
					tell(message);
				});
			}
		}
		if (phase % SHOPS_EVERY == 11) {
			shops.look(level, this);
		}
		if (phase % NEWCOMERS_EVERY == 13 && ruler() != null) {
			considerNewcomer(level, now);
		}
	}

	// ---- Buildings

	private void checkHearth(ServerLevel level) {
		if (realm.isLit() && Spots.isLoaded(level, hearth()) && !level.getBlockState(hearth()).is(KingdomContent.HEARTHSTONE)) {
			hearthLost();
		}
	}

	void hearthLost() {
		realm.hearthLost();
		changed();
		tell(Texts.text("hearth.lost", realm.name()));
	}

	void light(ServerLevel level) {
		BlockState state = level.getBlockState(hearth());
		if (state.is(KingdomContent.HEARTHSTONE)) {
			level.setBlockAndUpdate(hearth(), state.setValue(HearthstoneBlock.LIT, true));
			level.playSound(null, hearth(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 0.9F);
		}
	}

	/** A player built or broke something here. What they did is how they want it. */
	void changedByPlayer(Spot spot) {
		for (Building building : realm.buildings()) {
			var bounds = building.survey().bounds();
			if (bounds != null && bounds.grow(4).contains(spot)) {
				touched.computeIfAbsent(building.id(), id -> new HashSet<>()).add(spot);
			}
		}
		disturbed(spot);
	}

	/** Someone of the realm put something back here. */
	public void disturbedByWork(Spot spot) {
		disturbed(spot);
	}

	/** A door was opened or shut, which may let someone through. */
	void doorMoved() {
		changes++;
	}

	/** Grows with every change to the ground of the realm. Whoever found no way somewhere need not look again before it does. */
	public int changes() {
		return changes;
	}

	private void disturbed(Spot spot) {
		changes++;
		for (Building building : realm.buildings()) {
			var bounds = building.survey().bounds();
			boolean near = bounds == null ? building.charter().distanceTo(spot) < 48 : bounds.grow(3).contains(spot);
			if (near) {
				disturbed.put(building.id(), now() + DISTURBED_AFTER);
			}
		}
	}

	private void lookAtDisturbed(ServerLevel level, long now) {
		List<UUID> due = disturbed.entrySet().stream().filter(entry -> entry.getValue() <= now).map(Map.Entry::getKey).toList();
		for (UUID id : due) {
			disturbed.remove(id);
			realm.building(id).ifPresent(building -> survey(level, building));
		}
	}

	private void lookAtNextBuilding(ServerLevel level) {
		List<Building> buildings = List.copyOf(realm.buildings());
		if (!buildings.isEmpty()) {
			survey(level, buildings.get(nextBuilding++ % buildings.size()));
		}
	}

	/** The banner that hangs beside the throne, as an item. Nothing without a throne. */
	public ItemStack banner() {
		return banner;
	}

	/** Whatever hangs in the hall is what the people wear, patterns and all. */
	private void raiseBanner(ServerLevel level, Building hall) {
		Box bounds = hall.survey().bounds();
		if (!hall.isSound() || bounds == null) {
			if (realm.throne().isEmpty()) {
				fly(ItemStack.EMPTY);
			}
			return;
		}
		if (realm.throne().filter(first -> first == hall).isEmpty()) {
			return;
		}
		for (BlockPos pos : BlockPos.betweenClosed(Spots.pos(bounds.min()), Spots.pos(bounds.max()))) {
			if (Spots.isLoaded(level, pos) && level.getBlockEntity(pos) instanceof BannerBlockEntity hanging) {
				fly(hanging.getItem().copyWithCount(1));
				return;
			}
		}
	}

	private void fly(ItemStack now) {
		if (!ItemStack.matches(banner, now)) {
			banner = now;
			bodies.values().forEach(Settler::showWhoTheyAre);
		}
	}

	/** Looks at a building again and puts right whatever depends on it. */
	public void survey(ServerLevel level, Building building) {
		BlockPos charter = Spots.pos(building.charter());
		if (!Spots.isLoaded(level, charter)) {
			return;
		}
		if (!level.getBlockState(charter).is(KingdomContent.CHARTER)) {
			lost(level, building);
			return;
		}
		BuildingKind kind = KingdomData.current().kinds().get(building.kind());
		if (kind == null) {
			return;
		}
		boolean wasSound = building.isSound();
		boolean changed = Surveys.renew(level, realm, building, kind);
		if (building.survey().complete()) {
			Set<Spot> changedByPlayer = touched.remove(building.id());
			Repairs.draw(level, building, changedByPlayer == null ? Set.of() : changedByPlayer);
		}
		building.counted(Larder.isRulers(building) ? 0 : Larder.count(level, building));
		if (building.kind().equals(Realm.THRONE)) {
			raiseBanner(level, building);
		}
		Charters.seal(level, building);
		if (wasSound != building.isSound()) {
			tell(building.isSound() ? Texts.text("building.sound", Texts.kind(building.kind()))
					: Texts.text("building.lacking", Texts.kind(building.kind()), Texts.shortfall(building.survey().shortfalls().getFirst())));
		}
		if (changed) {
			settle(level);
		}
	}

	public void lost(ServerLevel level, Building building) {
		realm.remove(building.id());
		if (building.kind().equals(Realm.THRONE) && realm.throne().isEmpty()) {
			fly(ItemStack.EMPTY);
		}
		tell(Texts.text("building.gone", Texts.kind(building.kind())));
		settle(level);
	}

	/** Gives out what is free and takes back what is gone, and says so. */
	public void settle(ServerLevel level) {
		for (Stewardship.Change change : Stewardship.settle(realm, KingdomData.current().kinds(), now())) {
			Component who = nameOf(change.who());
			switch (change) {
				case Stewardship.MovedIn in -> tell(Texts.text("moved_in", who));
				case Stewardship.LostBed lost -> tell(Texts.text("lost_bed", who));
				case Stewardship.TookPost took -> tell(Texts.text("took_post", who, Texts.aPost(took.post())));
				case Stewardship.LostPost lost -> tell(Texts.text("lost_post", who, Texts.aPost(lost.post())));
			}
			body(change.who().id()).ifPresent(body -> {
				// What they wear follows from their post.
				body.showWhoTheyAre();
				body.reconsider();
			});
		}
		tellWhatKeepsPeopleIdle();
		changed();
	}

	/** Once for each thing that is wrong, not every time somebody looks. */
	private void tellWhatKeepsPeopleIdle() {
		boolean anyoneIdle = realm.subjects().stream().anyMatch(subject -> subject.job() == null && !subject.isExcused() && !subject.isDown());
		Component wrong = anyoneIdle ? closedToWorkers().map(place -> Texts.condition(place).getFirst()).orElse(null) : null;
		if (wrong != null && !wrong.equals(toldIsWrong)) {
			tell(Texts.text("no_post.told", wrong));
		}
		toldIsWrong = wrong;
	}

	/** A place with work to give, if only it were in order. */
	public Optional<Building> closedToWorkers() {
		return realm.buildings().stream().filter(place -> !place.isSound()).filter(place -> {
			BuildingKind kind = KingdomData.current().kinds().get(place.kind());
			return kind != null && kind.posts().stream().anyMatch(post -> realm.holders(place.id(), post.id()) < post.places());
		}).findFirst();
	}

	// ---- People

	public Optional<Settler> body(UUID subject) {
		return Optional.ofNullable(bodies.get(subject)).filter(body -> !body.isRemoved());
	}

	/** People whose bodies are in the world now. */
	public List<Settler> bodies() {
		return bodies.values().stream().filter(body -> !body.isRemoved()).toList();
	}

	/** @return false if this body is an old one or a copy and should not be here */
	public boolean claim(Settler body, Subject subject) {
		Settler known = bodies.get(subject.id());
		if (body.bodyNumber() != subject.body() || known != null && known != body && !known.isRemoved()) {
			return false;
		}
		bodies.put(subject.id(), body);
		missing.remove(subject.id());
		return true;
	}

	/** Someone new, set down in the world. */
	public Settler welcome(ServerLevel level, Subject subject, BlockPos at) {
		realm.welcome(subject);
		subject.memories().add(Memory.Kind.ARRIVED, null, realm.name(), now(), 1);
		Settler body = embody(level, subject, at);
		settle(level);
		return body;
	}

	public boolean isTaken(BlockPos pos, Settler by) {
		Settler other = taken.get(pos);
		return other != null && other != by && !other.isRemoved();
	}

	public void take(BlockPos pos, Settler by) {
		taken.put(pos, by);
	}

	public void leave(BlockPos pos, Settler by) {
		taken.remove(pos, by);
	}

	// ---- Goods

	/** What the town has, seen at most a moment ago. */
	public Stores stores(ServerLevel level) {
		if (stores == null || now() - storesFrom > STORES_SEEN_FOR) {
			stores = new Stores(level, realm);
			storesFrom = now();
		}
		return stores;
	}

	/** Closes a chest to everyone but players, or opens it again. @return whether it is closed now */
	public boolean togglePrivate(ServerLevel level, BlockPos chest) {
		boolean closed = Larder.isPrivate(level, chest, realm.privateChests());
		realm.setPrivate(Spots.of(chest), !closed);
		BlockPos half = Larder.otherHalf(level, chest);
		if (closed && half != null) {
			realm.setPrivate(Spots.of(half), false);
		}
		goodsMoved();
		disturbed(Spots.of(chest));
		changed();
		return !closed;
	}

	/** Someone emptied the larders. It is remembered for as long as it matters to whoever comes next. */
	public void lastMealWentTo(UUID who) {
		hadTheLastMeal = who;
		lastMealAt = now();
	}

	public Optional<UUID> hadTheLastMeal() {
		return now() - lastMealAt < LAST_MEAL_MATTERS_FOR ? Optional.ofNullable(hadTheLastMeal) : Optional.empty();
	}

	/** Something was put into or taken out of a chest. */
	public void goodsMoved() {
		stores = null;
	}

	/** Whether someone goes round the workplaces to bring in what was made. */
	public boolean hasHauler() {
		return bodies().stream().filter(body -> !body.isDown()).flatMap(body -> body.subject().stream()).filter(subject -> !subject.isExcused())
				.anyMatch(subject -> postOf(subject).filter(post -> post.work().way().equals("haul")).isPresent()
						&& realm.building(subject.job().building()).filter(Building::isSound).isPresent());
	}

	/** Whether someone mends tools and arms here. */
	public boolean hasSmith() {
		return realm.subjects().stream().filter(subject -> !subject.isDown()).anyMatch(subject -> postOf(subject).filter(post -> !post.work().repairs().isEmpty()).isPresent()
				&& realm.building(subject.job().building()).filter(Building::isSound).isPresent());
	}

	/** Goods that stay at a building because the work there takes them. */
	public List<String> usesOf(Building building) {
		BuildingKind kind = KingdomData.current().kinds().get(building.kind());
		return kind == null ? List.of() : kind.posts().stream().flatMap(post -> post.work().uses().stream()).toList();
	}

	private Settler embody(ServerLevel level, Subject subject, BlockPos at) {
		var body = new Settler(KingdomContent.SETTLER, level);
		body.become(realm.id(), subject.id(), subject.newBody());
		body.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
		subject.seenAt(new Subject.Whereabouts(Spots.dimension(level), Spots.of(at), now()));
		claim(body, subject);
		level.addFreshEntity(body);
		changed();
		return body;
	}

	/** Something to say while anyone lies on the ground by the hearth for want of a bed. */
	public Optional<Component> sleepingRough() {
		if (bodies().stream().noneMatch(body -> body.posture() == Settler.Posture.DOZING && body.subject().filter(person -> person.bed() == null).isPresent())) {
			return Optional.empty();
		}
		long without = realm.subjects().stream().filter(person -> person.bed() == null).count();
		return Optional.of(Texts.text(without == 1 ? "sleeps_rough" : "sleep_rough", without));
	}

	/** Bodies can be lost to commands, crashes and the void. The person is not. */
	private void checkBodies(long now) {
		bodies.values().removeIf(Settler::isRemoved);
		for (Subject subject : realm.subjects()) {
			if (bodies.containsKey(subject.id())) {
				continue;
			}
			Subject.Whereabouts last = subject.whereabouts();
			ServerLevel there = last == null ? null : Spots.level(server, last.dimension());
			if (there == null) {
				bringHome(subject);
				continue;
			}
			BlockPos at = Spots.pos(last.spot());
			boolean shouldBeSeen = there.isPositionEntityTicking(at) && there.areEntitiesLoaded(ChunkPos.pack(at));
			if (shouldBeSeen) {
				if (missing.merge(subject.id(), BODIES_EVERY, Integer::sum) >= MISSING_FOR) {
					missing.remove(subject.id());
					bringHome(subject);
				}
				continue;
			}
			missing.remove(subject.id());
			boolean stranded = !realm.contains(last.dimension(), last.spot()) && subject.orders() != Orders.WAIT && now - last.at() > STRANDED_FOR;
			if (stranded) {
				bringHome(subject);
			}
		}
	}

	/** Gives someone a new body by their bed, or by the hearth. Waits if neither is loaded. */
	private void bringHome(Subject subject) {
		ServerLevel level = level();
		BlockPos near = subject.bed() == null ? hearth() : Spots.pos(subject.bed().spot());
		if (level != null && level.isPositionEntityTicking(near)) {
			embody(level, subject, Places.standingNear(level, near).orElse(near.above()));
		}
	}

	/** They are gone for good. */
	public void died(Subject subject, String cause) {
		ServerLevel level = level();
		Component who = nameOf(subject);
		List<Subject> mourners = Passing.mourn(realm, subject.id(), now(), cause);
		bodies.remove(subject.id());
		realm.defence().note(Alarm::oneDied);
		tell(Texts.text("died", who));
		mourners.forEach(mourner -> body(mourner.id()).ifPresent(Settler::reconsider));
		if (level != null) {
			settle(level);
		}
	}

	/** What the ruler calls someone: nobody knows a name before it is told. */
	public Component nameOf(Subject subject) {
		return realm.lore().knows(subject.id(), Lore.NAME) ? Component.literal(subject.name().given()) : Texts.text("newcomer");
	}

	public Optional<Post> postOf(Subject subject) {
		return Stewardship.postOf(realm, KingdomData.current().kinds(), subject);
	}

	// ---- Newcomers

	public Arrivals.Town state() {
		return new Arrivals.Town(realm.population(), Stewardship.freeBeds(realm, KingdomData.current().kinds()).size(),
				realm.buildings().stream().mapToInt(Building::meals).sum(), isGuarded(), contentment().level());
	}

	/** How the people here find life, and what most of them would say it is down to. */
	public Contentment contentment() {
		return Contentment.ofAll(realm.subjects().stream().map(this::contentment).toList());
	}

	public Contentment contentment(Subject who) {
		return Contentment.of(realm, KingdomData.current().kinds(), who);
	}

	private boolean isGuarded() {
		ServerLevel level = level();
		return level != null && CoreMod.sanctuaries().protects(Positions.of(level, hearth()))
				|| realm.subjects().stream().anyMatch(subject -> !subject.isDown() && postOf(subject).filter(Post::fights).isPresent()
						&& realm.building(subject.job().building()).filter(Building::isSound).isPresent());
	}

	private void considerNewcomer(ServerLevel level, long now) {
		if (level.isPositionEntityTicking(hearth())
				&& Arrivals.isTime(realm, state(), now, level.getOverworldClockTime(), level.getRandom().nextDouble())) {
			newcomer(level);
		}
	}

	/** Somebody comes to stay, starting some way off. */
	public Optional<Settler> newcomer(ServerLevel level) {
		return KingdomData.current().settlers().map(settlers -> {
			Subject subject = settlers.create(new Random(level.getRandom().nextLong()), realm.subjects(), now());
			BlockPos at = Places.outskirts(level, hearth(), pos -> Rights.isPartOfABuilding(realm, Spots.of(pos), null)).or(() -> Places.standingNear(level, hearth())).orElse(hearth().above());
			Settler body = welcome(level, subject, at);
			body.arrive();
			tell(Texts.text("arriving", realm.name()));
			level.playSound(null, hearth(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.5F, 1.1F);
			return body;
		});
	}

	/** Tells the ruler, if they are playing. */
	public void tell(Component message) {
		ServerPlayer ruler = ruler();
		if (ruler != null) {
			ruler.sendSystemMessage(message);
		}
	}
}
