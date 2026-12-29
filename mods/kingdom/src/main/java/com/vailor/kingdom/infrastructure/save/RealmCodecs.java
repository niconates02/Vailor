package com.vailor.kingdom.infrastructure.save;

import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Decrees;
import com.vailor.kingdom.domain.realm.Feasts;
import com.vailor.kingdom.domain.realm.Wish;
import com.vailor.kingdom.domain.style.Grade;
import com.mojang.serialization.MapCodec;
import com.vailor.kingdom.domain.person.Service;
import com.vailor.kingdom.domain.realm.Alarm;
import com.vailor.kingdom.domain.realm.Defence;
import static com.vailor.kingdom.infrastructure.data.DomainCodecs.named;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Blueprint;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Shortfall;
import com.vailor.kingdom.domain.building.Survey;
import com.vailor.kingdom.domain.person.Bond;
import com.vailor.kingdom.domain.person.Bonds;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Injury;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.Memories;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Skills;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Quarrel;
import com.vailor.kingdom.domain.realm.Quarrels;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.domain.work.Ledger;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.UUIDUtil;

/**
 * The form realms and people are saved in. Field names are in players' worlds: add new ones with a
 * default, and never rename or reuse one.
 */
public final class RealmCodecs {
	private static final Codec<UUID> ID = UUIDUtil.CODEC;
	private static final Codec<Spot> SPOT = Codec.INT.listOf(3, 3).xmap(xyz -> new Spot(xyz.get(0), xyz.get(1), xyz.get(2)),
			spot -> List.of(spot.x(), spot.y(), spot.z()));

	private static final Codec<Box> BOX = RecordCodecBuilder.create(i -> i.group(
			SPOT.fieldOf("min").forGetter(Box::min),
			SPOT.fieldOf("max").forGetter(Box::max)).apply(i, Box::new));
	private static final Codec<Shortfall> SHORTFALL = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("key").forGetter(Shortfall::key),
			Codec.INT.optionalFieldOf("needed", 0).forGetter(Shortfall::needed),
			Codec.INT.optionalFieldOf("found", 0).forGetter(Shortfall::found),
			SPOT.listOf().optionalFieldOf("where", List.of()).forGetter(Shortfall::where)).apply(i, Shortfall::new));
	private static final Codec<Grade.Judgement> STYLE = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.xmap(Grade::of, Grade::key).fieldOf("grade").forGetter(Grade.Judgement::grade),
			Codec.DOUBLE.fieldOf("score").forGetter(Grade.Judgement::score),
			Codec.STRING.listOf().optionalFieldOf("next", List.of()).forGetter(Grade.Judgement::next))
			.apply(i, Grade.Judgement::new));
	private static final Codec<Survey> SURVEY = RecordCodecBuilder.create(i -> i.group(
			Codec.BOOL.fieldOf("complete").forGetter(Survey::complete),
			SHORTFALL.listOf().optionalFieldOf("shortfalls", List.of()).forGetter(Survey::shortfalls),
			BOX.optionalFieldOf("bounds").forGetter(survey -> Optional.ofNullable(survey.bounds())),
			SPOT.listOf().optionalFieldOf("beds", List.of()).forGetter(Survey::beds),
			SPOT.listOf().optionalFieldOf("storage", List.of()).forGetter(Survey::storage),
			SPOT.listOf().optionalFieldOf("workstations", List.of()).forGetter(Survey::workstations),
			SPOT.listOf().optionalFieldOf("entrances", List.of()).forGetter(Survey::entrances),
			Codec.INT.optionalFieldOf("floor", 0).forGetter(Survey::floor),
			Codec.DOUBLE.optionalFieldOf("comfort", 0.0).forGetter(Survey::comfort),
			STYLE.optionalFieldOf("built").forGetter(survey -> Optional.ofNullable(survey.style())))
			.apply(i, (complete, shortfalls, bounds, beds, storage, workstations, entrances, floor, comfort, style) ->
					new Survey(complete, shortfalls, bounds.orElse(null), beds, storage, workstations, entrances, floor, comfort, style.orElse(null))));
	private static final Codec<Blueprint> BLUEPRINT = RecordCodecBuilder.create(i -> i.group(
			BOX.fieldOf("area").forGetter(Blueprint::area),
			Codec.STRING.listOf().fieldOf("sorts").forGetter(Blueprint::sorts),
			Codec.INT_STREAM.fieldOf("cells").forGetter(drawn -> drawn.cells().stream().mapToInt(Integer::intValue)))
			.apply(i, (area, sorts, cells) -> new Blueprint(area, sorts, cells.boxed().toList())));
	private static final Codec<Building> BUILDING = RecordCodecBuilder.create(i -> i.group(
			ID.fieldOf("id").forGetter(Building::id),
			Codec.STRING.fieldOf("kind").forGetter(Building::kind),
			SPOT.fieldOf("charter").forGetter(Building::charter),
			SURVEY.fieldOf("survey").forGetter(Building::survey),
			Codec.INT.optionalFieldOf("meals", 0).forGetter(Building::meals),
			BLUEPRINT.optionalFieldOf("blueprint").forGetter(building -> Optional.ofNullable(building.blueprint())),
			SPOT.listOf().optionalFieldOf("repairs", List.of()).forGetter(building -> List.copyOf(building.repairs())),
			Codec.INT.optionalFieldOf("herd", Building.HERD).forGetter(Building::herd))
			.apply(i, (id, kind, charter, survey, meals, blueprint, repairs, herd) -> {
				var building = new Building(id, kind, charter, survey, meals);
				building.drawn(blueprint.orElse(null));
				building.repair(repairs);
				building.keepHerd(herd);
				return building;
			}));

	// ---- People

	private static final Codec<Needs> NEEDS = RecordCodecBuilder.create(i -> i.group(
			Codec.DOUBLE.optionalFieldOf("food", 1.0).forGetter(Needs::food),
			Codec.DOUBLE.optionalFieldOf("rest", 1.0).forGetter(Needs::rest),
			Codec.DOUBLE.optionalFieldOf("company", 1.0).forGetter(Needs::company),
			Codec.DOUBLE.optionalFieldOf("safety", 1.0).forGetter(Needs::safety),
			Codec.DOUBLE.optionalFieldOf("purpose", 1.0).forGetter(Needs::purpose)).apply(i, Needs::new));
	private static final Codec<Memory> MEMORY = RecordCodecBuilder.create(i -> i.group(
			named(Memory.Kind.class).fieldOf("kind").forGetter(Memory::kind),
			ID.optionalFieldOf("about").forGetter(memory -> Optional.ofNullable(memory.about())),
			Codec.STRING.optionalFieldOf("detail", "").forGetter(Memory::detail),
			Codec.LONG.fieldOf("at").forGetter(Memory::at),
			Codec.DOUBLE.fieldOf("strength").forGetter(Memory::strength))
			.apply(i, (kind, about, detail, at, strength) -> new Memory(kind, about.orElse(null), detail, at, strength)));
	private static final Codec<Memories> MEMORIES = MEMORY.listOf().xmap(Memories::new, Memories::all);

	private record BondWith(UUID who, double warmth, double familiarity, Map<String, Double> because) {
	}

	/** Deeds a later version may have added are left out. */
	private static Map<Deed, Double> deeds(Map<String, Double> saved) {
		var deeds = new EnumMap<Deed, Double>(Deed.class);
		for (Deed deed : Deed.values()) {
			if (saved.containsKey(deed.key())) {
				deeds.put(deed, saved.get(deed.key()));
			}
		}
		return deeds;
	}

	private static final Codec<Bonds> BONDS = RecordCodecBuilder.<BondWith>create(i -> i.group(
			ID.fieldOf("who").forGetter(BondWith::who),
			Codec.DOUBLE.fieldOf("warmth").forGetter(BondWith::warmth),
			Codec.DOUBLE.fieldOf("familiarity").forGetter(BondWith::familiarity),
			Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("because", Map.of()).forGetter(BondWith::because)).apply(i, BondWith::new)).listOf().xmap(
					saved -> new Bonds(saved.stream().collect(Collectors.toMap(BondWith::who,
							bond -> new Bond(bond.warmth, bond.familiarity), (first, second) -> second)), saved.stream().collect(Collectors.toMap(BondWith::who,
							bond -> deeds(bond.because), (first, second) -> second))),
					bonds -> bonds.all().entrySet().stream().sorted(Map.Entry.comparingByKey())
							.map(e -> new BondWith(e.getKey(), e.getValue().warmth(), e.getValue().familiarity(), bonds.reasons(e.getKey()).entrySet().stream()
									.collect(Collectors.toMap(reason -> reason.getKey().key(), Map.Entry::getValue)))).toList());
	private static final Codec<Skills> SKILLS = Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).xmap(Skills::new, Skills::all);

	private static final Codec<Subject.Bed> BED = RecordCodecBuilder.create(i -> i.group(
			ID.fieldOf("building").forGetter(Subject.Bed::building),
			SPOT.fieldOf("spot").forGetter(Subject.Bed::spot)).apply(i, Subject.Bed::new));
	private static final Codec<Subject.Job> JOB = RecordCodecBuilder.create(i -> i.group(
			ID.fieldOf("building").forGetter(Subject.Job::building),
			Codec.STRING.fieldOf("post").forGetter(Subject.Job::post),
			Codec.BOOL.optionalFieldOf("chosen", false).forGetter(Subject.Job::chosen)).apply(i, Subject.Job::new));
	private static final Codec<Subject.Whereabouts> WHEREABOUTS = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("dimension").forGetter(Subject.Whereabouts::dimension),
			SPOT.fieldOf("spot").forGetter(Subject.Whereabouts::spot),
			Codec.LONG.fieldOf("at").forGetter(Subject.Whereabouts::at)).apply(i, Subject.Whereabouts::new));
	private static final Codec<Injury> INJURY = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("ticks_left").forGetter(Injury::ticksLeft),
			Codec.INT.optionalFieldOf("tended", 0).forGetter(Injury::tended)).apply(i, Injury::new));

	private static final Codec<Service> SERVICE = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("watches", 0).forGetter(Service::watches),
			Codec.INT.optionalFieldOf("beaten", 0).forGetter(Service::beaten),
			Codec.INT.optionalFieldOf("saved", 0).forGetter(Service::saved),
			Codec.LONG.optionalFieldOf("shift", -1L).forGetter(Service::shift),
			Codec.INT.optionalFieldOf("watched", 0).forGetter(Service::watched)).apply(i, Service::new));

	private static final Codec<Wish> WISH = RecordCodecBuilder.create(i -> i.group(
			named(Wish.Kind.class).fieldOf("kind").forGetter(Wish::kind),
			Codec.STRING.optionalFieldOf("what", "").forGetter(Wish::what),
			ID.optionalFieldOf("about").forGetter(wish -> Optional.ofNullable(wish.about())),
			Codec.DOUBLE.optionalFieldOf("had", 0.0).forGetter(Wish::had),
			Codec.LONG.fieldOf("since").forGetter(Wish::since))
			.apply(i, (kind, what, about, had, since) -> new Wish(kind, what, about.orElse(null), had, since)));

	/** What came with later versions, beside the first fields. See {@link Later}. */
	private record LaterState(int route, Optional<Wish> wish, long wishedAt) {
		static final MapCodec<LaterState> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Codec.INT.optionalFieldOf("route", 0).forGetter(LaterState::route),
				WISH.optionalFieldOf("wish").forGetter(LaterState::wish),
				Codec.LONG.optionalFieldOf("wished_at", 0L).forGetter(LaterState::wishedAt)).apply(i, LaterState::new));

		static LaterState of(Subject.State state) {
			return new LaterState(state.route(), Optional.ofNullable(state.wish()), state.wishedAt());
		}
	}

	private static final Codec<Subject.State> STATE = RecordCodecBuilder.create(i -> i.group(
			NEEDS.optionalFieldOf("needs", Needs.ON_ARRIVAL).forGetter(Subject.State::needs),
			SKILLS.optionalFieldOf("skills").forGetter(state -> Optional.of(state.skills())),
			MEMORIES.optionalFieldOf("memories").forGetter(state -> Optional.of(state.memories())),
			BONDS.optionalFieldOf("bonds").forGetter(state -> Optional.of(state.bonds())),
			BED.optionalFieldOf("bed").forGetter(state -> Optional.ofNullable(state.bed())),
			JOB.optionalFieldOf("job").forGetter(state -> Optional.ofNullable(state.job())),
			Codec.BOOL.optionalFieldOf("excused", false).forGetter(Subject.State::excused),
			named(Orders.class).optionalFieldOf("orders", Orders.NONE).forGetter(Subject.State::orders),
			SPOT.optionalFieldOf("waiting_at").forGetter(state -> Optional.ofNullable(state.waitingAt())),
			INJURY.optionalFieldOf("injury").forGetter(state -> Optional.ofNullable(state.injury())),
			Codec.INT.optionalFieldOf("provisions", 0).forGetter(Subject.State::provisions),
			WHEREABOUTS.optionalFieldOf("whereabouts").forGetter(state -> Optional.ofNullable(state.whereabouts())),
			Codec.INT.optionalFieldOf("body", 0).forGetter(Subject.State::body),
			Codec.LONG.optionalFieldOf("lived_until", 0L).forGetter(Subject.State::livedUntil),
			SERVICE.optionalFieldOf("service", Service.NONE).forGetter(Subject.State::service),
			LaterState.CODEC.forGetter(LaterState::of))
			.apply(i, (needs, skills, memories, bonds, bed, job, excused, orders, waitingAt, injury, provisions, whereabouts, body, livedUntil,
					service, later) ->
					new Subject.State(needs, skills.orElseGet(Skills::new), memories.orElseGet(Memories::new), bonds.orElseGet(Bonds::new),
							bed.orElse(null), job.orElse(null), excused, orders, waitingAt.orElse(null), injury.orElse(null), provisions,
							whereabouts.orElse(null), body, livedUntil, service, later.route, later.wish.orElse(null), later.wishedAt)));

	private static final Codec<PersonName> NAME = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("given").forGetter(PersonName::given),
			Codec.STRING.optionalFieldOf("byname", "").forGetter(PersonName::byname)).apply(i, PersonName::new));
	private static final Codec<Personality> PERSONALITY = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(Personality::traits),
			Codec.STRING.optionalFieldOf("voice", "plain").forGetter(Personality::voice),
			Codec.STRING.optionalFieldOf("likes", "bread").forGetter(Personality::likes),
			Codec.STRING.optionalFieldOf("dislikes", "fish").forGetter(Personality::dislikes),
			Codec.LONG.optionalFieldOf("seed", 0L).forGetter(Personality::seed)).apply(i, Personality::new));
	public static final Codec<Subject> SUBJECT = RecordCodecBuilder.create(i -> i.group(
			ID.fieldOf("id").forGetter(Subject::id),
			NAME.fieldOf("name").forGetter(Subject::name),
			Codec.STRING.xmap(Looks::decode, Looks::encode).optionalFieldOf("looks", Looks.PLAIN).forGetter(Subject::looks),
			PERSONALITY.fieldOf("personality").forGetter(Subject::personality),
			Codec.LONG.optionalFieldOf("arrived_at", 0L).forGetter(Subject::arrivedAt),
			STATE.fieldOf("state").forGetter(Subject::state)).apply(i, Subject::restore));

	// ---- Realms

	private static final Codec<Realm.Departed> DEPARTED = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("name").forGetter(Realm.Departed::name),
			Codec.LONG.fieldOf("arrived_at").forGetter(Realm.Departed::arrivedAt),
			Codec.LONG.fieldOf("died_at").forGetter(Realm.Departed::diedAt),
			Codec.STRING.optionalFieldOf("cause", "").forGetter(Realm.Departed::cause)).apply(i, Realm.Departed::new));

	private record Known(UUID who, List<String> facts) {
	}

	private static final Codec<Lore> LORE = RecordCodecBuilder.<Known>create(i -> i.group(
			ID.fieldOf("who").forGetter(Known::who),
			Codec.STRING.listOf().fieldOf("facts").forGetter(Known::facts)).apply(i, Known::new)).listOf().xmap(
					saved -> new Lore(saved.stream().collect(Collectors.toMap(Known::who, Known::facts, (first, second) -> second))),
					lore -> lore.all().entrySet().stream().sorted(Map.Entry.comparingByKey())
							.map(e -> new Known(e.getKey(), List.copyOf(e.getValue()))).toList());

	private static final Codec<Map<String, Integer>> COUNTS = Codec.unboundedMap(Codec.STRING, Codec.INT);
	private static final Codec<Ledger.Day> LEDGER_DAY = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("day").forGetter(Ledger.Day::number),
			COUNTS.optionalFieldOf("made", Map.of()).forGetter(Ledger.Day::made),
			COUNTS.optionalFieldOf("used", Map.of()).forGetter(Ledger.Day::used)).apply(i, Ledger.Day::new));

	private record Goods(Map<String, Integer> keeps, List<Spot> closed, Ledger.Day today, Ledger.Day yesterday) {
		static final Goods NONE = new Goods(Map.of(), List.of(), Ledger.Day.NONE, Ledger.Day.NONE);
		static final Codec<Goods> CODEC = RecordCodecBuilder.create(i -> i.group(
				COUNTS.optionalFieldOf("keeps", Map.of()).forGetter(Goods::keeps),
				SPOT.listOf().optionalFieldOf("private", List.of()).forGetter(Goods::closed),
				LEDGER_DAY.optionalFieldOf("today", Ledger.Day.NONE).forGetter(Goods::today),
				LEDGER_DAY.optionalFieldOf("yesterday", Ledger.Day.NONE).forGetter(Goods::yesterday)).apply(i, Goods::new));

		static Goods of(Realm realm) {
			return new Goods(realm.keeps(), List.copyOf(realm.privateChests()), realm.ledger().today(), realm.ledger().yesterday());
		}
	}

	private static final Codec<Defence.Stop> STOP = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("route").forGetter(Defence.Stop::route),
			SPOT.fieldOf("spot").forGetter(Defence.Stop::spot)).apply(i, Defence.Stop::new));
	private static final Codec<Alarm> ALARM = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("since").forGetter(Alarm::since),
			Codec.STRING.optionalFieldOf("by", "").forGetter(Alarm::by),
			SPOT.fieldOf("bell").forGetter(Alarm::bell),
			SPOT.fieldOf("where").forGetter(Alarm::where),
			Codec.STRING.optionalFieldOf("what", "").forGetter(Alarm::what),
			Codec.LONG.optionalFieldOf("last_seen", 0L).forGetter(Alarm::lastSeen),
			Codec.INT.optionalFieldOf("beaten", 0).forGetter(Alarm::beaten),
			Codec.INT.optionalFieldOf("downed", 0).forGetter(Alarm::downed),
			Codec.INT.optionalFieldOf("died", 0).forGetter(Alarm::died),
			Codec.LONG.optionalFieldOf("over", -1L).forGetter(Alarm::over),
			Codec.STRING.optionalFieldOf("over_by", "").forGetter(Alarm::overBy)).apply(i, Alarm::new));
	private static final Codec<Defence> DEFENCE = RecordCodecBuilder.create(i -> i.group(
			STOP.listOf().optionalFieldOf("stops", List.of()).forGetter(Defence::stops),
			ALARM.optionalFieldOf("alarm").forGetter(defence -> Optional.ofNullable(defence.alarm())))
			.apply(i, (stops, alarm) -> new Defence(stops, alarm.orElse(null))));

	private static final Codec<Quarrels> QUARRELS = RecordCodecBuilder.<Quarrel>create(i -> i.group(
			ID.fieldOf("one").forGetter(Quarrel::one),
			ID.fieldOf("other").forGetter(Quarrel::other),
			named(Deed.class).fieldOf("over").forGetter(Quarrel::over),
			Codec.STRING.optionalFieldOf("about", "").forGetter(Quarrel::about),
			Codec.LONG.fieldOf("since").forGetter(Quarrel::since),
			Codec.INT.optionalFieldOf("heard", 0).forGetter(Quarrel::heard),
			Codec.BOOL.optionalFieldOf("soothed", false).forGetter(Quarrel::soothed)).apply(i, Quarrel::new)).listOf().xmap(Quarrels::new, Quarrels::open);

	/** What came with later versions, beside the first fields and not inside them. The game reads at most sixteen at a time. */
	private static final Codec<Feasts> FEASTS = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.optionalFieldOf("called_at").forGetter(feasts -> Optional.ofNullable(feasts.calledAt())),
			Codec.BOOL.optionalFieldOf("on", false).forGetter(Feasts::isOn),
			ID.listOf().optionalFieldOf("ate", List.of()).forGetter(feasts -> List.copyOf(feasts.ate())))
			.apply(i, (calledAt, on, ate) -> new Feasts(calledAt.orElse(null), on, ate)));

	private static final Codec<Decrees> DECREES = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.listOf().optionalFieldOf("standing", List.of()).forGetter(decrees -> decrees.standing().stream().map(Decree::key).toList()),
			COUNTS.optionalFieldOf("made", Map.of()).forGetter(Decrees::made))
			.apply(i, (standing, made) -> new Decrees(standing.stream().flatMap(key -> Decree.of(key).stream()).toList(), made)));

	private record Later(Goods goods, Defence defence, Quarrels quarrels, Feasts feasts, Decrees decrees) {
		static final MapCodec<Later> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Goods.CODEC.optionalFieldOf("goods", Goods.NONE).forGetter(Later::goods),
				DEFENCE.optionalFieldOf("defence").forGetter(later -> Optional.of(later.defence)),
				QUARRELS.optionalFieldOf("quarrels").forGetter(later -> Optional.of(later.quarrels)),
				FEASTS.optionalFieldOf("feasts").forGetter(later -> Optional.of(later.feasts)),
				DECREES.optionalFieldOf("decrees").forGetter(later -> Optional.of(later.decrees)))
				.apply(i, (goods, defence, quarrels, feasts, decrees) -> new Later(goods, defence.orElseGet(Defence::new), quarrels.orElseGet(Quarrels::new),
						feasts.orElseGet(Feasts::new), decrees.orElseGet(Decrees::new))));

		static Later of(Realm realm) {
			return new Later(Goods.of(realm), realm.defence(), realm.quarrels(), realm.feasts(), realm.decrees());
		}
	}

	public static final Codec<Realm> REALM = RecordCodecBuilder.create(i -> i.group(
			ID.fieldOf("id").forGetter(Realm::id),
			ID.fieldOf("ruler").forGetter(Realm::ruler),
			Codec.STRING.optionalFieldOf("ruler_name", "").forGetter(Realm::rulerName),
			Codec.STRING.fieldOf("name").forGetter(Realm::name),
			Codec.STRING.optionalFieldOf("colour", "blue").forGetter(Realm::colour),
			Codec.STRING.fieldOf("dimension").forGetter(Realm::dimension),
			SPOT.fieldOf("hearth").forGetter(Realm::hearth),
			Codec.BOOL.optionalFieldOf("lit", true).forGetter(Realm::isLit),
			Codec.LONG.optionalFieldOf("founded_at", 0L).forGetter(Realm::foundedAt),
			Codec.LONG.optionalFieldOf("newcomer_at").forGetter(realm -> Optional.ofNullable(realm.newcomerAt())),
			Codec.LONG.optionalFieldOf("last_trouble", Long.MIN_VALUE / 2).forGetter(Realm::lastTrouble),
			BUILDING.listOf().optionalFieldOf("buildings", List.of()).forGetter(realm -> List.copyOf(realm.buildings())),
			SUBJECT.listOf().optionalFieldOf("subjects", List.of()).forGetter(realm -> List.copyOf(realm.subjects())),
			DEPARTED.listOf().optionalFieldOf("departed", List.of()).forGetter(Realm::departed),
			LORE.optionalFieldOf("lore").forGetter(realm -> Optional.of(realm.lore())),
			Later.CODEC.forGetter(Later::of))
			.apply(i, (id, ruler, rulerName, name, colour, dimension, hearth, lit, foundedAt, newcomerAt, lastTrouble, buildings, subjects,
					departed, lore, later) -> new Realm(id, ruler, rulerName, name, colour, dimension, hearth, lit, foundedAt,
							newcomerAt.orElse(null), lastTrouble, buildings, subjects, departed, lore.orElseGet(Lore::new))
							.withGoods(later.goods.keeps, later.goods.closed, new Ledger(later.goods.today, later.goods.yesterday)).withDefence(later.defence).withQuarrels(later.quarrels)
							.withFeasts(later.feasts).withDecrees(later.decrees)));

	private RealmCodecs() {
	}
}
