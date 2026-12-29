package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.ArmPlan;
import com.vailor.machina.domain.drive.ArmPlan.Cell;
import com.vailor.machina.domain.drive.ArmPlan.Stuff;
import com.vailor.machina.domain.drive.Creak;
import com.vailor.machina.domain.drive.Drive;
import com.vailor.machina.domain.drive.SailPlan;
import com.vailor.machina.domain.drive.Wind;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Looks once a second at its arms, the room around them, the sky and the weather. Its arms are either sails, which it
 * finds by itself, or what a player built and told it to turn.
 */
public final class MillHubBlockEntity extends SourceBlockEntity {
	private static final int UNLOADED = -1;
	private static final String BUILT = "built_arms";
	/** How close somebody has to be to be told that a mill stopped. */
	private static final int HEARD_FROM = 48;
	private static final int TICKS_TO_SINK = 400;
	private static final ParticleOptions HELD = new DustParticleOptions(0xFFE08A, 1.2F);
	private static final ParticleOptions FAULT = new DustParticleOptions(0xE02818, 2.5F);
	/** How long a block at fault stays outlined, and how often its outline is drawn again meanwhile. */
	private static final int TICKS_TO_POINT = 80;
	private static final int TICKS_BETWEEN_OUTLINES = 8;
	private static final SailPlan BARE = SailPlan.of(0, 0, 0, 0);

	/** The sails being turned, without any while the mill does not run. */
	private SailPlan rigged = BARE;
	/** The self-built arms being turned, if any. Then there are no sails. */
	private @Nullable BuiltArms built;
	/** Told by a command to turn what is built here, as soon as it can. */
	private boolean starting;
	private int wind;
	private Component problem = Component.translatable("mill.vailor_machina.no_sails", SailPlan.SHORTEST, SailPlan.LONGEST);
	/** Why the self-built arms last came to rest. */
	private @Nullable Component stopped;
	/** Worked out once for the arms being turned: the places they pass through and the one in front that needs sky. */
	private @Nullable BuiltArms sweptBy;
	private List<BlockPos> swept = List.of();
	private BlockPos front = BlockPos.ZERO;
	/** The block at fault that is being pointed out, to one player or to everybody near, and for how much longer. */
	private BlockPos fault = BlockPos.ZERO;
	private @Nullable UUID faultFor;
	private int pointing;

	public MillHubBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.MILL_HUB_ENTITY, pos, state);
	}

	/** What the client draws turning. */
	public SailPlan rigged() {
		return rigged;
	}

	/** The self-built arms that the client draws turning. */
	public @Nullable BuiltArms built() {
		return built;
	}

	/** Whether a block that is away from its place is on one of these arms. */
	boolean turns(BlockPos place, BlockState block) {
		return built != null && block.equals(built.blocks().get(place.subtract(getBlockPos())));
	}

	@Override
	protected void serverTick(ServerLevel level) {
		if (pointing > 0 && pointing-- % TICKS_BETWEEN_OUTLINES == 0) {
			outline(level);
		}
		if (!timeToLook(level)) {
			return;
		}
		if (built == null && !rigged.sound() && starting) {
			start(level, null);
		}
		if (built != null) {
			check(level, built);
		} else {
			look(level);
		}
	}

	/** An empty hand on the hub. Returns what to tell the player. */
	public Component used(ServerLevel level, Player player) {
		if (built != null) {
			letGo(level, null);
			MillArms.settleNow(level);
			return Component.translatable("mill.vailor_machina.at_rest");
		}
		look(level);
		return rigged.sound() ? report() : start(level, player);
	}

	/** Takes hold of what is built onto the hub and turns it, or says why not. */
	private Component start(ServerLevel level, @Nullable Player player) {
		// Blocks that wait to go back may be the very ones to take.
		MillArms.settleNow(level);
		stopped = null;
		ArmPlan plan = ArmPlan.gather(cell -> stuff(level, at(cell)));
		if (!plan.sound()) {
			pointOut(at(plan.place()), player);
			String where = at(plan.place()).toShortString();
			return Component.translatable("mill.vailor_machina.arms." + plan.problem().name().toLowerCase(Locale.ROOT), switch (plan.problem()) {
				case UNEVEN -> new Object[] {plan.heavier(), plan.lighter(), ArmPlan.slack(plan.heavier()), where};
				case JOINED -> new Object[] {where, ArmPlan.LONGEST, ArmPlan.DEEPEST};
				case TOO_MANY -> new Object[] {ArmPlan.MOST, where};
				default -> new Object[] {where};
			});
		}
		Map<BlockPos, BlockState> blocks = new HashMap<>();
		plan.cells().forEach(cell -> blocks.put(at(cell).subtract(getBlockPos()), level.getBlockState(at(cell))));
		BuiltArms arms = new BuiltArms(blocks, plan.reach(), plan.strength());
		Trouble trouble = trouble(level, arms);
		if (trouble == null && player != null) {
			trouble = blocks.keySet().stream().map(getBlockPos()::offset).filter(pos -> !mayTake(level, player, pos)).findFirst()
					.map(pos -> new Trouble(pos, "mill.vailor_machina.arms.not_yours")).orElse(null);
		}
		if (trouble == null) {
			trouble = take(level, arms);
		}
		if (trouble != null) {
			pointOut(trouble.place, player);
			return trouble.words();
		}
		starting = false;
		pointing = 0;
		run(level, arms);
		easeDown(level, arms);
		showArms(level, arms, player);
		return Component.translatable("mill.vailor_machina.arms.turning", blocks.size(), arms.strength());
	}

	private Stuff stuff(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return Stuff.UNSEEN;
		}
		BlockState state = level.getBlockState(pos);
		// Whatever a data pack says, a block that holds things stays where it is, and so do another mill's sails.
		if (!state.is(MachinaContent.MILL_PARTS) || state.hasBlockEntity()
				|| state.getBlock() instanceof SailBlock && state.getValue(SailBlock.RIGGED)) {
			return Stuff.OTHER;
		}
		return !state.getFluidState().isEmpty() ? Stuff.WET : state.is(MachinaContent.MILL_CLOTH) ? Stuff.CLOTH : Stuff.FRAME;
	}

	private static boolean mayTake(ServerLevel level, Player player, BlockPos pos) {
		return player.mayBuild() && level.mayInteract(player, pos)
				&& PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, level.getBlockState(pos), null);
	}

	/** Something that keeps the arms from turning, and where it is. */
	private record Trouble(BlockPos place, String key) {
		private Component words() {
			return Component.translatable(key, place.toShortString());
		}
	}

	/** Puts a stand-in for every block. Nobody around is told, so nothing falls off; if something would, all go back at once. */
	private @Nullable Trouble take(ServerLevel level, BuiltArms arms) {
		Set<BlockPos> beside = new HashSet<>();
		for (BlockPos offset : arms.blocks().keySet()) {
			for (Direction side : Direction.values()) {
				BlockPos next = offset.relative(side);
				BlockPos pos = getBlockPos().offset(next);
				if (arms.blocks().containsKey(next) || !level.isLoaded(pos)) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (side == Direction.UP && state.getBlock() instanceof Fallable) {
					return new Trouble(pos, "mill.vailor_machina.arms.hanging");
				}
				if (!state.isAir() && state.canSurvive(level, pos)) {
					beside.add(pos);
				}
			}
		}
		arms.blocks().forEach((offset, state) -> {
			BlockPos pos = getBlockPos().offset(offset);
			level.setBlock(pos, MachinaContent.MILL_ARM.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			((MillArmBlockEntity) level.getBlockEntity(pos)).carry(state, getBlockPos());
		});
		for (BlockPos pos : beside) {
			if (!level.getBlockState(pos).canSurvive(level, pos)) {
				MillArms.settleNow(level);
				return new Trouble(pos, "mill.vailor_machina.arms.hanging");
			}
		}
		return null;
	}

	/** Once a second while self-built arms turn. */
	private void check(ServerLevel level, BuiltArms arms) {
		for (Map.Entry<BlockPos, BlockState> block : arms.blocks().entrySet()) {
			BlockPos pos = getBlockPos().offset(block.getKey());
			if (!level.isLoaded(pos)) {
				return;
			}
			if (!(level.getBlockEntity(pos) instanceof MillArmBlockEntity arm) || !arm.hub().equals(getBlockPos()) || !arm.carried().equals(block.getValue())) {
				letGo(level, new Trouble(pos, "mill.vailor_machina.arms.broken"));
				return;
			}
		}
		Trouble trouble = trouble(level, arms);
		if (trouble != null) {
			letGo(level, trouble);
		} else {
			run(level, arms);
		}
	}

	/** Looks at the room the arms need and at the sky in front of them. What is out of sight is taken to be in order. */
	private @Nullable Trouble trouble(ServerLevel level, BuiltArms arms) {
		if (!arms.equals(sweptBy)) {
			sweptBy = arms;
			Set<Cell> cells = arms.blocks().keySet().stream().map(this::cellOf).collect(Collectors.toSet());
			swept = ArmPlan.swept(cells).stream().map(cell -> at(cell).subtract(getBlockPos())).toList();
			front = BlockPos.ZERO.relative(facing(), 1 + cells.stream().mapToInt(Cell::out).max().orElse(0));
		}
		for (BlockPos offset : swept) {
			BlockPos pos = getBlockPos().offset(offset);
			if (level.isLoaded(pos) && isInTheWay(level, pos)) {
				return new Trouble(pos, "drive.vailor_machina.blocked");
			}
		}
		BlockPos open = getBlockPos().offset(front);
		return level.isLoaded(open) && !level.canSeeSky(open) ? new Trouble(open, "mill.vailor_machina.no_sky") : null;
	}

	private static boolean isInTheWay(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.isAir() && (state.getBlock() instanceof SailBlock || state.is(MachinaContent.MILL_ARM) || !state.getFluidState().isEmpty()
				|| !state.getCollisionShape(level, pos).isEmpty());
	}

	private void run(ServerLevel level, BuiltArms arms) {
		int blows = Wind.speed(getBlockPos().getY() - level.getSeaLevel(), level.isRaining(), level.isThundering());
		if (arms != built || blows != wind) {
			boolean fresh = arms != built;
			built = arms;
			wind = blows;
			setChanged();
			if (fresh) {
				turning().tellClients();
			}
			Drives.changed(this);
		} else if (turning().speed() != 0) {
			Milestones.WINDMILL.reach(level, getBlockPos());
			Milestones.OWN_WINDMILL.reach(level, getBlockPos());
		}
	}

	/** Forgets the arms, and so every block of them goes back to its place at the end of this tick. */
	private void letGo(ServerLevel level, @Nullable Trouble why) {
		built = null;
		stopped = why == null ? null : Component.translatable("mill.vailor_machina.stopped", why.words());
		setChanged();
		turning().tellClients();
		Drives.changed(this);
		MillArms.settleSoon(level);
		if (why != null) {
			pointOut(why.place, null);
			for (ServerPlayer player : level.players()) {
				if (player.blockPosition().closerThan(getBlockPos(), HEARD_FROM)) {
					player.sendOverlayMessage(stopped);
				}
			}
		}
	}

	/** Whoever stands on an arm that starts to turn sinks to the ground unhurt. */
	private void easeDown(ServerLevel level, BuiltArms arms) {
		for (BlockPos offset : arms.blocks().keySet()) {
			AABB above = new AABB(getBlockPos().offset(offset)).expandTowards(0, 0.6, 0);
			for (LivingEntity rider : level.getEntitiesOfClass(LivingEntity.class, above)) {
				rider.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, TICKS_TO_SINK, 0, true, false));
			}
		}
	}

	/** Shows for a moment what the hub took hold of, by a spark on every corner. */
	private void showArms(ServerLevel level, BuiltArms arms, @Nullable Player only) {
		Set<BlockPos> corners = new HashSet<>();
		for (BlockPos offset : arms.blocks().keySet()) {
			BlockPos.betweenClosed(offset, offset.offset(1, 1, 1)).forEach(corner -> corners.add(corner.immutable()));
		}
		corners.forEach(corner -> spark(level, HELD, Vec3.atLowerCornerOf(getBlockPos().offset(corner)), only == null ? null : only.getUUID()));
	}

	private void pointOut(BlockPos pos, @Nullable Player only) {
		fault = pos;
		faultFor = only == null ? null : only.getUUID();
		pointing = TICKS_TO_POINT;
	}

	/** Draws the edges of the block at fault in red, close enough together to look like lines from afar. */
	private void outline(ServerLevel level) {
		for (Direction.Axis along : Direction.Axis.values()) {
			for (int edge = 0; edge < 4; edge++) {
				double one = edge & 1;
				double other = edge >> 1;
				for (double far = 0; far <= 1; far += 0.125) {
					Vec3 spot = switch (along) {
						case X -> new Vec3(far, one, other);
						case Y -> new Vec3(one, far, other);
						case Z -> new Vec3(one, other, far);
					};
					spark(level, FAULT, Vec3.atLowerCornerOf(fault).add(spot), faultFor);
				}
			}
		}
	}

	private static void spark(ServerLevel level, ParticleOptions look, Vec3 at, @Nullable UUID only) {
		for (ServerPlayer player : level.players()) {
			if (only == null ? player.position().closerThan(at, HEARD_FROM) : player.getUUID().equals(only)) {
				level.sendParticles(player, look, true, false, at.x, at.y, at.z, 1, 0, 0, 0, 0);
			}
		}
	}

	private BlockPos at(Cell cell) {
		return getBlockPos().relative(facing().getCounterClockWise(), cell.right()).above(cell.up()).relative(facing(), cell.out());
	}

	private Cell cellOf(BlockPos offset) {
		Direction right = facing().getCounterClockWise();
		return new Cell(offset.getX() * right.getStepX() + offset.getZ() * right.getStepZ(), offset.getY(),
				offset.getX() * facing().getStepX() + offset.getZ() * facing().getStepZ());
	}

	/** A command may turn the hub another way round, and then its arms do not fit it any more. */
	@Override
	public void setBlockState(BlockState state) {
		boolean turned = state.getValue(MillHubBlock.FACING) != facing();
		super.setBlockState(state);
		if (turned) {
			sweptBy = null;
		}
		if (turned && built != null && level instanceof ServerLevel server) {
			letGo(server, null);
		}
	}

	private void look(ServerLevel level) {
		int up = arm(level, Direction.UP);
		int down = arm(level, Direction.DOWN);
		int left = arm(level, facing().getCounterClockWise());
		int right = arm(level, facing().getClockWise());
		if (up == UNLOADED || down == UNLOADED || left == UNLOADED || right == UNLOADED) {
			return;
		}
		SailPlan plan = SailPlan.of(up, down, left, right);
		if (!plan.sound()) {
			stop(level, Component.translatable("mill.vailor_machina." + switch (plan.problem()) {
				case NONE, NO_SAILS -> "no_sails";
				case UNEVEN -> "uneven";
				case TOO_SHORT -> "too_short";
				case TOO_LONG -> "too_long";
			}, SailPlan.SHORTEST, SailPlan.LONGEST));
			return;
		}
		for (int across = -plan.length(); across <= plan.length(); across++) {
			for (int above = -plan.length(); above <= plan.length(); above++) {
				if (!plan.sweeps(across, above) || plan.holdsSail(across, above) || (across == 0 && above == 0)) {
					continue;
				}
				BlockPos swept = cell(across, above);
				if (!level.isLoaded(swept)) {
					return;
				}
				if (isInTheWay(level, swept)) {
					stop(level, Component.translatable("drive.vailor_machina.blocked", swept.toShortString()));
					return;
				}
			}
		}
		BlockPos front = getBlockPos().relative(facing());
		if (!level.isLoaded(front)) {
			return;
		}
		if (!level.canSeeSky(front)) {
			stop(level, Component.translatable("mill.vailor_machina.no_sky"));
			return;
		}
		run(level, plan, Wind.speed(getBlockPos().getY() - level.getSeaLevel(), level.isRaining(), level.isThundering()));
	}

	/** Sails in a row from the hub outwards. */
	private int arm(ServerLevel level, Direction out) {
		for (int length = 0; length <= SailPlan.LONGEST; length++) {
			BlockPos next = getBlockPos().relative(out, length + 1);
			if (!level.isLoaded(next)) {
				return UNLOADED;
			}
			if (!isArm(level.getBlockState(next), facing().getAxis(), out)) {
				return length;
			}
		}
		return SailPlan.LONGEST + 1;
	}

	private static boolean isArm(BlockState state, Direction.Axis through, Direction out) {
		return state.getBlock() instanceof SailBlock && state.getValue(SailBlock.AXIS) == through
				&& state.getValue(SailBlock.UPRIGHT) == (out.getAxis() == Direction.Axis.Y);
	}

	private void run(ServerLevel level, SailPlan plan, int wind) {
		boolean newSails = !plan.equals(rigged);
		if (newSails) {
			rig(level, rigged, false);
			rigged = plan;
			turning().tellClients();
		}
		if (turning().speed() != 0) {
			Milestones.WINDMILL.reach(level, getBlockPos());
		}
		// Every time, so a sail that was broken and put back between two looks is hidden again.
		rig(level, plan, true);
		if (newSails || wind != this.wind) {
			this.wind = wind;
			setChanged();
			Drives.changed(this);
		}
	}

	private void stop(ServerLevel level, Component why) {
		problem = why;
		if (rigged.sound()) {
			rig(level, rigged, false);
			rigged = BARE;
			setChanged();
			turning().tellClients();
			Drives.changed(this);
		}
	}

	private void rig(Level level, SailPlan plan, boolean rig) {
		for (int i = 1; i <= plan.length(); i++) {
			for (int sign = -1; sign <= 1; sign += 2) {
				if (plan.holdsSail(0, i)) {
					rig(level, cell(0, i * sign), Direction.UP, rig);
				}
				if (plan.holdsSail(i, 0)) {
					rig(level, cell(i * sign, 0), facing().getClockWise(), rig);
				}
			}
		}
	}

	private void rig(Level level, BlockPos pos, Direction along, boolean rig) {
		if (!level.isLoaded(pos)) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		if (isArm(state, facing().getAxis(), along) && state.getValue(SailBlock.RIGGED) != rig) {
			level.setBlock(pos, state.setValue(SailBlock.RIGGED, rig), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private BlockPos cell(int across, int above) {
		return getBlockPos().relative(facing().getClockWise(), across).above(above);
	}

	private Direction facing() {
		return getBlockState().getValue(MillHubBlock.FACING);
	}

	/** Whether no running hub claims this sail. Not known, so false, while a hub could be out of sight. */
	static boolean nobodyTurns(ServerLevel level, BlockPos sail, BlockState state) {
		Direction.Axis through = state.getValue(SailBlock.AXIS);
		Direction along = state.getValue(SailBlock.UPRIGHT) ? Direction.UP
				: through == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
		for (Direction out : new Direction[] {along, along.getOpposite()}) {
			for (int far = 1; far <= SailPlan.LONGEST; far++) {
				BlockPos pos = sail.relative(out, far);
				if (!level.isLoaded(pos)) {
					return false;
				}
				if (level.getBlockEntity(pos) instanceof MillHubBlockEntity hub && hub.facing().getAxis() == through
						&& hub.rigged.length() >= far && (hub.rigged.crossed() || hub.rigged.upright() == state.getValue(SailBlock.UPRIGHT))) {
					return false;
				}
			}
		}
		return true;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			rig(level, rigged, false);
		}
	}

	private boolean hasArms() {
		return built != null || rigged.sound();
	}

	@Override
	protected Optional<Drive> drive() {
		if (!hasArms() || wind <= 0) {
			return Optional.empty();
		}
		// Clockwise for someone standing in front of the mill.
		return Optional.of(new Drive(-wind * facing().getAxisDirection().getStep(), built != null ? built.strength() : rigged.strength()));
	}

	@Override
	public Component report() {
		if (!hasArms() || level == null) {
			return stopped != null ? stopped : problem;
		}
		int height = Wind.fromHeight(getBlockPos().getY() - level.getSeaLevel());
		int weather = Wind.fromWeather(level.isRaining(), level.isThundering());
		return Component.empty().append(super.report()).append(" ").append(
				Component.translatable("mill.vailor_machina.wind", Wind.CALMEST + height + weather, height, Wind.MOST_FROM_HEIGHT, weather));
	}

	/** Creaks as it goes round, for those who see it turn. */
	void clientTick(Level level) {
		double speed = turning().speed();
		long now = level.getGameTime();
		if (speed != 0 && hasArms() && Creak.between(turning().motion().angleAt(now - 1), turning().motion().angleAt(now))) {
			BlockPos pos = getBlockPos();
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS,
					0.25F + 0.05F * Math.min(SailPlan.LONGEST, built != null ? built.reach() : rigged.length()), Creak.pitch(speed), false);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.putInt("sail_length", rigged.length());
		tag.putBoolean("sails_crossed", rigged.crossed());
		tag.putBoolean("sails_upright", rigged.upright());
		if (built != null) {
			BuiltArms.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), built).ifSuccess(arms -> tag.put(BUILT, arms));
		}
		return tag;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("sail_length", rigged.length());
		output.putBoolean("sails_crossed", rigged.crossed());
		output.putBoolean("sails_upright", rigged.upright());
		output.putInt("wind", wind);
		output.storeNullable(BUILT, BuiltArms.CODEC, built);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		int length = Math.clamp(input.getIntOr("sail_length", 0), 0, SailPlan.LONGEST);
		boolean crossed = input.getBooleanOr("sails_crossed", false);
		int upright = crossed || input.getBooleanOr("sails_upright", false) ? length : 0;
		int level = crossed || upright == 0 ? length : 0;
		rigged = SailPlan.of(upright, upright, level, level);
		wind = input.getIntOr("wind", 0);
		starting = input.getBooleanOr("start", false);
		BuiltArms arms = input.read(BUILT, BuiltArms.CODEC).orElse(null);
		// Clients are told again whenever the speed changes. The same arms stay the same object, so they need no new mesh.
		built = arms != null && arms.equals(built) ? built : arms;
	}
}
