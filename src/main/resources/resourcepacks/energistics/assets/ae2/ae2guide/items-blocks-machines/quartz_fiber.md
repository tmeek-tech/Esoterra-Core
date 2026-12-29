---
navigation:
  parent: items-blocks-machines/items-blocks-machines-index.md
  title: Quartz Fiber
  icon: quartz_fiber
  position: 110
categories:
- network infrastructure
item_ids:
- ae2:quartz_fiber
---

# The Quartz Fiber

<GameScene zoom="8" background="transparent">
<ImportStructure src="../assets/assemblies/quartz_fiber.snbt" />
<IsometricCamera yaw="195" pitch="30" />
</GameScene>

Quartz fiber goes into every [cable](cables.md), and is a part of its own as well. Put between two
[networks](../ae2-mechanics/me-network-connections.md), it shares power and nothing else, so a
[subnetwork](../ae2-mechanics/subnetworks.md) can run on the main network's power and still keep to itself. It can also stop
two cables from joining, though dyeing them different colours or a <ItemLink id="cable_anchor" /> does that for less.

It's a [cable subpart](../ae2-mechanics/cable-subparts.md).

## Making It

A Coil Winder draws <ItemLink id="quartz_glass" /> out into fiber, four from a block. With
<ItemLink id="esoterra_core:germanium_oxide" /> in the core to keep the light in, as in the cables under the sea, two blocks
make sixteen.
