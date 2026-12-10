package com.mcremix.element;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * An element's Bohr model on a tooltip (Taran, 0.118.0), drawn by the client's BohrTooltipRenderer: one atom, or for
 * hydrogen, nitrogen, oxygen and the halogens two sharing their outer electrons.
 */
public record BohrTooltip(Element element) implements TooltipComponent {}
