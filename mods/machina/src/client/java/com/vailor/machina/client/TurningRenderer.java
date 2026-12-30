package com.vailor.machina.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.machina.domain.drive.DriveState;
import com.vailor.machina.domain.drive.Motion;
import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.drive.SailPlan;
import com.vailor.machina.infrastructure.AxleBlock;
import com.vailor.machina.infrastructure.BellowsBlock;
import com.vailor.machina.infrastructure.BuiltArms;
import com.vailor.machina.infrastructure.ClutchBlock;
import com.vailor.machina.infrastructure.CornerBlock;
import com.vailor.machina.infrastructure.DrivePart;
import com.vailor.machina.infrastructure.HandCrankBlock;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MillHubBlock;
import com.vailor.machina.infrastructure.MillHubBlockEntity;
import com.vailor.machina.infrastructure.MillstoneBlock;
import com.vailor.machina.infrastructure.SailBlock;
import com.vailor.machina.infrastructure.SawmillBlock;
import com.vailor.machina.infrastructure.Sides;
import com.vailor.machina.infrastructure.WaterWheelBlock;
import com.vailor.machina.infrastructure.metal.DrawingBenchBlock;
import com.vailor.machina.infrastructure.metal.LatheBlock;
import com.vailor.machina.infrastructure.metal.RollingMillBlock;
import com.vailor.machina.infrastructure.metal.StampingPressBlock;
import com.vailor.machina.infrastructure.metal.TripHammerBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Draws whatever turns in a block. The angle comes from the last {@link Motion} the server sent and
 * the world's clock, so running parts need no network traffic and gears stay in step.
 */
final class TurningRenderer<T extends BlockEntity & DrivePart> implements BlockEntityRenderer<T, TurningRenderer.State> {
	/**
	 * One model, stood on the axis that points {@code out}, turned {@code angle} degrees about it and
	 * moved {@code along} it and {@code up} in the world, in blocks. A lid is opened by {@code pitch} degrees about its hinge.
	 */
	private record Piece(MovingModels model, Direction out, double angle, double along, double pitch, double up) {
		Piece(MovingModels model, Direction out, double angle) {
			this(model, out, angle, 0, 0, 0);
		}

		Piece(MovingModels model, Direction out, double angle, double along, double pitch) {
			this(model, out, angle, along, pitch, 0);
		}
	}

	static final class State extends BlockEntityRenderState {
		private final List<Piece> pieces = new ArrayList<>();
		private SailPlan sails = SailPlan.of(0, 0, 0, 0);
		/** What each arm is hung with, from the hub outwards. */
		private final MovingModels[][] canvas = new MovingModels[4][SailPlan.LONGEST];
		/** Arms a player built from ordinary blocks, how far they have turned about the axle, and the light in front of them. */
		private @Nullable ArmsMesh arms;
		private Direction axle = Direction.SOUTH;
		private double armsAngle;
		private int armsLight;
	}

	/** How far and how fast an overloaded part strains against its load, in degrees and per tick. */
	private static final double STRAIN = 1.6;
	private static final double STRAIN_SPEED = 1.9;
	/** How far the saw goes up and down from the middle of its stroke, in blocks. */
	private static final double SAW_STROKE = 2.0 / 16;
	/** How far the bellows' lid opens, in degrees, and where its hinge is from the middle of the block. */
	private static final double LID_MIDDLE = 14;
	private static final double LID_SWING = 11;
	private static final float HINGE_Y = -2.0F / 16;
	private static final float HINGE_Z = -5.0F / 16;
	/** How high the wheels lift the hammer, in blocks, how often in one turn, and which part of that time it takes to fall. */
	private static final double HAMMER_LIFT = 7.0 / 16;
	private static final int BLOWS_TO_TURN = 2;
	private static final double FALLING = 0.15;
	/** From one roller of the rolling mill to the next above it, in blocks. */
	private static final double NEXT_ROLLER = 8.0 / 16;
	/** How far the axles of the drawing bench, the lathe and the press lie above the shaft, in blocks. */
	private static final double DRUM_UP = 13.0 / 16;
	private static final double LATHE_WHEEL_UP = 18.0 / 16;
	private static final double LATHE_WORK_UP = 9.5 / 16;
	private static final double PRESS_WHEELS_UP = 18.0 / 16;
	/** The work spins so many times as fast as the wheel. A whole number, or it would jump when the angle starts anew. */
	private static final int LATHE_GEARING = 3;
	private static final double PRESS_STROKE = 5.0 / 16;
	/** As far as the game can show land at all. */
	private static final int MILLS_SEEN_FROM = 512;
	private final boolean big;
	/** Made when first seen and kept while the arms stay the same. */
	private final Map<BlockEntity, ArmsMesh> meshes = new WeakHashMap<>();

	/** @param big whether it reaches outside its own block */
	private TurningRenderer(boolean big) {
		this.big = big;
	}

	static <T extends BlockEntity & DrivePart> BlockEntityRendererProvider<T, State> small() {
		return context -> new TurningRenderer<>(false);
	}

	static <T extends BlockEntity & DrivePart> BlockEntityRendererProvider<T, State> big() {
		return context -> new TurningRenderer<>(true);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return big;
	}

	/** Windmills are landmarks. */
	@Override
	public boolean shouldRender(T part, Vec3 camera) {
		int distance = part instanceof MillHubBlockEntity ? MILLS_SEEN_FROM : getViewDistance();
		return Vec3.atCenterOf(part.getBlockPos()).closerThan(camera, distance);
	}

	@Override
	public void extractRenderState(T part, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(part, state, partialTicks, camera, breakProgress);
		state.pieces.clear();
		state.sails = SailPlan.of(0, 0, 0, 0);
		state.arms = null;
		if (part.getLevel() == null) {
			return;
		}
		Motion motion = part.turning().motion();
		double time = part.getLevel().getGameTime() + (double) partialTicks;
		double angle = motion.angleAt(time);
		if (motion.state() == DriveState.STALLED) {
			angle += STRAIN * Math.sin(time * STRAIN_SPEED);
		}
		if (part instanceof MillHubBlockEntity hub) {
			state.sails = hub.rigged();
			Direction out = part.getBlockState().getValue(MillHubBlock.FACING);
			BuiltArms built = hub.built();
			if (built != null) {
				ArmsMesh mesh = meshes.get(hub);
				if (mesh == null || !mesh.shows(built)) {
					mesh = new ArmsMesh(built, hub.getBlockPos());
					meshes.put(hub, mesh);
				}
				state.arms = mesh;
				state.axle = positive(out.getAxis());
				state.armsAngle = angle;
				state.armsLight = LightCoordsUtil.getLightCoords(hub.getLevel(), hub.getBlockPos().relative(out));
			}
			for (int arm = 0; arm < 4; arm++) {
				Direction along = armAtRest(out, arm);
				for (int i = 0; i < state.sails.length(); i++) {
					Block sail = part.getLevel().getBlockState(part.getBlockPos().relative(along, i + 1)).getBlock();
					state.canvas[arm][i] = MovingModels.sail(sail instanceof SailBlock there ? there.color() : Optional.empty());
				}
			}
		}
		collect(part, part.getBlockState(), angle, state.pieces);
	}

	private void collect(T part, BlockState state, double angle, List<Piece> pieces) {
		Block block = state.getBlock();
		switch (block) {
			case ClutchBlock clutch -> {
				Direction out = positive(state.getValue(AxleBlock.AXIS));
				pieces.add(new Piece(MovingModels.HALF_SHAFT, out, angle));
				pieces.add(new Piece(MovingModels.HALF_SHAFT, out.getOpposite(), -angle));
			}
			case AxleBlock axle -> {
				Direction out = positive(state.getValue(AxleBlock.AXIS));
				pieces.add(new Piece(MovingModels.SHAFT, out, angle));
				if (axle.teeth() != Part.Teeth.NONE) {
					double offset = Part.toothOffset(axle.teeth(), Sides.of(part.getBlockPos()));
					MovingModels wheel = axle.teeth() == Part.Teeth.LARGE ? MovingModels.LARGE_WHEEL : MovingModels.SMALL_WHEEL;
					pieces.add(new Piece(wheel, out, angle + offset));
				}
			}
			case CornerBlock corner -> {
				CornerBlock.Bend bend = state.getValue(CornerBlock.BEND);
				Part whole = corner.partOf(state);
				for (Direction out : new Direction[] {bend.one(), bend.other()}) {
					double there = whole.sockets().get(Sides.of(out)).applyTo(angle);
					pieces.add(new Piece(MovingModels.HALF_SHAFT, out, there * out.getAxisDirection().getStep()));
				}
			}
			case BellowsBlock bellows -> {
				Direction facing = state.getValue(BellowsBlock.FACING);
				ends(facing.getClockWise(), angle, pieces);
				double open = LID_MIDDLE + LID_SWING * Math.sin(Math.toRadians(angle));
				pieces.add(new Piece(MovingModels.BELLOWS_FOLD, Direction.UP, yaw(facing), 0, open / 2));
				pieces.add(new Piece(MovingModels.BELLOWS_LID, Direction.UP, yaw(facing), 0, open));
			}
			case HandCrankBlock crank -> pieces.add(outwards(MovingModels.CRANK, state.getValue(HandCrankBlock.FACING), angle));
			case WaterWheelBlock wheel ->
				pieces.add(new Piece(MovingModels.WATER_WHEEL, positive(state.getValue(WaterWheelBlock.AXIS)), angle));
			case MillHubBlock hub -> pieces.add(outwards(MovingModels.MILL_HUB, state.getValue(MillHubBlock.FACING), angle));
			case MillstoneBlock stone -> pieces.add(new Piece(MovingModels.RUNNER_STONE, Direction.UP, angle));
			case SawmillBlock saw -> {
				ends(state.getValue(MachineBlock.FACING).getClockWise(), angle, pieces);
				pieces.add(new Piece(MovingModels.SAW_FRAME, Direction.UP, yaw(state.getValue(MachineBlock.FACING)),
						SAW_STROKE * Math.sin(Math.toRadians(angle)), 0));
			}
			case TripHammerBlock hammer -> {
				Direction facing = state.getValue(MachineBlock.FACING);
				ends(facing.getClockWise(), angle, pieces);
				Direction side = positive(facing.getClockWise().getAxis());
				pieces.add(new Piece(MovingModels.HAMMER_WHEELS, side, angle, 0, 0, 1));
				pieces.add(new Piece(MovingModels.HAMMER, Direction.UP, yaw(facing), HAMMER_LIFT * lifted(angle), 0));
			}
			case RollingMillBlock mill -> {
				Direction side = state.getValue(MachineBlock.FACING).getClockWise();
				ends(side, angle, pieces);
				pieces.add(outwards(MovingModels.ROLLER, side, angle));
				for (int up = 1; up <= 2; up++) {
					// Each turns against the one below it.
					double turned = (up == 1 ? -angle : angle) * side.getAxisDirection().getStep();
					pieces.add(new Piece(MovingModels.ROLLER, side, turned, 0, 0, up * NEXT_ROLLER));
				}
			}
			case DrawingBenchBlock bench -> {
				Direction side = state.getValue(MachineBlock.FACING).getClockWise();
				ends(side, angle, pieces);
				pieces.add(raised(MovingModels.WIRE_DRUM, side, angle, DRUM_UP));
			}
			case LatheBlock lathe -> {
				Direction side = state.getValue(MachineBlock.FACING).getClockWise();
				ends(side, angle, pieces);
				pieces.add(raised(MovingModels.LATHE_WHEEL, side, angle, LATHE_WHEEL_UP));
				pieces.add(raised(MovingModels.LATHE_WORK, side, angle * LATHE_GEARING, LATHE_WORK_UP));
			}
			case StampingPressBlock press -> {
				Direction facing = state.getValue(MachineBlock.FACING);
				ends(facing.getClockWise(), angle, pieces);
				pieces.add(raised(MovingModels.PRESS_WHEELS, facing.getClockWise(), angle, PRESS_WHEELS_UP));
				pieces.add(new Piece(MovingModels.PRESS_RAM, Direction.UP, yaw(facing), PRESS_STROKE * (1 + Math.cos(Math.toRadians(angle))) / 2, 0));
			}
			case MachineBlock machine -> ends(state.getValue(MachineBlock.FACING).getClockWise(), angle, pieces);
			default -> {
			}
		}
	}

	/** From 0 on the anvil to 1 at the top: up slowly, down at once, whichever way the shaft turns. */
	private static double lifted(double angle) {
		double part = Math.abs(angle) * BLOWS_TO_TURN / 360 % 1;
		return part < 1 - FALLING ? part / (1 - FALLING) : (1 - part) / FALLING;
	}

	/** As {@link #outwards}, but on an axle that lies higher than the shaft. */
	private static Piece raised(MovingModels model, Direction out, double angle, double up) {
		return new Piece(model, out, angle * out.getAxisDirection().getStep(), 0, 0, up);
	}

	/** The two ends of a shaft that runs through a machine. */
	private static void ends(Direction side, double angle, List<Piece> pieces) {
		pieces.add(outwards(MovingModels.SHAFT_END, side, angle));
		pieces.add(outwards(MovingModels.SHAFT_END, side.getOpposite(), angle));
	}

	/** Turns a model made facing north to face {@code facing}, about the upright axis. */
	static double yaw(Direction facing) {
		return 180 - facing.toYRot();
	}

	private static Direction positive(Direction.Axis axis) {
		return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
	}

	/** Angles are counted about the positive axis; a piece that points the other way sees them reversed. */
	private static Piece outwards(MovingModels model, Direction out, double angle) {
		return new Piece(model, out, angle * out.getAxisDirection().getStep());
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.arms != null) {
			pose.pushPose();
			pose.translate(0.5F, 0.5F, 0.5F);
			pose.rotateDegrees(Axis.of(state.axle.getUnitVec3f()), (float) (state.armsAngle % 360));
			pose.translate(-0.5F, -0.5F, -0.5F);
			collector.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), state.arms.asParts(), BlockModelRenderState.EMPTY_TINTS,
					state.armsLight, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		for (Piece piece : state.pieces) {
			pose.pushPose();
			pose.translate(0.5F, 0.5F + (float) piece.up, 0.5F);
			stand(pose, piece.out);
			pose.rotateDegrees(Axis.YP, (float) (piece.angle % 360));
			pose.translate(0, piece.along, 0);
			if (piece.pitch != 0) {
				pose.translate(0, HINGE_Y, HINGE_Z);
				pose.rotateDegrees(Axis.XP, (float) -piece.pitch);
				pose.translate(0, -HINGE_Y, -HINGE_Z);
			}
			draw(piece.model, state, pose, collector);
			if (piece.model == MovingModels.MILL_HUB) {
				sails(state, piece.out, pose, collector);
			}
			pose.popPose();
		}
	}

	/** Turns the upright model so that its top points {@code out}. */
	static void stand(PoseStack pose, Direction out) {
		switch (out) {
			case UP -> {
			}
			case DOWN -> pose.rotateDegrees(Axis.XP, 180);
			case EAST -> pose.rotateDegrees(Axis.ZP, -90);
			case WEST -> pose.rotateDegrees(Axis.ZP, 90);
			case SOUTH -> pose.rotateDegrees(Axis.XP, 90);
			case NORTH -> pose.rotateDegrees(Axis.XP, -90);
		}
	}

	/** Where an arm points while the hub is at angle 0, which is where its sails were built. */
	private static Direction armAtRest(Direction out, int arm) {
		PoseStack pose = new PoseStack();
		stand(pose, out);
		pose.rotateDegrees(Axis.YP, arm * 90);
		Vector3f along = pose.last().pose().transformDirection(new Vector3f(0, 0, 1));
		return Direction.getApproximateNearest(along.x(), along.y(), along.z());
	}

	/** The arms, around a hub that already stands and turns. */
	private static void sails(State state, Direction out, PoseStack pose, SubmitNodeCollector collector) {
		SailPlan plan = state.sails;
		// Standing the hub up leaves this model axis upright in the world.
		boolean uprightIsX = out.getAxis() == Direction.Axis.X;
		for (int arm = 0; arm < 4; arm++) {
			boolean alongX = arm % 2 == 1;
			if (!plan.crossed() && plan.upright() != (alongX == uprightIsX)) {
				continue;
			}
			pose.pushPose();
			pose.rotateDegrees(Axis.YP, arm * 90);
			for (int i = 1; i <= plan.length(); i++) {
				pose.pushPose();
				pose.translate(0, 0, i);
				pose.rotateDegrees(Axis.XP, 90);
				draw(state.canvas[arm][i - 1], state, pose, collector);
				pose.popPose();
			}
			pose.popPose();
		}
	}

	/** Draws a model whose middle is at the origin of {@code pose}. */
	static void draw(MovingModels model, BlockEntityRenderState state, PoseStack pose, SubmitNodeCollector collector) {
		List<BlockStateModelPart> parts = model.parts();
		pose.pushPose();
		pose.translate(-0.5F, -0.5F, -0.5F);
		collector.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), parts, BlockModelRenderState.EMPTY_TINTS,
				state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		if (state.breakProgress != null) {
			collector.submitBreakingBlockModel(pose, parts, state.breakProgress.progress(), false);
		}
		pose.popPose();
	}
}
