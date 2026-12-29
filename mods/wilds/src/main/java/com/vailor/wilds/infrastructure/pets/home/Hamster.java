package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Baggage;
import com.vailor.wilds.infrastructure.pets.PetGoods;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Stuffs its cheeks with seeds that lie about and hides them in a store of its own. Nothing of that is
 * ever eaten: its owner gets it all by crouching and holding out an empty hand. At night it runs in its wheel.
 */
public final class Hamster extends Cavy {
	public static final int COATS = 3;
	/** The most its cheeks hold. */
	public static final int CHEEKFUL = 32;
	private static final EntityDataAccessor<Boolean> STUFFED =
			SynchedEntityData.defineId(Hamster.class, EntityDataSerializers.BOOLEAN);
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).livingWithin(16).wonBy(new Trust.Rules(3, 3));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("hamster_food");
	private static final TagKey<Item> STUFFS = AnimalType.itemTag("hamsters_stuff");
	private static final Voice VOICE = Voice.of("hamster", "squeak", 500);

	private static final SoundEvent HIDE = AnimalType.sound("entity.hamster.hide");
	/** So that it does not pick up at once what its owner has just asked for. */
	private static final int LEAVES_IT_FOR = 600;

	private final Baggage store = new Baggage(this, 1, 0, () -> false);
	private ItemStack cheeks = ItemStack.EMPTY;
	private int notBefore;

	public Hamster(EntityType<? extends Hamster> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	Voice voice() {
		return VOICE;
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(COATS);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(5, new StuffCheeks(this));
		goalSelector.addGoal(6, new RunInWheel(this));
	}

	/** Running in a wheel, not begging. Known on both sides. */
	public boolean isInWheel() {
		return isPosing() && level().getBlockState(blockPosition()).is(PetGoods.HAMSTER_WHEEL);
	}

	// ---- Cheeks and store ----

	/** Known on both sides. */
	public boolean isStuffed() {
		return entityData.get(STUFFED);
	}

	/** Server only. */
	public ItemStack cheeks() {
		return cheeks;
	}

	/** Server only: everything of one kind it has hidden. */
	public int stored(Item item) {
		return store.items().countItem(item);
	}

	private void setCheeks(ItemStack stack) {
		cheeks = stack;
		entityData.set(STUFFED, !stack.isEmpty());
	}

	/** How many of these it would still take. */
	int roomFor(ItemStack stack) {
		if (tickCount < notBefore || !stack.is(STUFFS) || !cheeks.isEmpty() && !ItemStack.isSameItemSameComponents(cheeks, stack)
				|| !store.items().canAddItem(stack)) {
			return 0;
		}
		return Math.min(CHEEKFUL, stack.getMaxStackSize()) - cheeks.getCount();
	}

	void stuff(ItemStack some) {
		setCheeks(cheeks.isEmpty() ? some : cheeks.copyWithCount(cheeks.getCount() + some.getCount()));
		playSound(SoundEvents.ITEM_PICKUP, 0.2F, 1.8F);
	}

	void hideCheeks(ServerLevel level) {
		ItemStack left = store.items().addItem(cheeks);
		setCheeks(ItemStack.EMPTY);
		if (!left.isEmpty()) {
			spawnAtLocation(level, left);
		}
		playSound(HIDE, 0.4F, 1);
	}

	private void giveUpStore(ServerLevel level) {
		if (!cheeks.isEmpty()) {
			spawnAtLocation(level, cheeks);
			setCheeks(ItemStack.EMPTY);
		}
		store.spill(level);
	}

	@Override
	protected void patted(ServerPlayer owner) {
		super.patted(owner);
		notBefore = tickCount + LEAVES_IT_FOR;
		giveUpStore(owner.level());
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		giveUpStore(level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(STUFFED, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("Cheeks", ItemStack.OPTIONAL_CODEC, cheeks);
		store.save(output, "Store");
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setCheeks(input.read("Cheeks", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
		store.load(input, "Store");
	}
}
