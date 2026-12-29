---
navigation:
  parent: items-blocks-machines/items-blocks-machines-index.md
  title: Processors
  icon: logic_processor
  position: 010
categories:
- misc ingredients blocks
item_ids:
- ae2:logic_processor
- ae2:calculation_processor
- ae2:engineering_processor
- ae2:printed_silicon
- ae2:printed_logic_processor
- ae2:printed_calculation_processor
- ae2:printed_engineering_processor
---

# Processors

<Row>
  <ItemImage id="logic_processor" scale="4" />

  <ItemImage id="calculation_processor" scale="4" />

  <ItemImage id="engineering_processor" scale="4" />
</Row>

Nearly every [device](../ae2-mechanics/devices.md) has one of these in it: a logic processor on gold, a calculation processor
on <ItemLink id="certus_quartz_crystal" /> or an engineering processor on diamond. An <ItemLink id="inscriber" /> makes them
in three steps, with the [presses](presses.md) out of a [meteorite](../ae2-mechanics/meteorites.md). One Inscriber will do to
begin with. More can be set up to pass the work on, which makes a good first thing to automate.

## Making One

<Column gap="5">
  1.  Set an <ItemLink id="esoterra_core:etched_die" /> in its frame. The silicon is your own: grown, sawn into wafers, etched and
      cut into dies as for any other chip.

  <RecipeFor id="printed_silicon" />

  <br />

  2.  Stamp the circuit it needs.

  <Row>
    <RecipeFor id="printed_logic_processor" />

    <RecipeFor id="printed_calculation_processor" />
  </Row>

  <RecipeFor id="printed_engineering_processor" />

  <br />

  3.  Solder the two together.

  <Row>
    <RecipeFor id="logic_processor" />

    <RecipeFor id="calculation_processor" />
  </Row>

  <RecipeFor id="engineering_processor" />
</Column>
