---
navigation:
  title: Getting Started
  position: 10
---

# Getting Started

In Esoterra this all begins on the moon. Come to it with a rocket, electricity from Power Grid and chips of your own
making, because most of what this guide builds is made from them.

Some pages still name the parts Applied Energistics uses by itself. If you see silicon, gold ingots and redstone in a
processor, read them as an <ItemLink id="esoterra_core:etched_die" />, a <ItemLink id="create:golden_sheet" /> and
<ItemLink id="esoterra_core:solder_wire" />.

## The First Trip

<GameScene zoom="4" background="transparent">
  <ImportStructure src="assets/assemblies/meteor_interior.snbt" />
</GameScene>

Three in ten of the moon's bigger craters hold a black boulder of [sky stone](items-blocks-machines/sky_stone.md), split
in two where it struck. That's a [meteorite](ae2-mechanics/meteorites.md), and there are none on Earth. Bring an iron
pickaxe or better, and take home:

* <ItemLink id="certus_quartz_crystal" />s, four from each full-grown cluster. A few are enough to
  [grow all you want](ae2-mechanics/certus-growth.md) on Earth.
* the four [presses](items-blocks-machines/presses.md) that fall out of the <ItemLink id="mysterious_cube" /> in the
  middle when you break it.
* sky stone, for an <ItemLink id="controller" /> later on.
* [budding certus](items-blocks-machines/budding_certus.md), if you have Silk Touch. Without it a block comes away a
  grade poorer. Leave the flawless ones where they are: no pickaxe can move those.

## Charging and Fluix

A <ItemLink id="charger" /> turns certus quartz into <ItemLink id="charged_certus_quartz_crystal" />s. Turn it with a
<ItemLink id="crank" />, or put a Power Grid <ItemLink id="powergrid:device_connector" /> against it and wire that up.

Charged certus, redstone and nether quartz thrown into water together become <ItemLink id="fluix_crystal" />s, which go
into every cable. A Mechanical Mixer does it by the basin. Do it on Earth, as water boils away on the moon.

## Glass, Fiber and Processors

[Quartz glass](items-blocks-machines/quartz_glass.md) takes Blazing heat or an Arc Furnace, and a Coil Winder draws it out
into [quartz fiber](items-blocks-machines/quartz_fiber.md).

The presses go into an <ItemLink id="inscriber" /> to make the three [processors](items-blocks-machines/processors.md).
Make a few of each before you go on.

## Your First ME System

ME is short for Matter Energy, and an ME system is a searchable chest that takes up next to no room. Things are kept in
[storage cells](items-blocks-machines/storage_cells.md), and the cells go in an <ItemLink id="drive" />.

<GameScene zoom="6" interactive={true}>
<ImportStructure src="assets/assemblies/tiny_me_system.snbt" />

</GameScene>

You need:

* 1x <ItemLink id="drive" />
* 1x <ItemLink id="terminal" /> or <ItemLink id="crafting_terminal" />
* 1x <ItemLink id="energy_acceptor" /> and a <ItemLink id="powergrid:device_connector" />
* A few [cables](items-blocks-machines/cables.md), glass, covered or smart, but not dense
* A few [storage cells](items-blocks-machines/storage_cells.md)

---
1.  Place the drive.
2.  Place the energy acceptor against it. Crafted by itself it changes between a whole block and a flat plate that goes on
    a cable.
3.  Put the Device Connector on the acceptor and wire it to a Power Grid generator. It gives 1 AE a tick for every volt, so
    a transformer gets more out of it.
4.  Place a cable on top of the drive, at eye level, and the terminal on that.
5.  Put the cells in the drive.
6.  Fill it with everything you own.

An <ItemLink id="energy_cell" /> anywhere on the cable keeps it running when the generator stops. A
<ItemLink id="vibration_chamber" /> makes power out of coal, but only where there's air to burn it in.

### Expanding Your Network

An <ItemLink id="export_bus" /> puts things from the network into the block it's on, and an <ItemLink id="import_bus" />
takes them out. One of each on a Millstone, and it grinds whatever you tell it to by itself.

Most [devices](ae2-mechanics/devices.md) take up a [channel](ae2-mechanics/channels.md), and a network by itself has eight.
Past that it needs an <ItemLink id="controller" />. [Smart cables](items-blocks-machines/cables.md) show how many channels
run through them, so use them while you learn how they go.
