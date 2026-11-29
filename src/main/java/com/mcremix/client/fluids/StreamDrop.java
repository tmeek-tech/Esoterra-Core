package com.mcremix.client.fluids;

import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.PipeStreams;
import com.mcremix.heat.HeatLevel;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

/**
 * A drop of the stream out of an open pipe end ({@link PipeStreamsClient}): a bit of the liquid's own still texture in its
 * colour, glowing if the liquid does. It falls as the server works the stream out to fall ({@link PipeStreams#trace}),
 * so the drops come down where the fluid lands, and it goes as it lands: on what it hit, or into a liquid. Now and then
 * it splashes as it goes, throwing a drop of itself back up, white water out of a liquid, or a spark if it is hot.
 */
final class StreamDrop extends TextureSheetParticle {
	/** The longest a drop flies, in ticks, as long as the server follows a stream. */
	private static final int LONGEST = 240;

	private final FluidStack fluid;
	/** Which quarter of the texture it shows, across and down. */
	private final float uo, vo;
	private final int glow;
	/** Whether it splashes as it lands: a drop it throws back up doesn't. */
	private final boolean splashes;
	private final float size;
	private final double thrown;

	StreamDrop(ClientLevel level, FluidStack fluid, Vec3 at, Vec3 velocity, float size, boolean splashes) {
		super(level, at.x, at.y, at.z);
		this.fluid = fluid;
		IClientFluidTypeExtensions client = IClientFluidTypeExtensions.of(fluid.getFluid());
		setSprite(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(client.getStillTexture(fluid)));
		int tint = client.getTintColor(fluid);
		rCol = (tint >> 16 & 255) / 255f;
		gCol = (tint >> 8 & 255) / 255f;
		bCol = (tint & 255) / 255f;
		// it moves as the server's path does: pulled down, moved, then slowed by the air
		gravity = (float) (PipeStreams.GRAVITY / .04);
		friction = (float) PipeStreams.DRAG;
		xd = velocity.x;
		yd = velocity.y;
		zd = velocity.z;
		// a small box, so it meets what it lands on where its middle does
		setSize(.04f, .04f);
		quadSize = size;
		this.size = size;
		lifetime = splashes ? LONGEST : 10 + random.nextInt(8);
		uo = random.nextFloat() * 3;
		vo = random.nextFloat() * 3;
		glow = fluid.getFluid().getFluidType().getLightLevel(fluid);
		this.splashes = splashes;
		thrown = Math.max(velocity.length(), .05);
	}

	@Override
	public void tick() {
		super.tick();
		if (removed)
			return;
		// thinner as it falls faster, as much goes through less
		double speed = Math.sqrt(xd * xd + yd * yd + zd * zd);
		quadSize = size * (float) Mth.clamp(Math.sqrt(thrown / Math.max(speed, .05)), .6, 1);
		BlockPos pos = BlockPos.containing(x, y, z);
		FluidState there = level.getFluidState(pos);
		double top = there.isEmpty() ? Double.NEGATIVE_INFINITY : pos.getY() + there.getHeight(level, pos);
		boolean liquid = y < top;
		// on what it hit, against a ceiling, or into a liquid
		if (liquid || onGround || x == xo && y == yo && z == zo) {
			if (splashes)
				land(liquid ? top : y, liquid);
			remove();
		}
	}

	/** It lands at {@code surface}, into a liquid or not, and now and then splashes. */
	private void land(double surface, boolean liquid) {
		if (liquid && random.nextInt(3) == 0)
			level.addParticle(ParticleTypes.SPLASH, x, surface + .02, z, (random.nextDouble() - .5) * .1, .1,
				(random.nextDouble() - .5) * .1);
		if (random.nextInt(4) == 0) {
			// a drop of itself, back up and back the way it came
			Vec3 back = new Vec3(-xd * .3 + (random.nextDouble() - .5) * .1, .06 + random.nextDouble() * .1,
				-zd * .3 + (random.nextDouble() - .5) * .1);
			Minecraft.getInstance().particleEngine.add(new StreamDrop(level, fluid, new Vec3(x, surface + .02, z), back,
				size * .6f, false));
		}
		if (random.nextInt(24) == 0
			&& (FluidHelper.isLava(fluid.getFluid()) || FluidHeat.of(fluid).isAtLeast(HeatLevel.HOT)))
			level.addParticle(ParticleTypes.LAVA, x, surface + .05, z, 0, 0, 0);
	}

	@Override
	protected int getLightColor(float partialTick) {
		int packed = super.getLightColor(partialTick);
		return glow <= 0 ? packed : LightTexture.pack(Math.max(LightTexture.block(packed), glow), LightTexture.sky(packed));
	}

	@Override
	protected float getU0() {
		return sprite.getU(uo * 4);
	}

	@Override
	protected float getU1() {
		return sprite.getU(uo * 4 + 4);
	}

	@Override
	protected float getV0() {
		return sprite.getV(vo * 4);
	}

	@Override
	protected float getV1() {
		return sprite.getV(vo * 4 + 4);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.TERRAIN_SHEET;
	}
}
