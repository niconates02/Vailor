package com.vailor.household.infrastructure.slip;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.household.domain.Spot;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Field;
import com.vailor.household.domain.chore.Filter;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Side;
import com.vailor.household.infrastructure.Spots;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;

/** How a chore is written on a slip, and so in worlds: never change a name here. */
public final class ChoreCodec {
	public static final Codec<Spot> SPOT = BlockPos.CODEC.xmap(Spots::of, Spots::pos);
	private static final Codec<Side> SIDE = named(Side.values());
	public static final Codec<Place> PLACE = RecordCodecBuilder.create(in -> in.group(
			SPOT.fieldOf("at").forGetter(Place::spot),
			SIDE.optionalFieldOf("side", Side.UP).forGetter(Place::side)).apply(in, Place::new));
	private static final Codec<Field> FIELD = RecordCodecBuilder.create(in -> in.group(
			SPOT.fieldOf("first").forGetter(Field::first),
			SPOT.fieldOf("second").forGetter(Field::second)).apply(in, Field::new));
	private static final Codec<Filter> FILTER = RecordCodecBuilder.create(in -> in.group(
			Codec.STRING.listOf().optionalFieldOf("items", List.of()).forGetter(Filter::items),
			Codec.BOOL.optionalFieldOf("all_but", false).forGetter(Filter::allBut)).apply(in, Filter::new));
	public static final Codec<Chore> CHORE = RecordCodecBuilder.<Chore>create(in -> in.group(
			named(Chore.Kind.values()).optionalFieldOf("kind").forGetter(chore -> Optional.ofNullable(chore.kind())),
			Codec.STRING.optionalFieldOf("world", "").forGetter(Chore::world),
			PLACE.listOf().optionalFieldOf("from", List.of()).forGetter(Chore::from),
			PLACE.listOf().optionalFieldOf("by", List.of()).forGetter(Chore::by),
			PLACE.optionalFieldOf("to").forGetter(chore -> Optional.ofNullable(chore.to())),
			FIELD.optionalFieldOf("field").forGetter(chore -> Optional.ofNullable(chore.field())),
			FILTER.optionalFieldOf("filter", Filter.ANYTHING).forGetter(Chore::filter),
			Codec.INT.optionalFieldOf("leave", 0).forGetter(Chore::leave),
			Codec.INT.optionalFieldOf("most", 0).forGetter(Chore::most),
			Codec.STRING.listOf(0, Chore.GRID).optionalFieldOf("recipe", List.of()).forGetter(Chore::recipe))
			.apply(in, (kind, world, from, by, to, field, filter, leave, most, recipe) -> new Chore(kind.orElse(null), world, from, by, to.orElse(null),
					field.orElse(null), filter, leave, most, recipe))).validate(ChoreCodec::check);

	private ChoreCodec() {
	}

	/** Commands can write anything on a slip. What makes no sense is refused here, so nobody else has to look. */
	private static DataResult<Chore> check(Chore chore) {
		boolean sound = chore.kind() == null || switch (chore.kind()) {
			case CARRY -> !chore.from().isEmpty();
			case TEND -> !chore.from().isEmpty() && !chore.by().isEmpty();
			case FARM -> chore.field() != null && !chore.field().isTooBig();
			case STOCK -> !chore.by().isEmpty();
			case LARDER -> true;
		};
		return sound ? DataResult.success(chore) : DataResult.error(() -> "A chore lacks a place: " + chore);
	}

	private static <E extends Enum<E>> Codec<E> named(E[] all) {
		return Codec.STRING.comapFlatMap(name -> Stream.of(all).filter(one -> key(one).equals(name)).findFirst().map(DataResult::success)
				.orElseGet(() -> DataResult.error(() -> "Unknown: " + name)), ChoreCodec::key);
	}

	private static String key(Enum<?> one) {
		return one.name().toLowerCase(Locale.ROOT);
	}
}
