package com.mcremix.uv;

import com.mcremix.registry.ModUv;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A UV Lamp set down (0.158.0). It holds nothing: whether it is lit is its block's state. It is here so its beam is
 * drawn with it, in the world and in Ponder alike (client/uv/UvLampRenderer).
 */
public class UvLampBlockEntity extends BlockEntity {
	/** Set by the lamp's Ponder scene, whose blocks are lit all over: draw them as in the dark. */
	public boolean sceneDark;

	public UvLampBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public UvLampBlockEntity(BlockPos pos, BlockState state) {
		this(ModUv.UV_LAMP_BE.get(), pos, state);
	}

	public boolean isLit() {
		return getBlockState().getValue(UvLampBlock.LIT);
	}

	/** Where the light leaves the lamp: the middle of its tube. */
	public Vec3 lens() {
		return UvLampBlock.lens(getBlockState(), worldPosition);
	}

	/** The way it shines. */
	public Vec3 beam() {
		Direction facing = getBlockState().getValue(UvLampBlock.FACING);
		return Vec3.atLowerCornerOf(facing.getNormal());
	}

	/** Drawn wherever its beam may show, not only where the lamp itself does. */
	@Override
	public AABB getRenderBoundingBox() {
		return isLit() ? new AABB(worldPosition).inflate(UvLight.REACH) : new AABB(worldPosition);
	}
}
