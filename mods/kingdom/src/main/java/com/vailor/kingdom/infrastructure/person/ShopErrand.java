package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Price;
import com.vailor.kingdom.domain.work.Stock;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.ui.Texts;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.jspecify.annotations.Nullable;

/**
 * Sells what the town has too much of and buys what it is short of. Wares are in the shopkeeper's own
 * hands while they are on offer, so nothing can be sold twice or used up meanwhile.
 */
final class ShopErrand extends LabourErrand {
	/** This much of anything is not surplus. */
	private static final int NOT_FOR_SALE = 16;
	private static final int WARES = 6;
	private static final int PER_WARE = 64;
	private static final int EMERALDS_LAID_OUT = 32;
	private static final int OPEN_FOR = 4000;
	private static final double TRADERS_WITHIN = 20;
	private static final int BUNDLES_FOR_TRADER = 4;
	private static final String EMERALD = "minecraft:emerald";

	/** Traders this shopkeeper has already done business with. */
	private final Set<UUID> served = new HashSet<>();
	private @Nullable Counter counter;
	private boolean laidOut;
	private int fetched;
	/** Since the wares were last brought. */
	private int openFor;
	private boolean isAwaited;

	ShopErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	/** Someone at the counter is worth going back for with whatever there is to sell. */
	@Override
	Status tick() {
		if (who.tickCount % 20 == 0) {
			isAwaited = place != null && place.survey().bounds() != null && ShopFront.customer(level(), place).isPresent();
			if (isAwaited && !laidOut && hasWares() && !ShopFront.counter(place).contains(who.position())) {
				laidOut = true;
				giveUpTask();
			}
		}
		return super.tick();
	}

	boolean hasWares() {
		return !offers().isEmpty();
	}

	/** A chat can wait while there is a customer. */
	@Override
	boolean isAbsorbed() {
		return super.isAbsorbed() || isAwaited || counter != null && counter.customer != null;
	}

	static Optional<Price> priceOf(String item) {
		var stack = new ItemStack(Named.item(item));
		return KingdomData.current().prices().stream().filter(price -> Named.is(stack, price.item())).findFirst();
	}

	/** What the town can part with, by worth. */
	static List<String> surplus(Stock stock) {
		return stock.counts().keySet().stream().filter(item -> !item.equals(EMERALD) && forSale(stock, item) >= priceOf(item).map(Price::count).orElse(Integer.MAX_VALUE))
				.sorted(Comparator.comparingInt((String item) -> forSale(stock, item)).reversed()).toList();
	}

	private static int forSale(Stock stock, String item) {
		return Math.min(stock.spare(item), stock.of(item) - NOT_FOR_SALE);
	}

	@Override
	@Nullable Task next() {
		if (!laidOut) {
			Task fetch = layOut();
			if (fetch != null) {
				return fetch;
			}
			laidOut = true;
		}
		WanderingTrader trader = passingTrader();
		if (trader != null) {
			return new Task(trader.blockPosition(), 2.5, 80, new ItemStack(Items.EMERALD), true, () -> dealWith(trader));
		}
		boolean serving = counter != null && counter.customer != null;
		if (!serving && !isAwaited && openFor >= OPEN_FOR) {
			openFor = 0;
			laidOut = false;
			fetched = 0;
			if (!who.carried().isEmpty()) {
				return deliver();
			}
		}
		if (who.carried().isEmpty() && buying(stores().stock()).isEmpty()) {
			Task haul = haulOwn();
			return haul == null ? snag(Reason.NOTHING_READY) : haul;
		}
		// The top of a barrel looks like a place to stand, until they have tried to get there.
		Optional<BlockPos> spot = Stream.generate(() -> spotIn(place)).limit(10).flatMap(Optional::stream).filter(pos -> !avoid.contains(pos)).findFirst();
		if (spot.isEmpty()) {
			return snag(Reason.CANNOT_REACH);
		}
		openFor += 200;
		return new Task(serving || openFor > 200 && who.random().nextInt(4) > 0 ? who.blockPosition() : spot.get(), 1, 200, ItemStack.EMPTY, false, () -> { });
	}

	/** Brings the wares and some emeralds from the store, one kind at a time. */
	private @Nullable Task layOut() {
		if (fetched > WARES) {
			return null;
		}
		Stock stock = stores().stock();
		int coins = Math.min(EMERALDS_LAID_OUT, stock.spare(EMERALD));
		if (fetched++ == 0 && coins > 0 && !buying(stock).isEmpty()) {
			return fetch(EMERALD, coins);
		}
		String ware = surplus(stock).stream().filter(item -> who.carries(item) == 0).findFirst().orElse(null);
		return ware == null ? null : fetchWares(ware);
	}

	/** Goes where the first of them lies, and brings whatever else there is in the same chest. */
	private @Nullable Task fetchWares(String first) {
		return stores().nearest(stack -> isPlain(stack, first), who.blockPosition(), this::isReachable)
				.map(chest -> new Task(chest.pos(), 1.9, 20, null, true, () -> {
					Stock stock = stores().stock();
					for (String ware : surplus(stock)) {
						if (who.carried().size() > WARES) {
							return;
						}
						if (who.carries(ware) == 0) {
							gather(chest.pos(), stack -> isPlain(stack, ware), Math.min(PER_WARE, forSale(stock, ware)));
						}
					}
				})).orElse(null);
	}

	private @Nullable Task fetch(String item, int amount) {
		return stores().nearest(stack -> isPlain(stack, item), who.blockPosition(), this::isReachable)
				.map(chest -> new Task(chest.pos(), 1.9, 15, null, true, () -> gather(chest.pos(), stack -> isPlain(stack, item), amount))).orElse(null);
	}

	private static boolean isPlain(ItemStack stack, String item) {
		return Named.isPlain(stack) && Named.id(stack.getItem()).equals(item);
	}

	/** What the ruler wants kept and there is too little of. */
	private List<String> buying(Stock stock) {
		return stock.keeps().keySet().stream().filter(item -> stock.lacking(item) > who.carries(item) && !item.equals(EMERALD) && priceOf(item).isPresent()).sorted().toList();
	}

	// ---- Passing traders

	private @Nullable WanderingTrader passingTrader() {
		return who.carried().stream().noneMatch(stack -> priceOf(Named.id(stack.getItem())).isPresent()) ? null
				: level().getEntitiesOfClass(WanderingTrader.class, who.getBoundingBox().inflate(TRADERS_WITHIN), trader -> trader.isAlive()
						&& !served.contains(trader.getUUID()) && !avoid.contains(trader.blockPosition())).stream().findFirst().orElse(null);
	}

	private void dealWith(WanderingTrader trader) {
		if (!trader.isAlive() || trader.distanceTo(who) > 5) {
			return;
		}
		served.add(trader.getUUID());
		for (ItemStack ware : List.copyOf(who.carried())) {
			Optional<Price> price = Named.isPlain(ware) ? priceOf(Named.id(ware.getItem())) : Optional.empty();
			int bundles = price.map(known -> Math.min(BUNDLES_FOR_TRADER, ware.getCount() / known.count())).orElse(0);
			if (bundles > 0) {
				used(ware, bundles * price.get().count());
				made(new ItemStack(Items.EMERALD, bundles * price.get().emeralds()));
				who.playSound(SoundEvents.WANDERING_TRADER_YES, 0.8F, 1);
				return;
			}
		}
	}

	// ---- Customers

	/** @return false if there is nothing to trade, or someone else is being served */
	boolean serve(ServerPlayer player) {
		if (!isUnderWay() || counter != null && counter.customer != null) {
			return false;
		}
		var offers = offers();
		if (offers.isEmpty()) {
			return false;
		}
		counter = new Counter(player, offers);
		counter.open(player);
		return true;
	}

	private MerchantOffers offers() {
		var offers = new MerchantOffers();
		var seen = new HashSet<String>();
		for (ItemStack ware : who.carried()) {
			String item = Named.id(ware.getItem());
			if (Named.isPlain(ware) && !item.equals(EMERALD) && seen.add(item)) {
				priceOf(item).ifPresent(price -> {
					int bundles = who.carries(item) / price.count();
					if (bundles > 0) {
						offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, price.emeralds()), new ItemStack(ware.getItem(), price.count()), bundles, 0, 0));
					}
				});
			}
		}
		Stock stock = stores().stock();
		for (String item : buying(stock)) {
			Price price = priceOf(item).orElseThrow();
			int bundles = Math.min(who.carries(EMERALD) / price.emeralds(), (stock.lacking(item) + price.bought() - 1) / price.bought());
			if (bundles > 0) {
				offers.add(new MerchantOffer(new ItemCost(Named.item(item), price.bought()), new ItemStack(Items.EMERALD, price.emeralds()), bundles, 0, 0));
			}
		}
		return offers;
	}

	@Override
	void stop() {
		if (counter != null && counter.customer != null) {
			counter.customer.closeContainer();
		}
		super.stop();
	}

	/** One customer at the counter. */
	private final class Counter implements Merchant {
		private @Nullable ServerPlayer customer;
		/** The game plays the sound of a quick trade at the merchant, and takes any merchant for a creature. This one makes its own sound. */
		private boolean soundsByItself;
		private MerchantOffers offers;

		Counter(ServerPlayer customer, MerchantOffers offers) {
			this.customer = customer;
			this.offers = offers;
		}

		void open(ServerPlayer player) {
			player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new CounterMenu(id, inventory, this), Texts.kind("shop")))
					.ifPresent(id -> player.sendMerchantOffers(id, offers, 1, 0, false, false));
		}

		/** Whether everything on offer is really there. */
		private boolean canKeepItsWord() {
			return offers.stream().allMatch(offer -> offer.isOutOfStock() || has(offer.getResult()));
		}

		private boolean has(ItemStack ware) {
			return who.carries(Named.id(ware.getItem())) >= ware.getCount();
		}

		/** The wares went some other way while the screen was open. Whatever was laid down as payment goes back. */
		private void breakOff() {
			offers.forEach(MerchantOffer::setToOutOfStock);
			KingdomMod.LOGGER.warn("Wares were gone from the shop at {} during a trade, which was called off", who.blockPosition().toShortString());
			if (customer != null) {
				customer.closeContainer();
			}
		}

		@Override
		public void setTradingPlayer(@Nullable Player player) {
			customer = (ServerPlayer) player;
		}

		@Override
		public @Nullable Player getTradingPlayer() {
			return customer;
		}

		@Override
		public MerchantOffers getOffers() {
			return offers;
		}

		@Override
		public void overrideOffers(MerchantOffers other) {
			offers = other;
		}

		/** The game has handed over the goods and taken the price. This is the shopkeeper's side of it. */
		@Override
		public void notifyTrade(MerchantOffer offer) {
			offer.increaseUses();
			ItemStack sold = offer.getResult();
			if (!useCarried(Named.id(sold.getItem()), sold.getCount())) {
				// Every click is checked beforehand, so this is not expected.
				KingdomMod.LOGGER.warn("The shop at {} sold {} without having it", who.blockPosition().toShortString(), sold);
			}
			ItemStack paid = offer.getCostA().copy();
			made(paid);
			// The rest of what is on offer depends on what is left.
			offers.stream().filter(other -> !has(other.getResult())).forEach(MerchantOffer::setToOutOfStock);
			who.playSound(getNotifyTradeSound(), 0.8F, who.getVoicePitch());
			subject.bonds().met(customer.getUUID(), 0.02, KingdomData.current().temperOf(subject.personality()));
		}

		@Override
		public void notifyTradeUpdated(ItemStack stack) {
		}

		@Override
		public int getVillagerXp() {
			return 0;
		}

		@Override
		public void overrideXp(int xp) {
		}

		@Override
		public boolean showProgressBar() {
			return false;
		}

		@Override
		public SoundEvent getNotifyTradeSound() {
			return SoundEvents.VILLAGER_YES;
		}

		@Override
		public boolean isClientSide() {
			return soundsByItself;
		}

		@Override
		public boolean stillValid(Player player) {
			return player == customer && who.isAlive() && !who.isDown() && counter == this && player.distanceTo(who) < 8;
		}
	}

	private static final class CounterMenu extends MerchantMenu {
		private final Counter counter;

		CounterMenu(int id, Inventory inventory, Counter counter) {
			super(id, inventory, counter);
			this.counter = counter;
		}

		@Override
		public void clicked(int slot, int button, ContainerInput input, Player player) {
			if (counter.canKeepItsWord()) {
				super.clicked(slot, button, input, player);
			} else {
				counter.breakOff();
			}
		}

		@Override
		public ItemStack quickMoveStack(Player player, int slot) {
			counter.soundsByItself = true;
			try {
				return super.quickMoveStack(player, slot);
			} finally {
				counter.soundsByItself = false;
			}
		}
	}
}
