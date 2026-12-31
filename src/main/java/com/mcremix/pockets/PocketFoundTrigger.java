package com.mcremix.pockets;

import javax.annotation.Nullable;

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

/**
 * Finding a crystal pocket (0.170.0, {@link PocketFinds}): the criterion of each pocket's advancement, and with no
 * {@code mineral} named, of finding any.
 */
public final class PocketFoundTrigger extends SimpleCriterionTrigger<PocketFoundTrigger.Instance> {
	public static final ResourceLocation ID = McRemix.asResource("found_pocket");
	public static final PocketFoundTrigger INSTANCE = new PocketFoundTrigger();

	private PocketFoundTrigger() {}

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
		if (!json.has("mineral"))
			return new Instance(player, null);
		String id = GsonHelper.getAsString(json, "mineral");
		PocketKind kind = PocketKind.CODEC.byName(id);
		if (kind == null)
			throw new JsonSyntaxException("No crystal pocket of " + id);
		return new Instance(player, kind);
	}

	public void trigger(ServerPlayer player, PocketKind kind) {
		trigger(player, instance -> instance.kind == null || instance.kind == kind);
	}

	public static final class Instance extends AbstractCriterionTriggerInstance {
		@Nullable
		private final PocketKind kind;

		public Instance(ContextAwarePredicate player, @Nullable PocketKind kind) {
			super(ID, player);
			this.kind = kind;
		}

		@Override
		public JsonObject serializeToJson(SerializationContext context) {
			JsonObject json = super.serializeToJson(context);
			if (kind != null)
				json.addProperty("mineral", kind.id());
			return json;
		}
	}
}
