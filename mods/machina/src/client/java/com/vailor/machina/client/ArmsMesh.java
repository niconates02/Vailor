package com.vailor.machina.client;

import com.vailor.machina.infrastructure.BuiltArms;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * The self-built arms of one mill as a single model, made once from the models of its blocks. Faces between two
 * blocks are left out. Its places are counted from the corner of the hub's block, as the arms stand at rest.
 */
final class ArmsMesh implements BlockStateModelPart {
	private final BuiltArms arms;
	private final BlockStateModelSet models;
	private final List<BakedQuad> quads = new ArrayList<>();
	private final Material.Baked particle;
	private final List<BlockStateModelPart> asParts = List.of(this);

	ArmsMesh(BuiltArms arms, BlockPos hub) {
		this.arms = arms;
		models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
		particle = models.missingModel().particleMaterial();
		List<BlockStateModelPart> parts = new ArrayList<>();
		for (Map.Entry<BlockPos, BlockState> block : arms.blocks().entrySet()) {
			BlockPos offset = block.getKey();
			BlockState state = block.getValue();
			if (state.getRenderShape() != RenderShape.MODEL) {
				continue;
			}
			BlockStateModel model = models.get(state);
			parts.clear();
			model.collectParts(RandomSource.create(state.getSeed(hub.offset(offset))), parts);
			for (BlockStateModelPart part : parts) {
				for (Direction side : Direction.values()) {
					BlockState beside = arms.blocks().get(offset.relative(side));
					if (beside == null || Block.shouldRenderFace(state, beside, side)) {
						add(part.getQuads(side), offset);
					}
				}
				add(part.getQuads(null), offset);
			}
		}
	}

	/** Whether it still shows these arms, with the resource packs in use. */
	boolean shows(BuiltArms arms) {
		return this.arms == arms && models == Minecraft.getInstance().getModelManager().getBlockStateModelSet();
	}

	List<BlockStateModelPart> asParts() {
		return asParts;
	}

	private void add(List<BakedQuad> from, BlockPos offset) {
		for (BakedQuad quad : from) {
			quads.add(new BakedQuad(move(quad.position0(), offset), move(quad.position1(), offset), move(quad.position2(), offset),
					move(quad.position3(), offset), quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
					quad.direction(), quad.materialInfo()));
		}
	}

	private static Vector3fc move(Vector3fc from, BlockPos by) {
		return new Vector3f(from.x() + by.getX(), from.y() + by.getY(), from.z() + by.getZ());
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable Direction direction) {
		return direction == null ? quads : List.of();
	}

	@Override
	public boolean useAmbientOcclusion() {
		return false;
	}

	@Override
	public Material.Baked particleMaterial() {
		return particle;
	}

	@Override
	public int materialFlags() {
		return 0;
	}
}
