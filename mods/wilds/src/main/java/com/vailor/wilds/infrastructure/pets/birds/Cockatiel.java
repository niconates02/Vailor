package com.vailor.wilds.infrastructure.pets.birds;

import com.vailor.wilds.domain.pets.Tune;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.PetHome;
import com.vailor.wilds.infrastructure.pets.Sentinel;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;

/** Whistles back what it hears from a note block. Its crest shows its mood: up when it sings and when a monster is near. */
public final class Cockatiel extends CageBird {
	private static final Voice VOICE = Voice.of("cockatiel");
	private static final SoundEvent WHISTLE = AnimalType.sound("entity.cockatiel.whistle");
	private static final EntityDataAccessor<Boolean> ALERT = SynchedEntityData.defineId(Cockatiel.class, EntityDataSerializers.BOOLEAN);
	private static final int HEARS_WITHIN = 12;
	private static final int ALERT_FOR = 100;
	private static final int PROUD_FOR = 25;
	private static final float CREST_MOVES = 0.2F;
	/** Pressed to the neck: a cage has no room for it. */
	private static final float CREST_UNDER_A_ROOF = -0.7F;

	private final Tune tune = new Tune();
	private final Sentinel sentinel = new Sentinel();
	private final DynamicGameEventListener<Ears> ears = new DynamicGameEventListener<>(new Ears());
	private int alertUntil;
	private int notesWhistled;
	private float crest;
	private float crestBefore;

	public Cockatiel(EntityType<? extends Cockatiel> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build();
	}

	@Override
	Voice voice() {
		return VOICE;
	}

	/** Gray, and now and then a yellow one. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(4) == 0 ? 1 : 0;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isResting()) {
			tune.forget();
		}
		tune.whistle(level.getGameTime()).ifPresent(note -> {
			say(this, WHISTLE, 0.8F, NoteBlock.getPitchFromNote(note));
			level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.2, getZ(), 0, note / 24.0, 0, 0, 1);
			notesWhistled++;
			raiseCrest(PROUD_FOR);
		});
		sentinel.watch(this, (kind, voice) -> {
			raiseCrest(ALERT_FOR);
			if (isTame()) {
				playSound(VOICE.chirp(), 0.8F, 1.35F);
			}
		});
		entityData.set(ALERT, tickCount < alertUntil);
	}

	private void raiseCrest(int ticks) {
		alertUntil = Math.max(alertUntil, tickCount + ticks);
	}

	/** Known on both sides. */
	public boolean isAlert() {
		return entityData.get(ALERT);
	}

	/** Notes it has whistled so far. Server only. */
	public int notesWhistled() {
		return notesWhistled;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			crestBefore = crest;
			boolean lowRoof = getInBlockState().getBlock() instanceof PetHome;
			crest = Mth.approach(crest, lowRoof ? CREST_UNDER_A_ROOF : isAlert() ? 1 : 0.5F * cheer(1), CREST_MOVES);
		}
	}

	/** 0 at rest, 1 upright, less than 0 pressed down. Client only. */
	public float crest(float partialTick) {
		return Mth.lerp(partialTick, crestBefore, crest);
	}

	static void chatFromShoulder(ServerPlayer owner) {
		if (isTimeToChatter(owner.getRandom())) {
			say(owner, VOICE.chirp(), 0.4F, 0.95F + owner.getRandom().nextFloat() * 0.15F);
		}
	}

	@Override
	public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
		if (level() instanceof ServerLevel level) {
			action.accept(ears, level);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(ALERT, false);
	}

	private final class Ears implements GameEventListener {
		private final PositionSource source = new EntityPositionSource(Cockatiel.this, 0.5F);

		@Override
		public PositionSource getListenerSource() {
			return source;
		}

		@Override
		public int getListenerRadius() {
			return HEARS_WITHIN;
		}

		@Override
		public boolean handleGameEvent(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 from) {
			if (!event.is(GameEvent.NOTE_BLOCK_PLAY.key()) || !isTame() || isResting()) {
				return false;
			}
			BlockState block = level.getBlockState(BlockPos.containing(from));
			if (block.hasProperty(NoteBlock.NOTE)) {
				tune.hear(block.getValue(NoteBlock.NOTE), level.getGameTime());
			}
			return true;
		}
	}
}
