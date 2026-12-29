---
navigation:
  parent: ae2-mechanics/ae2-mechanics-index.md
  title: Certus Growth
  icon: quartz_cluster
---

# Certus Growth

There are two ways to have more certus quartz than you brought home from the moon.

## In a Furnace

This is how real quartz is grown. Nether quartz dissolved in hot caustic soda, in a heated basin, makes
<ItemLink id="esoterra_core:water_glass_bucket" />. Pipe that into a Steel Furnace at Hot or more with some
<ItemLink id="certus_quartz_crystal" />s in it for seeds, and the quartz settles on them: two new crystals for every
250 mB, and 200 mB of the caustic soda back.

A seed lasts eight batches and then cracks, so keep a few crystals by.

## On Budding Certus

<GameScene zoom="6" background="transparent">
<ImportStructure src="../assets/assemblies/budding_certus_1.snbt" />
</GameScene>

Buds sprout from [budding certus](../items-blocks-machines/budding_certus.md) as they do from budding amethyst. A full-grown
cluster drops four <ItemLink id="certus_quartz_crystal" />s, or more with Fortune. A bud broken early drops one
<ItemLink id="certus_quartz_dust" />.

There are four grades of budding certus: Flawless, Flawed, Chipped and Damaged.

<GameScene zoom="4" background="transparent">
  <ImportStructure src="../assets/assemblies/budding_blocks.snbt" />
  <IsometricCamera yaw="195" pitch="30" />
</GameScene>

Each time a bud on it grows, the block may drop a grade, and after Damaged it's a plain block of certus. Drop that into
water with a <ItemLink id="charged_certus_quartz_crystal" /> to start it budding again.

<RecipeFor id="damaged_budding_quartz" />

Flawless ones never wear out, but they can't be made, and no pickaxe can move one, Silk Touch or not.
[Spatial storage](../ae2-mechanics/spatial-io.md) can.

Buds are slow by themselves. <ItemLink id="growth_accelerator" />s against the block hurry them along a great deal, on a
network's power or on a <ItemLink id="crank" />.

<GameScene zoom="4" background="transparent">
  <ImportStructure src="../assets/assemblies/budding_certus_2.snbt" />
  <IsometricCamera yaw="195" pitch="30" />
</GameScene>

A network can harvest them by itself: [here's how](../example-setups/simple-certus-farm.md).
