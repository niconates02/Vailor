package com.vailor.kingdom.infrastructure.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.building.Requirement;
import com.vailor.kingdom.domain.building.Surveyor;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.When;
import com.vailor.kingdom.domain.person.Leaning;
import com.vailor.kingdom.domain.person.Need;
import com.vailor.kingdom.domain.person.Trait;
import com.vailor.kingdom.domain.realm.Settlers;
import com.vailor.kingdom.domain.speech.Line;
import com.vailor.kingdom.domain.work.Craft;
import com.vailor.kingdom.domain.work.Price;
import com.vailor.kingdom.domain.work.Work;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** The JSON forms of everything that is data and not code. All of it is in {@code data/<namespace>/vailor_*}. */
public final class DomainCodecs {
	private static final Codec<List<String>> WORDS = Codec.STRING.listOf();

	private DomainCodecs() {
	}

	/** An enum by its name in small letters. Unknown names are errors, so a typing mistake is reported. */
	public static <E extends Enum<E>> Codec<E> named(Class<E> type) {
		return Codec.STRING.comapFlatMap(name -> Stream.of(type.getEnumConstants()).filter(value -> name(value).equals(name)).findFirst()
				.map(DataResult::success).orElseGet(() -> DataResult.error(() -> "No " + type.getSimpleName() + " is called " + name)),
				DomainCodecs::name);
	}

	private static String name(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}

	// ---- vailor_trait

	private static final Codec<Leaning> LEANING = RecordCodecBuilder.create(i -> i.group(
			named(Activity.class).fieldOf("toward").forGetter(Leaning::toward),
			named(When.class).fieldOf("when").forGetter(Leaning::when),
			Codec.DOUBLE.fieldOf("pull").forGetter(Leaning::pull)).apply(i, Leaning::new));

	/** @param id comes from the file's name */
	public static Codec<Trait> trait(String id) {
		return RecordCodecBuilder.create(i -> i.group(
				WORDS.optionalFieldOf("clashes", List.of()).forGetter(Trait::clashes),
				LEANING.listOf().optionalFieldOf("leanings", List.of()).forGetter(Trait::leanings),
				Codec.unboundedMap(named(Need.class), Codec.DOUBLE).optionalFieldOf("needs", Map.of()).forGetter(Trait::needs),
				Codec.DOUBLE.optionalFieldOf("rise", 0.0).forGetter(Trait::rise),
				Codec.DOUBLE.optionalFieldOf("retire", 0.0).forGetter(Trait::retire),
				Codec.DOUBLE.optionalFieldOf("nerve", 0.0).forGetter(Trait::nerve),
				Codec.DOUBLE.optionalFieldOf("notice", 1.0).forGetter(Trait::notice),
				Codec.DOUBLE.optionalFieldOf("pace", 1.0).forGetter(Trait::pace),
				Codec.DOUBLE.optionalFieldOf("warmth", 1.0).forGetter(Trait::warmth),
				Codec.DOUBLE.optionalFieldOf("learning", 1.0).forGetter(Trait::learning),
				Codec.DOUBLE.optionalFieldOf("grudge", 1.0).forGetter(Trait::grudge),
				Codec.DOUBLE.optionalFieldOf("gratitude", 1.0).forGetter(Trait::gratitude))
				.apply(i, (clashes, leanings, needs, rise, retire, nerve, notice, pace, warmth, learning, grudge, gratitude) ->
						new Trait(id, clashes, leanings, needs, rise, retire, nerve, notice, pace, warmth, learning, grudge, gratitude)));
	}

	// ---- vailor_building

	private static final Codec<Requirement> REQUIREMENT = RecordCodecBuilder.create(i -> i.group(
			named(Requirement.Subject.class).fieldOf("what").forGetter(Requirement::what),
			Codec.intRange(1, Surveyor.MAX_SPACE).fieldOf("amount").forGetter(Requirement::amount)).apply(i, Requirement::new));
	private static final Codec<Craft> CRAFT = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("recipes").forGetter(Craft::recipes),
			WORDS.fieldOf("stations").forGetter(Craft::stations),
			WORDS.fieldOf("makes").forGetter(Craft::makes),
			WORDS.optionalFieldOf("on_request", List.of()).forGetter(Craft::onRequest),
			Codec.intRange(0, 4096).optionalFieldOf("keep", 16).forGetter(Craft::keep),
			Codec.BOOL.optionalFieldOf("together", false).forGetter(Craft::together),
			Codec.intRange(1, 12000).optionalFieldOf("ticks", 60).forGetter(Craft::ticks),
			Codec.BOOL.optionalFieldOf("fuel", false).forGetter(Craft::fuel),
			Codec.STRING.optionalFieldOf("sound", "").forGetter(Craft::sound),
			Codec.STRING.optionalFieldOf("asks", "").forGetter(Craft::asks)).apply(i, Craft::new));
	/** Work this version of the mod knows no way for is spent at the workplace. */
	private static final Codec<Work> WORK = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("way").forGetter(Work::way),
			Codec.STRING.optionalFieldOf("tool", "").forGetter(Work::tool),
			Codec.STRING.optionalFieldOf("tool_name", "").forGetter(Work::toolName),
			Codec.BOOL.optionalFieldOf("needs_tool", false).forGetter(Work::needsTool),
			WORDS.optionalFieldOf("uses", List.of()).forGetter(Work::uses),
			CRAFT.listOf().optionalFieldOf("crafts", List.of()).forGetter(Work::crafts),
			WORDS.optionalFieldOf("repairs", List.of()).forGetter(Work::repairs)).apply(i, Work::new));
	private static final Codec<Double> HOUR = Codec.doubleRange(0, 24);
	private static final Codec<Post> POST = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("id").forGetter(Post::id),
			Codec.intRange(1, 64).fieldOf("places").forGetter(Post::places),
			HOUR.fieldOf("from").forGetter(Post::from),
			HOUR.fieldOf("until").forGetter(Post::until),
			HOUR.fieldOf("sleep").forGetter(Post::sleep),
			HOUR.fieldOf("wake").forGetter(Post::wake),
			Codec.BOOL.optionalFieldOf("fights", false).forGetter(Post::fights),
			WORDS.optionalFieldOf("suits", List.of()).forGetter(Post::suits),
			WORDS.optionalFieldOf("unsuited", List.of()).forGetter(Post::unsuited),
			WORK.optionalFieldOf("work", Work.ATTEND).forGetter(Post::work)).apply(i, Post::new));

	/** @param id comes from the file's name */
	public static Codec<BuildingKind> buildingKind(String id) {
		return RecordCodecBuilder.create(i -> i.group(
				named(BuildingKind.Setting.class).fieldOf("setting").forGetter(BuildingKind::setting),
				Codec.BOOL.optionalFieldOf("housing", false).forGetter(BuildingKind::housing),
				Codec.BOOL.optionalFieldOf("quarters", false).forGetter(BuildingKind::quarters),
				Codec.INT.optionalFieldOf("priority", 100).forGetter(BuildingKind::priority),
				named(BuildingKind.Goods.class).optionalFieldOf("goods", BuildingKind.Goods.OWN).forGetter(BuildingKind::goods),
				REQUIREMENT.listOf().fieldOf("requirements").forGetter(BuildingKind::requirements),
				POST.listOf().optionalFieldOf("posts", List.of()).forGetter(BuildingKind::posts))
				.apply(i, (setting, housing, quarters, priority, goods, requirements, posts) ->
						new BuildingKind(id, setting, housing, quarters, priority, goods, requirements, posts)));
	}

	// ---- vailor_price

	static final Codec<List<Price>> PRICES = RecordCodecBuilder.<Price>create(i -> i.group(
			Codec.STRING.fieldOf("item").forGetter(Price::item),
			Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Price::count),
			Codec.intRange(1, 64).optionalFieldOf("emeralds", 1).forGetter(Price::emeralds)).apply(i, Price::new))
			.listOf().fieldOf("prices").codec();

	// ---- vailor_names and vailor_voices

	static final Codec<Settlers.Names> NAMES = RecordCodecBuilder.create(i -> i.group(
			WORDS.optionalFieldOf("feminine", List.of()).forGetter(Settlers.Names::feminine),
			WORDS.optionalFieldOf("masculine", List.of()).forGetter(Settlers.Names::masculine),
			WORDS.optionalFieldOf("bynames", List.of()).forGetter(Settlers.Names::bynames)).apply(i, Settlers.Names::new));
	static final Codec<List<String>> VOICES = WORDS.fieldOf("voices").codec();

	// ---- vailor_speech

	private record Said(String text, List<String> when) {
		static final Codec<Said> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("text").forGetter(Said::text),
				WORDS.optionalFieldOf("when", List.of()).forGetter(Said::when)).apply(i, Said::new));
	}

	private record SpeechFile(String occasion, List<Said> lines) {
		static final Codec<SpeechFile> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("occasion").forGetter(SpeechFile::occasion),
				Said.CODEC.listOf().fieldOf("lines").forGetter(SpeechFile::lines)).apply(i, SpeechFile::new));
	}

	/** @param id comes from the file's name. Lines are only read, never written. */
	public static Codec<List<Line>> speech(String id) {
		return SpeechFile.CODEC.flatComapMap(file -> {
			var lines = new ArrayList<Line>();
			for (Said said : file.lines()) {
				var when = new ArrayList<>(said.when());
				when.addFirst(file.occasion());
				lines.add(new Line(id + "." + lines.size(), said.text(), when));
			}
			return List.copyOf(lines);
		}, lines -> DataResult.error(() -> "Lines cannot be written back"));
	}
}
