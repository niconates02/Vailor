package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The chests of barracks, guard posts and towers. What is in them is for whoever serves there, and for nothing else. */
final class Armoury {
	private Armoury() {
	}

	private static boolean isArmed(Building building) {
		BuildingKind kind = KingdomData.current().kinds().get(building.kind());
		return kind != null && kind.posts().stream().anyMatch(Post::fights);
	}

	/** The chests of one such place, or, without one, of all of them, the nearest first. */
	static List<BlockPos> chests(Town town, @Nullable Building only, BlockPos from) {
		return town.realm().buildings().stream().filter(building -> only == null ? isArmed(building) : building == only)
				.flatMap(building -> building.survey().storage().stream()).map(Spots::pos)
				.sorted(Comparator.comparingDouble(pos -> pos.distSqr(from))).toList();
	}

	static List<ItemStack> in(ServerLevel level, Town town, BlockPos chest) {
		Container container = Larder.open(level, town.realm(), chest);
		return container == null ? List.of() : IntStream.range(0, container.getContainerSize()).mapToObj(container::getItem)
				.filter(stack -> !stack.isEmpty()).toList();
	}

	/** The nearest chest that holds something like this. */
	static Optional<BlockPos> holding(ServerLevel level, Town town, BlockPos from, Predicate<ItemStack> wanted) {
		return chests(town, null, from).stream().filter(chest -> in(level, town, chest).stream().anyMatch(wanted)).findFirst();
	}
}
