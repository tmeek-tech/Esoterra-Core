---
navigation:
  parent: example-setups/example-setups-index.md
  title: Furnace Automation
  icon: esoterra_core:kiln
---

# Furnace Automation

This uses a <ItemLink id="pattern_provider" />, so it's meant for [autocrafting](../ae2-mechanics/autocrafting.md). To keep
one furnace going by itself, a few funnels and a chest will do.

A <ItemLink id="esoterra_core:kiln" /> takes what it's to fire at the top and its fuel at a side, and lets go of what's done
at the bottom. A provider on top, an <ItemLink id="export_bus" /> on the side for fuel and an <ItemLink id="import_bus" />
underneath would do it, but that's 3 [channels](../ae2-mechanics/channels.md).

Here's how to do it with 1:

<GameScene zoom="6" interactive={true}>
  <ImportStructure src="../assets/assemblies/furnace_automation.snbt" />
  <Block id="esoterra_core:kiln" x="0" y="1" z="0" p:facing="north" />

<BoxAnnotation color="#dddddd" min="1 0 0" max="2 1 1">
        (1) Pattern Provider: turned to push one way with a certus quartz wrench, with a processing pattern for whatever you
        fire. Put the fuel in the pattern too.
  </BoxAnnotation>

<BoxAnnotation color="#dddddd" min="1 1 0" max="2 1.3 1">
        (2) Interface: as it comes.
  </BoxAnnotation>

<BoxAnnotation color="#dddddd" min="1 1 0" max="1.3 2 1">
        (3) Storage Bus #1: Filtered to coal, or whatever you burn.
        <ItemImage id="minecraft:coal" scale="2" />
  </BoxAnnotation>

<BoxAnnotation color="#dddddd" min="0 2 0" max="1 2.3 1">
        (4) Storage Bus #2: Filtered to everything but coal, with an inverter card.
        <Row><ItemImage id="minecraft:coal" scale="2" /><ItemImage id="inverter_card" scale="2" /></Row>
  </BoxAnnotation>

<DiamondAnnotation pos="4 0.5 0.5" color="#00ff00">
        To Main Network
    </DiamondAnnotation>

  <IsometricCamera yaw="195" pitch="30" />
</GameScene>

## How It Works

1. The <ItemLink id="pattern_provider" /> pushes the ingredients into the <ItemLink id="interface" />.
2. The interface is set to keep nothing, so it hands them on to its own small [network](../ae2-mechanics/subnetworks.md)'s
   storage.
3. All the storage that network has is the two <ItemLink id="storage_bus" />ses. Coal goes in at the furnace's side, and
   everything else at the top.
4. The furnace fires it, as hot as the fuel burns.
5. The hopper takes what's done back to the provider, which returns it to the main network.

## A Steel Furnace

This one's easier. Its fuel comes up a pipe from underneath, and its sides both take things in and give them back, so a
provider on one side and an <ItemLink id="import_bus" /> on another will run it.
