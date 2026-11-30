package com.mcremix.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

import com.mcremix.oil.FuelEngineBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.minecraft.core.Direction;

/**
 * Flywheel visual for an engine (0.61.0): its shaft and flywheel turning as any kinetic part's, and its moving parts
 * placed each frame by {@link EngineParts} from the shaft's angle, the V6's pistons and cam pulleys or the diesel's
 * crank, rod, piston, governor and rain cap.
 */
public class FuelEngineVisual<T extends FuelEngineBlockEntity> extends SingleAxisRotatingVisual<T>
	implements SimpleDynamicVisual {
	private final List<TransformedInstance> parts = new ArrayList<>();

	public FuelEngineVisual(VisualizationContext context, T be, float partialTick, Direction from, Model model) {
		super(context, be, partialTick, from, model);
		for (PartialModel part : EngineParts.models(be.kind()))
			parts.add(instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(part)).createInstance());
		animate(partialTick);
	}

	@Override
	public void beginFrame(DynamicVisual.Context ctx) {
		animate(ctx.partialTick());
	}

	private void animate(float partialTick) {
		Iterator<TransformedInstance> next = parts.iterator();
		float angle = KineticBlockEntityRenderer.getAngleForBe(blockEntity, pos, rotationAxis());
		EngineParts.place(blockEntity, angle, partialTick, (model, pose) -> next.next().setIdentityTransform()
			.translate(getVisualPosition())
			.mul(pose)
			.setChanged());
	}

	@Override
	public void updateLight(float partialTick) {
		super.updateLight(partialTick);
		relight(parts.toArray(FlatLit[]::new));
	}

	@Override
	protected void _delete() {
		super._delete();
		parts.forEach(TransformedInstance::delete);
	}

	@Override
	public void collectCrumblingInstances(Consumer<Instance> consumer) {
		super.collectCrumblingInstances(consumer);
		parts.forEach(consumer);
	}
}
