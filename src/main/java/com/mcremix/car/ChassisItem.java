package com.mcremix.car;

import org.joml.Quaterniond;
import org.joml.Vector3d;

import com.mcremix.car.physics.CarSpec;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The off-roader's chassis (0.48.0): used on the top of a block, it is set down there, pointing the way its placer
 * faces, if there is room for the whole car.
 */
public class ChassisItem extends Item {
	public ChassisItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (context.getClickedFace() != Direction.UP)
			return InteractionResult.PASS;
		Level level = context.getLevel();
		Player player = context.getPlayer();
		Vec3 at = context.getClickLocation();
		float yaw = player == null ? context.getHorizontalDirection().toYRot() : player.getYRot();
		if (!roomFor(level, at, yaw)) {
			if (player != null && !level.isClientSide)
				player.displayClientMessage(Component.translatable("mcremix.offroader.no_room"), true);
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide) {
			OffRoader car = OffRoader.place(level, at.x, at.y, at.z, yaw);
			level.addFreshEntity(car);
			level.playSound(null, at.x, at.y, at.z, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.6f);
			level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
			if (player == null || !player.getAbilities().instabuild)
				context.getItemInHand().shrink(1);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Whether the whole car, built, would fit standing on the ground at {@code at}, turned to {@code yaw}. */
	public static boolean roomFor(Level level, Vec3 at, float yaw) {
		CarSpec spec = OffRoader.SPEC;
		Quaterniond q = new Quaterniond().rotateY(Math.toRadians(-yaw));
		double base = at.y + 0.5, height = at.y + spec.wheelRadius * 2 + 0.95;
		Vector3d p = new Vector3d();
		int n = 6;
		double len = (spec.boxFront - spec.boxBack) / n;
		for (int s = 0; s < n; s++) {
			double z0 = spec.boxBack + s * len, z1 = z0 + len;
			double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
			for (int i = 0; i < 4; i++) {
				q.transform(p.set((i & 1) == 0 ? -spec.halfWidth : spec.halfWidth, 0, (i & 2) == 0 ? z0 : z1));
				minX = Math.min(minX, p.x);
				minZ = Math.min(minZ, p.z);
				maxX = Math.max(maxX, p.x);
				maxZ = Math.max(maxZ, p.z);
			}
			AABB slice = new AABB(at.x + minX, base, at.z + minZ, at.x + maxX, height, at.z + maxZ).deflate(0.05, 0, 0.05);
			if (!level.noCollision(slice))
				return false;
		}
		return true;
	}
}
