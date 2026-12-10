package com.mcremix.element;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mcremix.McRemix;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

/**
 * Holding an element on its own (0.120.0, the goal of collecting every element: Taran's card, "Any pure form
 * counts"): the criterion of the hidden advancement every element has, {@code esoterra_core:elements/<name>}, which the
 * quest book's Periodic Table chapter waits on. It is met the moment anything that is the element comes into a
 * player's inventory, by whatever road: what {@link Elements#index()} takes for it, which is what draws its Bohr model
 * on a tooltip, so an ingot, a block, a bucket of its melt or a flask of mercury all count, and a pack adds an item to
 * an element by adding it to the element's tag. The advancements have no display, so earning one shows nothing: the
 * chapter is where the table fills in.
 * <p>
 * The game tells it what came in where it tells vanilla's {@code inventory_changed} criterion
 * ({@link com.mcremix.mixin.InventoryChangeTriggerMixin}): every slot of a player's inventory that changes, and every
 * slot that holds something when the player joins.
 */
public final class HoldsElementTrigger extends SimpleCriterionTrigger<HoldsElementTrigger.Instance> {
	public static final ResourceLocation ID = McRemix.asResource("holds_element");
	public static final HoldsElementTrigger INSTANCE = new HoldsElementTrigger();

	private HoldsElementTrigger() {}

	/** Called on the main thread at common setup, before any server reads its advancements. */
	public static void register() {
		CriteriaTriggers.register(INSTANCE);
	}

	@Override
	public ResourceLocation getId() {
		return ID;
	}

	@Override
	protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
		String id = GsonHelper.getAsString(json, "element");
		Element element = PeriodicTable.byId(id);
		if (element == null)
			throw new JsonSyntaxException("No element called " + id);
		return new Instance(player, element);
	}

	/** {@code stack} has just come into a slot of {@code player}'s inventory. */
	public void trigger(ServerPlayer player, ItemStack stack) {
		Element element = Elements.index().of(stack);
		if (element != null)
			trigger(player, instance -> instance.element() == element);
	}

	public static final class Instance extends AbstractCriterionTriggerInstance {
		private final Element element;

		public Instance(ContextAwarePredicate player, Element element) {
			super(ID, player);
			this.element = element;
		}

		public Element element() {
			return element;
		}

		/** Whether holding {@code stack} meets this criterion. */
		public boolean matches(ItemStack stack) {
			return Elements.index().of(stack) == element;
		}

		@Override
		public JsonObject serializeToJson(SerializationContext context) {
			JsonObject json = super.serializeToJson(context);
			json.addProperty("element", element.id());
			return json;
		}
	}
}
