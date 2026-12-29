package com.vailor.harvest.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.harvest.application.SoilPlot;
import com.vailor.harvest.application.TendSoil;
import com.vailor.harvest.domain.CropYield;
import com.vailor.harvest.domain.crop.CropKind;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;

/** Loot function that sets a crop's drop count from the soil under it. */
public final class SoilYieldFunction extends LootItemConditionalFunction {
	public enum Part implements StringRepresentable {
		PRODUCE("produce"), SEEDS("seeds");

		static final Codec<Part> CODEC = StringRepresentable.fromEnum(Part::values);
		private final String name;

		Part(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return name;
		}
	}

	private static final Codec<CropKind> CROP_CODEC = Codec.STRING.comapFlatMap(name -> Arrays.stream(CropKind.values())
			.filter(crop -> crop.name().toLowerCase(Locale.ROOT).equals(name)).findFirst()
			.map(DataResult::success).orElseGet(() -> DataResult.error(() -> "No such crop: " + name)),
			crop -> crop.name().toLowerCase(Locale.ROOT));

	public static final MapCodec<SoilYieldFunction> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
			.and(i.group(Part.CODEC.fieldOf("part").forGetter(f -> f.part),
					CROP_CODEC.optionalFieldOf("crop").forGetter(f -> f.crop)))
			.apply(i, SoilYieldFunction::new));

	private final Part part;
	/** Empty for wickroot, whose yield is the standard one. */
	private final Optional<CropKind> crop;

	private SoilYieldFunction(Optional<Holder<LootItemCondition>> condition, Part part, Optional<CropKind> crop) {
		super(condition);
		this.part = part;
		this.crop = crop;
	}

	@Override
	public MapCodec<SoilYieldFunction> codec() {
		return MAP_CODEC;
	}

	@Override
	protected ItemStack run(ItemStack stack, LootContext context) {
		Vec3 origin = context.getOptional(LootContextParams.ORIGIN);
		if (origin != null) {
			SoilPlot plot = SoilStorage.plot(context.getLevel(), BlockPos.containing(origin).below());
			CropYield cropYield = crop.map(kind -> TendSoil.expectedYield(plot, kind))
					.orElseGet(() -> TendSoil.expectedYield(plot));
			stack.setCount(part == Part.PRODUCE ? cropYield.produce() : cropYield.seeds());
		}
		return stack;
	}

	@Override
	protected void validateCustom(ValidationContext context) {
	}
}
