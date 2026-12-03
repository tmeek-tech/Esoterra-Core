package com.mcremix.compat.jei;

import java.util.List;
import java.util.function.Supplier;

import org.joml.Matrix4f;

import com.mcremix.McRemix;
import com.mcremix.client.EngineParts;
import com.mcremix.client.ModPartialModels;
import com.mcremix.oil.DieselEngineBlockEntity;
import com.mcremix.oil.EngineFuel;
import com.mcremix.oil.FuelEngineBlockEntity;
import com.mcremix.oil.GasolineEngineBlockEntity;
import com.mcremix.registry.ModOil;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

/**
 * One page per fuel an engine runs on: the fuel, the engine running, and what it gives on it, its speed, its power and
 * how long a bucket lasts, with how it starts. The diesel engine has its pages, and since 0.55.0 the gasoline engine
 * its own.
 */
public class FuelEngineCategory extends AbstractRecipeCategory<FuelEngineCategory.Fuel> {
	public static final RecipeType<Fuel> DIESEL = RecipeType.create(McRemix.ID, "diesel_engine", Fuel.class);
	public static final RecipeType<Fuel> GASOLINE = RecipeType.create(McRemix.ID, "gasoline_engine", Fuel.class);
	private static final int TEXT_X = 70, TEXT_Y = 4, LINE = 11, ENGINE_X = 34, ENGINE_Y = -3, SLOT_X = 7, SLOT_Y = 17;

	/** A fuel an engine runs on, a fluid tag, and the share of its full power it gives. */
	public record Fuel(TagKey<Fluid> tag, float power) {
		/** Its own fuel, and the lesser one it runs on too. */
		public static List<Fuel> all(EngineFuel kind) {
			return List.of(new Fuel(kind.fuel, 1), new Fuel(kind.lesser, EngineFuel.LESSER_POWER));
		}

		List<FluidStack> stacks() {
			return BuiltInRegistries.FLUID.getTag(tag).stream().flatMap(set -> set.stream())
				.map(holder -> new FluidStack(holder.value(), 1000)).filter(s -> s.getFluid().isSource(
					s.getFluid().defaultFluidState()))
				.toList();
		}
	}

	/**
	 * The engine's kind, its block id, which its text is under (esoterra_core.jei.{name}.*), its block and flywheel, speed
	 * and strength.
	 */
	private final EngineFuel kind;
	private final String name;
	private final Supplier<? extends Block> block;
	private final PartialModel flywheel;
	private final int speed;
	private final float suPerRpm;
	/** The key of the line that says how it starts. */
	private final String start;

	private FuelEngineCategory(IGuiHelper gui, RecipeType<Fuel> type, EngineFuel kind, String name,
		Supplier<? extends Block> block, PartialModel flywheel, int speed, float suPerRpm, String start) {
		super(type, Component.translatable("esoterra_core.jei." + name),
			gui.createDrawableItemStack(new ItemStack(block.get())), Page.WIDTH, 48);
		this.kind = kind;
		this.name = name;
		this.block = block;
		this.flywheel = flywheel;
		this.speed = speed;
		this.suPerRpm = suPerRpm;
		this.start = start;
	}

	public static FuelEngineCategory diesel(IGuiHelper gui) {
		return new FuelEngineCategory(gui, DIESEL, EngineFuel.DIESEL, "diesel_engine", ModOil.DIESEL_ENGINE::get,
			ModPartialModels.DIESEL_FLYWHEEL, DieselEngineBlockEntity.SPEED, DieselEngineBlockEntity.SU_PER_RPM,
			"crank");
	}

	public static FuelEngineCategory gasoline(IGuiHelper gui) {
		return new FuelEngineCategory(gui, GASOLINE, EngineFuel.GASOLINE, "gasoline_engine",
			ModOil.GASOLINE_ENGINE::get, ModPartialModels.GASOLINE_FLYWHEEL, GasolineEngineBlockEntity.SPEED,
			GasolineEngineBlockEntity.SU_PER_RPM, "start");
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Fuel fuel, IFocusGroup focuses) {
		Component note = Component.translatable("esoterra_core.jei." + name + ".piped");
		IRecipeSlotBuilder slot = Page.fluid(builder.addSlot(RecipeIngredientRole.INPUT, SLOT_X, SLOT_Y)
			.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1));
		for (FluidStack stack : fuel.stacks())
			slot.addFluidStack(stack.getFluid(), stack.getAmount());
		slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(note));
	}

	@Override
	public void draw(Fuel fuel, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		AllGuiTextures.JEI_SHADOW.render(graphics, ENGINE_X - 10, ENGINE_Y + 34);
		Scene scene = Scene.open(graphics, ENGINE_X, ENGINE_Y);
		scene.block(block.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.SOUTH),
			Scene.MACHINE);
		// running: its flywheel on its right, to the west, turning about the x axis as Create turns a shaft, and its
		// moving parts following it (0.61.0)
		// (a minute's ticks, 1,200, in which it turns a whole number of times, keeps the angle's float small)
		int ticks = AnimationTickHolder.getTicks();
		float partial = AnimationTickHolder.getPartialTicks();
		float angle = (float) Math.toRadians((ticks % 1200 + partial) * speed * 0.3f);
		scene.part(flywheel, new Matrix4f().translate(.5f, .5f, .5f).rotateZ(Mth.HALF_PI).rotateY(-angle)
			.translate(-.5f, -.5f, -.5f), Scene.MACHINE);
		EngineParts.place(kind, Direction.SOUTH, angle, speed, ticks % DieselEngineBlockEntity.PUFF_TICKS + partial,
			(part, pose) -> scene.part(part, pose, Scene.MACHINE));
		scene.close();
		Font font = Minecraft.getInstance().font;
		int su = Math.round(suPerRpm * fuel.power() * speed);
		int seconds = 1000 / FuelEngineBlockEntity.BURN / 20;
		// the lines both engines share are under the diesel engine's keys, the first engine's
		Component[] lines = {
			Component.translatable("esoterra_core.jei.diesel_engine.speed", speed),
			Component.translatable("esoterra_core.jei.diesel_engine.capacity", String.format(java.util.Locale.ROOT, "%,d", su)),
			Component.translatable("esoterra_core.jei.diesel_engine.burns", FuelEngineBlockEntity.BURN, seconds),
			Component.translatable("esoterra_core.jei." + name + "." + start) };
		int y = TEXT_Y;
		for (Component line : lines) {
			graphics.drawString(font, line, TEXT_X, y, JeiText.GREY, false);
			y += LINE;
		}
	}
}
