package com.vailor.kingdom.infrastructure.ui;

import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.work.Snag;
import com.vailor.kingdom.domain.work.Stock;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** What the town has, wants and is asked for, in words. */
final class Goods {
	/** @param kept how many the ruler wants to stay in store, or none */
	record Line(String item, int count, int kept) {
		boolean isShort() {
			return count < kept;
		}

		/** @param onPaper in the darker colours that can be read in a book */
		Component text(boolean onPaper) {
			Component name = new ItemStack(Named.item(item)).getHoverName();
			if (kept == 0) {
				return Texts.text("goods.line", count, name);
			}
			ChatFormatting colour = isShort() ? onPaper ? ChatFormatting.DARK_RED : ChatFormatting.GOLD
					: onPaper ? ChatFormatting.DARK_GREEN : ChatFormatting.GREEN;
			return Texts.text("goods.kept", count, kept, name).withStyle(colour);
		}
	}

	private Goods() {
	}

	/** What there is too little of first, then the rest of what the ruler wants kept, then by amount. */
	static List<Line> of(Town town, ServerLevel level) {
		Stock stock = town.stores(level).stock();
		var items = new TreeSet<>(stock.counts().keySet());
		items.addAll(stock.keeps().keySet());
		return items.stream().map(item -> new Line(item, stock.of(item), stock.kept(item)))
				.sorted(Comparator.comparing((Line line) -> !line.isShort()).thenComparing(line -> line.kept == 0)
						.thenComparing(Comparator.comparingInt(Line::count).reversed())).toList();
	}

	/** Who is missing what for their work. */
	static List<Component> asked(Town town) {
		return town.bodies().stream().filter(Goods::wantsSomething).map(body -> {
			Snag snag = body.snag();
			String post = body.subject().orElseThrow().job().post();
			return (Component) (snag.what().isEmpty() ? Texts.text("goods.stopped", Texts.post(post), Texts.because(snag.why()))
					: Texts.text("goods.asked", Texts.post(post), snag.what()));
		}).distinct().toList();
	}

	private static boolean wantsSomething(Settler body) {
		return body.snag() != null && body.snag().isARequest() && body.decision().activity() != Activity.WORK
				&& body.subject().filter(person -> person.job() != null).isPresent();
	}
}
