package com.mcremix.client;

import com.mcremix.moon.Moon;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.armor.BacktankUtil;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

/**
 * The air left in your backtank, shown beside the hunger bar as Create shows it under water: Create's own only shows
 * when your head is in a fluid, and on the moon it is in nothing at all.
 */
public class MoonAirOverlay implements IGuiOverlay {
	public static void register(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "moon_backtank_air", new MoonAirOverlay());
	}

	@Override
	public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.gameMode == null || mc.gameMode.getPlayerMode() == GameType.SPECTATOR)
			return;
		LocalPlayer player = mc.player;
		if (player == null || player.isCreative() || !Moon.is(player.level()))
			return;
		if (!player.getPersistentData().contains("VisualBacktankAir"))
			return;
		int timeLeft = player.getPersistentData().getInt("VisualBacktankAir");
		ItemStack backtank = BacktankUtil.getAllWithAir(player).stream().findFirst()
			.orElse(AllItems.COPPER_BACKTANK.asStack());
		graphics.pose().pushPose();
		graphics.pose().translate(width / 2f + 90, height - 53 + (backtank.getItem().isFireResistant() ? 9 : 0), 0);
		graphics.renderItem(backtank, 0, 0);
		int color = timeLeft < 60 && timeLeft % 2 == 0 ? 0xFFFF5555 : 0xFFFFFFFF;
		graphics.drawString(mc.font, Component.literal(StringUtil.formatTickDuration(Math.max(0, timeLeft - 1) * 20)),
			16, 5, color);
		graphics.pose().popPose();
	}
}
