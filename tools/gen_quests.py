#!/usr/bin/env python3
"""Writes the FTB Quests book the mod ships into src/main/resources/esoterra_core_questbook/ (0.39.0).

Taran's ask (2026-11-18): a quest book that walks through the progression but leaves the solutions to the
player. Taran's cards: the book ships inside the jar (com.mcremix.compat.QuestBook copies it into
config/ftbquests/quests when FTB Quests has no book there yet), each quest gives the idea and not the recipe,
quests give no rewards, and every quest in a chapter shows from the start, locked until the ones before it
are done.

The book lives in this file as data; run it from the project root after any change:
    python3 tools/gen_quests.py
Ids come from each chapter's and quest's key, so they stay put between versions and players keep their
progress when the book updates. Renaming a key gives that quest a new id (and loses its progress); a quest moved to
another chapter names the one it left with was=, and keeps its id.

Text: {Warm}, {Hot}, {Searing}, {Blazing} and {Cold} become the heat words in their colours, and a paragraph
starting with "@" is a grey pointer to Ponder, a tooltip or the goggles.

Voice (Taran, 2026-11-22, 0.39.1): short, plain and a little playful. Say what to make and why it works, leave out
what JEI, a tooltip, the chapter or the quest's own title already says, and keep any aside to a few words, never a
joke for its own sake.

0.94.0 (Taran, 2026-12-03): the ruins chapter is gone; decor, dyes and the off-roader share a chapter; turning and
cooling share one laid out as tips, none waiting on another, each opened by the quest elsewhere that makes it worth
knowing; Molten Metal's quests went to the Hearth, Bloom Iron and the tips. A mechanic gets a line or two and Ponder
has the rest, and some quests end on the real thing behind them. Check a fact before it goes in.

0.96.0 (Taran, 2026-12-03: "make all the fun facts in the quest book relevant and not thrown in awkwardly"): a
real-world note goes inside the line about the thing it explains, its name, how it's made or why the game works
that way, never tacked on by itself; a note that explains nothing in its quest is cut. Leave out steps nobody needs
telling (dig for it, climb in, place four).

0.98.0 (Taran, 2026-12-04: "Put everything in categories that make sense and make sure dependent quests are true
dependencies. If it's not obvious from JEI then give a brief explanation of why the previous quest allows the current
one."): each quest sits in the chapter it's about (Electrolysis and Acids are chapters of their own; vacuum sealing
and silicon are Electricity's, the casting the Hearth's), and a quest depends only on the quests that give it
something it needs: an ingredient, the machine that makes it, the heat it takes, or the reason it works. Where JEI
doesn't show that link, the quest says why in a few words. Real-world notes keep the dates and the history but drop
names players won't know, keeping only a name on the thing (Bessemer) or one everyone knows (Apollo, Goodyear). And
no quest mentions JEI (Taran: "Don't mention JEI in any of the quests. Assume the player already knows how to use
JEI.").

0.112.0 (Taran, 2026-12-09: "Can you add a beehive oven for smelting anything above hot?"): a Furnace's own fire stops at
Hot, so the Searing milestone is the Beehive Oven (its key kept), opened by Coal Coke or the Bellows, either of which
gets an oven Searing; the quests about coke, the Bellows, the crucible, steam and blister steel follow it.

0.113.0 (Taran's card, 2026-12-09: the oven built of "Fire bricks, a new block"): Fire Bricks sit between the fuel and
the oven, opened by Coal Coke or the Bellows (a fire that burns Searing wants an oven to burn in) and opening the Beehive
Oven, which is built of them; the Hearth's quests from the oven on move a column right to make room.

0.102.0 (Taran, 2026-12-05: "Can you put all the quests about the new Create mechanics into other chapters where they
fit naturally? Also go ahead and tweak the mechanics if it fits the modpack's progression better."): the Turning, Heat
and Cooling chapter is gone, each of its quests sitting where a player first meets what it's about. The Hearth takes
the Bellows (wood, leather and clay since 0.102.0, a second road to Searing beside Coal Coke), the supports and their
limits, Andesite Alloy, Copper Parts and Weathering; Bloom Iron what the press opens (Iron Parts, the goggles, Machines
in Every Metal, Bits and Blades, pipes and steam); Steel its 512 RPM; Aluminium its friction heat and cooling.

0.107.0 (Taran, 2026-12-07: "Can you expand on the real world references in the quest book to make them sound
interesting and well researched?"): each real-world note carries the detail that makes it worth reading, a number, a
date or what actually happened (the Vikings' ironworks in Newfoundland, Congress nearly painting the Statue of Liberty,
the cutlers who refused crucible steel, the Washington Monument's aluminium tip, neon lights from an air plant's
leftovers), still inside the sentence about what it explains, checked against a source first, and with no names
players won't know. A quest with no real-world note still has none: a note is only added where one was.

0.120.0 (Taran, 2026-12-10: the modpack's goal is to collect every element on the periodic table): the last chapter is
the Periodic Table, a square per element laid out as the table from tools/elements.py, ticked off by holding any pure
form of the element (a hidden advancement per element, gen_elements). Only elements some road in the game reaches are
quests; the rest are faint pictures of their squares until a version adds their source.

0.138.0 (Taran, 2026-12-14: "Can you move the quests in some of the shorter quest chapters into other chapters?"): the
five chapters under ten quests are folded into the ones they fit, leaving 18. The Steel Furnace is Steel's, beside the
Steel Casing both its machines open from; the Steel Column is Tar, Spirit and Glass's, under the still it scales up;
Crude Oil and Liquid Air share Oil and Air, the two mixtures split by boiling point; and Titanium shares a chapter with
Aluminium, the two late metals, titanium's row under aluminium's. A moved quest keeps its key, its text, what it
depends on and, through was=, its id, so progress made before the move carries over.

0.161.0 (Taran, 2026-12-28: element caves for Esoterra: Depths, "I don't want to make it required but assume depths will be
played alongside this mod"): two books. Where that mod's caves of single elements are, their minerals are found and worked
otherwise than in a game without them, so the quests about them say so: Chapter.caves gives what a quest says there, and a
quest with caves_only is in that book alone. The chapters that differ go into with_element_caves/, and the mod installs the
book for the game it is in (compat/QuestBook). A quest keeps its id in both, so progress carries over from one to the
other.

0.165.0 (Taran, 2026-12-29: "Can you add Applied Energistics to the modpack? Add quests for it to the quest book"): that mod
is optional too, so a chapter with energistics=True is in the book only where it is. It goes into with_energistics/, to be
added to either book, and no other chapter's quests may lean on its.

0.166.0 (Taran, 2026-12-29: "Make the presses photo masks instead, remove the inscriber, and make the processors crafted
using different semiconductor materials"): that chapter stands on its three processors, one to a crystal. Silicon's logic
is all a first network needs, and gallium arsenide's and silicon carbide's each open a row of what comes after it. The
quests for the Inscriber, its circuits and the fluid cells went with them.

0.169.0 (Taran, 2026-12-31: "Can you make sphalerite the only mineral that comes out of sphalerite ore? Give the secondary
minerals their own ores"): an ore gives one mineral and nothing else, so the quests that start from a mineral that used to
turn up in another's ore say where it lies, and no longer wait on that other ore's quest (bismuth, tungsten, molybdenum,
tellurium and hydrofluoric acid; the heavy sand waits on Real Ores, as the pegmatites do).

0.170.0 (Taran, 2026-12-31: "Are you able to make the useless ores like a treasure hunt? Maybe give them things that
indicate their presence and finding them should feel like a satisfying discovery"): eight minerals lie in crystal pockets
now, at the end of a trail of clues, so the Hearth has a quest for following one to its first pocket, which the quests that
start from those minerals wait on, and an optional one for all eight. Each of their quests says which lands its mineral lies
under, and leaves the clues to that one.
"""

import hashlib
import os
import re
import sys

OUT = os.path.join('src', 'main', 'resources', 'esoterra_core_questbook')
CAVES = 'with_element_caves'  # the folder of what the book has instead with Esoterra: Depths' caves (QuestBook.CAVES)
ENERGISTICS = 'with_energistics'  # and of what it has besides with Applied Energistics (QuestBook.ENERGISTICS)
SPACING = 1.75  # grid units between neighbouring quests

HEAT = {
	'{Cold}': '&3Cold&r',
	'{Warm}': '&eWarm&r',
	'{Hot}': '&6Hot&r',
	'{Searing}': '&cSearing&r',
	'{Blazing}': '&bBlazing&r',
}


def legacy(s):
	"""
	Text with the game's own formatting codes for a picture's hover text, which FTB Quests shows as it is (each line
	as a translation key that falls back to itself) where quest text has its &-codes read.
	"""
	return re.sub('&([0-9a-fk-or])', '\u00a7\\1', s)


def make_id(*parts):
	# salted with the mod's id before 0.95.0, mcremix, so quest ids (and the progress saved against them) stay put
	h = int(hashlib.sha1(':'.join(('mcremix',) + parts).encode()).hexdigest()[:16], 16) & 0x7FFFFFFFFFFFFFFF
	return '%016X' % (h or 1)


class Long(int):
	pass


class Byte(int):
	pass


def text(s):
	for k, v in HEAT.items():
		s = s.replace(k, v)
	if '{' in s:
		raise SystemExit('unknown markup in: ' + s)
	return s


def paragraphs(ps):
	out = []
	for p in ps:
		if out:
			out.append('')
		out.append('&7' + text(p[1:].strip()) + '&r' if p.startswith('@') else text(p))
	return out


# ---- tasks

def item(id_, count=1):
	t = {'type': 'item', 'item': id_}
	if count != 1:
		t['count'] = Long(count)
	return t


def look(state, title, icon):
	"""An observation task: look at a block in this state (block[prop=value,...])."""
	return {'type': 'observation', 'observe_type': 2, 'to_observe': state, 'timer': Long(10), 'title': title, 'icon': icon}


def look_tag(tag, title, icon):
	"""An observation task: look at any block in this tag (named with its #)."""
	assert tag.startswith('#'), tag
	return {'type': 'observation', 'observe_type': 1, 'to_observe': tag, 'timer': Long(10), 'title': title, 'icon': icon}


def stat(stat, value, title, icon):
	"""A statistic task: one of the game's own counts (Stats.CUSTOM) reaching a value."""
	return {'type': 'stat', 'stat': stat, 'value': value, 'title': title, 'icon': icon}


def check(title='Got it'):
	return {'type': 'checkmark', 'title': title}


def dimension(dim, title, icon):
	"""Be in this dimension: done the moment you arrive."""
	return {'type': 'dimension', 'dimension': dim, 'title': title, 'icon': icon}


# ---- chapters and quests

CHAPTERS = []


class Chapter:
	def __init__(self, key, title, subtitle, icon, side=False, spacing=SPACING, energistics=False):
		"""energistics: only in the book of a game with Applied Energistics (0.165.0)."""
		self.key, self.title, self.subtitle, self.icon, self.side = key, title, subtitle, icon, side
		self.spacing = spacing
		self.energistics = energistics
		self.quests = []
		self.images = []
		CHAPTERS.append(self)

	def q(self, key, x, y, title, subtitle, desc, tasks, deps=(), icon=None, shape=None, size=None, optional=False,
			any_dep=False, icon_scale=None, was=None, caves_only=False):
		"""
		A quest; with any_dep, any one of its dependencies done opens it (two ways to the same thing, 0.71.0). was names
		the chapter a quest sat in before it moved here (0.138.0): its id and its tasks' still come from that chapter's
		key, so progress made before the move carries over. caves_only: only in the book for a game with Esoterra: Depths'
		element caves (0.161.0).
		"""
		self.quests.append(dict(key=key, x=x, y=y, title=title, subtitle=subtitle, desc=desc, tasks=tasks,
			deps=list(deps), icon=icon, shape=shape, size=size, optional=optional, any_dep=any_dep,
			icon_scale=icon_scale, was=was, caves_only=caves_only, caves=None))

	def caves(self, key, swap=(), more=(), **changes):
		"""
		What a quest has instead where there are element caves (0.161.0): any of q's arguments by name, or, for a line or
		two, words swapped for others all through its text (swap, pairs of them) and paragraphs after it, before its grey
		pointers (more).
		"""
		q = next(q for q in self.quests if q['key'] == key)
		if q['caves'] is not None or q['caves_only'] or 'desc' in changes and (swap or more):
			raise SystemExit('%s:%s says what it has with the caves twice' % (self.key, key))
		if swap or more:
			desc = list(q['desc'])
			for old, new in swap:
				if not any(old in p for p in desc):
					raise SystemExit('%s:%s has no "%s" to swap' % (self.key, key, old))
				desc = [p.replace(old, new) for p in desc]
			end = next((i for i, p in enumerate(desc) if p.startswith('@')), len(desc))
			changes['desc'] = desc[:end] + list(more) + desc[end:]
		unknown = set(changes) - set(q)
		if unknown:
			raise SystemExit('%s:%s has no %s' % (self.key, key, unknown))
		q['caves'] = changes

	def image(self, x, y, size, image, alpha=255, hover=(), click=None):
		"""
		A picture drawn in the chapter, centred on (x, y) in the chapter's grid, not a quest (0.120.0). FTB Quests shows
		a picture's hover text only if clicking it does something, so a picture with hover text opens a quest of the
		chapter, click, when clicked.
		"""
		if hover and not click:
			raise SystemExit('%s: a picture with hover text needs a quest to open, or its text never shows' % self.key)
		self.images.append(dict(x=x, y=y, size=size, image=image, alpha=alpha, hover=list(hover), click=click))


MILESTONE = dict(shape='hexagon', size=1.5)

# ---------------------------------------------------------------- 1. The Hearth
# fire, the heat scale, the crucible and pouring (Molten Metal's first half, 0.94.0) and brass; since 0.98.0 copper
# has a quest of its own, and the casting (sand molds, the big crucible) sits here beside the crucible. Since 0.102.0
# the first turning is here too: the Bellows between Hot and Searing, with the supports along the top row, and
# Andesite Alloy, Copper Parts and Weathering beside the metals they're made of
c = Chapter('hearth', 'The Hearth', 'Everything starts with fire', 'esoterra_core:kiln')
c.q('welcome', 0, 0, 'Welcome to Esoterra', 'How this book works', [
	"This book runs from your first fire to the moon. A quest opens once the ones it needs are done, and says what to "
	"make and why it works, never how to build it. That part's yours.",
	"The goal is every element on the periodic table. Hold any element in a pure form and its square in the last "
	"chapter, the Periodic Table, ticks itself off.",
	"Ponder has the details: hover over an item and hold W. Engineer's Goggles show what a placed block is doing.",
], [check()], icon='minecraft:writable_book', **MILESTONE)
c.q('flint', 1, 0, 'Flint Tools', 'Wood and stone are out', [
	"Wooden and stone tools are gone, and fists won't break logs. Flint turns up in gravel and lies loose in caves "
	"just under the ground. Knap it on any stone, and make the hatchet first: it crafts in your inventory, and broken "
	"leaves drop its stick.",
	"Flint is quick but brittle, so pack spares. Later, a Millstone turns gravel into flint every time.",
	"@Ponder: flint.",
], [item('esoterra_core:flint_pickaxe')], deps=['welcome'])
c.q('ores', 1, 1, 'Real Ores', 'A few big bodies, not specks everywhere', [
	"Iron, copper, zinc, tin, lead, gold, coal, lapis and diamonds come from real minerals now, in a few big ore "
	"bodies that take on the rock they run through. Coal lies in flat seams, lapis in lenses of white marble, diamonds "
	"in pipes of dark kimberlite.",
	"Nothing on the surface gives one away. A shovel turns up tin pebbles under some rivers, and bog iron in swamp "
	"mud, which kept the Vikings in iron: a thousand years ago they smelted it in Newfoundland, at North America's "
	"first known ironworks. Gold quartz and diamonds want an iron pickaxe.",
	"@An ore gives one mineral and nothing else, and each mineral's tooltip says where it's found.",
], [check()], deps=['flint'], icon='esoterra_core:hematite')
c.q('campfire', 2, -1, 'Food Goes on the Fire', "Vanilla's furnaces have gone cold", [
	"Vanilla's furnace, smoker and blast furnace have gone cold: no menus, no smelting.",
	"Cook on a campfire. It goes down unlit, so hold use on it with a stick and rub until it catches. It burns "
	"half a day, and nobody tends it while you sleep: toss a log on to keep it going. Later, an Encased Fan blowing "
	"through fire smokes food in bulk.",
], [item('minecraft:campfire')], deps=['flint'])
c.q('furnace', 2, 0, 'The Furnace', 'No menu, and a cut-open front', [
	"The furnace recipe now makes the Furnace, and it has no menu. Click things to fire into the upper chamber and "
	"fuel into the firebox. Hoppers and funnels work it too. It won't take food.",
	"@Ponder: the Furnace.",
], [item('esoterra_core:kiln')], deps=['flint'])
c.q('light', 3, 1, 'Light It', 'Fuel waits for a flame', [
	"Fuel doesn't light itself. Rub a stick on it, holding use, until it catches; flint and steel does it in one "
	"strike, once you have iron.",
	"Once lit, it burns all its fuel, work or no work, so load it when you mean it. A shovel puts it out and keeps the "
	"fuel. Heat from the block underneath needs no lighting.",
], [look('esoterra_core:kiln[lit=true]', 'Look at a lit Furnace', 'minecraft:flint_and_steel')], deps=['furnace'])
c.q('charcoal', 3, 0, 'Warm: Charcoal', 'One scale for every fire', [
	"Every fire sits on one scale: {Warm}, {Hot}, {Searing}, {Blazing}. Each recipe has a minimum, and every level "
	"above it halves the time.",
	"Wood burns {Warm}, as does a campfire or magma block under the Furnace: enough to char logs and bake clay into "
	"bricks and terracotta. A Furnace on a campfire stays {Warm} for free, as long as you keep the campfire fed.",
], [item('minecraft:charcoal')], deps=['furnace'])
c.q('hot', 4, 0, 'Hot: Glass and Roasting', 'Charcoal and coal burn Hot', [
	"Charcoal and coal burn {Hot}, as does fire or lava under the Furnace: enough for glass, smooth stone and bronze.",
	"No ore fires into an ingot any more: metal melts in a crucible and is poured. Brassy chalcopyrite roasts {Hot} "
	"into copper matte first, fuming sulfur dioxide, and what the Furnace can't hold sinks round it, choking. Roast "
	"outdoors, or pipe it off.",
], [item('minecraft:glass')], deps=['charcoal', 'light'])
c.q('crucible', 4, 1, 'The Crucible', 'Melting by the heat below', [
	"Clay shaped like a pot and fired {Hot} becomes a crucible. It melts what goes in by the heat underneath, a lit "
	"Furnace or a Beehive Oven's top as hot as it burns: tin and lead at {Warm}, zinc at {Hot}, copper and gold at "
	"{Searing}, iron and steel only at {Blazing}.",
	"Ores melt too, some hotter than their metal, and metals that meet inside alloy. Old tools melt for half the metal "
	"that went into them.",
	"@Ponder: the crucible.",
], [item('esoterra_core:crucible')], deps=['hot'])
c.q('pour', 5, 1, 'Pouring', 'Tip it with a crank', [
	"Turn a crucible's shaft and it tips, pouring onto whatever's in front. A hand crank of stone does it, no iron "
	"needed.",
	"On the ground, metal sets as rough metal, and a pickaxe breaks it back into ingots and nuggets. Messy, but it "
	"works. Aim carefully.",
	"@Ponder: the crucible.",
], [item('create:hand_crank')], deps=['crucible'])
c.q('tin_lead', 5, 2, 'Tin and Lead', 'Soft metals from heavy ores', [
	"Cassiterite melts {Hot} into tin. Galena roasts {Hot} into litharge first, fuming like chalcopyrite, and the "
	"litharge melts {Hot} into lead.",
	"Neither does much alone: tin hardens copper into bronze, and with lead makes solder.",
], [item('esoterra_core:tin_ingot'), item('esoterra_core:lead_ingot')], deps=['pour'])
c.q('coke', 5, 0, 'Coal Coke', 'Coal baked hotter', [
	"Fire coal at {Hot} and it cokes into Coal Coke, which lasts twice as long and burns {Searing} in a Beehive Oven, "
	"the heat iron needs. Iron was first smelted with coke in 1709, so ironworks no longer had to eat forests: a "
	"furnace on charcoal could clear a square kilometre of woodland a year.",
	"Coking also leaves coal tar in a tank inside the Furnace. Past a bucket it burns off at the chimney, so ignore it "
	"for now. Later, that black goo is one of the most useful things you make.",
], [item('esoterra_core:coal_coke')], deps=['hot'])
# the Bellows (0.102.0: wood, leather and clay, no andesite alloy) fans charcoal to Searing, a second road there
c.q('bellows', 5, -1, 'The Bellows', 'One level hotter', [
	"A turning Bellows blows into whatever its nozzle faces. A fire it fans burns a level hotter, and its fuel twice as "
	"fast: a Furnace's up to {Hot}, so a fanned campfire under one makes it {Hot} for free, and a Beehive Oven's up to "
	"{Searing}, blown into its footing.",
	"So in an oven charcoal reaches {Searing} with no coke at all, hot enough to melt copper, as Egyptian smiths knew: "
	"a tomb painting 3,500 years old shows them heating a crucible on leather bellows, each worker rocking from one "
	"bag to the other and pulling the empty one up by a string.",
	"Turn it with a hand crank, or a water wheel, which takes a wooden shaft and no andesite alloy.",
	"@Ponder: the Bellows.",
], [item('esoterra_core:bellows')], deps=['hot'])
# since 0.112.0 a Furnace's own fire stops at Hot: Searing is the Beehive Oven's, on coke or charcoal under a Bellows,
# and since 0.113.0 the oven is built of Fire Bricks: coke or the Bellows opens Fire Bricks (a fire that burns Searing
# wants something to burn in), and Fire Bricks the oven (the key is kept, so Bloom Iron and the alloys still hang off it)
c.q('fire_bricks', 6, 0, 'Fire Bricks', 'Somewhere to burn it', [
	"Coal Coke and a fanned fire both burn {Searing}, but a Furnace's own fire stops at {Hot}. Searing work needs a "
	"Beehive Oven, and that's built of Fire Bricks.",
	"Their clay lies a block thick under every coal seam. Miners call it seat earth, because the coal sits on it: it "
	"was the swamp's soil 300 million years ago, and it still holds the roots of club-moss trees forty metres tall. "
	"Growing, they drew out of it the minerals that make ordinary clay slump in a fire, which is why it fires into "
	"brick that takes the heat.",
	"Fire its balls {Hot}. Four bricks make a block.",
], [item('esoterra_core:fire_bricks')], deps=['coke', 'bellows'], any_dep=True)
c.q('searing', 7, 0, 'The Beehive Oven', 'Searing, the heat iron needs', [
	"A Furnace's own fire stops at {Hot}. For {Searing}, lay thirty-two Fire Bricks: a footing, then three rings round "
	"a hollow middle, the lowest with a gap in front for its door. Burn Coal Coke in its firebox, or charcoal with a "
	"Bellows blowing into its footing.",
	"Its brickwork takes about half a minute to warm each level, and holds the heat long after the fire's out. Sixteen "
	"pieces fire at once, and coal charged into a {Hot} oven cokes on its own gas, as in the ovens that once lined "
	"Pennsylvania's coalfields: 38,000 of them in one district in 1913, making half of America's coke.",
	"{Searing} is where copper, iron, steel and brass begin. A basin on its chimney mouth counts as heated and a boiler "
	"boils. A fed Blaze Burner or soul fire under a Furnace gives {Searing} too.",
	"@Ponder: the Beehive Oven. Goggles show how hot its brickwork is and how long till the next level.",
], [look('esoterra_core:beehive_oven[heat=3]', 'Look at a Searing Beehive Oven', 'esoterra_core:beehive_oven')],
	deps=['fire_bricks'], icon='esoterra_core:beehive_oven', **MILESTONE)
c.q('copper', 7, 1, 'Copper', 'The first metal machines want', [
	"Copper melts at {Searing}. Native copper and malachite go into the crucible as they are, chalcopyrite once it's "
	"roasted into matte.",
	"It's what fast shafts, casings, pipes and Power Grid's wire are made of.",
], [item('minecraft:copper_ingot')], deps=['pour', 'searing'])
c.q('bronze', 7, 2, 'Bronze', 'The first alloy, before iron', [
	"Three copper to one tin, packed in clay as a bronze mix and fired {Hot}, come out as four bronze ingots, and the "
	"crucible alloys them too. Tin is the precious part: Bronze Age traders carried it thousands of kilometres, and "
	"wrecks off Israel over 3,000 years old held tin mined in Britain.",
	"Bronze tools last three times as long as flint, and there's a sword. Gold quartz and diamonds still want iron.",
], [item('esoterra_core:bronze_pickaxe')], deps=['tin_lead', 'copper'], icon='esoterra_core:bronze_ingot')
c.q('brass', 8, 1, 'Brass', 'Copper and zinc, melted together', [
	"Melt copper and zinc in one crucible at {Searing} and pour brass, which is more than real smiths could do for "
	"centuries: zinc boils at 907 °C, before copper even melts, so they soaked zinc vapour into hot copper instead, "
	"which is how Rome made its brass coins.",
	"Zinc comes from sphalerite: roast it {Hot} into zinc calcine, which melts {Searing}. You'll want brass for "
	"Mechanical Crafters, which come in nothing else.",
], [item('create:brass_ingot')], deps=['copper'])
# Create's own tier (0.102.0, from Turning, Heat and Cooling): its iron or zinc both come out of a Searing fire
c.q('alloy', 8, 0, 'Andesite Alloy', "Create's own tier, steady and slow", [
	"Create's own shafts, cogs, gearboxes and machines are the andesite tier. They never weather and their shafts take "
	"any load, but their supports top out at 128 RPM.",
	"Slow, sturdy and maintenance-free: the workhorse for heavy machines all game. The iron or zinc it takes both want "
	"a {Searing} fire.",
], [item('create:andesite_alloy')], deps=['searing'])
# the supports (0.102.0, from Turning, Heat and Cooling): they matter once something is turned from further off, the
# Bellows from a water wheel or the first andesite machine, whichever comes first
c.q('support', 7, -1, 'Shafts Need Holding', 'Every part turns in a support', [
	"Carrying a turn to a Bellows or a machine takes shafts and cogs, and they don't float any more. Each needs a "
	"support: a machine, gearbox, casing, or a bracket bolted to something solid. Engines and water wheels drive but "
	"hold nothing.",
	"A support holds the parts in line with it as far as their material reaches: two blocks for wood and brass, four "
	"for andesite, copper and iron, six for steel and up.",
	"@Ponder: any shaft, bracket or casing.",
], [check()], deps=['bellows', 'alloy'], any_dep=True, icon='create:shaft')
c.q('limits', 8, -1, 'Stability and Strength', 'Speed breaks supports, load breaks shafts', [
	"Stability is how fast a material's supports can turn. Strength is how much load its shafts and cogs carry. A part "
	"turns as fast as its supports allow, whatever it's made of.",
	"Too fast and a support grinds, then drops. Too much load and a shaft wobbles, then snaps. Tooltips show both, and "
	"goggles give the numbers.",
	"@Ponder: any shaft or cog.",
], [check()], deps=['support'], icon='create:stressometer')
c.q('wood', 9, -1, 'Wood Is the Fuse', 'The cheapest parts give way first', [
	"Wooden parts come in every wood for next to nothing, and they're the weakest: supports stop at 64 RPM, and the "
	"shafts carry less load than anything else.",
	"So put a wooden shaft between an engine and a risky machine. When the machine gets greedy, the wood snaps first. "
	"Real machines do the same with shear pins: when a snowblower swallows a rock, a cheap pin snaps and the gearbox "
	"lives.",
], [look_tag('#esoterra_core:wooden_shafts', 'Look at a wooden shaft', 'esoterra_core:oak_shaft')], deps=['limits'],
	optional=True)
# copper's parts and weathering (0.102.0, from Turning, Heat and Cooling), under the copper they're made of
c.q('copper_parts', 8, 2, 'Copper Parts', 'Full speed, light duty', [
	"Copper supports spin to 256 RPM, twice andesite, but copper shafts and cogs only carry light loads. It's your "
	"early road to full speed.",
	"Copper gearboxes, clutches, gearshifts and chain drives are built on Create's copper casing.",
], [item('esoterra_core:copper_shaft')], deps=['copper'])
c.q('weathering', 9, 2, 'Weathering', 'Fast, and never quite all the way', [
	"Copper weathers within a day, anywhere, which took the Statue of Liberty about twenty years. In 1906 Congress "
	"voted money to paint it, until the public protested and engineers found the green was protecting the copper. Iron "
	"only rusts while wet, so indoor machines stay clean. Each block stops at a stage of its own, and every stage adds "
	"a little friction at a support.",
	"Honeycomb seals a block as it is, and an axe scrapes it back a stage.",
], [item('minecraft:honeycomb')], deps=['copper_parts'], optional=True)
# the casting (0.98.0 moved it here from Bloom Iron): molds need the press, so they open with it
c.q('molds', 4, 2, 'Sand Molds', 'Tip it into sand', [
	"A press in a basin rams sand round an ingot or block to make a mold. Set one under a crucible's lip, or on a "
	"depot or belt: a full mold sets in two seconds and the casting breaks out clean.",
	"A crucible pours into a tank, a basin or another crucible too.",
	"@Ponder: the crucible.",
], [item('esoterra_core:sand_ingot_mold')], deps=['pour', 'bloom_iron:press'])
c.q('big', 3, 2, 'The Big Crucible', 'Twenty-seven as one', [
	"Twenty-seven crucibles in a 3x3x3 cube join into one big crucible. Heat all nine columns and it melts and pours "
	"nine times as fast. Tipping it takes real muscle.",
], [look('esoterra_core:crucible[formed=true]', 'Look at a big crucible', 'esoterra_core:crucible')], deps=['crucible'],
	optional=True)
# (0.121.0) the old metals, the element goal's first stage, along the row under the crucible's: antimony cast from what
# the crucible frees (molds: a sand mold casts it), bismuth poured into a basin to grow (molds: a crucible pours into a
# basin), and silver out of the lead tin_lead makes
c.q('antimony', 3, 3, 'Antimony', 'Iron takes the sulfur', [
	"Stibnite's long steel-grey blades fill crystal pockets under forests, taiga, plains and swamps. Melt it {Hot} in a "
	"crucible with iron nuggets and the iron takes its sulfur, leaving antimony to cast: Isaac Newton made it the same "
	"way for his alchemy.",
], [item('esoterra_core:antimony_ingot')], deps=['molds', 'float'])
c.q('bismuth', 4, 3, 'Bismuth', 'A crystal in steps', [
	"Native bismuth is the metal just as the ground made it, grown into silver-pink feathers in crystal pockets under "
	"hills, mountains and taiga. It melts {Warm}.",
	"Pour it into a basin with no heat and nothing working it and it sets slowly, into a stepped crystal coloured like "
	"a soap bubble by a film of oxide.",
], [item('esoterra_core:bismuth_crystal')], deps=['molds', 'float'])
# (0.170.0) the crystal pockets, where eight minerals of the elements' lie (gen_pockets): below the two of them that a
# crucible is enough for
c.q('float', 3, 4, 'Crystal Pockets', 'Loose crystals point uphill', [
	"Eight minerals keep to crystal pockets, sealed rooms grown over with them. Where a pocket's vein reaches the surface, "
	"the weather breaks crystals off and they roll downhill. Prospectors call them float, and follow them uphill to where "
	"they lie thickest: a stained outcrop, with a thread of rock leading down from it.",
	"Dig after the thread. Rock near a pocket rings when it breaks, higher the closer you are.",
	"@Underground, stains and loose crystals mean a pocket is within twenty blocks. Each of the eight minerals' tooltips "
	"says which lands it lies under.",
], [{'type': 'advancement', 'advancement': 'esoterra_core:pockets/any', 'criterion': '', 'title': 'Open a crystal pocket',
	'icon': 'esoterra_core:celestine_cluster'}], deps=['ores'], icon='esoterra_core:celestine_cluster')
c.q('octave', 4, 4, 'The Full Octave', 'One pocket of each', [
	"The finest crystal in a pocket is its showpiece, and it rings a note when it's struck, used or powered by redstone. "
	"The heavier the mineral, the lower the note, so one of each makes a scale.",
], [{'type': 'advancement', 'advancement': 'esoterra_core:pockets/all', 'criterion': '',
	'title': 'Open a pocket of each of the eight minerals', 'icon': 'esoterra_core:barite_showpiece'}],
	deps=['float'], icon='esoterra_core:barite_showpiece', optional=True)
c.q('silver', 5, 3, 'Silver from Lead', 'Soak the lead away', [
	"Galena's lead carries a little silver. Fire bones {Hot} into bone ash and press it into a Cupel, set that on "
	"anything {Searing}, and pour or pipe in molten lead: the lead burns to litharge and soaks into the cupel, leaving "
	"a bead of silver, as silver has been won for over 5,000 years.",
	"The bead flashes as the last of the lead goes, as an assayer's bead can. An empty hand or a funnel takes it.",
	"@Ponder: the Cupel.",
], [item('esoterra_core:silver_nugget')], deps=['tin_lead'])

# ---------------------------------------------------------------- 2. Bloom Iron
# the casting went to the Hearth in 0.98.0. Since 0.102.0 what iron and the press open sits here too: drills by the
# iron, and round the press the metal casings, the goggles, pipes and steam
c = Chapter('bloom_iron', 'Bloom Iron', 'Iron is struck, not smelted', 'esoterra_core:iron_bloom')
c.q('bloom', 0, 0, "Iron Ore Won't Smelt", 'Fire it into a bloom', [
	"Iron ore no longer smelts into ingots. Fire bog iron, hematite or magnetite at {Searing} for a glowing Iron "
	"Bloom: spongy iron full of slag that has to be beaten out, the way bloomeries made iron for thousands of years "
	"before the blast furnace, at about 1,200 °C, well short of the 1,538 it takes to melt iron.",
	"@Ponder: the iron bloom.",
], [item('esoterra_core:iron_bloom')], deps=['hearth:searing'])
c.q('stone_anvil', 0, 1, 'A Stone Anvil', 'Strike before you have iron', [
	"Your first blooms meet a Stone Anvil: four strikes a bloom. It cracks as you work and crumbles after about "
	"fifteen. No menu, no repairs: it's a rock you hit things on.",
], [item('esoterra_core:stone_anvil')], deps=['hearth:hot'])
c.q('iron', 1, 0, 'Iron', 'An ingot, and sometimes slag', [
	"Each bloom gives an ingot, and half the time a lump of slag. An iron anvil lasts about a hundred blooms, and a "
	"Mechanical Press takes the hammer out of your hands for good.",
	"Fire ore at {Blazing} and it gives two blooms for one.",
], [item('minecraft:iron_ingot')], deps=['bloom', 'stone_anvil'], **MILESTONE)
c.q('slag', 2, -1, 'Slag', 'Waste worth keeping', [
	"Don't bin it: steelworks really did sell their slag to farmers, over two million tonnes a year by 1906, and here "
	"it fertilises like bone meal. Washing it with an Encased Fan gives back iron nuggets and gravel, and later a "
	"Power Grid electromagnet pulls more iron out of it.",
], [item('esoterra_core:slag')], deps=['iron'], optional=True)
c.q('press', 2, 0, 'The Mechanical Press', 'Strikes, presses and beats', [
	"The press costs a block of iron. It strikes blooms, presses ingots into sheets, and later it's the only thing "
	"that beats blister steel into steel.",
], [item('create:mechanical_press')], deps=['iron', 'hearth:alloy'])
# from Turning, Heat and Cooling (0.102.0): what iron and the press's sheets open
c.q('drill', 1, 1, 'Bits and Blades', 'The body sets the speed, the bits what it cuts', [
	"Drills and saws come with iron bits or an iron blade, cutting what an iron pickaxe or axe would. Use stone, gold "
	"or diamond ones on a placed machine to swap them in.",
	"Gold cuts fastest for half the stress but balks at iron, copper and lapis ore, and only diamond gets through "
	"obsidian. A drill that can't cut a block throws sparks.",
	"@Ponder: any drill bits or saw blade.",
], [item('create:mechanical_drill')], deps=['iron', 'hearth:alloy'])
c.q('iron_parts', 3, 0, 'Iron Parts', 'Full speed, any load', [
	"Iron supports spin to 256 RPM like copper's, but iron shafts and cogs take any load. The price: iron supports are "
	"a little heavier to turn.",
	"Iron Casing, made from iron sheet, is the base for iron gearboxes, clutches, gearshifts, chain drives and "
	"machines.",
], [item('esoterra_core:iron_casing')], deps=['press'])
c.q('machines', 3, -1, 'Machines in Every Metal', 'Swap the casing, swap the tier', [
	"Create's press, mixer, millstone, fan, saw, drill, deployer and arm also come in copper, iron, steel, aluminium "
	"and titanium, each held to its metal's top speed.",
	"Use a casing on a placed machine to change its metal, up or down. The old casing pops out.",
	"@Ponder: any machine.",
], [item('create:copper_casing')], deps=['press', 'hearth:copper'])
c.q('goggles', 3, 1, "Engineer's Goggles", 'See what a block is doing', [
	"Goggles show what a placed block is up to: each part's material, what holds it and its limits, a Furnace's heat "
	"and fuel, what a machine is waiting for.",
	"Their lenses sit in gold sheet, and sheets come only off a press.",
], [item('create:goggles')], deps=['press'])
c.q('pipes', 2, 1, 'Every Pipe Has a Ceiling', 'Fluids are hot or cold too', [
	"Fluids sit on the fire scale too: water is {Cold}, lava {Hot}, molten metal as hot as it melts. Brass, copper and "
	"iron pipes take up to {Hot}, steel {Searing}, aluminium only {Warm} and PVC only {Cold}. Past its ceiling, a part "
	"glows, then bursts or melts.",
	"Plain pipes only join pipes of their own metal; pumps, valves and smart pipes join anything. Tanks of different "
	"metals never join.",
	"@Tooltips say how hot a fluid each part takes.",
], [item('create:mechanical_pump')], deps=['press', 'hearth:copper'])
c.q('boiler', 3, 2, 'Steam from Fire', 'A fire under a boiler', [
	"A Furnace's own fire only keeps a boiler on it simmering. A Beehive Oven boils one on its chimney mouth once it's "
	"{Searing}, like a fed Blaze Burner. Heat from under a Furnace passes up as it is.",
	"Pump it water, and steam power needs no trip to the Nether. Brass, iron and steel have engines of their own, each "
	"for tanks of its own metal.",
	"@Ponder: the Beehive Oven, or any steam engine.",
], [item('create:steam_engine')], deps=['pipes'])

# ---------------------------------------------------------------- 3. Steel
c = Chapter('steel', 'Steel', 'Iron that soaked up carbon, and the machines built of it', 'esoterra_core:steel_ingot')
c.q('pack', 0, 0, 'A Cementation Pack', 'Iron sealed in coke', [
	"Sealed in a pack of coke, iron soaks up carbon, as the bars in old cementation furnaces did.",
], [item('esoterra_core:cementation_pack')], deps=['bloom_iron:iron', 'hearth:coke'])
c.q('blister', 1, 0, 'Blister Steel', 'The slowest firing there is', [
	"Fire a pack at {Searing}, in a Beehive Oven or over a fed Blaze Burner, and it comes out as Blister Steel. It's "
	"the slowest firing there is, so start it and go do something else: real cementation furnaces baked their bars for "
	"a week or more.",
	"Blister steel is brittle, its skin bubbled with blisters, and crafts into nothing.",
	"@Ponder: the cementation pack.",
], [item('esoterra_core:blister_steel')], deps=['pack'])
c.q('steel', 2, 0, 'Steel', 'Beaten under a press', [
	"Only a Mechanical Press beats blister steel into steel ingots, and presses those into sheets.",
	"Much later, a crucible over {Blazing} heat alloys iron and coke straight into molten steel, four times as fast. "
	"That's crucible steel, first made in Europe in the 1740s by a clockmaker after better springs. Local cutlers "
	"refused it as too hard to work, then, alarmed by French knives made of it, tried to have its export banned.",
], [item('esoterra_core:steel_ingot')], deps=['blister', 'bloom_iron:press'], **MILESTONE)
c.q('steel_casing', 3, 0, 'Steel Casing', 'The casing for 512 RPM', [
	"Steel Casing, made from steel sheet, is the base for steel gearboxes, clutches, gearshifts, chain drives and "
	"machines. Used on a Furnace, it makes a Steel Furnace.",
], [item('esoterra_core:steel_casing')], deps=['steel'])
# steel's speed (0.102.0, from Turning, Heat and Cooling)
c.q('steel_parts', 3, -1, '512 RPM', 'Fast, unbreakable and heavy', [
	"Steel supports spin to 512 RPM, and steel shafts and cogs take any load. The price: steel supports are the "
	"heaviest to turn.",
	"Machines draw stress per RPM, so at 512 one works twice as fast for twice the stress. Spend speed where it pays.",
	"@Ponder: steel casing.",
], [item('esoterra_core:steel_shaft')], deps=['steel'])
# the blast furnace (0.53.0): the bulk route, once steel plates come easily
c.q('blast_furnace', 3, 1, 'The Blast Furnace', 'Iron by the bucket', [
	"Blister steel won't keep a steelworks going. A blast furnace smelts ore into molten pig iron for as long as you "
	"feed it.",
	"Build it a section at a time: a hearth, which is a crucible ringed in steel casing, then the bosh, stack rings "
	"and top. Charge ore, coke and flux at the top, blow air into the bosh with an Encased Fan, and light it.",
	"@Ponder: the blast furnace's hearth.",
], [look('esoterra_core:blast_furnace_hearth[lit=true]', 'Look at a lit Blast Furnace', 'esoterra_core:blast_furnace_hearth')],
	deps=['steel_casing', 'hearth:crucible'])
c.q('pig_iron', 4, 1, 'Pig Iron', 'Tap the hearth', [
	"Pig iron runs from the taphole into whatever stands under the runner: Sand Molds, a crucible or a converter. Its "
	"name comes from the old sand beds, where ingots branching off a runner looked like piglets feeding from a sow.",
	"It's iron full of carbon, brittle and good for nothing yet.",
], [item('esoterra_core:pig_iron')], deps=['blast_furnace'])
c.q('hot_blast', 3, 2, 'Hot Blast', 'Twice the iron on the same coke', [
	"A Hot Blast Stove burns the furnace's own top gas to heat its bricks, then blows air through them, just like the "
	"stoves that have stood beside real blast furnaces since 1860. Piped into the bosh, hot blast smelts twice as fast "
	"on the same coke: the first hot blast, in 1828, cut the coal a ton of iron took by over a third. It's {Searing}, "
	"so steel pipes only.",
	"@Ponder: the hot blast stove.",
], [look('esoterra_core:hot_blast_stove[lit=true]', 'Look at a lit Hot Blast Stove', 'esoterra_core:hot_blast_stove')],
	deps=['blast_furnace'])
# (0.142.0) the stove's other uses, Taran's "so it's not just a single purpose machine": its blast for an oven or a
# Steel Furnace, and cracking gas while shut
c.q('hot_blast_oven', 4, 2, 'Hot Blast to Spare', 'Blazing on coke', [
	"Pipe hot blast into a Beehive Oven's footing and its fire burns a level hotter, so coke reaches {Blazing} on no "
	"more fuel. A Steel Furnace fed 4 mB of it for every mB of fuel burns a level hotter too, as with oxygen, though "
	"the two don't add up.",
	"Preheated air is how open-hearth furnaces got hot enough to melt steel, from 1865 into the 1990s: their flue "
	"heated a chamber of brick, then the air came in through it.",
	"@Ponder: the hot blast stove.",
], [look('esoterra_core:beehive_oven[heat=4]', 'Look at a Blazing Beehive Oven', 'esoterra_core:beehive_oven')],
	deps=['hot_blast', 'hearth:searing'])
c.q('thermal_black', 3, 3, 'Thermal Black', "The stove's second trade", [
	"Shut a Hot Blast Stove with a redstone signal and its burner and air stop. Fuel gas or methane piped in then "
	"cracks on bricks over 900 °C into hydrogen, drawn off under the plinth, and Carbon Black, which a hopper under "
	"it collects. Once the bricks cool, cut the signal and they light the gas again.",
	"A patent of 1916 made it just so, in brick heated by burning gas and then fed gas alone. Rubber filled with "
	"carbon black wears far longer, which is why tyres are black. It makes black dye too.",
	"@Ponder: the hot blast stove.",
], [item('esoterra_core:carbon_black')], deps=['hot_blast', 'oil_and_air:cracking'])
c.q('bessemer', 5, 1, 'The Bessemer Converter', 'Blow the carbon out', [
	"Bessemer's converter, patented in 1856, made steel cheap, blowing a charge in about twenty minutes where "
	"cementation took a week, and it needs no fire. Fill it with molten pig iron and blow air through it: the carbon "
	"burns out, and that burning keeps the metal molten. Tip it to pour steel, and pipe in oxygen to blow five times "
	"as fast.",
	"@Ponder: the Bessemer converter.",
], [item('esoterra_core:bessemer_converter')], deps=['pig_iron'])
# (0.124.0) vanadium, the element goal's fourth stage (gen_refinery): out of the converter's slag, then thermite, which
# takes aluminium, a magnesium ribbon off the Coil Winder and a crucible of fire brick, as the text says
c.q('vanadium_slag', 6, 1, 'Vanadium Slag', 'What the blast burns out', [
	"Iron ore carries a trace of vanadium, and blowing pig iron burns it into the slag. A Bessemer converter tips out "
	"a Vanadium Slag after its steel for every 9 ingots it blows, into a chest or hopper under its mouth, or on top of "
	"whatever caught the steel. China and Russia still win vanadium from steelworks slag.",
], [item('esoterra_core:vanadium_slag')], deps=['bessemer'])
c.q('vanadium_oxide', 7, 1, 'Vanadium Oxide', 'Brought down by sal ammoniac', [
	"Roast the slag with soda ash in a heated basin, and water leaches a yellow vanadate liquor out of it. Ammonia "
	"meeting hydrogen chloride in a vat makes ammonium chloride, the white smoke, and stirred into the liquor that "
	"brings down ammonium vanadate. Fired {Hot}, it gives its ammonia back and leaves orange vanadium oxide.",
], [item('esoterra_core:vanadium_oxide')],
	deps=['vanadium_slag', 'glass_lab:caustic', 'glass_lab:vat', 'oil_and_air:ammonia', 'acids:hydrochloric'])
c.q('thermite', 8, 1, 'Thermite', 'Five seconds of white heat', [
	"Mill aluminium into powder and stir it with vanadium oxide for thermite. Put up to four charges in a Thermite "
	"Crucible and stick in a magnesium ribbon, wound on a Coil Winder: a spark or a torch won't set thermite off, but "
	"burning magnesium will. The aluminium tears the oxide's oxygen away in five seconds of white-hot sparks, and each "
	"charge leaves a vanadium button under a crust of alumina.",
	"Keep anything that burns three blocks away. Thermite was found in 1893 as a way to free metals without carbon, "
	"and by 1899 it was welding tram rails in Essen, as it still welds railway track.",
	"@Ponder: the Thermite Crucible.",
], [item('esoterra_core:vanadium_button')],
	deps=['vanadium_oxide', 'aluminium:aluminium', 'electrolysis:magnesium', 'electricity:power_grid',
		'hearth:fire_bricks'])

# (0.138.0) the Steel Furnace and the Pressurizer, from a chapter of their own: both open from Steel Casing, so the
# furnace, its fuel and Blazing run on along the casing's row, and the Pressurizer, polyethylene, PVC and steam over it
c.q('steel_furnace', 4, 0, 'The Steel Furnace', 'A Furnace cased in steel', [
	"Use Steel Casing on a Furnace for a Steel Furnace. It fires what a Furnace fires and heats what's on top the same "
	"way, but burns only fluid fuel pumped up from underneath, and still needs lighting.",
	"It's sealed: no heat comes up through it, and a Bellows does nothing for it.",
	"@Ponder: the Steel Furnace.",
], [item('esoterra_core:steel_furnace')], deps=['steel_casing'], was='steel_furnace')
c.q('flow', 5, 0, 'Flow Is Heat', "The pump's speed sets the fire", [
	"Lit, it burns every drop that arrives, and how hot depends on the fuel and how fast it comes, so the pump is your "
	"thermostat. Each fuel has a ceiling: wood spirit stops at {Hot}, ethanol and coal tar at {Searing}.",
], [look('esoterra_core:steel_furnace[heat=3]', 'Look at a Searing Steel Furnace', 'esoterra_core:steel_furnace')],
	deps=['steel_furnace', 'glass_lab:tar'], was='steel_furnace')
c.q('blazing', 6, 0, 'Blazing', 'The hottest fire', [
	"Only the richest fuels reach {Blazing}: hydrogen and ethylene, and later fuel gas. Hydrogen comes off salt water "
	"split in a vat. At {Blazing} a Steel Furnace superheats a boiler or basin on top, like a Blaze Burner on Blaze "
	"Cake.",
], [look('esoterra_core:steel_furnace[heat=4]', 'Look at a Blazing Steel Furnace', 'minecraft:blaze_powder')],
	deps=['flow', 'electrolysis:chlorine'], was='steel_furnace')
c.q('pressurizer', 4, -1, 'The Pressurizer', 'Speed is pressure', [
	"The Pressurizer is a steel machine with a piston pump inside, and its speed is its pressure: each job has a "
	"minimum speed, and faster works quicker. It's a beast to turn, so gear it up.",
	"@Ponder: the Pressurizer.",
], [item('esoterra_core:pressurizer')], deps=['steel_casing'], was='steel_furnace')
c.q('polyethylene', 5, -1, 'Polyethylene', 'Ethylene squeezed solid', [
	"Ethanol over alumina, in a Steel Furnace at {Hot} or a hot tube, turns to ethylene gas. A Pressurizer at full "
	"steel speed over {Warm} heat or more squeezes that into pellets, the way polyethylene was stumbled on in 1933: "
	"squeezing ethylene very, very hard. The first full-size plant, opened the day the Second World War began, "
	"squeezed it harder than the sea does at its deepest.",
	"Pellets pressed over a heated basin make a Polyethylene Bushing. Every aluminium and titanium bracket and casing "
	"takes one.",
], [item('esoterra_core:polyethylene_bushing')],
	deps=['pressurizer', 'flow', 'glass_lab:ethanol', 'aluminium:alumina'], was='steel_furnace')
c.q('pvc', 6, -1, 'PVC Pipes', 'Thin, white and long', [
	"Chlorine and ethylene stirred in a vat over ferric chloride make ethylene dichloride. A Steel Furnace cracks that "
	"at {Searing} into vinyl chloride, a Pressurizer squeezes that into PVC resin, and a press makes the resin into "
	"sheets for pipes.",
	"PVC pipes lie flat on block faces, and a pump reaches twice as far through them, so they suit long runs. They "
	"take only {Cold} fluids and never weather.",
], [item('esoterra_core:pvc_pipe')], deps=['polyethylene', 'electrolysis:chlorine'], was='steel_furnace')
c.q('steam', 4, -2, 'Pressurised Steam', 'Steel boilers need no fire', [
	"A Pressurizer over {Hot} heat squeezes water into pressurised steam, and that's all a boiler of steel tanks runs "
	"on: no water, no fire, and only half the tanks for each level.",
	"Steam its engines don't use builds pressure. Give it a whistle to vent, or it bursts.",
	"@Ponder: the steel steam engine.",
], [item('esoterra_core:steel_steam_engine')], deps=['pressurizer'], was='steel_furnace')

# ---------------------------------------------------------------- 4. Tar, Spirit and Glass
# the still in the middle, coal tar above it, wood spirit below, their cuts to the right (0.98.0)
c = Chapter('glass_lab', 'Tar, Spirit and Glass', 'The first chemistry, a bucket at a time, then nonstop',
	'esoterra_core:round_flask')
c.q('tar', 1, -1, 'Coal Tar', 'What coking gives off', [
	"Coking coal gives off coal tar, and charring logs wood spirit, into a tank in the Furnace. Pump either off from "
	"any side, or bucket it out.",
	"Remember that black goo? Gas works threw it away until chemists found dyes, aspirin and even saccharin in it, and "
	"almost every chemical in this book starts with it too.",
	"@Ponder: coal tar.",
], [item('esoterra_core:coal_tar_bucket')], deps=['hearth:coke', 'bloom_iron:iron'])
c.q('spirit', 1, 1, 'Wood Spirit', 'What charring gives off', [
	"Charring logs gives off a little wood spirit per log: acetone, methanol and vinegar in one, waiting to be split. "
	"That's why methanol is still called wood alcohol: until 1923, nearly all of it came from charring wood.",
], [item('esoterra_core:wood_spirit_bucket')], deps=['hearth:charcoal', 'bloom_iron:iron'])
c.q('glassware', 0, 0, 'Lab Glass', 'Glassware on lab benches', [
	"Lab glass is eight pieces, clamped in lab benches or standing alone. Each takes heat from what's under it, like a "
	"basin, up to {Hot}. Give it {Searing} and it cracks.",
	"Hot glass cracks in rain or beside water too, so give your lab a roof. Lift pieces with an empty hand: mined, "
	"glass shatters.",
	"@Ponder: the lab bench.",
], [item('esoterra_core:round_flask')], deps=['hearth:hot', 'bloom_iron:iron'])
c.q('still', 1, 0, 'The Still', 'A bucket at a time, cut by cut', [
	"A still is a round flask over heat, a still head, a coil condenser on its arm with water running through, and a "
	"cow receiver under the drip, with glass column pieces between flask and head when cuts boil close together.",
	"A bucket comes over cut by cut, lightest first, each into its own flask on the cow receiver, which is named for "
	"the udder it looks like.",
	"@Ponder: the still head.",
], [item('esoterra_core:still_head'), item('esoterra_core:coil_condenser'), item('esoterra_core:cow_receiver')], deps=['glassware'])
c.q('tar_cuts', 2, -1, 'Splitting Coal Tar', 'Light oil, carbolic oil, creosote and pitch', [
	"Coal tar distils at {Hot} into light oil, carbolic oil and creosote, with pitch left in the flask.",
	"Nothing goes to waste. Pitch binds electrodes and briquettes, creosote soaks timber and burns as fuel, carbolic "
	"oil hides phenol and naphthalene, and light oil is fuel now and the start of the dyes much later.",
], [item('esoterra_core:pitch_bucket')], deps=['still', 'tar'])
c.q('spirit_cuts', 2, 1, 'Splitting Wood Spirit', 'Acetone, methanol and vinegar', [
	"Wood spirit distils at {Warm} into acetone and methanol, leaving vinegar, which strips copper's patina the way "
	"acid strips rust.",
	"Acetone and methanol boil only 9 °C apart, so a bare still is slow to split them. Column pieces fix that.",
], [item('esoterra_core:methanol_bucket')], deps=['still', 'spirit'])
c.q('flask', 0, 1, 'Flasks', 'A cut in your pocket', [
	"Buckets only lift whole buckets. A flask carries any amount of one liquid, up to a bucket: take a cut out of the "
	"cow receiver and pour it wherever it's needed.",
	"@Ponder: the flask.",
], [item('esoterra_core:flask')], deps=['still'], optional=True)
c.q('ethanol', 2, 0, 'Wash and Ethanol', 'Sugar ferments, the still does the rest', [
	"Sugar in water ferments into wash by itself, in a cool basin with nothing working it or in a vat. Distil the wash "
	"at {Warm} for ethanol, which fuels the Steel Furnace and leads to ethylene.",
], [item('esoterra_core:ethanol_bucket')], deps=['still', 'hearth:alloy'])
c.q('formaldehyde', 3, 1, 'Formaldehyde', 'Methanol over hot copper', [
	"The hot tube handles the Steel Furnace's catalyst jobs up to {Hot}, a little at a time. Run methanol over copper "
	"mesh in it and out comes formaldehyde.",
	"@Ponder: the hot tube.",
], [item('esoterra_core:formaldehyde_bucket')], deps=['spirit_cuts', 'hearth:copper'])
c.q('caustic', 3, -2, 'Caustic Soda', 'From lime and kelp', [
	"Limestone or chalk fired at {Searing} burns to quicklime. Wash it into slaked lime, then mix that with soda ash "
	"and water for caustic soda. Fans do the washing and mixers the mixing, and both need iron sheet off the press.",
	"Soda ash comes from kelp, fired to ash and washed, as it did for the Scottish islanders who burned kelp for "
	"glassworks and soapworks in the 1700s, some twenty tonnes of seaweed to a tonne of ash.",
], [item('esoterra_core:caustic_soda_bucket')], deps=['hearth:searing', 'bloom_iron:press'])
# (0.123.0) iodine, the element goal's third stage (gen_halogens): over Caustic Soda, whose kelp ash it comes out of,
# and caught by the still's coil condenser, which the text names (a line from The Still would cross the tar's)
c.q('iodine', 3, -3, 'Iodine', 'A violet vapour', [
	"Stir kelp ash into water under a mixer for kelp liquor, and heat that with sulfuric acid under the mixer: the "
	"iodine comes off as a violet vapour. Warm iodine goes straight from crystal to vapour, and back to crystal only on "
	"something cool, so fit a coil condenser to the basin's side with water running through it and the crystals "
	"collect in the basin. Without one, the iodine drifts off.",
	"@Ponder: iodine.",
], [item('esoterra_core:iodine')], deps=['caustic', 'acids:sulfuric'])
# (0.124.0) tellurium, the element goal's fourth stage (gen_refinery): fused with soda ash, beside Caustic Soda, whose
# kelp ash gives it
c.q('tellurium', 2, -2, 'Tellurium', 'Fused out of calaverite', [
	"Under mountains, hills and badlands, old volcanoes hide crystal pockets of calaverite, a gold telluride, in their "
	"tuff. In 1914 miners at Cripple Creek in Colorado broke into one as tall as a house, hung steel doors on it, and "
	"took out $1.2 million of gold in four weeks.",
	"Fuse it with soda ash and charcoal in a heated basin into a frit, and water leaches the tellurium out, leaving the "
	"gold as nuggets. Left in an open basin, or a vat fed oxygen, the liquor gives up its tellurium to the air and its "
	"caustic soda back.",
], [item('esoterra_core:tellurium')], deps=['caustic', 'hearth:float'])
c.caves('tellurium', swap=[("Under mountains, hills and badlands, old volcanoes hide", "Down in the Wasteland, old volcanoes hide")])
c.q('vat', 4, -2, 'A Vat', 'Closed tanks on scaffolding', [
	"Stand tanks on a full layer of Create's andesite scaffolding and they form a vat. It's closed, so it keeps the "
	"gases a basin would lose, and it holds up to four fluids at once in layers.",
	"Left alone it settles and ferments. A mixer of the vat's own metal on its side stirs it: copper for Create's "
	"copper tanks, so use copper casing on a mixer.",
	"@Ponder: the copper mixer.",
], [item('create:andesite_scaffolding'), item('esoterra_core:copper_mechanical_mixer')], deps=['bloom_iron:machines'])
c.q('phenol', 4, -1, 'Phenol', 'Out of carbolic oil', [
	"Carbolic oil settles into naphthalene and strained oil. Shaken with caustic soda, the strained oil gives sodium "
	"phenolate, and carbon dioxide stirred into that in a vat gives phenol. The carbon dioxide comes off fermenting "
	"and burning lime, by pipe only.",
], [item('esoterra_core:phenol_bucket')], deps=['tar_cuts', 'caustic', 'vat'])
c.q('bakelite', 5, 0, 'Bakelite', 'The first synthetic plastic', [
	"Press phenol and formaldehyde together in a heated basin and they set into Bakelite. It's an ingredient, never a "
	"material for parts.",
	"Power Grid's generator, the Electrolyser and the Spark Plug all take it. Electrics are where it began: it was "
	"first made in 1907 as a stand-in for shellac, an insect resin the electrical trade couldn't get enough of, and "
	"most early batches went into insulators.",
], [item('esoterra_core:bakelite')], deps=['phenol', 'formaldehyde'], **MILESTONE)

# (0.138.0) the Steel Column, from a chapter of its own: it splits the same tar and spirit as the still, nonstop, and its
# condenser catches mercury, arsenic and potassium as the coil condenser catches iodine. Since 0.141.0 it sits over the
# coal tar, which joins it at Hot Cuts (hot creosote is coal tar's creosote drawn off a column), so the chapter is one
# chain rather than two blocks side by side
c.q('sections', -2, -3, 'Column Sections', 'Split nonstop', [
	"Steel Column Sections join like Create's tanks, up to three across and sixteen high, each layer a section. Heat "
	"under the column boils the feed in its bottom section, and each cut condenses in its own section above, in "
	"boiling order, as in the columns every oil refinery runs on.",
	"@Ponder: the column section.",
], [item('esoterra_core:steel_column_section')], deps=['steel:steel'], was='steel_column')
c.q('condenser', -1, -3, 'The Steel Condenser', 'Without one, nothing moves', [
	"A Steel Condenser beside the bottom section takes the vapour from the top one. No condenser, no column. Water, "
	"cold water or coolant through its jacket sets how much it condenses, each better than the last.",
], [item('esoterra_core:steel_condenser')], deps=['sections'], was='steel_column')
c.q('draw', 0, -3, 'Draw Every Cut', 'A cut nobody draws holds everything up', [
	"A pipe on a section's side draws that section's cut. Leave one undrawn and it fills its section and stalls the "
	"whole column.",
	"Each mixture needs a section for every cut, with empty sections between close ones. Goggles say how much taller "
	"to build.",
], [check()], deps=['condenser'], icon='esoterra_core:steel_fluid_pipe', was='steel_column')
c.q('reflux', 0, -2, 'Reflux', 'Trade pace for height', [
	"Pipe some of the top cut back into the top section and it stands in for the empty sections close cuts need, at "
	"the cost of pace.",
	"@Ponder: the column section.",
], [check()], deps=['draw'], icon='create:mechanical_pump', optional=True, was='steel_column')
c.q('hot_cuts', 1, -3, 'Hot Cuts', 'Some cuts leave hot', [
	"Cuts leave as hot as their section: coal tar's carbolic oil and creosote, and wood spirit's vinegar, come out too "
	"hot for PVC, and pitch is always warm. A Steel Condenser away from a column cools hot cuts inline.",
	"Whatever escapes over the top hangs low as solvent vapour and flashes into flame at anything {Warm} or hotter. "
	"Mind your furnaces.",
	"@Ponder: the steel condenser.",
], [item('esoterra_core:hot_creosote_bucket')], deps=['draw', 'tar'], was='steel_column')
# (0.121.0) mercury and arsenic, roasted out of their ores in a Furnace and caught by a Steel Condenser cooling inline,
# as Hot Cuts teaches it
c.q('mercury', 0, -4, 'Mercury', 'Roasted out of cinnabar', [
	"Vermilion cinnabar crusts the rock with the sulfur round deep lava. Roast it {Hot} and it burns away, its mercury "
	"going off as vapour into the Furnace's tank: pipe that through a Steel Condenser, as you would a hot cut, and it "
	"runs out as mercury.",
	"Vapour that escapes the chimney sinks as a poison cloud. It's seven times heavier than air.",
], [item('esoterra_core:mercury_bucket')], deps=['hot_cuts'], was='steel_column')
c.q('arsenic', 1, -4, 'Arsenic', 'Fumes that settle', [
	"Silver-white arsenopyrite lines crystal pockets under mountains, hills, savannas and jungles. Struck, it smells of "
	"garlic, which is the arsenic in it. Roast it {Hot} into hematite and its arsenic fumes off into the Furnace's tank.",
	"Piped through a Steel Condenser, the fumes settle on its tubes as white arsenic, for an empty hand or a funnel to "
	"take, as they settled in the brick flues of a Devon mine that for a while in the 1880s made half the world's "
	"arsenic. Fired {Hot}, white arsenic leaves grey.",
	"Fumes that escape poison anyone breathing them, and kill the plants under them.",
], [item('esoterra_core:arsenic')], deps=['hot_cuts', 'hearth:float'], was='steel_column')
# (0.122.0) potassium, boiled out of sylvite by molten sodium in a Steel Furnace and caught by a Steel Condenser
c.q('potassium', 2, -4, 'Potassium', 'Boiled out by sodium', [
	"Red sylvite runs near the top of the rock salt beds, as it's among the last things a drying sea lets go of. Lay it "
	"in a Steel Furnace at {Searing} and pump in molten sodium: the sodium takes its chlorine as molten salt, and "
	"potassium boils off into the Furnace's tank. Pipe that vapour through a Steel Condenser and it runs out as molten "
	"potassium, which is how most potassium is still made.",
	"Keep it out of water. It goes off harder than sodium, in a lilac flame.",
], [item('esoterra_core:molten_potassium_bucket')],
	deps=['hot_cuts', 'steel:flow', 'electrolysis:sodium'], was='steel_column')

# ---------------------------------------------------------------- 5. Electricity
# Power Grid's circuits, and since 0.98.0 the rest of what runs on them: vacuum sealing, the batteries and silicon.
# The Electrolyser has a chapter of its own.
c = Chapter('electricity', 'Electricity', 'Create: Power Grid, from wire to chips', 'powergrid:copper_coil')
c.q('power_grid', 0, 0, 'Create: Power Grid', 'Real circuits, volts and amps', [
	"Power Grid adds real circuits: generators, wire, transformers and devices that care about volts and amps. Its own "
	"Ponder scenes explain its parts better than this book could.",
	"Here its parts are made as real ones are: wire drawn on a Coil Winder, carbon resistors, steel magnets, glass "
	"insulators, and Bakelite boards etched in ferric chloride.",
	"@Ponder: the Coil Winder.",
], [item('esoterra_core:coil_winder'), item('powergrid:wire')], deps=['hearth:copper', 'hearth:alloy'])
c.q('coils', 1, 0, 'Coils', 'Wound, not crafted', [
	"Power Grid's coils come off the Coil Winder: copper wire into a Copper Coil, iron wire round a brick into a "
	"Resistive Coil. The faster it turns, the faster it winds.",
	"@Ponder: the Coil Winder.",
], [item('powergrid:copper_coil')], deps=['power_grid', 'bloom_iron:press'])
c.q('generator', 2, 0, 'A Generator', 'Rotation into current', [
	"Power Grid's generator is copper coils strung on shafts round rotors and a commutator, and it has to be excited "
	"before it gives anything. Its rotor and commutator come together on Mechanical Crafters.",
	"@Ponder: the generator parts show how to build and start one.",
], [item('powergrid:generator_induction_rotor'), item('powergrid:generator_commutator')],
	deps=['coils', 'glass_lab:bakelite', 'steel:steel', 'hearth:brass'], **MILESTONE)
c.q('transformer', 3, 0, 'Stepping Volts', 'Every device wants its own voltage', [
	"A generator gives one voltage and every device wants another. A transformer steps it up or down: the Electrolyser "
	"wants a few volts, the Spark Plug about a thousand.",
], [item('powergrid:transformer_core')], deps=['generator'])
c.q('spark_plug', 4, 0, 'The Spark Plug', 'Light a fire from a circuit', [
	"A Spark Plug screws into a Furnace's or Steel Furnace's side or back and, from about 900 V, sparks its fuel "
	"alight. A switch or relay in its circuit decides when.",
	"@Ponder: the Spark Plug.",
], [item('esoterra_core:spark_plug')], deps=['transformer'], optional=True)
c.q('electric_heat', 0, -1, 'Electric Heat', 'Heat with no fire', [
	"Power Grid's heating coil and basin heater count by their real temperature: 200 °C is {Warm} and 400 {Hot}. Under "
	"a Furnace they heat it with no fuel at all.",
	"Their iron wire scales away in air past {Hot}, so they stop there. Wound with nichrome a heater reaches {Searing}, "
	"at 600 °C, and with tungsten {Blazing}, at 1,200.",
	"Skip the Bellows: moving air only cools an electric heater.",
], [item('powergrid:heating_coil')], deps=['coils'], optional=True)
c.q('solder', 1, 1, 'Solder', 'Tin and lead, in every joint', [
	"Power Grid's finer parts are soldered together. Two parts tin to one of lead, melted together, make solder: a "
	"campfire under the crucible is enough. Cast it into bars and draw them into wire on the Coil Winder.",
], [item('esoterra_core:solder_wire')], deps=['power_grid', 'hearth:molds', 'hearth:tin_lead'])
# vacuum sealing (0.98.0 moved it here from the Steel Furnace: it makes Power Grid's bulbs and tubes)
c.q('vacuum', 0, 1, 'Vacuum Sealing', 'The Pressurizer, run backwards', [
	"Run a Pressurizer backwards and it pulls a vacuum, sealing whatever lies in its vessel over a {Hot} fire. Power "
	"Grid's light bulbs and vacuum tubes are made this way now, not by hand.",
	"Deeper vacuums need more speed: bulbs seal from 128 RPM, tubes from 256, and the cathode ray tube needs 512.",
	"@Ponder: the Pressurizer.",
], [item('powergrid:light_bulb')], deps=['power_grid', 'steel:pressurizer'])
# the batteries (0.94.0 moved them here from Sulfur and Dyes); since 0.141.0 they hang off the generator that charges
# them
c.q('lead_acid', 1, -1, 'Lead-Acid Battery', 'Twice a Battery, and it gasses', [
	"Lead plates pasted with litharge in sulfuric acid hold twice what Power Grid's Battery does, at any heat. It's "
	"the first rechargeable battery, from 1859, and still the one that starts cars. It comes empty.",
	"Charged past full, it gasses acid fog that stings and rusts whatever's near. A Threshold Switch on it can stop "
	"the generator through a clutch.",
	"@Goggles show its charge, and when it's gassing.",
], [item('esoterra_core:lead_acid_battery')], deps=['generator', 'acids:sulfuric', 'hearth:tin_lead'], optional=True)
c.q('sodium_sulfur', 2, -1, 'Sodium-Sulfur Battery', 'Four Batteries in one, kept hot', [
	"Molten sodium in a beta-alumina tube, molten sulfur round it, sealed in steel. It holds four times what Power "
	"Grid's Battery does and comes full, but works only with {Warm} heat or hotter under every block of its bottom, "
	"like the real ones, which run at about 300 °C. Ford first built them in the 1960s, for electric cars; later ones "
	"backed up whole power grids.",
	"@Ponder: the Sodium-Sulfur Battery.",
], [item('esoterra_core:sodium_sulfur_battery')],
	deps=['generator', 'acids:sulfur', 'electrolysis:sodium', 'aluminium:alumina', 'steel:blazing'], optional=True)
# (0.125.0) the element goal's stage 4 put to use (gen_refinery_uses): vanadium's flow battery, whose electrolyte
# wants a vat for the sulfur dioxide
c.q('flow_battery', 3, -1, 'Vanadium Flow Battery', 'The charge is in the tanks', [
	"Stir vanadium oxide into sulfuric acid in a vat, with a little sulfur dioxide, for Vanadium Electrolyte. Set a "
	"Flow Cell between two tanks of it and the electrolyte is the charge: 120 Wh a bucket on each side, so the bigger "
	"the tanks, the more it stores. More cells on the same tanks give more power at once. It comes empty.",
	"Vanadium can give up two, three, four or five electrons and wears a different colour for each, so one metal does "
	"for both sides: the sight glasses go from green and blue to violet and yellow as it charges. Flow batteries like "
	"this were worked out in Australia in the 1980s.",
	"@Ponder: the Flow Cell. Goggles show its charge.",
], [item('esoterra_core:flow_cell')], deps=['generator', 'steel:vanadium_oxide', 'acids:sulfuric', 'glass_lab:vat'],
	optional=True)
# (0.141.0) the Arc Furnace, from Titanium by way of Aluminium and Titanium: a Power Grid multiblock with a transformer
# core on its gantry, so it hangs off Stepping Volts, and the silicon it smelts hangs off it, chaining the chips to the
# circuits
c.q('arc', 3, 1, 'The Arc Furnace', 'An arc over a cooled hearth', [
	"One of the two chemists behind aluminium's process built the first successful arc furnace for steel, in 1900, and "
	"arcs now make over a quarter of the world's steel and most of America's. This one is a Power Grid multiblock, "
	"built a block at a time, with a transformer core on its gantry and three Carbon Electrodes hanging from it.",
	"It melts nothing until enough power runs through it, and run dry it overheats fast, so pipe water into its "
	"jacket.",
	"@Ponder: the Arc Furnace.",
], [look_tag('#esoterra_core:arc_furnace', 'Build an Arc Furnace', 'esoterra_core:arc_furnace')],
	deps=['transformer', 'electrolysis:electrolyser'], was='titanium')
# (0.158.0) the UV Lamp (gen_uv): its tube is quartz out of the Arc Furnace, sealed as Power Grid's bulbs are. What it
# finds is The Hard Metals' and Radioactivity's
c.q('mercury_tube', 1, 2, 'The Mercury Tube', 'A light you can\'t see', [
	"The Arc Furnace melts a pillar of quartz into tubes. Seal one with a drop of mercury and a current through it "
	"boils the mercury to a vapour that shines in ultraviolet. Window glass would keep that in, and quartz lets it out.",
	"It's hard on germs, too: Marseille was cleaning its drinking water with ultraviolet by 1910.",
], [item('esoterra_core:mercury_vapour_tube')], deps=['arc', 'vacuum', 'glass_lab:mercury'])
c.q('uv_lamp', 1, 3, 'The UV Lamp', 'Rocks that glow', [
	"Some minerals soak up ultraviolet and give it back as light you can see: zircon orange, willemite green with the "
	"calcite round it red, one diamond ore in four blue. Carry the lamp down a dark cave and look.",
	"Daylight and torches drown a glow, and anything solid stops the light, glass too.",
	"@Ponder: the UV Lamp.",
], [item('esoterra_core:uv_lamp')], deps=['mercury_tube', 'glass_lab:bakelite', 'aluminium:aluminium'])
c.caves('uv_lamp', swap=[("one diamond ore in four blue.", "one diamond ore in four blue, kunzite orange and slow to stop.")],
	more=["The Deep Gardens grow a mushroom that does a little of the lamp's work. The Blacklight Cap gives off ultraviolet "
		"too, wherever it stands or whoever holds it."])
# silicon (0.98.0 moved it here from Titanium: it's what Power Grid's chips are made on)
c.q('crude_silicon', 2, 2, 'Crude Silicon', 'Quartz, robbed of its oxygen', [
	"A press binds quartz and coke with pitch into a briquette, and in the Arc Furnace the coke takes the quartz's "
	"oxygen. What's left is silicon, 98% pure, which is far too dirty for a chip.",
], [item('esoterra_core:crude_silicon')], deps=['arc'])
c.q('polysilicon', 2, 3, 'Polysilicon', 'As pure as anything gets', [
	"Crude silicon in a {Hot} Steel Furnace turns hydrogen chloride into crude trichlorosilane, a liquid that boils "
	"just under blood heat. Distil the iron out of it.",
	"Run it with hydrogen through a {Blazing} Steel Furnace and pure silicon settles in the tray, giving the hydrogen "
	"chloride back for another round. Chip-grade silicon is 99.9999999% pure: nine nines, or one stray atom in a "
	"billion.",
], [item('esoterra_core:polysilicon')], deps=['crude_silicon', 'acids:hydrochloric', 'steel:blazing'])
# 0.116.0 (Taran, 2026-12-10: "a more realistic recipe chain for silicon wafers", P and N doping and shiny rainbow
# etched wafers): the crystal is pulled, not cast, its dopant deciding P or N, and chips are etched in loops of light
# and acid. The dopants and the etch's two chemicals each feed the step that takes them, no more
c.q('crystal_puller', 3, 3, 'The Crystal Puller', 'One crystal, every atom in line', [
	"A chip wants its silicon as one single crystal. A Crystal Puller melts polysilicon in a quartz crucible over "
	"{Blazing} heat, under argon so the melt doesn't burn, and draws the crystal up out of it on a slowly turning "
	"seed. That trick was found in 1916, by a chemist who dipped his pen in molten tin instead of his inkwell.",
	"Turn it past 16 RPM and the crystal tears off and melts back.",
	"@Ponder: the Crystal Puller. Goggles show how far along the crystal is.",
], [item('esoterra_core:crystal_puller')], deps=['polysilicon', 'steel:blazing', 'oil_and_air:argon'],
	**MILESTONE)
c.q('boron', 5, 3, 'Boron', 'For P-type silicon', [
	"Lakes that dried up left borax in their clay, white crystals for a shovel a few blocks under deserts and badlands. "
	"In the 1880s teams of twenty mules hauled it out of Death Valley, 165 miles to the nearest railway.",
	"Hot sulfuric acid turns borax into boric acid, which fires {Hot} into boron oxide.",
], [item('esoterra_core:boron_oxide')], deps=['acids:sulfuric'])
c.q('phosphorus', 4, 2, 'Red Phosphorus', 'For N-type silicon', [
	"Bone meal is mostly calcium phosphate, where phosphorus came from once chemists stopped boiling it out of urine "
	"in the 1770s. Pressed with quartz and coke, it gives its phosphorus up in the Arc Furnace, as phosphate rock "
	"still does in real electric furnaces.",
], [item('esoterra_core:red_phosphorus')], deps=['arc'])
c.q('wafers', 4, 3, 'Silicon Wafers', 'P-type and N-type', [
	"A crystal grown with boron oxide is P-type, with red phosphorus N-type: a boron atom in a few million leaves the "
	"silicon an electron short, a phosphorus atom one over. Where P meets N, current flows only one way, and every "
	"diode, transistor and solar cell is built on that.",
	"Saw the crystal into wafers, then lap, etch and polish them on one line. Chip makers told the two kinds apart by "
	"the flats ground into their edges, as here: P-type's second flat is a quarter-turn from the first, N-type's "
	"straight across.",
], [item('esoterra_core:p_type_wafer'), item('esoterra_core:n_type_wafer')],
	deps=['crystal_puller', 'boron', 'phosphorus', 'aluminium:alumina', 'glass_lab:caustic'])
c.q('hydrofluoric', 6, 4, 'Hydrofluoric Acid', 'The acid that eats glass', [
	"Violet cubes of fluorite fill steep veins through limestone and most other rock. Hot sulfuric acid turns it into "
	"hydrofluoric acid, which glassmakers have frosted glass with since the 1670s.",
	"It etches through glass just as happily: keep it out of windowed pipes and lab glass.",
], [item('esoterra_core:hydrofluoric_acid_bucket')], deps=['acids:sulfuric'])
c.q('photoresist', 5, 5, 'Photoresist', 'Undone by light', [
	"Naphthol stirred into phenol and formaldehyde gives photoresist: Bakelite's resin, with something from the "
	"naphthol that light breaks down. Wherever light falls on it, caustic soda washes it off. It was made for "
	"printing plates first.",
], [item('esoterra_core:photoresist_bucket')], deps=['glass_lab:phenol', 'glass_lab:formaldehyde', 'acids:sulfuric'])
c.q('etched', 5, 4, 'Etched Wafers', 'Circuits drawn in light', [
	"Fired {Searing}, a polished wafer grows a skin of oxide thin enough to look blue. Then three loops on one line: "
	"coat it in photoresist, light it through a photomask, wash the lit resist off and etch the oxide under it with "
	"hydrofluoric acid. The photomask is never used up.",
	"Each loop draws another layer of circuit, its lines so fine they split light into a rainbow, as a CD does. "
	"Power Grid's chips and static induction transistors are cut from it.",
], [item('esoterra_core:etched_wafer')], deps=['wafers', 'hydrofluoric', 'photoresist'], **MILESTONE)
# 0.119.0 (Taran, 2026-12-10: "make components crafted with dies cut from wafers instead of using the whole wafer")
c.q('dies', 4, 4, 'Dies', 'Cut along the streets', [
	"A saw cuts a polished or etched wafer into square dies along the bare streets between them, as real dicing saws "
	"do with a diamond blade thinner than a hair. The curved bits round the rim are too small to use.",
	"Diodes, transistors and chips are built on dies, but a solar cell takes whole wafers: in a real panel, each cell "
	"is one wafer.",
], [item('esoterra_core:p_type_die'), item('esoterra_core:n_type_die')], deps=['wafers'])
# (0.125.0) germanium, the element goal's stage 4, as the first transistors were made (gen_refinery_uses): pulled in
# the same Crystal Puller, under the hydrogen salt water gives, then dotted, fired and canned
c.q('germanium_crystals', 3, 4, 'Germanium Crystals', 'Pulled at Hot', [
	"The first transistors were germanium. A Crystal Puller pulls it at only {Hot}, as germanium melts at 938 °C, out "
	"of a carbon crucible under hydrogen: antimony in the melt makes it N-type, gallium P-type. Molten germanium leaves "
	"carbon alone, so the crucible goes back in for the next pull four times in five.",
	"A saw cuts a crystal straight into dies.",
], [item('esoterra_core:n_type_germanium_boule'), item('esoterra_core:p_type_germanium_boule')],
	deps=['crystal_puller', 'acids:germanium', 'aluminium:gallium', 'hearth:antimony', 'electrolysis:chlorine'])
c.q('germanium_transistors', 3, 5, 'Germanium Transistors', 'The 1950s, in a can', [
	"Dot an N-type die with indium and fire it {Hot}: each bead dissolves a little germanium and freezes back out of it "
	"P-type, leaving P, N, P. Lead with a little antimony in it does the same on a P-type die, for N, P, N. Can the "
	"junction on copper legs and it's a transistor, the everyday kind of the 1950s.",
	"On a circuit board it switches on at 0.3 V, half what a silicon BJT needs, but it burns out at 90 °C, where "
	"silicon lasts to 175. Give a warm board a fan.",
], [item('esoterra_core:germanium_npn_transistor'), item('esoterra_core:germanium_pnp_transistor')],
	deps=['germanium_crystals', 'acids:indium', 'hearth:tin_lead'])

# ---------------------------------------------------------------- 6. Electrolysis
# 0.98.0: the Electrolyser and what it pulls out of the sea, from the Electricity and Titanium chapters
c = Chapter('electrolysis', 'Electrolysis', 'Pulling the sea apart with current', 'esoterra_core:electrolyser')
c.q('electrolyser', 0, -1, 'The Electrolyser', 'Volts to start, amps to work', [
	"An Electrolyser goes on the side of a basin or vat and splits what's inside, through two Carbon Electrodes: the "
	"anode (+) first, then the cathode.",
	"Like a real cell, it passes almost nothing below about 4 V and far too much well above, so step the voltage down "
	"or wire several in series. The anode burns away as it works.",
	"@Ponder: the Electrolyser.",
], [item('esoterra_core:electrolyser'), item('esoterra_core:carbon_electrode'),
	look('esoterra_core:electrolyser[anode=true,cathode=true]', 'Look at an Electrolyser with both electrodes',
		'esoterra_core:carbon_electrode')], deps=['electricity:transformer', 'glass_lab:tar_cuts'], **MILESTONE)
c.q('salt_water', 0, 1, 'Salt Water', 'Only from the sea', [
	"Water taken in an ocean or beach biome, by bucket, pump or hose pulley, is salt water.",
	"It fills Power Grid's batteries too, copper and zinc in brine, like the first battery ever made: a stack of "
	"copper and zinc discs between brine-soaked cloth, built in 1800 by the man the volt is named after.",
], [item('esoterra_core:salt_water_bucket')], deps=['bloom_iron:iron'])
c.q('chlorine', 1, 0, 'Chlorine', 'Splitting the sea', [
	"Split salt water for chlorine, hydrogen and caustic soda. On a basin the gases escape, and loose chlorine, named "
	"from the Greek for pale green and two and a half times as heavy as air, rolls out as a low yellow-green cloud "
	"that hurts anything breathing and kills the plants under it. A vat keeps both gases, ready to pipe away.",
	"Iron stirred with chlorine and water in a vat makes ferric chloride, the etchant hobbyists still use on circuit "
	"boards.",
], [item('esoterra_core:ferric_chloride_bucket')], deps=['electrolyser', 'salt_water', 'glass_lab:vat'])
c.q('salt', 1, 1, 'Salt', 'Boiled out of the sea', [
	"Salt water in a heated basin with no mixer or press over it boils down to salt.",
], [item('esoterra_core:salt')], deps=['salt_water', 'hearth:searing'])
c.q('sodium', 2, -1, 'Molten Sodium', 'Split from molten salt', [
	"A crucible over {Hot} heat melts salt, and an Electrolyser splits the molten salt into molten sodium and "
	"chlorine.",
	"Keep sodium away from water. It goes off with a bang and a burst of fire.",
], [item('esoterra_core:molten_sodium_bucket')], deps=['salt', 'electrolyser', 'hearth:crucible'])
# (0.122.0) the light metals, the element goal's second stage (gen_earths): bittern from the salt, magnesium, calcium,
# barium and strontium split from their molten chlorides as sodium is from salt, boron and beryllium freed by
# magnesium, and the sacrificial anodes. Potassium is the Steel Column's, beside mercury
c.q('bittern', 2, 1, 'Bittern', 'What the salt leaves behind', [
	"Salt water boiled down leaves a little bittern beside its salt: the bitter liquor the salt crystallised out of. "
	"Pipe it out of the basin to keep it. With nowhere to go, it just runs off.",
	"It's mostly magnesium chloride, and tofu makers in Japan still set their tofu with it.",
], [item('esoterra_core:bittern_bucket')], deps=['salt'])
c.q('magnesium', 3, 1, 'Magnesium', 'Out of the sea', [
	"Stir bittern with slaked lime and magnesium hydroxide settles out. Hydrochloric acid turns that into magnesium "
	"chloride, which melts in a crucible over {Hot} heat and splits like molten salt: molten magnesium at one "
	"electrode, chlorine at the other.",
	"From 1941 a plant on the Texas coast made magnesium for wartime aircraft this way, from seawater and lime burnt "
	"from oyster shells.",
], [item('esoterra_core:magnesium_ingot')], deps=['bittern', 'sodium', 'acids:hydrochloric', 'glass_lab:caustic'])
c.q('anode', 3, 2, 'Sacrificial Anodes', 'Something to rust instead', [
	"A magnesium or zinc anode fixed to iron or steel corrodes in its place: wet iron and steel joined to it through "
	"metal stop rusting while the anode lasts. Magnesium reaches 16 blocks but wears away twice as fast; zinc reaches 8.",
	"Hot water tanks have a magnesium rod inside for the same reason.",
	"@Goggles show how far one reaches and how worn it is.",
], [item('esoterra_core:magnesium_anode')], deps=['magnesium'], optional=True)
c.q('calcium', 3, 0, 'Calcium', 'Out of limestone', [
	"Hydrochloric acid fizzes limestone, calcite or chalk into calcium chloride and carbon dioxide. The chloride melts "
	"{Hot} and splits like molten salt.",
	"It's the salt spread on roads too cold for ordinary salt to melt the ice.",
], [item('esoterra_core:calcium_ingot')], deps=['sodium', 'acids:hydrochloric'])
c.q('barium', 3, -1, 'Barium', 'The heavy one', [
	"Barite, a stone heavy for its size, grows into roses in red sandstone, as Oklahoma's state rock does: look for its "
	"crystal pockets under deserts, badlands, savannas and plains. Fired {Searing}, the fire's carbon takes its oxygen and "
	"leaves barium sulfide. Hydrochloric acid turns that into barium chloride, giving off hydrogen sulfide, and the "
	"chloride melts {Hot} and splits like molten salt.",
	"Barite is barium sulfate, the chalky drink given before an X-ray of the gut: it shows up white, and it's too "
	"insoluble for any of its poisonous barium to get in.",
], [item('esoterra_core:barium_ingot')], deps=['sodium', 'acids:hydrochloric', 'hearth:searing', 'hearth:float'])
c.q('strontium', 4, -1, 'Strontium', 'Fireworks red', [
	"Pale blue celestine lines crystal pockets in the limestone under plains, forests, deserts and swamps. It goes the way "
	"barite does: fired {Searing} to a sulfide, turned to a chloride by hydrochloric acid, melted {Hot} and split.",
	"Strontium is what burns crimson in fireworks. The biggest geode known, found in 1897 by a man digging a well for his "
	"Ohio winery, lost much of its celestine to them.",
], [item('esoterra_core:strontium_ingot')], deps=['barium'])
c.q('boron', 4, 1, 'Pure Boron', 'Its oxygen taken by magnesium', [
	"Boron oxide stirred with magnesium over {Searing} heat gives its oxygen up, leaving crude boron. Hydrochloric "
	"acid washes the magnesium back out as magnesium chloride, to be split again, and leaves a brown powder: boron.",
	"Boron was first freed this way in 1808, with potassium where the magnesium is.",
], [item('esoterra_core:boron')], deps=['magnesium', 'electricity:boron'])
# (0.123.0) bromine, the element goal's third stage (gen_halogens): under bittern, which it comes out of. It takes
# chlorine as well, which the text names: every spot a line from Chlorine reaches crosses the row from salt water to
# bittern
c.q('bromine', 2, 2, 'Bromine', 'The bittern turns orange', [
	"Run chlorine through bittern in a vat and it turns orange as the chlorine frees the bromine, which is how nearly "
	"all bromine is still made, from brines far saltier than the sea. Boil that liquor in a still or the Steel Column "
	"at {Warm} and the bromine comes over first, at 59 °C. The spent bittern left behind still gives magnesium.",
	"Spilt, bromine fumes away in a heavy red-brown cloud that chokes, and it burns through aluminium pipes, pumps and "
	"tanks. Glass and every other metal hold it.",
], [{'type': 'advancement', 'advancement': 'esoterra_core:elements/bromine', 'criterion': '',
	'title': 'Hold any bromine: a flask will do', 'icon': 'esoterra_core:bromine_bucket'}],
	deps=['bittern', 'glass_lab:vat', 'glass_lab:still'])
c.q('beryllium', 4, 2, 'Beryllium', 'Out of emerald', [
	"Emerald fused with soda ash over {Blazing} heat makes beryl frit. Water leaches beryllium hydroxide out of it, "
	"and hydrofluoric acid turns that into beryllium fluoride. Stir that into molten magnesium and beryllium comes out "
	"as pebbles, leaving magnesium fluoride, which hot sulfuric acid turns back into hydrofluoric acid.",
	"Beryllium is still freed from its fluoride by magnesium, and it still comes out as pebbles.",
], [item('esoterra_core:beryllium_pebbles')], deps=['magnesium', 'electricity:hydrofluoric', 'steel:blazing'])

# ---------------------------------------------------------------- 7. Aluminium and Titanium
c = Chapter('aluminium', 'Aluminium and Titanium', 'The everyday late metal and the top tier, if you can cool it',
	'esoterra_core:aluminium_ingot')
c.q('bauxite', 0, 0, 'Bauxite', 'Red earth under the tropics', [
	"Bauxite is red, pebbly ground a few blocks under jungles and savannas, where rain has washed everything but the "
	"aluminium out of the soil.",
	"From here on, every step can be worked out from what you see.",
], [item('esoterra_core:bauxite')], deps=['hearth:flint'])
c.q('liquor', 1, 0, 'Bauxite Liquor', 'Dissolved in caustic soda', [
	"Bauxite dissolves in caustic soda in a heated basin into bauxite liquor, leaving red mud behind. That's still how "
	"nearly all alumina is made, by a process worked out in the 1880s for cotton dyers, who used alumina to make their "
	"colours stick.",
], [item('esoterra_core:bauxite_liquor_bucket')], deps=['bauxite', 'glass_lab:caustic'])
c.q('hydroxide', 2, 0, 'Settling', 'Leave it to stand', [
	"Left to stand cool, the liquor settles out aluminium hydroxide and leaves spent liquor, which dissolves bauxite "
	"as caustic soda does: a batch at a time in a basin with nothing working it, or a batch for every bucket a vat "
	"holds.",
	"@Ponder: aluminium hydroxide.",
], [item('esoterra_core:aluminium_hydroxide')], deps=['liquor'])
# (0.124.0) gallium, the element goal's fourth stage (gen_refinery): drawn out of the liquor settling leaves
c.q('gallium', 2, 1, 'Gallium', 'Drawn out of spent liquor', [
	"An Electrolyser on a basin or vat of spent liquor draws gallium out of it and gives the caustic soda back, as "
	"most gallium is still won from the liquor of alumina works.",
	"It melts at 30 °C, in your hand, and liquid gallium creeps into aluminium and crumbles it: never run it through "
	"aluminium pipes, pumps or tanks.",
], [item('esoterra_core:gallium_ingot')], deps=['hydroxide', 'electrolysis:electrolyser'])
c.q('alumina', 3, 0, 'Alumina', 'Fired white', [
	"Fire aluminium hydroxide at {Searing} for alumina, the white powder electrolysis turns into metal. Keep a stash: "
	"it's a catalyst later too.",
], [item('esoterra_core:alumina')], deps=['hydroxide'])
c.q('aluminium', 4, 0, 'Aluminium', 'Split by current', [
	"An Electrolyser splits alumina into molten aluminium, no heat needed: the current keeps the melt hot. Pipe it off "
	"and cast it. Aluminium cost as much as silver when the Washington Monument was capped with it in 1884, and two "
	"years later two chemists an ocean apart each found this process.",
	"It eats far more charge than salt water, and anodes too, as real smelters do. This is where a good circuit pays "
	"for itself.",
], [item('esoterra_core:aluminium_ingot')], deps=['alumina', 'electrolysis:electrolyser', 'hearth:molds'], **MILESTONE)
c.q('light_soft', 5, 0, 'Light and Soft', "Steel's speed, no drag, and a weakness", [
	"Aluminium supports spin to 512 RPM with no drag, and aluminium never weathers. The catch: its shafts and cogs "
	"carry only light loads, and it melts beside anything {Hot}, from lava to a lit Furnace or molten metal.",
	"Its pipes take only {Warm} fluids and its tanks make no boiler. Every aluminium bracket and casing needs a "
	"Polyethylene Bushing, from the Steel chapter.",
], [item('esoterra_core:aluminium_sheet')], deps=['aluminium'])
c.q('heat_sink', 5, 1, 'The Heat Sink', 'Fins for hot devices', [
	"Bolt a heat sink to a Power Grid device, base against it, and the device takes more power before it overheats. A "
	"fan blowing through the fins sheds far more.",
	"@Ponder: the heat sink.",
], [item('esoterra_core:heat_sink')], deps=['aluminium'])
c.q('red_mud', 1, 1, 'Red Mud Bricks', 'Waste made into walls', [
	"All that red mud piling up? Real refineries make over a tonne of it for every tonne of alumina. Fire it {Warm} "
	"into red mud bricks, with stairs, slabs and walls of their own.",
], [item('esoterra_core:red_mud_bricks')], deps=['liquor'], optional=True)
# Aluminium Casing (0.98.0 moved it here from the Steel Furnace)
c.q('al_casing', 6, 0, 'Aluminium Casing', 'Aluminium supports at last', [
	"Aluminium Casing takes a Polyethylene Bushing and is the base for aluminium gearboxes, clutches, gearshifts, "
	"chain drives and machines: steel's speed with no drag, if you mind the heat.",
], [item('esoterra_core:aluminium_casing')], deps=['light_soft', 'steel:polyethylene'], **MILESTONE)
# friction heat and cooling (0.102.0, from Turning, Heat and Cooling): the heat after the casing, the water cooler
# beside the heat sink it's built on, and radiators off the sheet. Coolant went to Oil and Air in 0.141.0, between the
# cracked naphtha its ethylene comes from and the Liquefier that needs it
c.q('friction', 7, 0, 'Friction Heat', 'Aluminium warms as it turns', [
	"Aluminium supports warm up as they turn: at 256 RPM one settles near 600 °C, and at 512 it melts about a minute "
	"after a cold start. Only the support heats, so an aluminium shaft in a steel bracket stays cool.",
	"A heat sink bolted on carries it to about 384 RPM, and a fan through the fins all the way to 512. Titanium heats "
	"three times as much.",
	"@Ponder: a heat sink, or any aluminium casing.",
], [item('esoterra_core:aluminium_gearbox')], deps=['al_casing'])
c.q('water_cooler', 6, 1, 'The Water Cooler', 'Water takes the heat away', [
	"A water cooler bolts on like a heat sink and carries the heat off in water, faster than anything else. Pump the "
	"warm water away or it stops. It cools Power Grid devices too.",
	"Water drawn anywhere it snows is cold water, and cools twice as well.",
	"@Ponder: the water cooler.",
], [item('esoterra_core:water_cooler')], deps=['heat_sink'])
c.q('radiator', 6, -1, 'Radiators', 'Chill it and send it round', [
	"Radiators side by side join into a panel that chills warm water into cold water and hot coolant back into "
	"coolant, faster with fans blowing through it.",
	"Close the loop: warm water out of the cooler, cold water back in.",
	"@Ponder: the radiator.",
], [item('esoterra_core:radiator')], deps=['light_soft'])

# (0.138.0) titanium, from a chapter of its own, along a row under aluminium's: the two late metals, and titanium's
# cooling picks up where aluminium's ends, so since 0.141.0 its supports hang off the water cooler they need, under it.
# The Arc Furnace that melts the sponge went to Electricity in 0.141.0, where it hangs off the transformer
c.q('black_sand', 1, 3, 'Black Sand', 'Crushed ilmenite', [
	"Titanium has to be dug for, and deep. Ilmenite lies in stacked black seams low in the Basalt Galleries, from y "
	"-689 down, and nothing gives a seam away, so search the halls' walls and mind the lava's tide. (No Galleries? "
	"Then it's the deepslate, y -60 to -16.)",
	"Crushing wheels, built on Mechanical Crafters, grind it into black sand. Unlikely as it looks, that's where "
	"titanium starts: it was first found in 1791, in black sand from a Cornish valley.",
], [item('esoterra_core:black_sand')], deps=['hearth:brass'], was='titanium')
c.q('rutile', 2, 3, 'Rutile', 'What the magnet leaves', [
	"Power Grid's electromagnet, with a generator behind it, pulls the iron out of black sand as nuggets. What's left "
	"is rutile, titanium's ore.",
], [item('esoterra_core:rutile')], deps=['black_sand', 'electricity:generator'], was='titanium')
c.q('briquette', 3, 3, 'Rutile Briquettes', 'Rutile and carbon, pressed', [
	"A press binds rutile and coke into briquettes. When chlorine meets them, the coke's carbon steals the rutile's "
	"oxygen.",
], [item('esoterra_core:rutile_briquette')], deps=['rutile', 'glass_lab:tar_cuts'], was='titanium')
c.q('sponge', 4, 3, 'Titanium Sponge', 'Chlorine, then sodium', [
	"Chlorine run over a briquette in a {Blazing} Steel Furnace comes off as titanium tetrachloride, a gas that fumes "
	"into white smoke and acid mist if it gets loose. Stir it in a vat with molten sodium for titanium sponge and "
	"salt, and the salt goes round again. That's how the first pure titanium was made, in 1910, nearly 120 years after "
	"the metal was found.",
], [item('esoterra_core:titanium_sponge')], deps=['briquette', 'electrolysis:sodium', 'steel:blazing'], was='titanium')
c.q('titanium', 5, 3, 'Titanium', 'Sponge, melted down', [
	"The arc melts titanium sponge into ingots, as it does in real titanium works. Park a depot, belt or chest under "
	"its spout to catch the pour.",
], [item('esoterra_core:titanium_ingot')], deps=['sponge', 'electricity:arc'], **MILESTONE, was='titanium')
c.q('ti_parts', 6, 3, 'Rock-solid', '2,048 RPM, if you can cool it', [
	"Titanium supports spin to 2,048 RPM, four times steel, with no drag, any load and no weathering. Its casing takes "
	"a bushing, like aluminium's.",
	"The catch: they need twice aluminium's cooling at the same speed, and past 1,000 °C they burn, flaring white and "
	"setting fire across the gap, then crumble to powder. Fast titanium needs water coolers, on cold water or coolant "
	"for the top speeds.",
	"Heat leaves temper colours, gold, purple and blue, that stay until acid strips them.",
	"@Ponder: titanium casing.",
], [item('esoterra_core:titanium_casing')], deps=['titanium', 'water_cooler', 'steel:polyethylene'], was='titanium')
c.q('ti_pressurizer', 6, 4, 'The Titanium Pressurizer', 'Four times the pace', [
	"In titanium the Pressurizer spins to 2,048 RPM, so its jobs run up to four times as fast. It heats and burns like "
	"any titanium machine, though, so past about 128 RPM it wants a water cooler.",
], [item('esoterra_core:titanium_pressurizer')], deps=['ti_parts'], optional=True, was='titanium')

# ---------------------------------------------------------------- 8. Oil and Air
# sulfur went to Acids in 0.98.0. Since 0.138.0 crude oil and liquid air share a chapter, the two mixtures split by
# boiling point, and since 0.141.0 they're one line: crude oil splits into cuts, cracked naphtha gives the ethylene for
# coolant (moved here from Aluminium), and coolant is what lets the Liquefier's Steel Condenser chill squeezed air
c = Chapter('oil_and_air', 'Oil and Air', 'Crude oil and liquid air, split by boiling point',
	'esoterra_core:crude_oil_bucket')
c.q('pocket', 0, 0, 'Oil Pockets', 'Found only by digging', [
	"Crude oil hides in sealed pockets deep underground, between y -40 and -16, under every biome. A skin of stone "
	"keeps them off caves and water, so the only way to find one is to dig.",
	"Spilt crude creeps out slowly, clings like cobweb and burns.",
	"@Ponder: crude oil.",
], [item('esoterra_core:crude_oil_bucket')], deps=['bloom_iron:iron'], was='crude_oil')
c.q('hose', 0, 1, 'An Endless Pocket', 'Pumped up, not mined out', [
	"To a hose pulley, any pocket is endless, however small. The catch: crude comes up at a slow, fixed rate, however "
	"fast the pump turns.",
	"@Ponder: the hose pulley.",
], [item('create:hose_pulley')], deps=['pocket'], was='crude_oil')
c.q('cuts', 1, 0, 'Six Cuts', 'Crude, split', [
	"Crude distils at {Hot} into sour gas, naphtha, kerosene, diesel and heavy oil, with bitumen left behind. Sour gas "
	"leaves by the still's vent or the condenser's gas outlet.",
	"Kerosene, diesel and heavy oil come out of a column hot, and bitumen is always warm.",
], [item('esoterra_core:diesel_bucket')], deps=['pocket', 'glass_lab:still'], was='crude_oil')
c.q('engine', 1, 1, 'The Diesel Engine', 'Crank it to start', [
	"The diesel engine is one block built round a steel flywheel. Crank it briskly for two seconds and it catches, no "
	"spark needed: like a real diesel, it squeezes its air into about a twentieth of the space, which heats it enough "
	"to light the fuel.",
	"It runs on diesel or, weaker, kerosene. Run it dry or overload it and it stalls: back to the crank.",
	"@Ponder: the diesel engine.",
], [item('esoterra_core:diesel_engine')], deps=['cuts', 'steel:steel'], **MILESTONE, was='crude_oil')
c.q('cracking', 2, 0, 'Cracking Naphtha', 'More ethylene', [
	"Naphtha and pressurised steam crack in a Steel Furnace at {Searing} into ethylene and fuel gas, and fuel gas "
	"burns {Blazing}. A little butadiene comes off too, for synthetic rubber.",
	"@Ponder: naphtha.",
], [check()], deps=['cuts', 'steel:steam', 'steel:flow'], icon='esoterra_core:naphtha_bucket',
	was='crude_oil')
c.q('coolant', 3, 0, 'Coolant', 'Three times water', [
	"Chlorine and ethylene stirred in a vat over ferric chloride give ethylene dichloride, and that mixed with caustic "
	"soda over heat gives ethylene glycol. Glycol with water is coolant, as in a car's radiator. In a water cooler it "
	"takes heat three times as fast as water.",
	"It never wears out, so build the loop once: in the 1920s drivers bought glycol as permanent antifreeze, because "
	"unlike the alcohol before it, it didn't boil away.",
], [item('esoterra_core:coolant_bucket')], deps=['cracking', 'electrolysis:chlorine'], was='aluminium')
c.q('reforming', 2, -1, 'Reforming Naphtha', 'Gasoline over alumina', [
	"Lay alumina in a Steel Furnace's chamber and naphtha reforms at {Hot} into gasoline, giving off hydrogen. No "
	"steam needed. A hot tube does it too, a little at a time.",
	"@Ponder: naphtha or gasoline.",
], [item('esoterra_core:gasoline_bucket')], deps=['cuts', 'aluminium:alumina', 'steel:steel_furnace'], was='crude_oil')
c.q('gasoline_engine', 3, -1, 'The Gasoline Engine', 'Redstone is its key', [
	"A V6 with its pistons out in the open: twice the diesel's speed at half its strength. A redstone signal starts it "
	"and keeps it going, and if it stalls with the signal on, it tries again by itself.",
	"@Ponder: the gasoline engine.",
], [item('esoterra_core:gasoline_engine')], deps=['reforming', 'aluminium:light_soft'], was='crude_oil')
c.q('wax', 2, 1, 'Paraffin Wax', 'Heavy oil, settled', [
	"Heavy oil settles into paraffin wax and fuel oil. Wax waxes anything honeycomb does, so the bees can take a "
	"break, and it makes candles.",
	"It seals so well because it hardly reacts with anything: paraffin is Latin for 'little affinity'.",
], [item('esoterra_core:paraffin_wax')], deps=['cuts'], optional=True, was='crude_oil')
c.q('pet_coke', 1, -1, 'Petroleum Coke', 'Coke from the bottom of the barrel', [
	"Boil bitumen down in a basin over {Searing} heat for petroleum coke, which stands in for Coal Coke everywhere.",
], [item('esoterra_core:petroleum_coke')], deps=['cuts'], optional=True, was='crude_oil')

# (0.138.0) liquid air, from a chapter of its own, right of the crude oil
c.q('valve', 4, 0, 'The Liquefier', 'Squeeze, chill, let go', [
	"An Encased Fan blowing into a Pressurizer's vessel feeds it air, and from 256 RPM the Pressurizer squeezes it "
	"hot. A Steel Condenser on coolant chills it, as water leaves it too warm, and an aluminium Expansion Valve lets "
	"it go, a fifth of it turning liquid. The rest comes out cold, ready for another lap: that's how air was first "
	"liquefied nonstop, in 1895, at about three litres an hour.",
	"@Ponder: the Expansion Valve.",
], [item('esoterra_core:expansion_valve')],
	deps=['coolant', 'glass_lab:condenser', 'steel:pressurizer', 'aluminium:light_soft'], was='liquid_air')
c.q('liquid', 5, 0, 'Liquid Air', 'Cold enough to crack steel', [
	"Liquid air is cryogenic. Steel and iron pipes, pumps and tanks frost white, then crack and burst, and PVC fares "
	"no better. Copper, brass and aluminium take it: cold that makes steel brittle leaves them tough, which is why "
	"real liquid oxygen tanks are often aluminium. Tooltips say what cracks.",
	"Spilt, it boils off in seconds, freezing the water beside it.",
], [item('esoterra_core:liquid_air_bucket')], deps=['valve'], was='liquid_air')
c.q('air_column', 6, 0, 'The Air Column', "Boiled by the world's warmth", [
	"Aluminium Column Sections join like steel ones, but need no heat and no condenser: to liquid air, the world is a "
	"furnace. Nitrogen comes off the top, oxygen the bottom and argon from a section between.",
	"Argon and oxygen boil only 3 °C apart, so the column needs extra sections between them, or liquid nitrogen piped "
	"back into its top. It frosts up as it runs, and melts beside anything {Hot}.",
	"@Ponder: the aluminium column section.",
], [look('esoterra_core:aluminium_column_section[frost=2]', 'Look at an air column grown icicles',
	'esoterra_core:aluminium_column_section')], deps=['liquid'], **MILESTONE, was='liquid_air')
c.q('oxygen', 6, 1, 'Oxygen', 'A hotter fire', [
	"Pipe oxygen into a lit Steel Furnace beside its fuel and the fire burns twice as hot, its ceiling a level higher. "
	"Let loose, oxygen makes fire spread.",
], [check()], deps=['air_column'], icon='minecraft:fire_charge', was='liquid_air')
c.q('ammonia', 7, -1, 'Ammonia and Urea', 'Nitrogen, fixed', [
	"Press iron nuggets with alumina into iron catalyst pellets. Drop one in a Pressurizer's vessel and nitrogen and "
	"hydrogen squeeze into ammonia over {Hot} heat. The hydrogen comes off salt water split in a vat.",
	"Made this way since 1913, ammonia's fertiliser feeds about half the world. Before that, farms relied on seabird "
	"droppings dug on islands off Peru, then saltpetre mined in Chile. Squeeze ammonia with carbon dioxide for urea, "
	"bone meal by the bucket.",
], [item('esoterra_core:urea')], deps=['air_column', 'electrolysis:chlorine'], was='liquid_air')
c.q('argon', 7, 0, 'Argon', 'A bonus and a glow', [
	"Pipe argon into an Arc Furnace's sides and it blankets the melt: each sponge gives half an ingot more. Its name "
	"is Greek for 'lazy': it reacts with almost nothing, which is why it keeps the air off the hot metal, and why "
	"nearly 1% of the air went unnoticed until 1894.",
	"Or have a Spout fill a glass tube with it for an argon tube, which glows violet with enough volts across it.",
	"@Ponder: the argon tube.",
], [item('esoterra_core:argon_tube')], deps=['air_column'], optional=True, was='liquid_air')
c.q('neon', 5, -1, 'Neon', 'A trace at the very top', [
	"Liquid air holds a little neon, a mB for every 55 buckets split: about its real share of air. It gathers at the "
	"very top of the air column, and only a pipe on the top face of its top section draws it off.",
	"A mB fills one of Power Grid's neon bulbs or regulator tubes. Neon lights began with leftovers too: a French firm "
	"liquefying air had neon to spare, and showed the first neon tubes in Paris in 1910.",
], [item('powergrid:neon_bulb')], deps=['air_column', 'electricity:vacuum'], optional=True, was='liquid_air')
# (0.123.0) krypton and xenon, the element goal's third stage (gen_halogens): the trace at the bottom, under the
# liquid as neon's is over it
c.q('krypton', 5, 1, 'Krypton and Xenon', 'A trace at the very bottom', [
	"Liquid air holds a little krypton and xenon, which boil well above its oxygen and gather at the very bottom of the "
	"air column as crude krypton, as real air plants find them in the liquid oxygen pooled at the bottom of theirs: a "
	"mB for every 81.5 buckets split, ten times their share of the air. Only a pipe on the bottom face of its bottom "
	"section draws it off.",
	"A second air column splits it, krypton over the top and xenon off the bottom, thirteen to one. Seal each into "
	"ampoules to keep.",
], [item('esoterra_core:krypton_ampoule')], deps=['air_column'], was='liquid_air')
c.q('nitrogen', 6, -1, 'Liquid Nitrogen', 'The coldest coolant', [
	"In a water cooler, liquid nitrogen cools six times as fast as water and boils off as nitrogen. A Steel "
	"Condenser's jacket and radiators won't take it.",
], [item('esoterra_core:liquid_nitrogen_bucket')], deps=['air_column'], optional=True, was='liquid_air')
# (0.141.0) liquid hydrogen, from the Moon, over the liquid nitrogen that chills it: nothing in the Moon chapter needs
# it, and the Liquefier it's made in is here
c.q('hydrogen', 6, -2, 'Liquid Hydrogen', 'Light, bulky, leaky', [
	"Split from salt water in a vat, hydrogen liquefies in the Expansion Valve as air does, but only with liquid "
	"nitrogen piped in to chill it first. The valve uses the nitrogen up as it goes.",
	"Kilo for kilo it pushes 38% harder than kerosene, but takes nearly three times the room, and at -253 °C it boils "
	"off while it waits. Upper stages, fuelled just before launch, suit it best: the Saturn V's burned it.",
], [item('esoterra_core:liquid_hydrogen_bucket')], deps=['nitrogen', 'electrolysis:chlorine'], optional=True,
	was='moon')

# ---------------------------------------------------------------- 9. Acids
# 0.98.0: the acids and what goes into them, from the Steel Furnace, Crude Oil and Liquid Air chapters
c = Chapter('acids', 'Acids', 'Hydrochloric, nitric and sulfuric', 'esoterra_core:sulfuric_acid_bucket')
c.q('hydrochloric', 0, -1, 'Hydrochloric Acid', 'Rust remover', [
	"Chlorine stirred into vinegar or light oil in a vat gives off hydrogen chloride, and so does cracking ethylene "
	"dichloride. Stir it into water in a vat for hydrochloric acid, or split it back into chlorine and hydrogen with "
	"an Electrolyser.",
	"Poured out, the acid strips rust and patina back to bare metal, though wax seals metal against it. Let loose, "
	"hydrogen chloride hangs as a mist that rusts the metal under it.",
], [item('esoterra_core:hydrochloric_acid_bucket')], deps=['electrolysis:chlorine'])
c.q('platinum', 0, 0, 'Platinum', 'Rare in red sand', [
	"An Encased Fan washing red sand turns up a platinum nugget about once in a hundred. Hoard them: nuggets make a "
	"gauze, a catalyst that lasts a long time.",
], [item('esoterra_core:platinum_gauze')], deps=['bloom_iron:press'])
c.q('sulfur', 0, 1, 'Sulfur', 'Dug up, or cleaned out of sour gas', [
	"Native sulfur crusts the rock round lava deep underground.",
	"Crude oil's sour gas carries more, as hydrogen sulfide, which poisons and flashes. Pipe the gas through a vat of "
	"red mud, then air the foul mud in an open basin. At scale, wash it with soda ash and burn the hydrogen sulfide "
	"over alumina in a Steel Furnace into molten sulfur, as refineries still do, by a process from 1883: most of the "
	"world's sulfur now comes from cleaning oil and gas, not from mines.",
	"@Ponder: sulfur.",
], [item('esoterra_core:sulfur')], deps=['hearth:flint'])
c.q('nitric', -1, 0, 'Nitric Acid', 'Ammonia, burnt', [
	"Burn ammonia and oxygen over platinum gauze in a {Searing} Steel Furnace for nitrogen dioxide, a brown, poisonous "
	"haze. Stir it with water in a vat for nitric acid, or with caustic soda for sodium nitrite. Patented in 1902, "
	"burning ammonia over platinum still makes nearly all nitric acid, the gas touching the gauze for about a "
	"thousandth of a second.",
	"Every coal tar dye needs nitric acid, so make plenty.",
], [item('esoterra_core:nitric_acid_bucket')], deps=['platinum', 'oil_and_air:ammonia', 'oil_and_air:oxygen'])
c.q('sulfuric', 1, 1, 'Sulfuric Acid', 'Sulfur, burnt twice', [
	"Burn sulfur in a Furnace for sulfur dioxide, and platinum gauze in a {Hot} Steel Furnace turns that into sulfur "
	"trioxide, as it did in real acid plants until cheaper vanadium took over. Stir it into water in a vat for "
	"sulfuric acid, but half fogs off as acid mist unless there's acid in the vat already. Mixed with nitric acid, it "
	"nitrates four times as fast.",
	"@Ponder: sulfuric acid.",
], [item('esoterra_core:sulfuric_acid_bucket')], deps=['sulfur', 'platinum', 'steel:flow'])
# (0.124.0) the element goal's fourth stage (gen_refinery): zinc won wet, whose liquor gives cadmium and whose residue
# germanium and indium, and the sludge sulfuric acid settles out, which gives selenium and thallium. Nitric acid and gunpowder moved left of
# platinum and sulfur so that their lines leave the right of the chapter to these
c.q('cadmium', 2, 1, 'Zinc Won Wet', 'Cadmium first', [
	"Stir zinc calcine into sulfuric acid under a mixer for zinc liquor, which leaves a leach residue now and then. "
	"Zinc dust, zinc ground in a millstone, brings cadmium down out of the liquor as a sponge to melt, and an "
	"Electrolyser splits what's left into zinc and the acid back, as most zinc is made today.",
], [item('esoterra_core:cadmium_ingot')], deps=['sulfuric', 'hearth:brass', 'electrolysis:electrolyser'])
c.q('germanium', 3, 1, 'Germanium', 'First out of the still', [
	"Hydrochloric acid dissolves the leach residue into a liquor whose germanium chloride boils off first in a still "
	"or the Steel Column, at 86 °C. Water turns the chloride into germanium oxide, and charcoal in a heated basin takes "
	"its oxygen.",
], [item('esoterra_core:germanium')], deps=['cadmium', 'hydrochloric', 'glass_lab:still'])
c.q('indium', 4, 1, 'Indium', 'Left in the flask', [
	"What the germanium leaves behind is indium liquor. Stir an aluminium nugget into it and indium comes down as a "
	"sponge to melt. A bent bar of it squeals, as tin does.",
], [item('esoterra_core:indium_ingot')], deps=['germanium', 'aluminium:aluminium'])
c.q('selenium', 1, 2, 'Selenium', 'Out of the acid sludge', [
	"A vat making sulfuric acid settles out acid sludge now and then. Fired {Hot}, the sludge gives off selenium "
	"dioxide into the Furnace's tank: pipe it into a vat with sulfur dioxide and water and red selenium settles out. "
	"Warmed, it turns grey.",
	"Selenium dioxide that escapes up the chimney hangs as a sour yellow-green cloud that poisons and dizzies.",
], [item('esoterra_core:red_selenium')], deps=['sulfuric', 'glass_lab:vat'])
c.q('thallium', 2, 2, 'Thallium', 'What the fire leaves', [
	"The fired sludge still holds thallium. Stir it with zinc dust and sulfuric acid and thallium comes down as a "
	"sponge to melt, the zinc going into zinc liquor.",
], [item('esoterra_core:thallium_ingot')], deps=['selenium', 'cadmium'])
c.q('gunpowder', -1, 1, 'Gunpowder', 'Made, not hunted', [
	"Soda ash and nitric acid give saltpetre, and saltpetre with sulfur and charcoal gives gunpowder, the mix Chinese "
	"alchemists stumbled on in the 9th century while looking for an elixir of life. One of their books warns it had "
	"burnt alchemists' hands and faces, and the house down. The creepers can keep theirs.",
], [item('esoterra_core:saltpetre')], deps=['sulfur', 'nitric'], optional=True)
# (0.161.0) manganese, from The Hard Metals, under the acid that takes it up: cobalt hung it there, which where there are
# element caves comes out of an ore of its own
c.q('manganese', 0, 2, 'Manganese', 'Off the deep sea floor', [
	"Manganese nodules lie loose on the floors of deep oceans. Leach them in sulfuric acid in a heated basin, and soda "
	"ash brings the manganese down out of the liquor. Fired {Hot}, that leaves the oxide, and thermite does the rest.",
], [item('esoterra_core:manganese_button')], deps=['sulfuric', 'steel:thermite', 'glass_lab:caustic'], was='hard_metals')
# (0.126.0) the platinum metals, the element goal's fifth stage (gen_platinum), along the top: aqua regia over nitric
# and hydrochloric acid, the platinum it parts out of crude nuggets, then palladium and rhodium out of what the
# platinum leaves, and to the left the residue's ruthenium (its osmium and iridium too until 0.160.0, which come out of
# the moon's meteorites now); over them, their uses
c.q('aqua_regia', -1, -1, 'Aqua Regia', 'Royal water', [
	"Stir one part nitric acid into three of hydrochloric for aqua regia, 'royal water', named for dissolving gold, "
	"the king of metals. Neither acid can alone: the nitric acid takes the metal and the chloride holds on to it.",
	"In 1940 a chemist in Copenhagen hid two gold Nobel medals from the invading army by dissolving them in it. The "
	"bottle sat on a shelf all through the war; afterwards the gold was brought back out and the medals cast again.",
], [item('esoterra_core:aqua_regia_bucket')], deps=['nitric', 'hydrochloric'])
c.q('pure_platinum', -1, -2, 'Pure Platinum', 'Brought down yellow', [
	"Heat a crude platinum nugget in a quarter bucket of aqua regia and it dissolves into orange platinum liquor. One "
	"nugget in four leaves a black residue behind: keep it.",
	"Ammonium chloride, ammonia meeting hydrogen chloride in a vat, brings the platinum down as a yellow salt. Fired "
	"{Hot}, the salt leaves platinum sponge; hot-press nine into an ingot. No furnace could melt platinum until the "
	"1850s, so it was worked just like this: sponge, pressed and hammered while white hot.",
], [item('esoterra_core:platinum_ingot')], deps=['aqua_regia', 'oil_and_air:ammonia'])
c.caves('pure_platinum', desc=[
	"A platinum nugget out of red sand is nearly all platinum. Heat one in a quarter bucket of aqua regia with ammonium "
	"chloride, ammonia meeting hydrogen chloride in a vat, and the platinum dissolves and comes straight back down as a "
	"yellow salt.",
	"Fired {Hot}, the salt leaves platinum sponge; hot-press nine into an ingot. No furnace could melt platinum until the "
	"1850s, so it was worked just like this: sponge, pressed and hammered while white hot.",
])
# where platinum comes with the rest of its kind: a seam in the Galleries' chromite reefs
c.q('platinum_reef', -1, -3, 'The Platinum Reef', 'Platinum, and what comes with it', [
	"Somewhere in the stripes of a Chromite Reef runs a speckled seam a block thick, with platinum in it and three of its "
	"sister metals. It doesn't look like much, but most of the world's platinum comes out of two seams like it in South "
	"Africa, neither much more than a metre thick.",
	"Hot aqua regia takes it up as orange platinum liquor, and one block in four leaves a black residue behind: keep it. "
	"Ammonium chloride brings the platinum down as it did before, and the liquor it leaves has the palladium and rhodium.",
], [item('esoterra_depths:platinum_reef')], deps=['pure_platinum', 'hard_metals:reefs'], caves_only=True)
c.q('palladium', 0, -2, 'Palladium', 'Named for an asteroid', [
	"The liquor the platinum leaves is palladium's. A bucket of it and a little ammonia in a vat bring the palladium "
	"down as a pale salt, and leave rhodium's rose-red liquor. Fired {Hot}, the salt leaves palladium sponge: press "
	"it flat for a foil.",
	"It's named for the asteroid Pallas, found only months before. Its finder sold the first of it anonymously in a "
	"London shop, and another chemist declared it a fake, platinum and mercury.",
], [item('esoterra_core:palladium_sponge')], deps=['pure_platinum', 'glass_lab:vat'])
c.caves('palladium', deps=['platinum_reef', 'glass_lab:vat'])
c.q('rhodium', 1, -2, 'Rhodium', 'Rose red', [
	"Boil rhodium's liquor down in a heated basin to a dark red salt. Lay it in a {Hot} Steel Furnace's chamber and "
	"run hydrogen through: it leaves rhodium sponge, and the hydrogen comes out as hydrogen chloride.",
	"Rhodium is Greek for rose, after its salts' colour. Most of it goes into cars' exhaust catalysts, and it often "
	"costs more than any other metal.",
], [item('esoterra_core:rhodium_sponge')], deps=['palladium', 'steel:flow', 'electrolysis:chlorine'])
c.q('residue', -2, -2, 'Ruthenium', 'What aqua regia leaves', [
	"The black residue holds ruthenium, which no acid touches. Fuse it in a heated basin with soda ash and saltpetre, "
	"which soda ash and nitric acid make, then stir it into water under chlorine in a vat: it boils off as its golden "
	"tetroxide. Hydrogen in a {Hot} Steel Furnace takes the oxygen back out.",
	"In 2001 IBM laid it three atoms thick inside hard disks, to fit more onto them, and nicknamed it pixie dust.",
], [item('esoterra_core:ruthenium_powder')],
	deps=['pure_platinum', 'glass_lab:caustic', 'steel:flow', 'electrolysis:chlorine'])
c.caves('residue', deps=['platinum_reef', 'glass_lab:caustic', 'steel:flow', 'electrolysis:chlorine'])
c.q('thermocouple', 1, -3, 'The Thermocouple', 'Heat into redstone', [
	"Press a platinum ingot and a rhodium sponge together over a heated basin for platinum-rhodium, a tenth rhodium, "
	"and draw both metals into wire on the Coil Winder. Joined in an alumina sheath they make a thermocouple: bolt it "
	"to anything hot for a redstone signal of 1 for every 100 °C, 15 at 1500 °C.",
	"Two different metals joined make a tiny voltage that grows with the heat. Platinum against platinum-rhodium has "
	"been measuring furnaces since 1886.",
	"@Ponder: the thermocouple.",
], [item('esoterra_core:thermocouple')], deps=['rhodium', 'aluminium:alumina', 'electricity:power_grid'])
c.q('membrane', 0, -3, 'The Palladium Membrane', 'Only hydrogen gets through', [
	"Hot palladium lets hydrogen soak straight through it, and nothing else. Set a Palladium Membrane over a fire "
	"and pump fuel gas in at an end: it pushes the hydrogen out of its top and the methane out of its ends, into "
	"tanks set against them. Methane burns as hot as fuel gas, so nothing's wasted.",
	"Hydrogen in it below {Hot} makes the palladium brittle, and in seconds it cracks. Heat it first, let it run dry "
	"before the fire dies, and mend a cracked one with a palladium foil.",
	"@Ponder: the palladium membrane.",
], [item('esoterra_core:palladium_membrane')], deps=['palladium', 'oil_and_air:cracking', 'steel:steel'])

# ---------------------------------------------------------------- 10. The Hard Metals
# (0.127.0) the element goal's sixth stage (gen_hard_metals): the metals that harden steel and stand the heat, and what
# they make, in a chapter of their own. Molybdenum along the top with its rhenium over it, sintered into the bars that
# open tungsten (and, since 0.158.0, the ores of both that hide) and, with the Mond process's nickel beside it, the
# Tungsten Heater; nickel opens nichrome (with
# chromium under the Mond process) and fluorine, split in nickel; cobalt beside the Mond process that leaves it. (0.161.0)
# Where there are element caves, the Basalt Galleries' metal reefs open the chapter in its place: nickel, chromium and
# cobalt, each out of a reef of its own
c = Chapter('hard_metals', 'The Hard Metals', 'Metals that harden steel and stand the heat',
	'esoterra_core:tungsten_heater')
c.q('molybdenum', 0, -1, 'Molybdenum', 'Grey leaves in granite', [
	"Molybdenite grows in books of soft grey leaves, in crystal pockets in the granite under mountains, hills and snowy "
	"plains. Fire it {Hot} and the oxide stays behind, while fumes carrying its rhenium go into the Furnace's tank: pipe "
	"them off and keep them.",
	"Lay the oxide in a {Blazing} Steel Furnace's chamber and run hydrogen through for molybdenum powder. It melts at "
	"2,623 °C, past any fire here, so the powder never gets cast.",
], [item('esoterra_core:molybdenum_powder')], deps=['steel:blazing', 'electrolysis:chlorine', 'hearth:float'])
c.q('rhenium', 0, -2, 'Rhenium', 'Caught in the fumes', [
	"Scrub the molybdenite fumes with water in a vat and their rhenium stays in the water as rhenium liquor. Ammonium "
	"chloride, ammonia meeting hydrogen chloride in a vat, brings it down as a white salt, and hydrogen in a {Searing} "
	"Steel Furnace leaves the metal.",
], [item('esoterra_core:rhenium_powder')],
	deps=['molybdenum', 'glass_lab:vat', 'oil_and_air:ammonia', 'acids:hydrochloric'])
c.q('sintering', 1, -1, 'The Sintering Clamp', 'Welded by a current', [
	"Compact molybdenum powder into a bar, clamp it in a Sintering Clamp and wire the clamp's two terminals across a "
	"supply. The current heats the bar from inside until its grains weld into one.",
	"It takes 1 kW or more. Short of that, the bar only glows, losing its heat as fast as it gets it.",
	"@Ponder: the Sintering Clamp.",
], [item('esoterra_core:molybdenum_bar')], deps=['molybdenum', 'electricity:generator'])
c.q('tungsten', 2, -1, 'Tungsten', 'Too hot to melt', [
	"Black blades of wolframite stand among points of quartz in crystal pockets, under hills, mountains, taiga and birch "
	"forests. Fuse it with soda ash in a heated basin, stir that with hydrochloric acid for yellow tungsten oxide, and "
	"hydrogen in a {Blazing} Steel Furnace leaves the powder.",
	"Tungsten melts at 3,422 °C, hotter than any other metal, so its bars come out of the Sintering Clamp too, at 2 kW. "
	"Lamp filaments began just so, around 1910: powder pressed into bars, sintered by a current through them, then "
	"drawn into wire.",
], [item('esoterra_core:tungsten_bar')],
	deps=['sintering', 'glass_lab:caustic', 'acids:hydrochloric'])
# (0.158.0) the ores that only a UV Lamp shows (gen_uv): a second source of both metals, whose oxides go on as the
# first ones' do
c.q('hidden_ores', 3, -1, 'Hidden in Plain Stone', 'Tungsten and molybdenum, by the lampful', [
	"Both metals have an ore of their own, scattered through stone and deepslate, and you've likely walked past plenty: "
	"scheelite and powellite look exactly like the rock round them. Under a UV Lamp in a dark cave, scheelite glows "
	"blue-white and powellite yellow.",
	"Hot hydrochloric acid takes either straight to its oxide, to fire under hydrogen as before. Prospectors once told "
	"scheelite from quartz only by its weight, and since the 1930s they've hunted it at night with ultraviolet lamps.",
], [item('esoterra_core:scheelite'), item('esoterra_core:powellite')], deps=['tungsten', 'electricity:uv_lamp'])
c.caves('hidden_ores', more=["The Deep Gardens' Blacklight Caps grow over powellite, and light it up yellow by themselves."])
c.q('reefs', -1, 0, 'The Metal Reefs', 'Where the magma dropped them', [
	"The Basalt Galleries were cut through an old pool of magma, and its metals still lie where they sank. Black and "
	"white stripes are chromium's: rock like it in South Africa gives the world more of it than anywhere else. Bronze "
	"run down a wall like candle wax is nickel's, and pink bloom underfoot has cobalt beneath it.",
	"The bloom tells the time as well. It dries as the lava under it climbs, from pink to violet to blue, so when it's "
	"blue, run.",
], [look_tag('#esoterra_depths:reef_rock', 'Look at a metal reef', 'esoterra_depths:pentlandite')], deps=['hearth:ores'],
	caves_only=True)
c.q('mond', 0, 0, 'The Mond Process', 'Nickel that leaves as a gas', [
	"Pentlandite lies in bronze pods at the very bottom of the Basalt Galleries, or of the deepslate in a world without "
	"them. Fire it {Hot}, with a pipe on the Furnace for the sulfur dioxide, and hydrogen in a {Hot} Steel Furnace turns "
	"the calcine into crude nickel, still full of iron and copper.",
	"Carbon dioxide, off burning lime, comes out of a {Searing} Steel Furnace with coke in it as carbon monoxide. In a "
	"vat, that carries the crude nickel's nickel off as a gas, nickel carbonyl. Pipe the carbonyl over an iron nugget in "
	"a {Warm} Steel Furnace and it lays its nickel down in layers, a pellet at a time, giving the carbon monoxide back to "
	"go round again.",
	"Mond found the carbonyl in 1890, tracing why nickel valves at his works kept wasting away, and his refinery in "
	"Wales still makes nickel this way. Keep it in its pipes: breathed in, it barely bothers you until later.",
], [item('esoterra_core:nickel_pellet')],
	deps=['steel:flow', 'electrolysis:chlorine', 'glass_lab:vat', 'glass_lab:caustic', 'hearth:coke'])
c.caves('mond', swap=[(
	"Pentlandite lies in bronze pods at the very bottom of the Basalt Galleries, or of the deepslate in a world without "
	"them. Fire it {Hot},",
	"The bronze of the Nickel Falls is pentlandite, which sank through the molten rock as heavy drops, the way water sinks "
	"through oil, and set as it ran. Down the middle of the falls it's running yet, so mine the cold end. Fire it {Hot},")],
	deps=['reefs', 'steel:flow', 'electrolysis:chlorine', 'glass_lab:vat', 'glass_lab:caustic', 'hearth:coke'])
c.q('nickel', 1, 0, 'Nickel', 'Cast Blazing', [
	"Nickel pellets melt {Blazing}, an ingot's worth each, and the metal casts like any other.",
	"Its pipes, pump and tank hold fluids to {Searing}, and they're the only ones fluorine can't eat: a skin of nickel "
	"fluoride seals them.",
], [item('esoterra_core:nickel_ingot')], deps=['mond', 'steel:blazing', 'hearth:crucible'])
c.q('tungsten_heater', 2, 0, 'The Tungsten Heater', 'White hot, in argon', [
	"The Coil Winder draws a tungsten bar into filaments. Strung on molybdenum over a heater's casing, with nickel "
	"under them, they make a Tungsten Heater, which heats a basin {Blazing}, from 1,200 °C.",
	"Hot tungsten burns in air, so pipe argon into the heater's side, about a bucket for every 17 minutes it's hot. Run "
	"dry while hot, it smokes and burns out, and a filament mends it. A lamp's filament glows in argon for the same "
	"reason.",
	"@Ponder: the nichrome and tungsten heaters.",
], [item('esoterra_core:tungsten_heater')],
	deps=['tungsten', 'nickel', 'oil_and_air:air_column', 'electricity:coils'], **MILESTONE)
c.q('chromium', 0, 1, 'Chromium', 'Chrome green, then thermite', [
	"Chromite lies in thin black seams low in the Basalt Galleries, or deep in the deepslate in a world without them. "
	"Roast it with soda ash in a heated basin for yellow sodium chromate, and heat that with sulfur for chrome green, "
	"chromium oxide.",
	"Two of the oxide and aluminium powder make a thermite charge, and the crucible leaves a chromium button, as much "
	"of the world's pure chromium is still made.",
], [item('esoterra_core:chromium_button')], deps=['steel:thermite', 'glass_lab:caustic', 'acids:sulfur'])
c.caves('chromium', swap=[(
	"Chromite lies in thin black seams low in the Basalt Galleries, or deep in the deepslate in a world without them. "
	"Roast it with soda ash",
	"A Chromite Reef's black stripes are nearly all chromium's ore, and the little that strayed into other crystals "
	"coloured them: the green of its garnets, the red of its rubies. Roast the black with soda ash")],
	deps=['reefs', 'steel:thermite', 'glass_lab:caustic', 'acids:sulfur'])
c.q('nichrome', 1, 1, 'Nichrome', 'Wire that glows and lasts', [
	"Melt four parts nickel with a chromium button at {Blazing} for nichrome. The Coil Winder draws it into wire and "
	"winds the wire on a fire brick into a coil, and coils make a Nichrome Heater.",
	"Where iron wire scales away in air, nichrome grows a thin skin of oxide that keeps the air off, so its heater "
	"reaches {Searing}. Patented in 1906, it's what made the electric toaster possible.",
	"@Ponder: the nichrome and tungsten heaters.",
], [item('esoterra_core:nichrome_heater')], deps=['nickel', 'chromium', 'electricity:coils', 'hearth:fire_bricks'])
c.q('fluorine', 2, 1, 'Fluorine', 'Split in nickel', [
	"Molten potassium in hydrofluoric acid gives potassium fluoride, and stirred into more acid in a vat, a bifluoride "
	"melt. An Electrolyser on a vat of nickel tanks splits the acid in it into fluorine and hydrogen: keep it topped up "
	"with acid and the melt goes on. A Pressurizer seals the fluorine in a nickel cylinder to keep.",
	"Fluorine eats glass and every pipe, pump and tank but nickel's. Let loose, it burns whoever breathes it and sets "
	"fires.",
], [item('esoterra_core:fluorine_cylinder')],
	deps=['nickel', 'glass_lab:potassium', 'electricity:hydrofluoric', 'electrolysis:electrolyser',
		'electricity:vacuum'])
c.q('cobalt', -1, 0, 'Cobalt', 'What the leaching leaves', [
	"One nodule in four leaves a cobalt residue behind, and so does one crude nickel in four in the Mond process's vat. "
	"Leach it in sulfuric acid as the nodules were and bring it down with soda ash, fire that {Hot}, and hydrogen in a "
	"{Hot} Steel Furnace leaves cobalt powder.",
], [item('esoterra_core:cobalt_powder')], deps=['mond', 'acids:manganese'], any_dep=True)
c.caves('cobalt', x=-1, y=1, subtitle="The goblins' ore", desc=[
	"Under the Cobalt Gardens' pink bloom lies cobaltite, nearly half of it arsenic. Fire it {Hot}, with a pipe on the "
	"Furnace to carry off the fumes. German miners who breathed them blamed kobolds, the goblins of the mines, and the "
	"metal has had their name since the 1730s.",
	"The fire leaves cobalt oxide, and hydrogen in a {Hot} Steel Furnace leaves cobalt powder.",
], deps=['reefs', 'steel:flow', 'electrolysis:chlorine'], any_dep=False)

# ---------------------------------------------------------------- 11. The Pegmatites
# (0.128.0) the element goal's seventh stage (gen_pegmatites; card 69's pick, a chapter of its own after The Hard
# Metals): lithium along the middle row from the dike, rubidium and caesium crystallised as alums under it, and the
# lithium battery's cell over it, its plates and roll on one row and its electrolyte, cell and battery on the top one
c = Chapter('pegmatites', 'The Pegmatites', 'Lithium, rubidium and caesium', 'esoterra_core:lithium_battery')
c.q('pegmatite', 0, 0, 'Pegmatite', 'Granite with giant crystals', [
	"Pegmatite cuts the rock in steep pale dikes a few blocks thick, from y -32 up to 64, most often under hills, "
	"mountains and cold uplands. It's granite's last melt, so wet and slow to cool that its crystals grew huge.",
	"Pale green spodumene grows all through a dike, lilac lepidolite here and there, the odd black columbite, and white "
	"pollucite along its middle where it's thickest. The rock itself polishes and cuts like granite.",
	"Australia's Greenbushes pegmatite, dug for tin from 1888, is now the biggest lithium mine in hard rock anywhere.",
], [item('esoterra_core:spodumene')], deps=['hearth:ores'])
c.caves('pegmatite', title='The Kunzite Halls', subtitle='Crystals as thick as tree trunks', desc=[
	"Follow a rosy light through the Blue Reaches and it opens into a hall of kunzite, crystals as thick as tree trunks "
	"leaning wall to wall. They're spodumene, lithium's ore, in its pink gem form, found in California in 1902 and named "
	"for the gem expert at Tiffany's. The green ones, hiddenite, and the plain white fire just as well.",
	"The halls are the hearts of pegmatites, granite's last melt, so wet and slow to cool that its crystals grew huge: "
	"one spodumene from a South Dakota mine was over twelve metres long.",
], tasks=[item('esoterra_depths:kunzite_crystal')])
c.q('grotto', 0, 1, 'The Lepidolite Grotto', 'Lilac to the ceiling', [
	"The pale granite round a Kunzite Hall, marked like old writing, is a pegmatite's rind. Close beside nearly every "
	"hall is a smaller cave, walled in lilac mica that peels into sheets thinner than paper: lepidolite, which holds "
	"lithium, and rubidium in the place of a little of its potassium.",
	"The glassy white at its heart is pollucite, nearly a third caesium. It was the last of the melt to set, and got "
	"whatever fitted in no other crystal.",
], [item('esoterra_depths:lepidolite'), item('esoterra_depths:pollucite')], deps=['pegmatite'], caves_only=True)
c.q('lithium_carbonate', 1, 0, 'Lithium Carbonate', 'Roasted, leached, brought down', [
	"Fire spodumene {Searing} and its crystals swell open, loose enough for hot sulfuric acid in a heated basin to "
	"leach the lithium out. Stir soda ash into that liquor, heated, and lithium carbonate comes down: the white powder "
	"lithium is sold as.",
	"In 1949 an Australian doctor found that lithium salts calm mania, and the carbonate is still prescribed for it.",
], [item('esoterra_core:lithium_carbonate')],
	deps=['pegmatite', 'hearth:searing', 'acids:sulfuric', 'glass_lab:caustic'])
c.caves('lithium_carbonate', swap=[('Fire spodumene {Searing} and its crystals swell open,',
	'Fire kunzite {Searing} and its crystals swell open, losing their pink,')])
c.q('lithium', 2, 0, 'Lithium', 'The lightest metal', [
	"Hydrochloric acid turns the carbonate into lithium chloride, giving off carbon dioxide. Melt the chloride {Hot} "
	"and an Electrolyser splits it as it splits molten salt: lithium at one electrode, chlorine at the other. That's "
	"how the first real lump of it was freed, in 1855.",
	"It floats on water and fizzes away in it, so keep it dry.",
], [item('esoterra_core:lithium_ingot')], deps=['lithium_carbonate', 'acids:hydrochloric', 'electrolysis:sodium'])
c.q('alums', 1, 1, 'Alums', 'Settled out a metal at a time', [
	"Leach lepidolite in hot sulfuric acid and leave the liquor still in a basin or vat: an alum of potassium and "
	"rubidium settles out, and what's left is lithium liquor. Dissolve that alum in hot water and let it settle again, "
	"and rubidium alum comes out ahead of potash alum, being the less soluble. Potash alum fired {Searing} leaves "
	"alumina.",
	"Pollucite leached the same way settles caesium alum at once, the least soluble alum of all.",
], [item('esoterra_core:rubidium_alum')], deps=['pegmatite', 'acids:sulfuric', 'aluminium:hydroxide'])
c.caves('alums', deps=['grotto', 'acids:sulfuric', 'aluminium:hydroxide'])
c.q('rubidium', 2, 1, 'Rubidium', 'Boiled out by calcium', [
	"Stir rubidium alum with slaked lime and water: the lime takes its sulfate and aluminium and leaves rubidium "
	"hydroxide, which hydrochloric acid, heated, turns into rubidium chloride. Lay the chloride in a {Searing} Steel "
	"Furnace and pump in molten calcium: it takes the chlorine, and rubidium boils off for a Steel Condenser to catch, "
	"as sodium boils potassium off.",
	"A Pressurizer seals it in a glass ampoule, as it's sold. Poured out, it catches fire in the air, and in water it "
	"goes off harder than potassium.",
], [item('esoterra_core:rubidium_ampoule')],
	deps=['alums', 'glass_lab:caustic', 'acids:hydrochloric', 'electrolysis:calcium', 'glass_lab:potassium',
		'electricity:vacuum'])
c.q('caesium', 3, 1, 'Caesium', 'Rubidium, only more so', [
	"Caesium alum takes rubidium's road, from lime to calcium to the ampoule. Caesium melts at 28 °C, a hot summer's "
	"day, and in water it goes off as hard as TNT.",
	"Pollucite is named for Pollux: on Elba it turned up beside a mineral named for his twin, Castor.",
], [item('esoterra_core:caesium_ampoule')], deps=['rubidium'])
c.q('plates', 2, -1, 'The Plates', 'Cobalt on aluminium, coke on copper', [
	"Grind lithium carbonate with cobalt oxide and fire the blend {Searing} for lithium cobalt oxide, found at Oxford "
	"in 1980. A Deployer spreads it on aluminium sheet for the positive plate. Petroleum coke "
	"on copper sheet makes the negative plate, which soaks the lithium up between its layers as the cell charges.",
], [item('esoterra_core:cathode_sheet'), item('esoterra_core:anode_sheet')],
	deps=['lithium_carbonate', 'hard_metals:cobalt', 'oil_and_air:pet_coke', 'aluminium:aluminium'])
c.q('jelly_roll', 3, -1, 'The Jelly Roll', 'Wound up tight', [
	"Press polyethylene into separator film, thin and full of pores: it keeps the plates apart and lets the lithium "
	"through. The Coil Winder rolls a positive plate, a negative one and two films up tight, into what cell makers "
	"really do call a jelly roll.",
], [item('esoterra_core:jelly_roll')], deps=['plates', 'steel:polyethylene', 'electricity:coils'])
c.q('electrolyte', 1, -2, 'The Electrolyte', 'A salt in a solvent', [
	"Hydrofluoric acid turns lithium carbonate into lithium fluoride. Pipe fluorine into a Pressurizer over red "
	"phosphorus for phosphorus pentafluoride, and the fluoride takes that up in a vat as the cell's salt.",
	"Ethylene and oxygen over silver in a {Warm} Steel Furnace make ethylene oxide, and carbon dioxide stirred into "
	"that in a vat gives ethylene carbonate. Mix the salt into it for the electrolyte.",
	"Both gases sicken whoever breathes them, and ethylene oxide flashes at a flame: keep them in their pipes.",
], [item('esoterra_core:lithium_electrolyte_bucket')],
	deps=['lithium_carbonate', 'hard_metals:fluorine', 'electricity:phosphorus', 'electricity:hydrofluoric',
		'steel:polyethylene', 'oil_and_air:oxygen', 'hearth:silver', 'glass_lab:vat'])
c.q('cell', 3, -2, 'The Lithium Cell', 'Canned, filled and pressed', [
	"Can a jelly roll in aluminium sheet, fill it with electrolyte and press it shut, all on one belt. Charging drives "
	"the lithium out of the cobalt oxide and into the coke; using it lets the lithium run back.",
	"Sony sold the first in 1991, in a camcorder, built just this way.",
], [item('esoterra_core:lithium_cell')], deps=['jelly_roll', 'electrolyte'])
c.q('battery', 4, -2, 'The Lithium Battery', 'Eight Batteries in one', [
	"Six cells in an aluminium casing, strapped together with nickel sheet: a Lithium Battery, holding eight times "
	"what Power Grid's Battery does, at any heat. It comes 30% charged, as lithium batteries are shipped.",
	"Nothing in it stops the charge: whatever goes in past full turns to heat, so let a Threshold Switch on it stop "
	"the generator through a clutch. At 150 °C it runs away, venting smoke and then burning for up to forty seconds, "
	"setting fires and heating any battery against it. Crush the burnt shell for some of its cobalt back.",
	"@Ponder: the lithium battery.",
	"@Goggles show its charge and its heat.",
], [item('esoterra_core:lithium_battery')], deps=['cell', 'aluminium:al_casing', 'hard_metals:nickel'], **MILESTONE)

# ---------------------------------------------------------------- 12. The Rare Earths
# (0.129.0) the element goal's eighth stage (gen_rare_earths; card 77's pick, a chapter of its own after The
# Pegmatites): the heavy sand and its grains along the middle row into the bank, which the extractant over it fills;
# the bank opens the three liquors to its right, monazite's light rare earths over xenotime's heavy ones over
# columbite's pair, and red mud's scandium under them; zirconium under the grains, and hafnium, which needs both it and
# the bank, between them. Monazite's thorium over it and its cast metals to its right; xenotime's buttons to its right,
# and the distilled four between the cast metals (their lanthanum) and xenotime (three of their oxides)
c = Chapter('rare_earths', 'The Rare Earths', 'Too alike to part in one step', 'esoterra_core:separation_cell')
c.q('heavy_sand', 0, 0, 'Heavy Sand', 'What the waves leave behind', [
	"Waves carry off a beach's light sand and leave its heaviest grains in dark layers, a block or two down. That's heavy "
	"sand, and rivers leave some among their stream tin. In the 1880s ships came home from Brazil ballasted with it, "
	"and its thorium, wanted for gas lamps, started the whole rare earth industry.",
	"Columbite, for niobium and tantalum, is the odd black crystal in a pegmatite dike, the pale rock that cuts up "
	"through hills and mountains.",
], [item('esoterra_core:heavy_sand'), item('esoterra_core:columbite')], deps=['hearth:ores'])
c.q('grains', 1, 0, 'Three Grains', 'Sorted by a magnet', [
	"Run heavy sand under Power Grid's Electromagnet, on a depot or belt, and it pulls out the grains that are only "
	"faintly magnetic: honey-brown monazite and xenotime. What's left is zircon, which no magnet tugs at all.",
], [item('esoterra_core:monazite'), item('esoterra_core:xenotime'), item('esoterra_core:zircon')],
	deps=['heavy_sand', 'electricity:generator'])
c.q('extractant', 2, -1, 'The Extractant', 'Fished out of kerosene', [
	"Warm kerosene straight off a column, stirred with caustic soda, gives up its naphthenic acids as a soap. Sulfuric "
	"acid frees the acid, and kerosene thins it into extractant, as Chinese plants have parted yttrium since the "
	"1970s.",
], [item('esoterra_core:extractant_bucket')], deps=['glass_lab:draw', 'glass_lab:caustic', 'acids:sulfuric'])
c.q('bank', 2, 0, 'The Separation Bank', 'One step, cell after cell', [
	"Rare earths are so alike that no single step parts them, so a bank repeats one step cell after cell. Set "
	"Separation Cells end to end, up to 32, with a turning Mechanical Mixer two blocks over each, and fill them with "
	"extractant. It stays put, but for a millibucket lost with each bucket of liquor.",
	"Start on columbite: in hot hydrofluoric acid it gives a liquor a bank of three parts into tantalum and niobium. "
	"Pour it in at either end, and each element comes out at its own cell, counted from that end.",
	"@Ponder: the separation bank.",
	"@Goggles on a cell show what it gives, and what a short bank loses.",
], [item('esoterra_core:tantalum_liquor_bucket')],
	deps=['grains', 'extractant', 'steel:steel_parts', 'electricity:hydrofluoric'], **MILESTONE)
c.q('thorium', 3, -2, 'Thorium', 'What monazite holds back', [
	"The thorium hydroxide monazite leaves behind turns to the fluoride in hydrofluoric acid, and takes calcium's "
	"road to a button, like the heavy rare earths.",
	"It's radioactive, if slowly, and gas lamps once glowed white on a mantle of its oxide.",
], [item('esoterra_core:thorium_button')],
	deps=['light', 'steel:thermite', 'electrolysis:calcium', 'electricity:hydrofluoric'])
c.q('light', 3, -1, 'Monazite', 'The light rare earths', [
	"Crack monazite in hot caustic soda and take it up in hydrochloric acid, which leaves thorium behind now and "
	"then. Bleach, chlorine stirred into caustic soda in a vat, lifts out the cerium as yellow ceric hydroxide.",
	"A bank of 12 parts the rest: gadolinium, samarium, neodymium, then praseodymium four cells on, and lanthanum. "
	"Neodymium and praseodymium were taken for one element, didymium, for over forty years.",
], [item('esoterra_core:neodymium_liquor_bucket')],
	deps=['bank', 'glass_lab:caustic', 'acids:hydrochloric', 'electrolysis:chlorine'])
c.q('heavy', 3, 0, 'Xenotime', 'The heavy rare earths', [
	"Xenotime only cracks in caustic soda at {Blazing}. Take it up in sulfuric acid with zinc dust: zinc drops "
	"europium to a lower charge, and its sulfate falls out.",
	"A bank of 24 parts the rest, the heaviest first and yttrium last, as naphthenic acid takes yttrium least of all.",
], [item('esoterra_core:yttrium_liquor_bucket')],
	deps=['bank', 'steel:blazing', 'acids:sulfuric', 'acids:cadmium'])
c.q('niobium_tantalum', 3, 1, 'Niobium and Tantalum', 'A father and his daughter', [
	"Niobium's liquor boils dry to its oxide. Two of that with aluminium powder make a thermite charge, and the "
	"crucible leaves a niobium button. Tantalum's liquor with sylvite brings down a salt that molten sodium, heated, "
	"turns to powder: press it into bars and sinter them, as tungsten is.",
	"Chemists took the two for one element from 1809 to 1844, then named them for Tantalus and his daughter Niobe.",
], [item('esoterra_core:niobium_button'), item('esoterra_core:tantalum_bar')],
	deps=['bank', 'steel:thermite', 'hard_metals:sintering', 'electrolysis:sodium', 'glass_lab:potassium'])
c.q('scandium', 3, 2, 'Scandium', 'A trace in the red mud', [
	"Take red mud up in hydrochloric acid and a bank of two finds its trace of scandium. Its fluoride takes calcium's "
	"road to a button.",
], [item('esoterra_core:scandium_button')],
	deps=['bank', 'aluminium:liquor', 'acids:hydrochloric', 'steel:thermite', 'electrolysis:calcium'])
c.q('zirconium', 1, 1, 'Zirconium', "Rutile's road", [
	"Press zircon with coke and pitch into briquettes and chlorinate them in a {Blazing} Steel Furnace, as rutile is. "
	"Molten magnesium in a vat takes the tetrachloride to a sponge, and the Arc Furnace melts that into ingots.",
	"Zircon outlasts the rock it grew in: grains of it 4.4 billion years old are the oldest bits of the Earth ever "
	"found.",
], [item('esoterra_core:zirconium_ingot')],
	deps=['grains', 'steel:blazing', 'electrolysis:magnesium', 'glass_lab:vat', 'glass_lab:tar_cuts',
		'electricity:arc'])
c.q('hafnium', 2, 1, 'Hafnium', "Zirconium's twin", [
	"Zirconium tetrachloride in water makes a liquor whose few parts of hafnium a bank of five takes out. Boil "
	"hafnium's liquor dry to hafnia, and it goes zirconium's way to the metal.",
	"Reactor fuel is clad in zirconium, which neutrons pass straight through, but only once its hafnium is out: "
	"hafnium soaks them up.",
], [item('esoterra_core:hafnium_ingot')], deps=['zirconium', 'bank'])
c.q('cast', 4, -1, 'Cast Rare Earths', 'Split by current', [
	"An element liquor boils dry to its oxide in a heated basin, and ceric hydroxide fires {Hot} into ceria. An "
	"Electrolyser splits the oxide into molten metal, to cast as aluminium is: lanthanum, cerium, praseodymium or "
	"neodymium.",
	"Neodymium for magnets is still made just so, out of its oxide in a bath of molten salts.",
], [item('esoterra_core:lanthanum_ingot'), item('esoterra_core:neodymium_ingot')],
	deps=['light', 'electrolysis:electrolyser', 'hearth:molds'])
c.q('distilled', 4, 0, 'Boiled Off Lanthanum', 'Samarium, europium, thulium, ytterbium', [
	"These four boil far below lanthanum. Stir one's oxide with a lanthanum ingot in a {Blazing} basin: the lanthanum "
	"takes the oxygen, and the metal boils off, to set as crystals only on a coil condenser fitted to the basin.",
	"Fire europium's sulfate {Searing} for its oxide first.",
], [item('esoterra_core:samarium_crystal'), item('esoterra_core:europium_crystal')],
	deps=['cast', 'heavy', 'steel:blazing', 'glass_lab:iodine'])
c.q('buttons', 4, 1, 'Calcium Buttons', 'A fluoride and a spark', [
	"Hydrofluoric acid brings the fluoride down out of an element liquor. Shapeless-craft it with three calcium "
	"nuggets into a charge, and a Thermite Crucible lights it: calcium takes the fluorine and leaves a button of "
	"gadolinium, terbium, dysprosium, holmium, erbium, lutetium or yttrium.",
	"@Ponder: the Thermite Crucible.",
], [item('esoterra_core:yttrium_button')],
	deps=['heavy', 'steel:thermite', 'electrolysis:calcium', 'electricity:hydrofluoric'])
# (0.130.0) the stage's uses (gen_rare_earth_uses; card 89's pick, in this chapter after each use's elements): the
# field magnets right of the cast metals that give their neodymium, the hot-running ones under them, by the buttons'
# dysprosium; YBCO under the buttons, out of xenotime's yttrium (its line passing between the buttons and niobium), and
# the cable right of it; the gas lamp over the cast metals, beside thorium, out of monazite's thorium and cerium
c.q('magnets', 5, -1, 'Field Magnets', 'A field for nothing', [
	"Melt neodymium with iron and boron at {Blazing}, and hydrogen bursts the alloy to powder. Pressed onto a steel "
	"plate and sintered in the Sintering Clamp, it's a field magnet with no field yet: an Electromagnet drawing 5 A or "
	"more gives it one.",
	"Set round a generator's rotors in place of windings, magnets give a stronger field for no current at all, which "
	"is why most electric cars' motors are built round them. The voltage then follows the speed alone.",
	"Heat weakens them, and past 80 °C what they lose stays lost till an Electromagnet tops them up. The generator's "
	"own current warms them, and so does anything hot beside them.",
	"@Ponder: field magnets.",
	"@Goggles on a magnet show its field and heat.",
], [item('esoterra_core:neodymium_field_magnet')],
	deps=['cast', 'electrolysis:boron', 'steel:blazing', 'hard_metals:sintering'])
c.q('hot_magnets', 5, 0, 'Magnets That Take the Heat', 'Dysprosium in the melt', [
	"A dysprosium button in the melt makes a magnet a touch weaker but good to 180 °C, which is why the hot-running "
	"motors of electric cars carry dysprosium. Samarium and cobalt, with iron, copper and zirconium, hold to 300 °C, if "
	"weaker still.",
], [item('esoterra_core:neodymium_dysprosium_field_magnet')], deps=['magnets', 'buttons'], optional=True)
c.q('ybco', 4, 2, 'YBCO', 'One, two, three', [
	"Boil yttrium liquor dry for yttria, stir barium sulfide with soda ash and water for barium carbonate, and fire "
	"copper {Hot} to its black oxide. One, two and three of them make a blend that, heated in oxygen, turns to YBCO: "
	"short of that oxygen it never superconducts.",
	"Found in 1987, it was the first thing to superconduct in a bath of liquid nitrogen, which is all the cold its "
	"cable needs.",
], [item('esoterra_core:ybco')], deps=['heavy', 'electrolysis:barium', 'glass_lab:caustic', 'oil_and_air:oxygen'])
c.q('cable', 5, 2, 'Superconducting Cable', 'No resistance, no limit', [
	"Lay YBCO and a silver cap on nickel plate for tape, wind two round copper on the Coil Winder, and vacuum-seal the "
	"core in aluminium for cable. Lay it as you would pipe, with a Cable Termination on each end to take Power Grid's "
	"wires.",
	"Pump liquid nitrogen into any termination. Cold, every termination on the cable is one with the rest, with no "
	"resistance and no current limit, which let a kilometre of it under a German city do a 110,000-volt line's work at "
	"10,000 volts from 2014. Run dry, it quenches, and the terminations part till it's cold again.",
	"@Ponder: superconducting cable.",
	"@Goggles on a termination show its nitrogen.",
], [item('esoterra_core:superconducting_cable'), item('esoterra_core:cable_termination')],
	deps=['ybco', 'hard_metals:nickel', 'hearth:silver', 'electricity:vacuum', 'aluminium:aluminium',
		'oil_and_air:nitrogen'], **MILESTONE)
c.q('gas_lamp', 4, -2, 'The Gas Lamp', 'Light from an ash', [
	"Stir cotton stockings into thorium and ceric hydroxides in nitric acid for gas mantles. Fit one to a Gas Lamp and "
	"pipe it fuel gas, methane, hydrogen or ethylene.",
	"Lit, the stocking burns away to an ash of thoria with a pinch of ceria. Pure thoria barely glows, but the pinch "
	"makes it shine white, light 15 to a bare flame's 8, and lit streets so from the 1890s into the 1930s. The ash "
	"crumbles if the lamp is broken, and a redstone signal shuts the gas off.",
	"@Ponder: the Gas Lamp.",
], [item('esoterra_core:gas_mantle'), item('esoterra_core:gas_lamp')], deps=['light', 'acids:nitric'])

# ---------------------------------------------------------------- 13. Radioactivity
# (0.131.0) the element goal's ninth stage (gen_uranium; card 101's pick, a chapter of its own after The Rare Earths):
# the ore first, radiation over it and the Lead Pig left of that, the counter's line above; uranium along the middle
# row from the leach to the metal; the leach residue under the leach and the radium row to its right, radon under
# radium out of the same chloride, and the bank's traces of actinium and protactinium under the residue
c = Chapter('radioactivity', 'Radioactivity', 'Uranium and what it decays into', 'esoterra_core:radiation_counter')
c.q('uraninite', 0, 0, 'Uraninite', 'Pitchblende', [
	"Uraninite runs in steep black veins through the Blue Reaches, or deep in the deepslate and granite in a world "
	"without them, and takes an iron pickaxe. Carnotite lies in canary-yellow beds a few blocks under badlands.",
	"Both are radioactive, and so is nearly everything made from them.",
], [item('esoterra_core:uraninite')], deps=['hearth:ores'])
c.caves('uraninite', title='Pitchblende', subtitle="Uranium's ore, and most of what comes of it", desc=[
	"The Pitchblende Hollows in the Wasteland's Ash Hollows are lined with it, black and heavy, in lumps like boiling pitch, crusted orange "
	"and yellow where water has got in. Carnotite lies closer to home, in canary-yellow beds a few blocks under badlands, "
	"but the radium and the rest come only out of pitchblende.",
	"Both are radioactive, and so is nearly everything made from them.",
], tasks=[item('esoterra_depths:pitchblende')])
# (0.161.0) the ore at the bottom of the hollows' pools (Depths' ReactorPitchblendeBlock)
c.q('reactor', 0, 1, 'The Reactor Nobody Built', 'Fifty seconds in every five minutes', [
	"The ore at the bottom of a hollow's pool is rich enough to run as a reactor by itself. The water over it slows its "
	"neutrons until they split more uranium, and it burns blue, until its heat boils the water off and it stops. Then the "
	"water seeps back. Watch from the bank, and stay out of the pool until the light goes.",
	"In 1972 a French works found uranium from Gabon with some of its uranium-235 missing. It had burnt up where it lay: "
	"nearly two billion years ago the ore ran just like this, half an hour on and two and a half off.",
], [look('esoterra_depths:reactor_pitchblende[awake=true]', 'See it awake', 'esoterra_depths:reactor_pitchblende')],
	deps=['uraninite'], caves_only=True)
# (0.158.0) what the UV Lamp shows of uranium (gen_uv)
c.q('autunite', -1, 0, 'Autunite', 'Follow the green', [
	"Water seeping through a uraninite vein carries a little of its uranium off and leaves it on the cave walls near by "
	"as autunite, a crust of yellow-green scales. Hardly any mineral glows brighter: under a UV Lamp it blazes green "
	"from across a cave, and the vein is a few blocks behind it.",
	"Glowing uranium salts are how radioactivity was found, in 1896, by a physicist trying whether minerals that glow "
	"give off X-rays: his fogged a wrapped photographic plate even in a dark drawer.",
], [item('esoterra_core:autunite')], deps=['uraninite', 'electricity:uv_lamp'], optional=True)
c.caves('autunite', swap=[(
	"Water seeping through a uraninite vein carries a little of its uranium off and leaves it on the cave walls near by "
	"as autunite, a crust of yellow-green scales. Hardly any mineral glows brighter: under a UV Lamp it blazes green "
	"from across a cave, and the vein is a few blocks behind it.",
	"Water seeping through pitchblende carries a little of its uranium off and leaves it on the walls near by as autunite, "
	"a crust of yellow-green scales. Hardly any mineral glows brighter: turn a UV Lamp on in a hollow and it blazes green "
	"all round you. The emerald plates beside it stay dark. They're torbernite, the same but for its copper, which puts a "
	"glow out.")])
c.q('radiation', 0, -1, 'Radiation', 'It builds up', [
	"Radiation builds up in whoever is near it, slowly, as a green haze closing in over your sight, and settles again "
	"by half every minute and a half. Once the haze is full it hurts, through any armour, until you get away.",
	"What you carry counts in full. Anything else falls off with the square of the distance, and every block between "
	"cuts it: lead to a fiftieth, water to a quarter, stone, brick and metal by half, the rest by a fifth.",
	"The still air of a cave within four blocks of bare uranium ore holds radon, which nothing clears: mine the ore "
	"out or wall it off. Miners in Saxony's Ore Mountains long died of a mountain sickness that doctors found in 1879 "
	"to be lung cancer, and by the 1930s laid to the radon in the shafts.",
	"@Tooltips say how radioactive a thing is.",
], [check()], deps=['uraninite'], icon='esoterra_core:deepslate_uraninite_ore')
c.caves('radiation', icon='esoterra_depths:pitchblende')
c.q('lead_pig', -1, -1, 'The Lead Pig', 'Lead all round', [
	"Hospitals still carry radioactive medicines in lead pots called pigs. This one holds a stack and lets out a "
	"hundredth of its radiation, set down or carried.",
], [item('esoterra_core:lead_pig')], deps=['radiation', 'hearth:tin_lead', 'bloom_iron:press'])
c.q('scintillator', 1, -2, 'The Scintillator', 'A crystal that flashes', [
	"Sodium iodide pulled in the Crystal Puller with a trace of thallium makes a crystal that flashes, too faintly to "
	"see, wherever a ray strikes it. Found in 1948, it's still in radiation detectors today.",
], [item('esoterra_core:scintillation_crystal')],
	deps=['glass_lab:iodine', 'glass_lab:caustic', 'acids:thallium', 'electricity:crystal_puller', 'oil_and_air:argon'])
c.q('photomultiplier', 2, -2, 'The Photomultiplier Tube', 'A flash into a pulse', [
	"Caesium and antimony on the window of a vacuum-sealed tube knock out an electron for each flash, and every nickel "
	"plate down the tube knocks out several more for each one that strikes it: a good tube turns one electron into a "
	"million, and a flash too faint to see into a pulse of current.",
], [item('esoterra_core:photomultiplier_tube')],
	deps=['electricity:vacuum', 'hearth:antimony', 'hard_metals:nickel', 'pegmatites:caesium', 'electricity:power_grid'])
c.q('counter', 1, -1, 'The Radiation Counter', 'Hear what you can\'t see', [
	"The scintillator, its tube and a germanium transistor to turn each pulse into a click, in a brass case. Keep it in "
	"your hotbar and it clicks faster the more radiation there is where you stand, its needle swinging to match. Past "
	"about 770 clicks a second the dial turns red, and whoever stays there fills up.",
	"Set down, it gives its reading as a redstone signal.",
	"@Ponder: the Radiation Counter.",
], [item('esoterra_core:radiation_counter')],
	deps=['radiation', 'scintillator', 'photomultiplier', 'electricity:germanium_transistors', 'hearth:brass'],
	**MILESTONE)
c.q('leaching', 1, 0, 'Leaching', 'Acid and a little bleach', [
	"Stir uraninite into sulfuric acid with a little bleach, which raises its uranium to the charge that dissolves, "
	"for uranium liquor. Half the time it leaves a residue with the radium in it. Carnotite needs no bleach, and gives "
	"some of its vanadium too.",
	"In a vat you keep the helium uraninite gives off: uranium's rays are helium nuclei, caught in the rock, and acid "
	"on a uranium mineral gave up the first helium ever found on Earth, in 1895.",
], [item('esoterra_core:uranium_liquor_bucket')], deps=['uraninite', 'acids:sulfuric', 'electrolysis:chlorine'])
c.caves('leaching', swap=[('Stir uraninite into', 'Stir pitchblende into'), ('the helium uraninite gives', 'the helium pitchblende gives')])
c.q('yellowcake', 2, 0, 'Yellowcake', 'Brought down by caustic soda', [
	"Caustic soda brings the uranium down out of the liquor as yellowcake, which uranium mills still ship by the drum.",
], [item('esoterra_core:yellowcake')], deps=['leaching', 'glass_lab:caustic'])
c.q('green_salt', 3, 0, 'Green Salt', 'Two steps from the metal', [
	"Hydrogen over yellowcake in a {Hot} Steel Furnace takes it to brown uranium dioxide, what reactor fuel pellets are "
	"pressed from. Hot hydrofluoric acid turns the dioxide into uranium tetrafluoride, better known as green salt.",
], [item('esoterra_core:green_salt')],
	deps=['yellowcake', 'steel:steel_furnace', 'electrolysis:chlorine', 'electricity:hydrofluoric'])
c.q('uranium', 4, 0, 'Uranium', 'Fired in a can', [
	"Seal two green salt and a magnesium ingot in a steel can and fire it {Hot}: the magnesium takes the fluorine, and "
	"the uranium runs together at the bottom as a derby, to melt {Searing} and cast. Sealed steel cans like it made "
	"two tons of uranium in 1942, at a college in Iowa, for the first nuclear reactor.",
], [item('esoterra_core:uranium_ingot')],
	deps=['green_salt', 'electrolysis:magnesium', 'steel:steel', 'hearth:searing', 'hearth:molds'], **MILESTONE)
c.q('radium_barium', 1, 1, 'Radium Hides in Barium', 'Crystallised out together', [
	"Stir the leach residue into hot hydrochloric acid with barium chloride. Radium is so like barium that it "
	"crystallises out with it, and the liquor left over keeps the last traces of actinium and protactinium.",
], [item('esoterra_core:radium_barium_chloride')],
	deps=['leaching', 'acids:hydrochloric', 'electrolysis:barium'])
c.q('radium_chloride', 2, 1, 'Four Into One', 'Crystallised three times over', [
	"Each round dissolves four in hot water and lets one crystallise again with all their radium, giving back the "
	"barium chloride: three rounds take 64 crude crystals to one of radium chloride. Marie Curie did this thousands of "
	"times in a leaky shed, and by 1902 had a tenth of a gram of radium chloride out of tons of pitchblende.",
], [item('esoterra_core:radium_chloride')], deps=['radium_barium'])
c.q('radium', 3, 1, 'Radium', 'Into mercury, and out again', [
	"Radium chloride in water is radium solution. An Electrolyser takes its radium into mercury, and hydrogen over that "
	"in a {Hot} Steel Furnace boils the mercury off and leaves a bead, the way Marie Curie first freed the metal, in "
	"1910.",
	"It's strongly radioactive: carry it in a Lead Pig.",
], [item('esoterra_core:radium_bead')],
	deps=['radium_chloride', 'electrolysis:electrolyser', 'glass_lab:mercury', 'steel:steel_furnace',
		'electrolysis:chlorine'])
c.q('radon', 3, 2, 'Radon', 'Frozen out of radium\'s breath', [
	"Radium solution left in a vat fills its top with emanation: the radon its radium decays into, in the hydrogen and "
	"oxygen its rays split out of the water. The vat keeps the solution, and since radium takes 1,600 years to halve, "
	"it never runs dry.",
	"Pipe the emanation into a second vat of liquid nitrogen and the radon freezes out, a millibucket from every "
	"twenty, to seal in an ampoule. Frozen, it glows yellow by its own radiation, going orange-red as it's chilled "
	"further.",
], [item('esoterra_core:radon_ampoule')],
	deps=['radium_chloride', 'glass_lab:vat', 'oil_and_air:nitrogen', 'steel:pressurizer'])
c.q('traces', 1, 2, 'Actinium and Protactinium', 'Traces in the tailings', [
	"A bank of five separation cells finds the traces left in the tailings liquor: protactinium at its first cell, "
	"actinium at its fifth, a couple of millibuckets a pass. Hydrofluoric acid brings each down as its fluoride, which "
	"calcium takes to a button in the Thermite Crucible.",
	"A tonne of uraninite holds about a third of a gram of protactinium, and a fifth of a milligram of actinium.",
], [item('esoterra_core:protactinium_button'), item('esoterra_core:actinium_button')],
	deps=['radium_barium', 'rare_earths:bank', 'electricity:hydrofluoric', 'steel:thermite', 'electrolysis:calcium'])

# ---------------------------------------------------------------- 14. The Pile
# (0.132.0) the element goal's tenth stage (gen_pile; card 116's pick, a chapter of its own after Radioactivity): the
# pile along the top two rows, from graphite through the channel, its slugs and its source to going critical, then
# its rods, the gadolinium stop, its boilers, the zirconium cans and the fire; spent fuel down the middle into the bank
# and out to neptunium, plutonium, technetium, promethium and the glass; polonium under the slugs, and the targets
# climbing to the right, plutonium's to americium and curium, curium's to berkelium, californium, einsteinium and
# fermium
c = Chapter('pile', 'The Pile', 'Neutrons, slowed down and put to work', 'esoterra_core:fuel_channel')
c.q('graphite', 0, 0, 'Graphite', 'Baked, then arced', [
	"Petroleum coke kneaded hot with pitch makes green carbon blanks. Bake them {Hot} and the Arc Furnace turns them to "
	"graphite: coke this pure, since a trace of boron would swallow the neutrons a pile runs on.",
	"Graphite slows neutrons without catching them, and a slow neutron is the kind uranium catches best.",
], [item('esoterra_core:graphite_block')], deps=['oil_and_air:pet_coke', 'glass_lab:tar_cuts', 'hearth:hot', 'electricity:arc'])
c.q('channel', 1, 0, 'Fuel Channels', 'Bored and lined', [
	"A block of graphite lined with an aluminium tube is a fuel channel. Channels laid end to end make a line, and each "
	"wants graphite on all four sides to slow its neutrons. Hanford's first pile ran 2,004 tubes like these from its "
	"front face to its back.",
], [item('esoterra_core:fuel_channel')], deps=['graphite', 'aluminium:aluminium'])
c.q('slugs', 1, 1, 'Fuel Slugs', 'Uranium in a can', [
	"A uranium ingot and an aluminium sheet make two slugs. Push one into the open end of a line and it shoves the rest "
	"along, the last dropping out of the far end into whatever's there to catch it, as fresh slugs pushed spent ones "
	"out of Hanford's piles into a pool.",
	"A full line takes a push only once something in it is done. Sneak to push anyway.",
], [item('esoterra_core:fuel_slug')], deps=['channel', 'radioactivity:uranium'])
c.q('source', 1, -1, 'A Neutron Source', 'Something to start it', [
	"A running pile makes its own neutrons, but a cold one can wait a long while for the first. Radium sealed in steel "
	"with beryllium gives a steady trickle, its rays knocking neutrons out of the beryllium, which is how the neutron "
	"was found, in 1932. Push one into a channel.",
], [item('esoterra_core:radium_beryllium_source')],
	deps=['channel', 'radioactivity:radium', 'electrolysis:beryllium', 'steel:steel'])
c.q('critical', 2, 0, 'Critical', 'A chain that keeps itself going', [
	"Each uranium atom that splits sets two or three neutrons loose, and slowed by the graphite, enough of them split "
	"more uranium that a pile big enough keeps itself going. A cube of graphite five blocks a side, with four lines "
	"through it a block in from its faces, will do. The goggles say what it multiplies its neutrons by: past 1, its "
	"power climbs until its own heat holds it back.",
	"A running pile is as radioactive as it is powerful, so wall it in. The first went critical under the stands of a "
	"Chicago football field on 2 December 1942, and made half a watt.",
	"@Ponder: the Fuel Channel.",
], [{'type': 'advancement', 'advancement': 'esoterra_core:pile/critical', 'criterion': '',
	'title': 'Be there when a pile goes critical', 'icon': 'esoterra_core:fuel_channel'}],
	deps=['slugs', 'source'], **MILESTONE)
c.q('rods', 3, -1, 'Control Rods', 'Something to drink the neutrons', [
	"A control rod is an absorber in a steel sheath. In a shaft left through a pile it drinks neutrons where they're "
	"thickest, so it's worth most near the middle, and a piston or contraption moving rods in and out counts them as "
	"they go. In, a pile runs cooler; out, hotter. Five blocks a side runs itself, but a bigger pile runs hot enough "
	"to burst aluminium cans unless its rods hold it back: a thermocouple bolted to it reads its heat, and gives it "
	"as a redstone signal for a piston to answer.",
	"Every rod wears as it drinks: cadmium soonest, then boron carbide and silver-indium-cadmium, and hafnium lasts so "
	"long that submarines' reactors are held back by it.",
], [item('esoterra_core:cadmium_control_rod')], deps=['critical', 'acids:cadmium', 'steel:steel'])
c.q('gadolinium', 4, -1, 'The Emergency Stop', 'Gadolinium in the shaft', [
	"Nothing stable drinks neutrons like gadolinium. A bucket of its liquor poured into a rod shaft is worth two and a "
	"half rods a block, enough to stop a pile dead: Canada's reactors keep tanks of gadolinium solution ready to shoot "
	"into their cores for the same job.",
], [item('esoterra_core:gadolinium_liquor_bucket')], deps=['rods', 'rare_earths:light'])
c.q('boilers', 3, 0, 'Steam on Top', 'Its heat, put to work', [
	"Boilers built on a pile's top take its graphite's heat: passively from 100 °C, each block under one like a fed "
	"Blaze Burner from 200 °C, and like a superheated one from 400 °C. The more steam they draw, the harder a pile can "
	"run.",
], [check()], deps=['critical', 'bloom_iron:boiler'], icon='create:steam_engine')
c.q('zirconium', 4, 0, 'Zirconium Cans', 'For a pile run hot', [
	"Aluminium cans give way at 400 °C, so a pile hot enough to superheat its boilers needs zirconium's, which hold to "
	"1,200 °C and let neutrons through as freely. A Pressurizer seals them round the uranium in helium.",
], [item('esoterra_core:zirconium_fuel_slug')],
	deps=['boilers', 'rare_earths:zirconium', 'steel:pressurizer', 'radioactivity:leaching'])
c.q('fire', 3, 1, 'Fire!', 'Mind the cans', [
	"A can nearing its limit rings the pile's alarm, and one kept past it for ten seconds fails, its uranium catching "
	"fire. The line smokes radioactive fallout out of its open ends, and once the graphite's past 250 °C the fire creeps along the line and into its neighbours. Water at either "
	"end puts the whole line out, leaving burnt slugs to push through.",
	"Windscale's pile burned like this for three days in October 1957, until they turned water on it.",
], [check()], deps=['critical'], icon='esoterra_core:burnt_fuel_slug')
c.q('spent', 2, 2, 'Spent Fuel', 'Hotter out than in', [
	"A slug that's given all it has comes out spent, full of what its uranium split into and far more radioactive than "
	"it went in. Carry it in a Lead Pig. Hot nitric acid dissolves it into spent fuel liquor, the xenon it bred "
	"bubbling off.",
], [item('esoterra_core:spent_fuel_liquor_bucket')], deps=['critical', 'acids:nitric'])
c.q('reprocessing', 3, 2, 'Reprocessing', 'What the uranium became', [
	"A separation bank parts spent fuel liquor into uranium to go round again, plutonium, neptunium, technetium, "
	"promethium and the fission waste.",
], [item('esoterra_core:plutonium_liquor_bucket')], deps=['spent', 'rare_earths:bank'])
c.q('np_pu', 4, 2, 'Neptunium and Plutonium', 'Past uranium', [
	"Hydrofluoric acid brings each down out of its liquor as a fluoride, and calcium takes it to a button in the "
	"Thermite Crucible, the way Los Alamos made its plutonium metal from 1944.",
	"Neptunium was the first element past uranium, found in 1940, and plutonium followed within months: named, like "
	"uranium, for the planets, the next two out.",
], [item('esoterra_core:neptunium_button'), item('esoterra_core:plutonium_button')],
	deps=['reprocessing', 'electricity:hydrofluoric', 'steel:thermite', 'electrolysis:calcium'])
c.q('technetium', 3, 3, 'Technetium', 'The first made element', [
	"Ammonia brings technetium out of its liquor as ammonium pertechnetate, which hydrogen in a {Searing} Steel "
	"Furnace takes to a powder to press and sinter into a bar.",
	"It was the first element made rather than found, in 1937, out of a strip of molybdenum from an early cyclotron, "
	"and its name is Greek for artificial.",
], [item('esoterra_core:technetium_bar')],
	deps=['reprocessing', 'oil_and_air:ammonia', 'electrolysis:chlorine', 'steel:steel_furnace',
		'hard_metals:sintering'])
c.q('promethium', 4, 3, 'Promethium', 'The missing rare earth', [
	"The one rare earth with no stable form, so there's none to mine: it was found in 1945 among uranium's fission "
	"products, and named for Prometheus, who stole fire from the gods. Hydrofluoric acid and lithium take it to a "
	"button.",
], [item('esoterra_core:promethium_button')],
	deps=['reprocessing', 'electricity:hydrofluoric', 'steel:thermite', 'pegmatites:lithium'])
c.q('glass', 2, 3, 'Waste into Glass', 'Locked away', [
	"Fission waste liquor boils down in a basin to a dry calcine. Mixed with boron oxide and sand and fired {Searing}, "
	"it melts into a block of dark glass that can't leak or spill, as France has kept its waste since 1978.",
], [item('esoterra_core:vitrified_waste')], deps=['reprocessing', 'electricity:boron', 'hearth:searing'])
c.q('polonium', 1, 2, 'Polonium', 'Bismuth, one step up', [
	"Bismuth sealed in an aluminium can is a target: push it through a pile like a slug and the neutrons turn it to "
	"polonium. Hot hydrochloric acid takes the polonium up, and it plates itself onto silver dropped in, leaving the "
	"bismuth behind. In a {Hot} Steel Furnace a stream of argon carries it off the silver, and it comes down as a bead.",
	"The Curies found it in 1898 and named it for Marie's Poland. It's so radioactive it glows blue.",
], [item('esoterra_core:polonium_bead')],
	deps=['critical', 'hearth:bismuth', 'acids:hydrochloric', 'hearth:silver', 'steel:steel_furnace',
	     'oil_and_air:argon'])
c.q('am_cm', 5, 2, 'Americium and Curium', 'Plutonium, built up', [
	"A plutonium button sealed in a can as a target builds up in a pile into americium and curium. The bank parts them "
	"out of nitric acid, and barium takes each to a button, as it did for both in 1951.",
	"Americium, named for the Americas as europium above it is for Europe, sits in smoke alarms; curium, named for the "
	"Curies, is so radioactive it warms itself.",
], [item('esoterra_core:americium_button'), item('esoterra_core:curium_button')],
	deps=['np_pu', 'acids:nitric', 'rare_earths:bank', 'electrolysis:barium'])
c.q('curium_targets', 5, 1, 'Curium Targets', 'Only where it\'s thickest', [
	"Curium takes up neutrons only where they're thickest, past 100 kW at its channel: a pile run hard, its heat "
	"drawn off by boilers. There it builds up into the elements past it, as curium targets do in Oak Ridge's reactor "
	"today.",
], [item('esoterra_core:irradiated_curium_target')], deps=['am_cm', 'boilers'])
c.q('bk_cf', 6, 1, 'Berkelium and Californium', 'Named for where they were made', [
	"Dissolved in nitric acid, a curium target gives the bank berkelium and californium, and lithium takes each to a "
	"button. Both were first made at Berkeley, in 1949 and 1950.",
	"Californium splits all by itself, so a speck sealed in steel makes the strongest of the neutron sources, and real "
	"reactors are started on one.",
], [item('esoterra_core:berkelium_button'), item('esoterra_core:californium_button')],
	deps=['curium_targets', 'electricity:hydrofluoric', 'steel:thermite', 'pegmatites:lithium'])
c.q('es_fm', 6, 2, 'Einsteinium and Fermium', 'Too little for a button', [
	"A curium target's liquor holds the merest traces of einsteinium and fermium, too little ever to make a lump of. "
	"The Electrolyser plates each onto a platinum disc as a film.",
	"Both turned up in the fallout of the first hydrogen bomb, in 1952, and stayed secret until 1955. Einsteinium "
	"glows blue in the dark by its own radioactivity.",
], [item('esoterra_core:einsteinium_film'), item('esoterra_core:fermium_film')],
	deps=['curium_targets', 'electrolysis:electrolyser', 'acids:pure_platinum'])
# (0.133.0) the pile's use (gen_pile_uses; card 128's pick, after their elements): the polonium heater under polonium.
# (0.139.0) plutonium-238, its heat source, the thermocouples and the Radioisotope Generator they met in were taken out
c.q('heater', 1, 3, 'Polonium Heater', 'Warm for a few months', [
	"Polonium beads set into a steel drum give off heat with no fuel and no power, and whatever stands on it takes it "
	"as from a fire: {Searing} past two beads' worth, {Hot} past one, {Warm} past half a bead.",
	"Polonium halves every 138 days, so a heater cools a step at a time: top it up as it fades. Lunokhod 1 kept warm "
	"through the moon's nights on one, in 1970.",
	"@Ponder: the Polonium Heater.",
], [item('esoterra_core:polonium_heater')], deps=['polonium', 'steel:steel'])

# ---------------------------------------------------------------- 15. The Accelerator
# (0.134.0) the element goal's last stage (gen_accelerator; card 142's pick, a chapter of its own after The Pile).
# (0.135.0) the cyclotron is five multiblocks standing round its magnet (cards 143-153): down the middle, the magnet and
# the parts round it, the magnet from its coils and dee chamber on the left, meeting with the wheels and the trap at the
# first atom and the light beams after it; along the bottom, niobium-titanium and liquid helium to the superconducting
# magnet and its heavy beams
c = Chapter('accelerator', 'The Accelerator', 'One atom at a time', 'esoterra_core:cyclotron')
c.q('copper_coil', 0.5, -3, 'Magnet Coils', 'Copper round iron', [
	"Copper wire wound round iron plates on the Coil Winder makes a magnet coil. Sixteen of them, eight round each of "
	"the magnet's poles, bend a cyclotron's beam into a circle, and three more go into its ion injector and target "
	"station.",
], [item('esoterra_core:copper_magnet_coil')], deps=['electricity:coils'])
c.q('dee', 0.5, -2, 'The Dee Chamber', 'A kick every lap', [
	"Inside the Dee Chamber, a tank its pumps keep empty of air, two hollow electrodes shaped like a D sit back to "
	"back. The voltage between them flips millions of times a second, and the beam gets a kick each time it crosses "
	"the gap.",
	"A faster beam swings wider, so every lap takes just as long and one steady rhythm keeps up with it. That was the "
	"whole trick of the first cyclotron, in 1931, and it was 11 cm across.",
], [item('esoterra_core:dee_chamber')], deps=['electricity:vacuum', 'steel:steel'])
c.q('cyclotron', 2, -2, 'The Cyclotron Magnet', 'Seven across, four high', [
	"Plate Steel round the 16 coils, with the Dee Chamber in their middle, makes a cyclotron's magnet, seven blocks "
	"square and four high. It forms as the last block goes in, and the rest of the cyclotron stands round it.",
	"Copper coils draw 6 kW through the two terminals on its back, and warm as they work: pipe water through them and "
	"it comes back out warm. Left hot, they stop at 120 °C.",
	"@Ponder: the Cyclotron.",
], [look_tag('#esoterra_core:cyclotron', 'Build a cyclotron magnet', 'esoterra_core:cyclotron')],
	deps=['copper_coil', 'dee'])
c.q('injector', 2, -4, 'The Ion Injector', 'Atoms stripped bare', [
	"An Ion Source on a magnet coil, standing on the middle of the magnet's top, makes the beam: its hot tungsten "
	"filament strips atoms of their electrons, and the coil focuses the ions down into the dees.",
	"Feed it the beam's element in any pure form, by hand, pipe or funnel. A nugget's worth, or a millibucket of a "
	"gas, makes two minutes of beam.",
], [look_tag('#esoterra_core:ion_injector', 'Build an ion injector', 'esoterra_core:ion_injector')],
	deps=['copper_coil', 'hard_metals:tungsten_heater', 'steel:steel'])
c.q('station', 2, -3, 'The Target Station', 'Where the beam ends', [
	"A Target Chamber between lead and two magnet coils, on Steel Casings, makes the station at the beamline's end. "
	"The beam strikes a target wheel turning in the chamber, and the coils bend what it makes aside into an Atom Trap.",
	"Filled traps come out of its front, into a chest, a funnel or onto a belt.",
], [look_tag('#esoterra_core:target_station', 'Build a target station', 'esoterra_core:target_station')],
	deps=['copper_coil', 'steel:steel_casing', 'hearth:tin_lead', 'aluminium:titanium'])
c.q('rf', 2, -1, 'RF Cavities', 'Ringing like a bell', [
	"An RF Amplifier behind 13 copper casings makes an RF cavity, where the voltage that flips the dees rings like a "
	"note in a bell. Lay one against each side of the magnet, and wire each amplifier's two terminals across a supply: "
	"1 kW for a light beam, 3 kW for a heavy one.",
], [look_tag('#esoterra_core:rf_cavity', 'Build an RF cavity', 'esoterra_core:rf_cavity')],
	deps=['electricity:vacuum', 'electricity:coils', 'bloom_iron:machines'])
c.q('pumps', 2, 0, 'Turbomolecular Pumps', 'The last of the air', [
	"A turbomolecular pump on each of the magnet's back ports knocks the last air out of the dee chamber with spinning "
	"titanium blades. Real ones turn tens of thousands of times a minute; these make do with 256 RPM or faster.",
	"On the moon there's no air left to knock out, so a magnet there needs none.",
], [item('esoterra_core:turbomolecular_pump', 2)], deps=['aluminium:titanium', 'steel:steel'])
c.q('beamline', 2, 1, 'The Beamline', 'Straight and narrow', [
	"Beam Pipe carries the beam level from the magnet's front port to the target station, up to 64 blocks. A beam's "
	"ions all push each other apart, so it spreads as it goes: put a Quadrupole Magnet in it at least every 4 blocks "
	"to squeeze it back into a line, and a Bending Magnet at each corner.",
	"@Ponder: the Beamline.",
], [item('esoterra_core:beam_pipe'), item('esoterra_core:quadrupole_magnet'), item('esoterra_core:bending_magnet')],
	deps=['steel:steel', 'electricity:power_grid'])
c.q('wheels', 3.5, -4, 'Target Wheels', 'Spun so it lasts', [
	"A Deployer coats a titanium wheel with the target: an ingot of bismuth, lead or gold, a button from the pile, or "
	"einsteinium's film. Real targets are laid just as thin on titanium foil and spun, so the beam never sits on one "
	"spot long enough to burn through.",
], [item('esoterra_core:bismuth_target_wheel')], deps=['aluminium:titanium', 'hearth:bismuth'])
c.q('trap', 4.5, -4, 'The Atom Trap', 'Room for one', [
	"Gold-plated rings, two discs sawn from a samarium-cobalt magnet and an etched die, sealed in a glass bottle under "
	"vacuum, make a trap whose fields hold a single atom. A target station fills the empty ones put into it.",
	"Atoms of nobelium straight out of an accelerator have been caught in traps like this one at a time, and weighed "
	"there, since 2010.",
	"@Ponder: the Atom Trap.",
], [item('esoterra_core:atom_trap')], deps=['rare_earths:hot_magnets', 'electricity:dies', 'electricity:vacuum'])
c.q('astatine', 4, -1.5, 'One Atom', 'Helium on bismuth', [
	"Feed the ion injector helium, give the target station a bismuth wheel and empty traps, and power the RF cavities "
	"and the coils. Helium's 2 protons and bismuth's 83 make 85, astatine, about one atom a minute, and every pair "
	"works the same way: beam plus target.",
	"The rarest element found in nature was first made just like this, in 1940, by a cyclotron at Berkeley.",
	"@Goggles on the magnet say what it's waiting for.",
], [item('esoterra_core:astatine_atom_trap')],
	deps=['cyclotron', 'injector', 'station', 'rf', 'pumps', 'beamline', 'wheels', 'trap', 'radioactivity:leaching',
		'electricity:generator'], **MILESTONE)
c.q('light', 5.5, -1.5, 'Light Beams', 'Helium to oxygen', [
	"The same cyclotron makes seven more: francium from oxygen on gold, and the six elements past fermium from helium, "
	"boron, carbon, nitrogen and oxygen on the pile's targets. The heavier the atom, the longer it takes, from two "
	"minutes to a quarter of an hour.",
], [item('esoterra_core:%s_atom_trap' % e) for e in ('francium', 'mendelevium', 'nobelium', 'lawrencium',
	'rutherfordium', 'dubnium', 'seaborgium')],
	deps=['astatine', 'oil_and_air:oxygen', 'oil_and_air:nitrogen', 'electrolysis:boron', 'pile:es_fm', 'pile:am_cm',
		'pile:bk_cf'])
c.q('nbti', 1, 3, 'Niobium-Titanium', 'Wire with no resistance', [
	"A niobium button pressed onto a titanium ingot and melted into one in the Arc Furnace is niobium-titanium, and "
	"the Coil Winder draws it into wire inside copper. Below about -264 °C it carries current with no resistance at "
	"all, so a magnet wound of it, like those in most MRI scanners, takes no power to run as long as it's kept that "
	"cold.",
], [item('esoterra_core:niobium_titanium_wire')],
	deps=['rare_earths:niobium_tantalum', 'aluminium:titanium', 'electricity:arc', 'electricity:coils'])
c.q('sc_coil', 2, 3, 'Superconducting Coils', 'Wire in a cryostat', [
	"Niobium-titanium wire sealed under vacuum in a cryostat of steel and aluminium is a superconducting coil. It bends "
	"beams too stiff for copper, calcium's to zinc's, and draws no power at all while liquid helium keeps it cold.",
], [item('esoterra_core:superconducting_magnet_coil')],
	deps=['nbti', 'electricity:vacuum', 'steel:steel', 'aluminium:aluminium'])
c.q('liquid_helium', 2, 4, 'Liquid Helium', 'The coldest liquid', [
	"Helium liquefies in the Expansion Valve as hydrogen does, but only with liquid hydrogen piped in to chill it "
	"first: above about -233 °C, letting helium expand warms it. It boils at -269 °C.",
	"It was first liquefied in 1908, in Leiden, and three years later the same lab found mercury cooled in it "
	"carrying current with no resistance at all.",
], [item('esoterra_core:liquid_helium_bucket')],
	deps=['radioactivity:leaching', 'oil_and_air:hydrogen', 'oil_and_air:valve', 'steel:pressurizer'])
c.q('sc_cyclotron', 4, 3, 'Superconducting Cyclotron', 'Stiff beams bent', [
	"Wind the magnet with superconducting coils instead and the same cyclotron bends beams of calcium, chromium, iron, "
	"nickel and zinc, while its coils draw nothing. Pipe liquid helium in to keep them cold: it boils away slowly, and "
	"the helium it gives off comes back out to be liquefied again.",
	"Pipe it in aluminium, nickel, brass or copper: like liquid nitrogen, it cracks steel, iron and PVC.",
	"@Goggles on the magnet show its helium.",
], [look('esoterra_core:cyclotron_part[superconducting=true]', 'Build a superconducting cyclotron magnet',
	'esoterra_core:superconducting_cyclotron')], deps=['astatine', 'sc_coil', 'liquid_helium'], **MILESTONE)
c.q('heavy', 5.5, 2.5, 'Lead and Bismuth', 'Just hard enough', [
	"Chromium, iron, nickel and zinc fired at lead and bismuth just hard enough to fuse make the seven elements from "
	"bohrium to nihonium, each new atom cool enough to hold together. The slowest, nihonium, takes an hour.",
], [item('esoterra_core:%s_atom_trap' % e) for e in ('bohrium', 'hassium', 'meitnerium', 'darmstadtium',
	'roentgenium', 'copernicium', 'nihonium')],
	deps=['sc_cyclotron', 'hard_metals:chromium', 'hard_metals:nickel', 'hearth:tin_lead', 'hearth:bismuth'])
c.q('calcium', 5.5, 3.5, 'Calcium on the Pile\'s Metals', 'The end of the row', [
	"Calcium fired at plutonium, americium, curium, berkelium and californium makes the last five, flerovium to "
	"oganesson, which ends the table's seventh row.",
], [item('esoterra_core:%s_atom_trap' % e) for e in ('flerovium', 'moscovium', 'livermorium', 'tennessine',
	'oganesson')],
	deps=['sc_cyclotron', 'electrolysis:calcium', 'pile:np_pu', 'pile:am_cm', 'pile:bk_cf'])

# ---------------------------------------------------------------- 16. The Moon
c = Chapter('moon', 'The Moon', 'Up, across and down again', 'esoterra_core:rocket_nose')
c.q('lox', 0, 0, 'Liquid Oxygen', 'Most of a rocket', [
	"The liquefier takes the air column's oxygen as it takes air: squeezed, chilled and let through the Expansion "
	"Valve, a fifth of it comes out liquid. It cracks steel and iron, as liquid air does.",
	"A rocket is mostly fuel at lift-off, and most of its fuel is liquid oxygen, so give the plant a head start.",
], [item('esoterra_core:liquid_oxygen_bucket')], deps=['oil_and_air:air_column'])
c.q('engine', 1, -1, 'Rocket Engine', 'Lit by a spark plug', [
	"A steel pump for the kerosene and an aluminium one for the oxygen feed a titanium chamber over a steel bell, "
	"between four fins, and a spark plug lights it. Mechanical Crafters put it together, as they do every part of a "
	"rocket.",
], [item('esoterra_core:rocket_engine')], deps=['aluminium:titanium', 'electricity:spark_plug'])
c.q('tanks', 1, 0, 'Fuel Tanks', 'Two of oxygen to one of kerosene', [
	"Kerosene rides in titanium, liquid oxygen in aluminium, which the cold doesn't crack: the same pair the Saturn "
	"V's first stage burned, over 2,000 tonnes of it in two and a half minutes. The engine burns nearly two parts "
	"oxygen to one, so stack about two oxygen tanks to each kerosene tank: the wrong mix leaves fuel unburnt.",
], [item('esoterra_core:rocket_kerosene_tank'), item('esoterra_core:rocket_oxygen_tank')],
	deps=['lox', 'oil_and_air:cuts', 'aluminium:titanium'])
c.q('nose', 1, 1, 'Rocket Nose', 'It does the sums', [
	"A cabin for three under a titanium cone. It weighs the whole rocket against the engine's thrust and works out how "
	"far the fuel aboard will take it, by the rocket equation, first worked out in 1810 for war rockets, nearly a "
	"century before anyone flew a plane.",
	"Reaching the moon takes 4,500 m/s, coming home 1,200, so a rocket that comes back is mostly fuel. Cargo weighs "
	"too: 10 kg an item.",
], [item('esoterra_core:rocket_nose')], deps=['aluminium:titanium', 'electricity:etched', 'electricity:vacuum'])
c.q('pad', 2, -1, 'Launch Pad', 'Fuelled from below', [
	"Steel casing round andesite bars, for the rocket to stand on. Pipe kerosene and liquid oxygen into its sides and "
	"each goes up to its own tanks, lowest first.",
], [look('esoterra_core:launch_pad', 'Build a Launch Pad', 'esoterra_core:launch_pad')], deps=['steel:steel_casing'])
c.q('air', 2, 1, 'Bring Air', "There's none up there", [
	"Create's diving helmet breathes from a backtank on the moon as it does under water, but there's no air to top it "
	"up from. A Spout fills one with oxygen or air on a depot or belt: a bucket is a full load, fifteen minutes of "
	"breath.",
	"Nothing burns there either, so bring glowstone or lamps, not torches.",
], [check()], deps=['oil_and_air:air_column'], icon='create:copper_backtank')
c.q('launch', 2, 0, 'To the Moon', 'Ten, nine, eight...', [
	"Stack the engine, the tanks and the nose on the pad, fuel it and start the countdown. The rocket climbs until the "
	"sky goes black, crosses over and comes down on its engine, over the spot it left from.",
	"Up there you fall six times slower and jump three times as high.",
	"@Ponder: any part of the rocket.",
], [dimension('esoterra_core:moon', 'Reach the moon', 'esoterra_core:regolith')],
	deps=['engine', 'tanks', 'nose', 'pad', 'air'], **MILESTONE)
c.q('rock', 3, -1, 'Moon Rock', 'Bright highlands, dark plains', [
	"The highlands are white anorthosite. The plains are basalt under darker dust, with ilmenite a few blocks down, "
	"where on Earth it lies deep. The oldest, deepest craters keep ice in their floors, the moon's only water, as the "
	"real moon's shadowed polar craters do, some colder than Pluto.",
	"All six Apollo landings brought home 382 kg of it: at 10 kg an item, 38 items of cargo.",
], [item('esoterra_core:cobbled_anorthosite')], deps=['launch'])
c.q('home', 3, 0, 'The Way Home', 'A quarter of the way out', [
	"Going home is the same again: sit in and count down. Nothing on the moon makes kerosene, so the fuel home rides "
	"out in the tanks. Hydrogen kept for the trip boils off while you look around, so don't dawdle.",
	"It comes down where it left from, back on its pad if nothing's been built there since.",
], [dimension('minecraft:overworld', 'Get back to Earth', 'minecraft:grass_block')], deps=['launch'])
# the rocket's upgrades (0.54.0): stages, liquid hydrogen, a landing to fly, and what the moon gives back; since 0.98.0
# staging opens with the engine and liquid hydrogen with liquid nitrogen, as neither needs a flight first
c.q('stages', 1, -2, 'Staging', 'Leave the empties behind', [
	"A Decoupler splits a rocket into stages, each with its own engine and tanks. The bottom one burns first; run dry, "
	"it drops away for good and the next engine lights.",
	"What it sheds, the rest no longer lifts, so a tall rocket carries more cargo, not just more fuel.",
	"@Ponder: the Rocket Decoupler.",
], [item('esoterra_core:rocket_decoupler')], deps=['engine'])
c.q('landing', 3, 1, 'Soft Landing', 'Under 3 m/s', [
	"Near the ground, whoever boarded first flies it down: W and S work the throttle, with height, sink rate and fuel "
	"on screen. With nobody aboard, it lands itself.",
	"Faster than 3 m/s, the legs crumple and it won't fly until 4 Titanium Sheets mend them. Faster than 6 m/s, the "
	"crew feels it too.",
	"@Ponder: the Rocket Engine.",
], [check('Landed softly')], deps=['launch'], icon='esoterra_core:rocket_engine')
c.q('armalcolite', 4, -1.5, 'Armalcolite', 'Titanium from the moon', [
	"The moon's own titanium ore, named for Apollo 11's crew, ARMstrong, ALdrin and COLlins, and found on Earth only "
	"later. It sits at the hearts of the ilmenite beds under the dark plains, richer than the ilmenite round it. Crush "
	"it for rutile.",
], [item('esoterra_core:armalcolite')], deps=['rock'])
c.q('fusion', 4, -0.5, 'Fusion Heater', 'Moon dust, burning', [
	"Billions of years of solar wind have sown the moon's dust with helium-3, which Earth hardly has: its air and "
	"magnetic field turn the wind away. Fire regolith {Blazing} in a Furnace and it comes off with the glass, the dark "
	"regolith of the plains giving the most. Pump it off as you would the Furnace's other gases.",
	"A Fusion Heater burns it under a boiler, as hot as two superheated Blaze Burners. A bucket lasts 17 minutes.",
	"@Ponder: the Fusion Heater.",
], [item('esoterra_core:fusion_heater')], deps=['rock'])

# the iron meteorites in the craters (0.160.0), and the two metals that come out of nothing else, each with a quest of
# its own along one row
c.q('meteorites', 4, 0.5, 'Meteorites', 'Look for dark glass', [
	"Most of what strikes the moon goes up as vapour, but the slowest can leave pieces of itself in the crater it dug. "
	"Climb a rim and look for dark glass on the floor, dust melted by the blow: there's torn metal in the middle, at the "
	"foot of the peak if the crater has one, and more of it lying loose all round.",
	"The first meteorite ever found anywhere but Earth came home in Apollo 12's moon dust, a speck a few millimetres "
	"across.",
], [item('esoterra_core:meteoritic_iron')], deps=['rock'])
c.q('osmium', 5, 0.5, 'Osmium', 'Mind the fumes', [
	"Meteoritic iron is about a sixteenth nickel, with a trace of osmium and iridium. Stir four pieces with carbon "
	"monoxide in a vat: it carries the nickel off, as it does in the Mond process, and leaves the iron and a dark "
	"residue.",
	"Fire the residue {Hot}. Its osmium comes off as the tetroxide: pipe that out of the Furnace into a {Hot} Steel "
	"Furnace, where hydrogen turns it to metal. If the first Furnace's tank is full, or holds something else, the gas "
	"goes up the chimney instead, and blinds whoever is standing by.",
], [item('esoterra_core:osmium_powder')], deps=['meteorites', 'hard_metals:mond'])
c.q('iridium', 6, 0.5, 'Iridium', 'What the fire leaves', [
	"What stays in the Furnace is iridium's oxide. Lay it in a {Hot} Steel Furnace and run hydrogen over it for the "
	"metal.",
	"While the Earth was young and molten, nearly all its iridium and osmium sank to the core with its iron. Iron "
	"meteorites are bits of smaller worlds' cores, broken open, so they still hold theirs.",
], [item('esoterra_core:iridium_sponge')], deps=['osmium'])

# ---------------------------------------------------------------- Applied Energistics
# (0.165.0) only in the book of a game with that mod. One chain out of the sky stone boulders in the moon's craters: their
# crystals along the top make the cable and the power, their photomasks along the bottom the chips, and the two meet in the
# first network, which wants only logic processors (0.166.0). The other two crystals' processors open what it can grow into:
# gallium arsenide's, above, the bigger cells, each on the element that did the same for real storage, and what is carried
# in the hand; silicon carbide's, below, the drive and the controller; and crafting to order, between them, takes both, as
# the bridge does that puts Earth and the moon on one network. The mod's own words for its things stay (drive, cell,
# channel), and what its tooltips and Ponder say is left to them
c = Chapter('energistics', 'Applied Energistics', 'Everything you own, behind one screen', 'ae2:controller',
	energistics=True)
c.q('sky_stone', 0, 0, 'Sky Stone', 'A boulder, split open', [
	"Iron isn't all that lands on the moon: of every twenty meteorites seen to fall on Earth, nineteen are stone. Some of "
	"the bigger craters hold a black boulder that broke in two as it struck. Nothing like it has ever come down on "
	"Earth, so everything in this chapter starts up there.",
	"@Ponder: sky stone.",
], [item('ae2:sky_stone_block')], deps=['moon:meteorites'])
c.q('certus', 1, 0, 'Certus Quartz', 'Grown in the dark', [
	"The boulder was hollow, and certus quartz lines the inside. A crystal that only comes from space isn't so odd: "
	"the first natural quasicrystal, whose pattern never repeats, turned up in 2009 in a rock that proved to be a "
	"meteorite.",
	"Take the crystals and leave the budding blocks they grow on. More come back, slowly, but a pickaxe spoils the "
	"block.",
], [item('ae2:certus_quartz_crystal')], deps=['sky_stone'])
c.q('grown', 1, -1, 'Grown at Home', 'One trip is enough', [
	"In the Second World War submarines cut America off from Brazil's quartz, and every radio needed a slice, so "
	"chemists learned to grow it: scrap quartz dissolves in hot caustic soda and settles again on a seed crystal, less "
	"than a millimetre a day.",
	"Nether quartz dissolves into water glass the same way. Run that through a {Hot} Steel Furnace with a certus "
	"crystal in it and more certus grows on the seed, giving most of the caustic soda back.",
	"@Ponder: a Certus Quartz Crystal.",
], [item('esoterra_core:water_glass_bucket'), item('ae2:certus_quartz_crystal', 64)],
	deps=['certus', 'glass_lab:caustic', 'steel:steel_furnace'])
c.q('charger', 2, 0, 'The Charger', 'Quartz that holds a charge', [
	"Squeeze quartz and it makes a voltage, as Marie Curie's future husband and his brother found in 1880. Put a "
	"voltage on it and it flexes, which is how a watch keeps time: a sliver of quartz in it shivers 32,768 times a "
	"second.",
	"Certus goes one better and keeps the charge. A crank and some patience will do to begin with, and later an Energy "
	"Acceptor against the Charger's side.",
	"@Ponder: the Charger.",
], [item('ae2:charged_certus_quartz_crystal')], deps=['certus', 'steel:steel', 'electricity:coils'])
c.q('compass', 2, -1, 'The Meteorite Compass', 'It forgets north', [
	"Leave a compass in the Charger and it points to the nearest Mysterious Cube instead of north. There are none on "
	"Earth, so down here it only spins. Up there it knows the ground somebody has been near, so keep walking.",
], [item('ae2:meteorite_compass')], deps=['charger'], optional=True)
c.q('fluix', 3, 0, 'Fluix', 'Three things in a puddle', [
	"Charged certus, nether quartz and redstone thrown into water together come out as fluix, the purple crystal that "
	"every cable here is made with. A mixer will do it by the basin.",
	"Do it on Earth. On the moon the puddle boils away first.",
], [item('ae2:fluix_crystal')], deps=['charger'])
c.q('quartz_glass', 3, -1, 'Quartz Glass', 'Nothing in it but quartz', [
	"Soda and lime are what let window glass melt so easily. Quartz with nothing added wants {Blazing} heat, or an "
	"arc.",
	"It keeps what you write in it, too, so storage cells are cased in it. In 2019 the whole of Superman, the 1978 "
	"film, was written into a piece the size of a drinks coaster, to last for centuries.",
], [item('ae2:quartz_glass')], deps=['steel:blazing'])
c.q('fibre', 4, 0, 'Quartz Fibre', 'Light on a wire', [
	"A Coil Winder draws quartz glass out into fibre, and fluix turns fibre into network cable.",
	"A little germanium in the core keeps the light from leaking out, so the same glass goes twice as far. The cables "
	"under the oceans are made that way: after fifteen kilometres, half the light is still in them.",
], [item('ae2:quartz_fiber'), item('ae2:fluix_glass_cable')],
	deps=['quartz_glass', 'fluix', 'electricity:power_grid'])
c.q('growth', 4, -1, 'Budding Quartz', 'Or let it grow by itself', [
	"A block of certus dropped into water with a charged crystal starts to bud. Buds take their time, until Growth "
	"Accelerators stand round the block.",
	"Each one wears it out a little, and in the end it's plain certus again, to be charged and dropped back in. Only "
	"the flawless ones in the boulders last for ever, and no pickaxe brings one home.",
], [item('ae2:growth_accelerator')], deps=['fibre'], optional=True)
c.q('cube', 1, 1, 'The Mysterious Cube', 'Nobody grew this', [
	"The boulder formed round something somebody made. Break it and three photomasks fall out, each with a circuit drawn "
	"on it in chromium on quartz glass, just as a chip maker's are.",
	"One of each will do for good: a Deployer never wears them out, and over a plain photomask each prints a copy of "
	"itself.",
], [item('esoterra_core:logic_photomask'), item('esoterra_core:calculation_photomask'),
	item('esoterra_core:engineering_photomask')], deps=['sky_stone'])
c.q('logic', 5, 1, 'Logic in Silicon', 'Transistors first, wires last', [
	"An etched wafer is thousands of transistors joined up to nothing. Coat it in aluminium, and the logic photomask "
	"decides which of them meet. Real chips were sold that way, made alike by the thousand and wired to order: in 1981 "
	"one of them did the work of eighteen in the ZX81 home computer.",
	"Saw it into dies and set one in Bakelite, with gold wire to carry its signals and a sliver of certus to keep time.",
	"@Ponder: a Logic Processor.",
], [item('ae2:logic_processor')],
	deps=['cube', 'electricity:etched', 'electricity:dies', 'aluminium:aluminium', 'glass_lab:bakelite'])
c.q('calculation', 7, -1, 'Gallium Arsenide', 'Quicker than silicon', [
	"A network's cleverer parts want a quicker chip than silicon makes. The line that prints logic prints this one too, "
	"on another crystal and through a mask of its own. The Cray-3 supercomputer was built round gallium arsenide, and "
	"just one was ever delivered, in 1993.",
	"Arsenic would sooner boil than melt, so the crystal grows {Searing} under a lid of molten boron oxide that keeps "
	"it in. And hardly anything etches gold, so it goes on over the resist, and acetone floats it off wherever it isn't "
	"wanted.",
	"@Ponder: a Calculation Processor.",
], [item('esoterra_core:gallium_arsenide_boule'), item('ae2:calculation_processor')],
	deps=['network', 'aluminium:gallium', 'glass_lab:arsenic', 'glass_lab:spirit_cuts'])
c.q('engineering', 7, 1, 'Silicon Carbide', 'Next to diamond', [
	"The heavy end of a network, its drives and controllers, wants a chip that doesn't mind heat or high voltage. "
	"Silicon carbide takes what would kill silicon, so electric cars run their motors through it. It prints on the same "
	"line as the other two.",
	"Somebody trying for diamonds made it first, in 1891, and it came out nearly as hard. Only diamond or boron carbide "
	"will lap it, no acid touches it, and it takes fluorine to etch it. It grows {Blazing}, out of a carbon crucible "
	"that feeds it carbon until there's no crucible left.",
	"@Ponder: an Engineering Processor.",
], [item('esoterra_core:silicon_carbide_boule'), item('ae2:engineering_processor')],
	deps=['network', 'hard_metals:chromium', 'hard_metals:fluorine'])
c.q('cannon', 7, -2, 'The Matter Cannon', 'It fires nuggets', [
	"Coils throw a metal nugget at whatever you point them at, and its weight does the rest, as in the tungsten and "
	"uranium darts that go through armour. So read down the periodic table: the heavier the atom, the harder it hits.",
	"It loads like a storage cell, in an ME Chest.",
], [item('ae2:matter_cannon')], deps=['calculation', 'pegmatites:cell'], optional=True)
c.q('painting', 6, -2, 'Thirty-Two Colours', 'Paint for cable', [
	"Cables of different colours never join, so two networks can run side by side. Telephone engineers keep wires apart "
	"the same way: ten colours, two to a pair, are enough to tell twenty-five pairs from each other.",
	"A Color Applicator has thirty-two, and paints cable where it lies. It fills like a storage cell, in an ME Chest, "
	"with dyes or paint balls.",
	"@Ponder: the Color Applicator.",
], [item('ae2:color_applicator')], deps=['calculation', 'pegmatites:cell'], optional=True)
c.q('power', 5, 0, 'Power for It', 'Watts in, network on', [
	"An Energy Acceptor is where a network drinks. Wire its two posts to Power Grid, either way round. It's watts that "
	"count: it takes up to 1,000, and makes each one into 5 AE a tick.",
	"Its capacitors cover a busy moment and no more, so leave a battery on the wires for when the generator stops.",
	"@Ponder: the Energy Acceptor.",
], [item('esoterra_core:energy_acceptor')],
	deps=['fibre', 'electricity:generator', 'electricity:dies'])
c.q('network', 6, 0, 'One Screen for Everything', 'Your first network', [
	"An ME Chest with a cell in it, a terminal and power, all on one cable, and that's a network. The terminal lists "
	"everything in the cell and finds it by name.",
	"A cell runs out of kinds before it runs out of room: 63 different things and no more, whatever its size. A chest "
	"of odds and ends fills one sooner than a hill of cobblestone.",
	"@Ponder: the ME Terminal.",
], [item('ae2:chest'), item('ae2:item_storage_cell_1k'), item('ae2:terminal')],
	deps=['power', 'logic', 'aluminium:aluminium'], **MILESTONE)
c.q('cells_16k', 8, -1, 'Melted, Not Magnetised', 'Germanium, antimony and tellurium', [
	"Three cells' insides make the next one's, four times the size. Past the second, each also wants what took real "
	"storage that far.",
	"Here it's the film in a rewritable disc. A laser melts a spot of it in billionths of a second, and the spot "
	"freezes dull or shiny, which reads as a nought or a one.",
], [item('ae2:item_storage_cell_16k')],
	deps=['calculation', 'acids:germanium', 'hearth:antimony', 'glass_lab:tellurium'])
c.q('cells_64k', 9, -1, 'Pixie Dust', 'Three atoms thick', [
	"In 2001 a layer of ruthenium three atoms thick let a hard disk hold four times as much. It makes the magnetic "
	"layers above and below it pull opposite ways, so they stay put when they're smaller. The engineers called it "
	"pixie dust, and it does the same for a cell.",
], [item('ae2:item_storage_cell_64k')], deps=['cells_16k', 'acids:residue'])
c.q('cells_256k', 10, -2, 'Hafnium', 'Five atoms was too thin', [
	"By 2007 the insulation inside a chip's transistors was five atoms thick, and current leaked straight through it. "
	"Hafnium oxide does the same job in a thicker layer, and chips went on shrinking. It goes into the biggest cell "
	"there is.",
], [item('ae2:item_storage_cell_256k')], deps=['cells_64k', 'rare_earths:hafnium'])
c.q('singularity', 10, -1, 'A Singularity', 'A quarter of a million of anything', [
	"Squeeze the Earth to the size of a marble and it becomes a black hole. A Matter Condenser settles for 256,000 of "
	"whatever you can spare, with a 64k cell's insides to hold it together until it's done.",
	"Blow one up beside an ender pearl and two come back, each knowing what the other is up to.",
], [item('ae2:quantum_entangled_singularity')], deps=['cells_64k'])
c.q('drive', 7, 2, 'Ten Cells at Once', 'The ME Drive', [
	"An ME Drive has bays for ten cells where the chest has one. They go in and come out with the network running, as the "
	"disks in a data centre do, and each keeps what's in it.",
	"When you move up to bigger cells, an ME IO Port empties the old ones into the network.",
	"@Ponder: the ME IO Port.",
], [item('ae2:drive')], deps=['engineering'])
c.q('channels', 8, 1, 'Eight to a Cable', 'And a controller for more', [
	"Most things on a network take a channel each, and a cable carries eight. Without an ME Controller, eight is all "
	"the network gets.",
	"Each face of a controller feeds thirty-two more down a dense cable. Smart cable lights up to show how many are "
	"taken.",
	"@Ponder: the ME Controller.",
], [item('ae2:controller'), item('ae2:fluix_smart_cable')], deps=['engineering', 'steel:pvc'])
c.q('tunnels', 9, 2, 'In Here, Out There', 'Tunnels through a cable', [
	"What goes into one end of a P2P Tunnel comes out of the other, wherever on the network that is. A new one carries "
	"channels, thirty-two of them through a cable that holds eight.",
	"Touch it with a pipe, a funnel, a torch or a Device Connector and it carries fluids, items, light or power "
	"instead.",
	"@Ponder: the tunnel.",
], [item('ae2:me_p2p_tunnel')], deps=['channels'], optional=True)
c.q('bridge', 11, 1, 'The Quantum Bridge', 'Earth and the moon on one network', [
	"In 2009 the state of one ytterbium atom was carried to another a metre away, with nothing but light passed between "
	"them. By 2017 it had been done from the ground to a satellite, 1,400 km off.",
	"Yours goes further. Build a ring at each end, give each one half of an entangled pair, and the moon base has the "
	"whole of your storage. Both ends have to stay loaded, by you or by a Spatial Anchor.",
	"@Ponder: the ME Quantum Ring.",
], [item('ae2:quantum_ring'), item('ae2:quantum_link')],
	deps=['singularity', 'channels', 'rare_earths:distilled', 'accelerator:nbti', 'aluminium:titanium'], **MILESTONE)
c.q('spatial', 6, 2, 'Spatial Storage', 'Cut out a piece of the world', [
	"Pylons mark out a box, and a Spatial IO Port swaps everything in it, walls, machines and you, for whatever the "
	"cell held. It saves up the power for that by itself, so a big box takes a while.",
	"Cutting space takes a good ruler, so each size of cell holds what the metre has been: a bar of platinum and "
	"iridium from 1889, waves of krypton's orange light from 1960, and since 1983 how far light gets in a slice of a "
	"second, which caesium keeps.",
], [item('ae2:spatial_io_port'), item('ae2:spatial_storage_cell_2')],
	deps=['engineering', 'acids:pure_platinum', 'moon:iridium', 'aluminium:titanium'], optional=True)
c.q('buses', 7, 0, 'In, Out and On File', 'Import, export and storage buses', [
	"An import bus pulls things out of whatever it touches, and an export bus pushes them in. A storage bus moves "
	"nothing: the vault, chest or tank behind it shows up on the terminal as if it were a cell.",
	"@Ponder: any of the three.",
], [item('ae2:import_bus'), item('ae2:export_bus'), item('ae2:storage_bus')], deps=['network'])
c.q('crafting_terminal', 8, 0, 'The Crafting Terminal', 'A workbench that restocks itself', [
	"A terminal with a crafting grid. What you use up, it puts back out of storage.",
], [item('ae2:crafting_terminal')], deps=['calculation'])
c.q('autocraft', 9, 0, 'It Makes Itself', 'Patterns, providers and a CPU', [
	"By 1805 silk looms read their patterns off punched cards, and America counted its 1890 census the same way. Blank "
	"Patterns are your cards. Write a recipe on one, put it in a Pattern Provider against a Molecular Assembler, and "
	"ask the terminal for one.",
	"The Crafting CPU works out what has to be made first. The bigger its storage, the bigger the job it can keep in "
	"its head.",
	"@Ponder: the ME Pattern Provider.",
], [item('ae2:pattern_encoding_terminal'), item('ae2:pattern_provider'), item('ae2:molecular_assembler'),
	item('ae2:1k_crafting_storage')], deps=['crafting_terminal', 'engineering'], **MILESTONE)
c.q('machines', 10, 0, 'Any Machine at All', 'Hand it to Create', [
	"A processing pattern says what goes out and what should come back, and nothing about how. So the provider can "
	"stand against a basin under a mixer, a belt to a row of presses or a Steel Furnace. As long as the result comes "
	"back to it, the network never asks.",
], [item('ae2:processing_pattern')], deps=['autocraft'])
c.q('wireless', 8, -2, 'A Terminal in Your Pocket', 'Gallium arsenide and a touch of indium', [
	"A phone talks to its mast through a chip of gallium arsenide, which electrons cross six times faster than silicon, "
	"and feels your finger through wires of indium tin oxide, clear as glass. An access point and a terminal to carry "
	"are made of the same, with a lithium cell.",
	"Put the terminal in the access point once, and they know each other.",
], [item('ae2:wireless_access_point'), item('ae2:wireless_terminal')],
	deps=['calculation', 'acids:indium', 'pegmatites:cell'])

# ---------------------------------------------------------------- 17. Decor, Dyes and Off-Roading
# Taran, 0.94.0: decor, dyes and off-roaders in one chapter. Decor along the top, the dyes (earth colours, then the
# coal tar dyes) on the left, the off-roader on the right.
c = Chapter('decor', 'Decor, Dyes and Off-Roading', 'Colour, decoration and a car to drive', 'esoterra_core:offroader_wheel')
c.q('movers', 0, -2, 'Wooden Movers', 'Drawbridges before andesite', [
	"Mechanical bearings, pistons, gantries and rope pulleys come in every wood, before you have andesite alloy, so "
	"drawbridges and gates can match what they're built into.",
], [item('esoterra_core:oak_mechanical_bearing')], deps=['hearth:flint'], optional=True)
c.q('creosote', 1, -2, 'Creosote Timber', 'Soaked dark', [
	"A Spout of creosote soaks stripped logs and planks into creosote timber, with posts, fences and stairs of its "
	"own. It's what kept railway sleepers and telegraph poles from rotting: a creosoted sleeper can last thirty years "
	"or more.",
], [item('esoterra_core:creosote_log')], deps=['glass_lab:tar_cuts'], optional=True)
c.q('catwalks', 2, -2, 'Catwalks', 'Steel walkways', [
	"Steel catwalks, catwalk stairs, railings and caged ladders, for getting round a plant without falling into it. "
	"They rust where they get wet, but only to the first stage.",
	"@Ponder: the catwalk.",
], [item('esoterra_core:steel_catwalk')], deps=['steel:steel'], optional=True)
c.q('plating', 3, -2, 'Titanium Plating', 'Tinted by fire', [
	"Fire titanium plating in a Furnace and it takes the colour of the heat: gold at {Hot}, purple at {Searing}, blue "
	"at {Blazing}. A colour only gets deeper, and acid strips it back.",
], [item('esoterra_core:titanium_plating')], deps=['aluminium:titanium'], optional=True)
c.q('earth', 0, 0, 'Ochre and Sienna', 'Paint from a bog', [
	"Grind bog iron in a Millstone for ochre, the yellow earth people have painted with since the caves: one in South "
	"Africa held a workshop grinding it into pigment 100,000 years ago. Fire it at {Hot} and it burns red-brown: "
	"sienna. White dye pales them to tan and coral.",
], [item('esoterra_core:ochre_dye'), item('esoterra_core:sienna_dye')], deps=['hearth:alloy'], optional=True)
c.q('tiles', 0, 1, 'Encaustic Tiles', 'Four make a figure', [
	"Each new colour's glazed terracotta is a Victorian encaustic tile, a style revived from medieval church floors "
	"and laid in about a thousand patterns down the US Capitol's corridors. Four turned round join into a bigger "
	"figure.",
], [item('esoterra_core:ochre_glazed_terracotta')], deps=['earth'], optional=True)
c.q('teal', 1, 0, 'Teal', 'What copper grows in vinegar', [
	"Leave copper in vinegar in a basin with nothing over it and it grows verdigris, the green crust on old copper "
	"roofs. Painters got their green the same way from Roman times on, hanging copper over soured wine. That's teal "
	"dye. White pales it to aqua.",
], [item('esoterra_core:teal_dye')], deps=['glass_lab:spirit_cuts', 'hearth:copper'], optional=True)
c.q('aniline', 2, 1, 'Aniline', 'The root of the dyes', [
	"Nitrate light oil into nitrobenzene, then cook that with iron and vinegar into aniline: all basin work.",
	"Every coal tar dye starts here, indigo included, which is only fair: aniline was first distilled out of indigo "
	"and is named for anil, the indigo plant, from the Sanskrit for dark blue.",
	"@Ponder: aniline.",
], [item('esoterra_core:aniline_bucket')], deps=['acids:nitric', 'glass_lab:tar_cuts', 'glass_lab:spirit_cuts'],
	**MILESTONE)
c.q('diazo', 3, 0, 'Keep It on Ice', 'Diazo salts spoil warm', [
	"Aniline, hydrochloric acid, sodium nitrite and ice give a diazo salt, and diazo salts are fussy. Unless ice or "
	"snow touches whatever holds one, or it stands somewhere cold enough to snow, it breaks down, which is why real "
	"dye works keep theirs on ice too. Heat ruins it outright.",
], [item('esoterra_core:diazo_salt_bucket')], deps=['aniline', 'acids:hydrochloric'])
c.q('maroon', 4, -1, 'Maroon', 'Needs the acid', [
	"Maroon comes from naphthylamine's diazo salt with naphthol, and naphthol needs sulfuric acid. Yellow, orange and "
	"red come from diazo salts too, so you'll get plenty of practice.",
], [item('esoterra_core:maroon_dye')], deps=['acids:sulfuric', 'diazo'])
c.q('forest', 4, 0, 'Forest Green', 'Naphthol, held by iron', [
	"Naphthol, sodium nitrite and ferric chloride make naphthol green, an old dark green for wool. White pales it to "
	"sage.",
], [item('esoterra_core:forest_green_dye')], deps=['acids:sulfuric', 'acids:nitric'])
c.q('plum', 3, 1, 'Plum', 'The first coal tar dye', [
	"Aniline and bleach make plum. Aniline made the first coal tar dye too: mauve, in 1856, when an 18-year-old trying "
	"to make a malaria drug started the synthetic dye industry by accident. Three years later Britain was so mad for "
	"it that a humour magazine diagnosed 'the mauve measles'.",
	"It's one of five colours only the dye works makes.",
], [item('esoterra_core:plum_dye')], deps=['aniline'])
c.q('pale', 4, 1, 'Pale Shades', 'Four more colours', [
	"Mix plum, indigo and malachite green with white for lilac, periwinkle and mint, and plum with pink for orchid. "
	"Every new colour goes on everything vanilla and Create dye, from wool and glass to seats and sails.",
], [item('esoterra_core:lilac_dye')], deps=['plum'], optional=True)
c.q('indigo', 2, 2, 'Indigo', 'Melted and aired', [
	"Indigo comes from phenylglycine melted with caustic soda, the melt aired into dye, and sodamide in the melt "
	"triples it. That's still how nearly all the indigo in blue jeans is made. Synthetic indigo went on sale in 1897, "
	"and within 17 years India's indigo fields had shrunk by more than four-fifths.",
], [item('esoterra_core:indigo_dye')], deps=['aniline'])
c.q('malachite', 3, 2, 'Malachite Green', 'Turned green at the end', [
	"Benzaldehyde and dimethylaniline give a colourless base, and ferric chloride turns it green at the last step: "
	"malachite's green, with no malachite in it.",
], [item('esoterra_core:malachite_green_dye')], deps=['aniline'])
c.q('tap', 6, 0, 'Tree Tap', 'Jungle trees bleed', [
	"Latex runs under a jungle tree's bark. Fit a Tree Tap to a living trunk, one with its own leaves on top, and it "
	"drips into a basin or tank below, a millibucket a second: tap a grove, not a tree, as real tappers do, working a "
	"few hundred trees a day.",
	"@Ponder: the tree tap.",
], [item('esoterra_core:latex_bucket')], deps=['hearth:copper', 'bloom_iron:press'])
# synthetic rubber (0.71.0): the tree tap or the chemistry opens Rubber, whichever comes first
c.q('synthetic', 6, 1, 'Synthetic Rubber', 'No jungle required', [
	"Ethanol over a Zinc Catalyst, zinc oxide pressed with alumina, comes off a {Hot} Steel Furnace or hot tube as "
	"butadiene. A Pressurizer squeezes that with a touch of molten sodium into polybutadiene: Buna, for BUtadiene and "
	"NAtrium, sodium's Latin name.",
	"@Ponder: polybutadiene.",
], [item('esoterra_core:polybutadiene')],
	deps=['steel:pressurizer', 'electrolysis:sodium', 'glass_lab:ethanol', 'aluminium:alumina'])
c.q('rubber', 7, 0, 'Rubber', 'Set, then cured', [
	"A splash of vinegar sets latex into raw rubber: soft, sticky and no good on a wheel yet. Mixed hot with sulfur, "
	"it cures tough and springy: vulcanising, which Charles Goodyear worked out in 1839. He died in debt, and the tyre "
	"company named after him came 38 years later, owing him nothing but the name. Polybutadiene cures the same way.",
], [item('esoterra_core:rubber')], deps=['tap', 'synthetic'], any_dep=True)
c.q('wheel', 8, -1, 'Wheels', 'Tyres on steel rims', [
	"Rubber pressed hot round a steel bead makes a tyre, and a tyre on a steel rim makes a wheel.",
], [item('esoterra_core:offroader_wheel', 4)], deps=['rubber', 'steel:steel', 'hearth:brass'])
c.q('chassis', 8, 0, 'Chassis', "The frame it's built on", [
	"A steel ladder frame with its gearbox and shafts already in. Set it down where the car will stand: everything "
	"else is fitted on the spot.",
], [item('esoterra_core:offroader_chassis')], deps=['steel:steel', 'hearth:brass'])
c.q('engine', 8, 1, 'Under the Hood', 'Pistons in plain sight', [
	"The car takes a Gasoline Engine as it is. Diesels need not apply. It sits down in the hood, so you can watch the "
	"pistons go and still see the road: about 160 km/h flat out, on gasoline or, weaker, naphtha.",
], [item('esoterra_core:gasoline_engine')], deps=['oil_and_air:gasoline_engine'])
c.q('body', 8, 2, 'Body', 'Brass, a trunk and an awning', [
	"Brass casing round a plank deck, a cog on the hood, a trunk at the back and an awning over the lot. The seats are "
	"Create's, fitted by hand, four at most.",
	"Drop a chest of any wood in the trunk, or two of one wood for a double. Dye or a banner dresses the awning.",
], [item('esoterra_core:offroader_body')], deps=['hearth:brass'])
c.q('drive', 9, 0.5, 'Off-Roader', 'Built where it stands', [
	"Click the wheels, engine, body, seats and chests onto the chassis where it stands, and pour in gasoline.",
	"It drives as a real one does: it leans into corners, slides on ice and crawls up hills a block at a time. Hit "
	"something hard and you'll feel it, and so will any mob in the way.",
	"@Ponder: any part of the car.",
], [stat('esoterra_core:offroader_one_cm', 10000, 'Drive 100 m', 'esoterra_core:offroader_chassis')],
	deps=['wheel', 'chassis', 'engine', 'body'], **MILESTONE)

# ---------------------------------------------------------------- 18. The Periodic Table
# (0.120.0, Taran, 2026-12-10: the modpack's goal is to collect every element on the periodic table) one square per
# element, laid out as the table from tools/elements.py, with lanthanum to lutetium and actinium to lawrencium in two
# rows under it (card 1: a quest book chapter). Holding any pure form of an element ticks its square (card 2: any pure
# form counts), by its hidden advancement (gen_elements, element.HoldsElementTrigger). No square waits on another: an
# element's own item proves the chain behind it. Each square is the element's symbol on a tile in its family's colour
# (art_elements; the squares card's pick), and only the elements some road in the game reaches are quests (card 12:
# only what you can get): the rest are faint tiles, pictures and not quests, until a version adds their source. The
# space over the transition metals holds the chapter's opening quest and, since 0.134.0 put all 118 in reach, Every
# Element beside it.
import elements as E  # noqa: E402

TABLE_SPACING = 1.08  # a cell, and a sliver between cells
TILE = 'esoterra_core:textures/gui/periodic_table/%s.png'


def tile(name):
	"""A square as a quest's or chapter's icon. FTB Quests reads those as items, so a picture goes on its custom icon
	item; a chapter image takes the picture itself."""
	return {'id': 'ftbquests:custom_icon', 'Count': Byte(1), 'tag': {'Icon': TILE % name}}


# how faint a square out of reach is drawn, of 255
OUT_OF_REACH_ALPHA = 70
# each element in reach: the item its task shows, and its square's text (the idea, where it comes from, not how; a
# real-world note inside the sentence it explains)
ELEMENT_QUESTS = {
	'hydrogen': ('esoterra_core:hydrogen_ampoule', [
		"Split salt water with a current and hydrogen bubbles off one electrode. Its name means water-maker: burn it "
		"and water is all you get.",
	]),
	# since 0.131.0 out of uraninite too (gen_uranium)
	'helium': ('esoterra_core:helium_ampoule', [
		"Uraninite leached in a vat lets a little out, as a uranium mineral did for the first helium found on Earth, in "
		"1895, and moon dust fired {Blazing} gives off helium-3. It's named for the Sun, where its yellow line turned "
		"up 27 years before.",
	]),
	# (0.128.0) the pegmatites, the goal's seventh stage (gen_pegmatites)
	'lithium': ('esoterra_core:lithium_ingot', [
		"The pegmatites' spodumene gives it up, split out of its molten chloride. The lightest metal of all, it floats "
		"even on the oil that sodium and potassium are kept under.",
	]),
	# (0.122.0) the light metals, the goal's second stage (gen_earths)
	'beryllium': ('esoterra_core:beryllium_pebbles', [
		"Emerald is a kind of beryl, the stone beryllium is named for and won from. The James Webb Space Telescope's "
		"18 mirror segments are beryllium under gold, as it barely changes shape in the deep cold of space.",
	]),
	'boron': ('esoterra_core:boron', [
		"Magnesium takes boron oxide's oxygen and leaves a brown powder. The oxide is what lets borosilicate glass take "
		"the jump from a cold fridge into a hot oven that cracks ordinary glass.",
	]),
	'carbon': ('minecraft:diamond', [
		"Coal and coke are mostly carbon, but not pure. A diamond is: in 1796 one was burned and gave off the same gas "
		"as charcoal, weight for weight. So is the graphite a carbon electrode is baked into.",
	]),
	'nitrogen': ('esoterra_core:nitrogen_ampoule', [
		"Nearly four fifths of the air is nitrogen, the part that, when it was found in 1772, kept neither a candle "
		"burning nor a mouse alive. The air column splits it out of liquid air.",
	]),
	'oxygen': ('esoterra_core:oxygen_ampoule', [
		"The air column splits oxygen out of liquid air: the fifth of the air every fire burns on. One of the two "
		"chemists who found it in the 1770s called it fire air.",
	]),
	# (0.127.0) the hard metals, the goal's sixth stage (gen_hard_metals)
	'fluorine': ('esoterra_core:fluorine_cylinder', [
		"A current splits it out of potassium bifluoride, as it was first isolated in 1886, after seventy years of tries "
		"that poisoned many of the chemists making them. It's named for fluorite, from the Latin for flow: smelters "
		"added the stone to help ores melt.",
	]),
	'neon': ('esoterra_core:neon_ampoule', [
		"A trace of neon gathers at the very top of the air column. It was found the same way, boiling off liquid air "
		"in 1898, and the first current put through it lit the tube crimson.",
	]),
	'sodium': ('esoterra_core:molten_sodium_bucket', [
		"The Electrolyser splits molten salt into chlorine and molten sodium, much as sodium was first freed in 1807: "
		"by a current through molten caustic soda. Keep a bucket of it molten.",
	]),
	'magnesium': ('esoterra_core:magnesium_ingot', [
		"Bittern, left when salt boils out of the sea, is rich in it. It burns a blinding white, which early "
		"photographers set off in a flash to light their pictures.",
	]),
	'aluminium': ('esoterra_core:aluminium_ingot', [
		"The commonest metal in the ground, and one of the last people learned to free: alumina from bauxite, split by "
		"the Electrolyser.",
	]),
	'silicon': ('esoterra_core:polysilicon', [
		"After oxygen, silicon is the commonest element in the ground, nearly all of it locked up with oxygen as quartz "
		"and sand. The Arc Furnace pulls it free with coke, and a wafer is silicon too.",
	]),
	'phosphorus': ('esoterra_core:red_phosphorus', [
		"The Arc Furnace drives phosphorus out of bone meal. It was first boiled down from urine in 1669, and the white "
		"kind glowed in the dark, which is all its name means: light-bearer. The red kind you make is calmer.",
	]),
	'sulfur': ('esoterra_core:sulfur', [
		"Brimstone, the burning stone: yellow sulfur crusts the rock round deep lava, and sour gas gives up more when "
		"it's cleaned.",
	]),
	'chlorine': ('esoterra_core:chlorine_ampoule', [
		"Split salt water and chlorine comes off the other electrode, yellow-green and choking. It was first made in "
		"1774 but taken for a compound for 36 years, until it was shown to be an element and named for its colour.",
	]),
	'argon': ('esoterra_core:argon_ampoule', [
		"The air column splits argon out of liquid air. It's the third gas of the air, after nitrogen and oxygen, with "
		"more than twenty times as much of it as carbon dioxide.",
	]),
	'potassium': ('esoterra_core:molten_potassium_bucket', [
		"Molten sodium boils it out of sylvite. It's named for potash, plant ashes soaked in pots, and in 1807 it was "
		"the first metal ever freed by a current: beads like mercury, some bursting into flame as they formed.",
	]),
	'calcium': ('esoterra_core:calcium_ingot', [
		"Limestone, chalk and bone are full of it, though the metal wasn't seen until 1808. It's named for calx, Latin "
		"for lime, and it's the most common metal in your body.",
	]),
	'titanium': ('esoterra_core:titanium_ingot', [
		"Melted down from sponge, deep in the titanium chain. It was named in 1795 for the Titans of Greek myth, by the "
		"same chemist who had named uranium six years before.",
	]),
	# (0.127.0) the hard metals, the goal's sixth stage (gen_hard_metals)
	'chromium': ('esoterra_core:chromium_button', [
		"Thermite frees it from chrome green oxide. It's named from the Greek for colour, after its bright salts, and a "
		"trace of it is what makes a ruby red and an emerald green.",
	]),
	'manganese': ('esoterra_core:manganese_button', [
		"Leached out of nodules off the deep sea floor, and nearly all of it goes into steel. Its name and magnesium's "
		"both come from magnesia, an old name for a black stone and a white one.",
	]),
	'iron': ('minecraft:iron_ingot', [
		"The first iron people worked fell from the sky: before anyone could smelt it, beads and blades were hammered "
		"out of meteorites.",
	]),
	'cobalt': ('esoterra_core:cobalt_powder', [
		"Hydrogen frees it from the residue nodules and crude nickel leave. Its blue coloured glass for thousands of "
		"years before a chemist showed, in the 1730s, that the blue came from a metal, named for the kobold, a goblin of "
		"the mines.",
	]),
	'nickel': ('esoterra_core:nickel_ingot', [
		"Carbon monoxide carries it out of crude nickel as a gas and lays it down pure, by the process Mond found in "
		"1890, still used at his refinery in Wales. Its name is the miners' kupfernickel, Old Nick's copper: an ore that "
		"looked like copper and gave none.",
	]),
	'copper': ('minecraft:copper_ingot', [
		"People have worked copper for some 10,000 years, and Rome got so much of it from Cyprus that the island gave "
		"the metal its name.",
	]),
	'zinc': ('create:zinc_ingot', [
		"Freed from its ore in a furnace, zinc boils away as vapour unless something catches it, which kept it a "
		"mystery in Europe until the 1700s. India had been distilling it since the 1100s.",
	]),
	'arsenic': ('esoterra_core:arsenic', [
		"Roasted out of arsenopyrite as fumes that settle as white arsenic, fired grey. Grey arsenic won't melt unless "
		"it's squeezed: heated, it turns straight to vapour.",
	]),
	# (0.124.0) refinery leftovers, the goal's fourth stage (gen_refinery)
	'vanadium': ('esoterra_core:vanadium_button', [
		"Iron ore carries a trace of it into the converter's slag, and thermite frees it from its oxide. It was named "
		"in 1830 for Vanadís, a Norse goddess of beauty, for the many colours of its salts.",
	]),
	'gallium': ('esoterra_core:gallium_ingot', [
		"Drawn out of the Bayer liquor once its aluminium hydroxide has settled. The periodic table's gap under "
		"aluminium foretold it in 1871, four years before it was found. It melts at 30 °C, in your hand.",
	]),
	'germanium': ('esoterra_core:germanium', [
		"Zinc's leach residue gives it up as a chloride that a still boils off first. It filled another gap the table "
		"foretold, in 1886, and the first transistor, in 1947, was a sliver of it.",
	]),
	'selenium': ('esoterra_core:red_selenium', [
		"Found in 1817 in the red sludge at the bottom of a sulfuric acid works, and named for the Moon, as tellurium "
		"had been named for the Earth. Grey selenium conducts better in light than in the dark, which is how "
		"photocopiers' drums once worked.",
	]),
	'cadmium': ('esoterra_core:cadmium_ingot', [
		"Zinc dust brings it down out of zinc liquor. It was found in 1817 in zinc carbonate that turned yellow when "
		"heated, as pure zinc carbonate doesn't, and named for cadmia, the old word for zinc ore. Its yellow sulfide is "
		"the painters' cadmium yellow.",
	]),
	'indium': ('esoterra_core:indium_ingot', [
		"Aluminium brings it down out of the zinc residue's liquor. It was found in 1863 by an indigo line in the light "
		"of zinc ore, which an assistant had to look for, as the chemist was colour-blind. Most indium now goes into the "
		"clear film on touchscreens.",
	]),
	'tellurium': ('esoterra_core:tellurium', [
		"Fused out of calaverite, a gold telluride. At Kalgoorlie in Australia miners took calaverite for fool's gold "
		"and filled potholes with it, until 1896, when it turned out to be gold ore and the town dug it back up. "
		"Tellurium is named for the Earth.",
	]),
	'thallium': ('esoterra_core:thallium_ingot', [
		"Left in the roasted acid sludge, and brought down by zinc. It was found in 1861 by a bright green line in its "
		"light, and named for thallos, Greek for a green shoot. Its salts are tasteless, and were sold as rat poison.",
	]),
	# (0.123.0) the salts and the air, the goal's third stage (gen_halogens)
	'bromine': ('esoterra_core:bromine_bucket', [
		"Chlorine run through bittern turns it orange as the bromine comes free, which is how it was found in 1826, in "
		"the bittern of a sea-salt works. It's one of only two elements liquid at room temperature, and named for the "
		"Greek for stench.",
	]),
	'krypton': ('esoterra_core:krypton_ampoule', [
		"Found in 1898 in the last drops of liquid air left to boil away, and named for the Greek for hidden. From 1960 "
		"to 1983 the metre itself was set by the wavelength of krypton's orange-red light.",
	]),
	# (0.128.0) the pegmatites, the goal's seventh stage (gen_pegmatites)
	'rubidium': ('esoterra_core:rubidium_ampoule', [
		"Crystallised out of lepidolite as its alum, and boiled out of its chloride by calcium. It was found in 1861 as "
		"two deep red lines in the light of lepidolite's salts in a flame, and it's named for the Latin for deep red.",
	]),
	'strontium': ('esoterra_core:strontium_ingot', [
		"Fired out of celestine. The first strontium ore came out of the lead mines at Strontian, the Scottish village "
		"it's named for, and its salts are what burn red in fireworks.",
	]),
	# (0.127.0) the hard metals, the goal's sixth stage (gen_hard_metals)
	'molybdenum': ('esoterra_core:molybdenum_bar', [
		"Molybdenite roasts to its oxide, hydrogen takes that to powder, and a current sinters the powder into bars. Its "
		"name is the Greek for lead: molybdenite, graphite and lead ore were taken for each other until 1778.",
	]),
	# (0.126.0) the platinum metals, the goal's fifth stage (gen_platinum)
	'ruthenium': ('esoterra_core:ruthenium_powder', [
		"Out of the black residue as its tetroxide, which hydrogen turns to powder. It's named for Ruthenia, old Latin "
		"for Russia, whose Ural platinum it was found in, in 1844.",
	]),
	'rhodium': ('esoterra_core:rhodium_sponge', [
		"Rhodium's liquor boils down to a dark red salt, and hydrogen leaves the metal. A thin coat of it is what makes "
		"white gold rings so bright.",
	]),
	'palladium': ('esoterra_core:palladium_sponge', [
		"Ammonia brings it out of the liquor platinum leaves. Cold, palladium soaks up hundreds of times its own volume "
		"of hydrogen; hot, it lets it straight through.",
	]),
	'silver': ('esoterra_core:silver_ingot', [
		"Galena's lead carries a little silver, and a cupel of bone ash soaks the lead away from it. Its symbol, Ag, is "
		"the Latin argentum, which Argentina is named for.",
	]),
	'tin': ('esoterra_core:tin_ingot', [
		"Melted out of cassiterite. Tin turned copper into bronze, the metal a whole age of history is named for.",
	]),
	'antimony': ('esoterra_core:antimony_ingot', [
		"Melted out of stibnite by iron. Its symbol, Sb, is from stibium, Latin for the stibnite Egyptians ground into "
		"black eye paint 5,000 years ago.",
	]),
	'iodine': ('esoterra_core:iodine', [
		"Kelp ash liquor heated with sulfuric acid gives off a violet vapour that sets into dark crystals on anything "
		"cool, as a saltpetre maker saw in 1811 when too much acid went into his seaweed ash. Its name is the Greek for "
		"violet.",
	]),
	'xenon': ('esoterra_core:xenon_ampoule', [
		"About a ten-millionth of the air, split from krypton in a second column, as it was first split from krypton "
		"six weeks after krypton was found, in 1898. Its name is the Greek for stranger, and its arc lights cinema "
		"projectors.",
	]),
	# (0.128.0) the pegmatites, the goal's seventh stage (gen_pegmatites)
	'caesium': ('esoterra_core:caesium_ampoule', [
		"Pollucite's alum gives it up as lepidolite's gives up rubidium. Two sky-blue lines in a flame gave it away in "
		"1860, hence its name, and since 1967 the second has been set by caesium atoms: 9,192,631,770 of their ticks.",
	]),
	'barium': ('esoterra_core:barium_ingot', [
		"Barite is named from the Greek for heavy. In 1603 a shoemaker in Bologna who dabbled in alchemy roasted some "
		"with charcoal and got barium sulfide, a stone that glowed in the dark.",
	]),
	# (0.127.0) the hard metals, the goal's sixth stage (gen_hard_metals)
	'tungsten': ('esoterra_core:tungsten_bar', [
		"At 3,422 °C it melts hotter than any other metal, so a current sinters its powder into bars instead. Tungsten "
		"is Swedish for heavy stone, and its symbol, W, is for wolfram, from wolf's froth: tin smelters said the ore ate "
		"their tin like a wolf.",
	]),
	'rhenium': ('esoterra_core:rhenium_powder', [
		"Molybdenite's roasting fumes carry it off, still where most rhenium comes from. Found in 1925 and named for the "
		"Rhine, it was the last stable element discovered, and it's among the rarest in the Earth's crust.",
	]),
	'osmium': ('esoterra_core:osmium_powder', [
		"Out of the moon's iron meteorites, as the tetroxide whose reek it's named for, from the Greek for smell. It's "
		"the densest element there is: a litre of it would weigh over 22 kilograms.",
	]),
	'iridium': ('esoterra_core:iridium_sponge', [
		"Out of the moon's iron meteorites, as the oxide a fire leaves. It's named for the rainbow, after its salts' "
		"colours. A thin layer of it in clay the world over marks the asteroid that ended the dinosaurs.",
	]),
	'platinum': ('esoterra_core:platinum_ingot', [
		"Washing red sand turns up crude platinum, and aqua regia parts it pure. Spanish miners found it in Colombian "
		"gold and called it platina, little silver: a nuisance that wouldn't melt, which they threw back into the "
		"rivers.",
	]),
	'gold': ('minecraft:gold_ingot', [
		"Crush gold quartz and the gold comes free. All the gold ever mined would fit in a cube about 22 metres on a "
		"side.",
	]),
	'mercury': ('esoterra_core:mercury_bucket', [
		"Roast cinnabar and its mercury comes off as vapour, to be cooled into the one metal that's liquid at room "
		"temperature. Its symbol, Hg, is short for hydrargyrum: water-silver.",
	]),
	'lead': ('esoterra_core:lead_ingot', [
		"Romans piped their water through lead, plumbum, which gave us both plumbing and lead's symbol.",
	]),
	'bismuth': ('esoterra_core:bismuth_crystal', [
		"Native bismuth comes out of the ground as metal. It was taken for tin or lead until 1753, and only in 2003 was it "
		"found to be radioactive, barely: half of it will decay in over a billion times the age of the universe.",
	]),
	# (0.129.0) the rare earths, the goal's eighth stage (gen_rare_earths)
	'scandium': ('esoterra_core:scandium_button', [
		"Red mud, what's left of bauxite once its alumina is out, holds a trace a short bank finds. Mendeleev left a gap "
		"for it in 1871 and guessed its weight; found eight years later in Scandinavia, it fit almost exactly.",
	]),
	'yttrium': ('esoterra_core:yttrium_button', [
		"Last out of xenotime's bank. It's one of four elements named for Ytterby, the Swedish quarry village whose black "
		"rock gave up the first rare earth ever found, in 1794.",
	]),
	'zirconium': ('esoterra_core:zirconium_ingot', [
		"Zircon goes titanium's way, chlorinated and taken by magnesium. Its name is the Persian for gold-coloured, after "
		"the gem, and nuclear fuel is clad in it because neutrons pass it by.",
	]),
	'niobium': ('esoterra_core:niobium_button', [
		"Columbite's bank gives up its liquor, and thermite does the rest. It was found in 1801 and named columbium, for "
		"America, and in 1949 it officially took the name of Niobe, daughter of Tantalus.",
	]),
	'lanthanum': ('esoterra_core:lanthanum_ingot', [
		"Last out of monazite's bank, and cast from the Electrolyser's melt. Its name means to lie hidden: it hid in "
		"cerium's oxide until 1839.",
	]),
	'cerium': ('esoterra_core:cerium_ingot', [
		"Bleach lifts it out of monazite's liquor on its own. Named for Ceres, found two years before it in 1801, it "
		"sparks when scratched, which is what a lighter's flint does.",
	]),
	'praseodymium': ('esoterra_core:praseodymium_ingot', [
		"Out four cells past neodymium, its twin. Its name means green twin, for its green salts.",
	]),
	'neodymium': ('esoterra_core:neodymium_ingot', [
		"Out of monazite's bank, its name the Greek for new twin. With iron and boron it makes the strongest magnets "
		"there are, in phone speakers, hard drives and electric car motors.",
	]),
	'samarium': ('esoterra_core:samarium_crystal', [
		"Boiled off lanthanum. It's named for the mineral samarskite, itself named for a Russian mining officer: the "
		"first element named, if at second hand, for a person.",
	]),
	'europium': ('esoterra_core:europium_crystal', [
		"Zinc brings it out of xenotime's liquor before the bank ever sees it. Named for Europe, its glow is the red of "
		"old colour TVs and the marks on euro notes only ultraviolet shows.",
	]),
	'gadolinium': ('esoterra_core:gadolinium_button', [
		"The first out of both banks. Below about 20 °C it's magnetic, and its compounds sharpen MRI scans.",
	]),
	'terbium': ('esoterra_core:terbium_button', [
		"Another of Ytterby's four, out of xenotime's bank. Its glow is the green in fluorescent lamps.",
	]),
	'dysprosium': ('esoterra_core:dysprosium_button', [
		"Out of xenotime's bank, its name the Greek for hard to get at. A little of it keeps neodymium magnets strong "
		"when they run hot, as in electric car motors.",
	]),
	'holmium': ('esoterra_core:holmium_button', [
		"Out of xenotime's bank, and named for Stockholm. No element is more strongly magnetic, so it tips the poles of "
		"the strongest magnets.",
	]),
	'erbium': ('esoterra_core:erbium_button', [
		"Out of xenotime's bank, and named for Ytterby too. Its salts are rose pink, and erbium in glass fibre boosts the "
		"light carrying the internet across oceans.",
	]),
	'thulium': ('esoterra_core:thulium_crystal', [
		"Boiled off lanthanum. Named for Thule, the ancient name for the far north, it's the scarcest rare earth that "
		"isn't radioactive.",
	]),
	'ytterbium': ('esoterra_core:ytterbium_crystal', [
		"Boiled off lanthanum, the fourth element named for Ytterby. Lasers made of glass fibre laced with it cut steel.",
	]),
	'lutetium': ('esoterra_core:lutetium_button', [
		"First out of xenotime's bank: the heaviest and hardest rare earth, named for Lutetia, Paris's Roman name.",
	]),
	'hafnium': ('esoterra_core:hafnium_ingot', [
		"A bank of five takes it out of zirconium's liquor. It hid unnoticed in zirconium ores until 1923, and it's named "
		"for Copenhagen, where it was found.",
	]),
	'tantalum': ('esoterra_core:tantalum_bar', [
		"First out of columbite's bank, then pressed and sintered. Named for Tantalus, who stood in water he could never "
		"drink, as it sits in acid and takes none up; most of it goes into the tiny capacitors in phones.",
	]),
	'thorium': ('esoterra_core:thorium_button', [
		"Left behind when acid takes monazite up. It's named for Thor, and it's radioactive, slowly: half of it will "
		"still be here in 14 billion years.",
	]),
	# (0.131.0) uranium and what decays out of it, the goal's ninth stage (gen_uranium)
	'radon': ('esoterra_core:radon_ampoule', [
		"Liquid nitrogen freezes it out of the air over radium in water. It seeps out of uranium-bearing rock into "
		"cellars and caves, and after smoking it's the commonest cause of lung cancer.",
	]),
	'radium': ('esoterra_core:radium_bead', [
		"Crystallised out of what acid leaves of uraninite, then taken into mercury and boiled clean. The Curies found it "
		"in 1898 and named it for its rays, which in the 1920s lit the glowing dials of watches.",
	]),
	'actinium': ('esoterra_core:actinium_button', [
		"A trace that a separation bank finds in uraninite's leftovers, a fifth of a milligram to a tonne. It's named "
		"from the Greek for a ray, and it glows a faint blue in the dark.",
	]),
	'protactinium': ('esoterra_core:protactinium_button', [
		"A trace beside actinium in uraninite's leftovers. Its name means before actinium, which it decays into.",
	]),
	'uranium': ('esoterra_core:uranium_ingot', [
		"Leached out of uraninite and freed by magnesium in a sealed can. It's named for Uranus, found eight years "
		"before it, and its commonest kind takes about the age of the Earth to halve.",
	]),
	# (0.132.0) the graphite pile, the goal's tenth stage (gen_pile): what no ore holds and a pile makes
	'technetium': ('esoterra_core:technetium_bar', [
		"Parted out of spent fuel. It was the first element made rather than found, in 1937, and its name is Greek for "
		"artificial.",
	]),
	'promethium': ('esoterra_core:promethium_button', [
		"Parted out of spent fuel, where it was first found, in 1945: the one rare earth with nothing stable to it, "
		"named for Prometheus, who stole fire from the gods.",
	]),
	'polonium': ('esoterra_core:polonium_bead', [
		"Bismuth taken a step up in a pile. The Curies found it in 1898 and named it for Marie's Poland, and it's so "
		"radioactive it glows blue.",
	]),
	'neptunium': ('esoterra_core:neptunium_button', [
		"Parted out of spent fuel. The first element past uranium, found in 1940, it's named for the next planet out.",
	]),
	'plutonium': ('esoterra_core:plutonium_button', [
		"Bred out of uranium in a pile, and parted out of its spent fuel. Named for Pluto, the planet past Neptune, as it "
		"was then.",
	]),
	'americium': ('esoterra_core:americium_button', [
		"Plutonium built up in a pile. Named for the Americas, as europium above it is for Europe, and smoke alarms "
		"hold a speck of it.",
	]),
	'curium': ('esoterra_core:curium_button', [
		"Built up beside americium in a pile. Named for the Curies, it's so radioactive that it warms itself.",
	]),
	'berkelium': ('esoterra_core:berkelium_button', [
		"Curium built up further, where a pile's neutrons are thickest. Named for Berkeley, where it was first made, in "
		"1949.",
	]),
	'californium': ('esoterra_core:californium_button', [
		"Curium built up further still. Named for California, it splits all by itself, and real reactors are started "
		"on it.",
	]),
	'einsteinium': ('esoterra_core:einsteinium_film', [
		"A trace in curium targets, too little ever for a lump. It turned up in the fallout of the first hydrogen bomb, "
		"in 1952, and is named for Einstein.",
	]),
	'fermium': ('esoterra_core:fermium_film', [
		"Found beside einsteinium in the same fallout, and named for Fermi, who built the first pile. Nobody has ever "
		"made enough of it to see.",
	]),
	# (0.134.0) the accelerator, the goal's last stage (gen_accelerator): each one atom, kept in an Atom Trap
	'astatine': ('esoterra_core:astatine_atom_trap', [
		"Helium on bismuth, in a cyclotron. The rarest element found in nature, it's named from the Greek for "
		"unstable.",
	]),
	'francium': ('esoterra_core:francium_atom_trap', [
		"Oxygen on gold. Named for France, it was the last element found in nature, in 1939, and the most of it anyone "
		"has gathered, a quarter of a million atoms glowing in a trap of light, was made this very way.",
	]),
	'mendelevium': ('esoterra_core:mendelevium_atom_trap', [
		"Helium on einsteinium. Named for Mendeleev, who drew up the periodic table, it was the first element made one "
		"atom at a time: seventeen of them, in 1955.",
	]),
	'nobelium': ('esoterra_core:nobelium_atom_trap', [
		"Carbon on curium. Named for Alfred Nobel, of the prizes.",
	]),
	'lawrencium': ('esoterra_core:lawrencium_atom_trap', [
		"Boron on californium. Named for Ernest Lawrence, who invented the cyclotron.",
	]),
	'rutherfordium': ('esoterra_core:rutherfordium_atom_trap', [
		"Carbon on californium. Named for Ernest Rutherford, who found that every atom has a nucleus.",
	]),
	'dubnium': ('esoterra_core:dubnium_atom_trap', [
		"Nitrogen on californium. Named for Dubna, the Russian town whose lab went on to make the table's last five.",
	]),
	'seaborgium': ('esoterra_core:seaborgium_atom_trap', [
		"Oxygen on californium. Named for Glenn Seaborg, who had a hand in ten elements, while he was still alive to "
		"hear it.",
	]),
	'bohrium': ('esoterra_core:bohrium_atom_trap', [
		"Chromium on bismuth. Named for Niels Bohr, whose model of the atom every element's tooltip draws.",
	]),
	'hassium': ('esoterra_core:hassium_atom_trap', [
		"Iron on lead. Named for Hesse, the German state where it was first made, in 1984.",
	]),
	'meitnerium': ('esoterra_core:meitnerium_atom_trap', [
		"Iron on bismuth. Named for Lise Meitner, who first worked out that a uranium atom can split in two, the thing "
		"a pile runs on.",
	]),
	'darmstadtium': ('esoterra_core:darmstadtium_atom_trap', [
		"Nickel on lead. Named for Darmstadt, the German city whose lab made six of the elements in this row.",
	]),
	'roentgenium': ('esoterra_core:roentgenium_atom_trap', [
		"Nickel on bismuth. Named for Wilhelm Röntgen, who found X-rays.",
	]),
	'copernicium': ('esoterra_core:copernicium_atom_trap', [
		"Zinc on lead. Named for Copernicus, who set the planets circling the Sun, as electrons circle a nucleus.",
	]),
	'nihonium': ('esoterra_core:nihonium_atom_trap', [
		"Zinc on bismuth, the slowest pair. A lab in Japan ran it for 553 days of beam over nine years and caught three "
		"atoms, and Nihon is Japanese for Japan.",
	]),
	'flerovium': ('esoterra_core:flerovium_atom_trap', [
		"Calcium on plutonium. Named for Georgy Flerov, who founded the Dubna lab that made it.",
	]),
	'moscovium': ('esoterra_core:moscovium_atom_trap', [
		"Calcium on americium. Named for the Moscow region, where Dubna is.",
	]),
	'livermorium': ('esoterra_core:livermorium_atom_trap', [
		"Calcium on curium. Named for Livermore, the American lab that hunted the last five with Dubna's.",
	]),
	'tennessine': ('esoterra_core:tennessine_atom_trap', [
		"Calcium on berkelium. A reactor in Tennessee ran 250 days for the first target's 22 milligrams of berkelium, "
		"flown to Russia before it could decay, and five months of beam on it caught six atoms.",
	]),
	'oganesson': ('esoterra_core:oganesson_atom_trap', [
		"Calcium on californium, the table's last square. Named for Yuri Oganessian, who led the hunt for the last "
		"five, while he was alive to hear it, and only a handful of its atoms have ever been made.",
	]),
}

c = Chapter('periodic_table', 'The Periodic Table', 'Collect every element', tile('table'), spacing=TABLE_SPACING)
c.q('table', 5, 1, 'The Periodic Table', 'Collect every element', [
	"Everything in this book is on the way to one goal: every element on the periodic table. Hold any pure form of "
	"one, an ingot, a crystal, a bucket of its melt, a flask of it, and its square ticks itself off. Compounds don't "
	"count: salt isn't sodium.",
	"Gases slip through your fingers, so seal them. A Pressurizer turned to seal, over {Hot} heat, draws a glass "
	"bottle shut round a millibucket of any gas piped into its vessel: an ampoule to keep.",
	"@An element's tooltip draws its atom.",
], [check()], icon=tile('table'), **MILESTONE)
# (0.134.0) the goal itself, in the gap beside the opening quest (card 1's answer: an Every Element quest in the gap
# needing all 118): ticked by the advancement element.EveryElement gives once every element's own is earned, when the
# credits roll (card 141's pick)
c.q('every', 8, 1, 'Every Element', 'All 118', [
	"Hydrogen to oganesson, every square on the table ticked. When the last one ticks, the credits roll.",
], [{'type': 'advancement', 'advancement': 'esoterra_core:every_element', 'criterion': '',
	'title': 'Hold every element', 'icon': tile('every')}], deps=['table'], icon=tile('every'), **MILESTONE)
assert set(ELEMENT_QUESTS) == set(E.WHAT), 'every element in reach needs a square, and only those: ' + str(
	set(ELEMENT_QUESTS) ^ set(E.WHAT))
_families = E.families()
for _number, _symbol, _name in E.ELEMENTS:
	_col, _row = E.grid(_number)
	_y = _row + (0.5 if _row >= 7 else 0)  # the two rows under the table, a half square below it
	_title = _name.capitalize()
	_family = E.FAMILY_NAMES[_families[_name]]
	if _name in ELEMENT_QUESTS:
		_icon, _desc = ELEMENT_QUESTS[_name]
		c.q(_name, _col, _y, _title, '%d · %s' % (_number, _family), _desc, [{
			'type': 'advancement', 'advancement': 'esoterra_core:elements/' + _name, 'criterion': '',
			'title': 'Hold any pure ' + _name, 'icon': _icon,
		}], icon=tile(_name), shape='rsquare', size=1, icon_scale=1.5)
	else:
		c.image(_col, _y, 1.0, TILE % _name, alpha=OUT_OF_REACH_ALPHA,
			hover=[_title, '&7%d · %s' % (_number, _family), '&8Out of reach, for now'], click='table')
# (0.161.0) where an element comes out of Esoterra: Depths' caves, its square says so
for _name, _old, _new in (
		('lithium', "The pegmatites' spodumene gives it up,", 'Kunzite gives it up,'),
		('cobalt', 'Hydrogen frees it from the residue nodules and crude nickel leave.',
			'Fire drives the arsenic out of its ore, and hydrogen frees it from what is left.'),
		('uranium', 'Leached out of uraninite', 'Leached out of pitchblende'),
		('radium', 'leaves of uraninite', 'leaves of pitchblende'),
		('actinium', "uraninite's leftovers", "pitchblende's leftovers"),
		('protactinium', "uraninite's leftovers", "pitchblende's leftovers"),
		('helium', 'Uraninite leached in a vat', 'Pitchblende leached in a vat')):
	c.caves(_name, swap=[(_old, _new)])

# ---------------------------------------------------------------- SNBT

def snbt(v, indent=0):
	tab = '\t' * indent
	if isinstance(v, bool):
		return 'true' if v else 'false'
	if isinstance(v, Long):
		return '%dL' % v
	if isinstance(v, Byte):
		return '%db' % v
	if isinstance(v, int):
		return str(v)
	if isinstance(v, float):
		return repr(v) + 'd'
	if isinstance(v, str):
		return '"' + v.replace('\\', '\\\\').replace('"', '\\"') + '"'
	if isinstance(v, dict):
		lines = ['{']
		for k in sorted(v):
			lines.append(tab + '\t' + k + ': ' + snbt(v[k], indent + 1))
		lines.append(tab + '}')
		return '\n'.join(lines)
	if isinstance(v, list):
		if not v:
			return '[ ]'
		lines = ['[']
		for x in v:
			lines.append(tab + '\t' + snbt(x, indent + 1))
		lines.append(tab + ']')
		return '\n'.join(lines)
	raise TypeError(type(v))


# the chapters only a game with Applied Energistics has (0.165.0)
ONLY_ENERGISTICS = [ch.key for ch in CHAPTERS if ch.energistics]


def told(chapter, caves):
	"""A chapter's quests as the book for a game with the element caves, or the one without, has them."""
	return [{**q, **(q['caves'] or {})} if caves else q for q in chapter.quests if caves or not q['caves_only']]


def crossings(caves):
	"""Dependency lines in a chapter that cross each other or run through a quest, to keep each chapter readable."""
	def cross(a, b, c, d):
		def orient(p, q, r):
			v = (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0])
			return (v > 1e-9) - (v < -1e-9)
		if {a, b} & {c, d}:
			return False
		return orient(a, b, c) * orient(a, b, d) < 0 and orient(c, d, a) * orient(c, d, b) < 0
	def near(p, a, b):
		ax, ay, bx, by = a[0], a[1], b[0], b[1]
		t = max(0, min(1, ((p[0] - ax) * (bx - ax) + (p[1] - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2)))
		return ((ax + t * (bx - ax) - p[0]) ** 2 + (ay + t * (by - ay) - p[1]) ** 2) ** 0.5 < 0.35
	found = []
	for ch in CHAPTERS:
		quests = told(ch, caves)
		at = {q['key']: (q['x'], q['y']) for q in quests}
		lines = [(d, q['key']) for q in quests for d in q['deps'] if ':' not in d]
		for i, (a, b) in enumerate(lines):
			for c, d in lines[i + 1:]:
				if cross(at[a], at[b], at[c], at[d]):
					found.append('%s: %s-%s crosses %s-%s' % (ch.key, a, b, c, d))
			for k, p in at.items():
				if k not in (a, b) and near(p, at[a], at[b]):
					found.append('%s: %s-%s runs through %s' % (ch.key, a, b, k))
	return found


# laid out loose on purpose (0.143.0)
LOOSE = ('decor', 'periodic_table')


def islands(caves):
	"""Chapters whose quests don't all hang together, which every one but LOOSE should (0.143.0)."""
	found = []
	for ch in CHAPTERS:
		if ch.key in LOOSE:
			continue
		quests = told(ch, caves)
		linked = {q['key']: set() for q in quests}
		for q in quests:
			for d in q['deps']:
				if d in linked:
					linked[d].add(q['key'])
					linked[q['key']].add(d)
		reached, todo = set(), [quests[0]['key']]
		while todo:
			key = todo.pop()
			if key not in reached:
				reached.add(key)
				todo += linked[key]
		if len(reached) < len(quests):
			found.append('%s: %s stand apart from %s' % (ch.key, sorted(set(linked) - reached), quests[0]['key']))
	return found


def build(caves=False):
	"""The book's files, by their paths in its folder: the one for a game with the element caves, or the one without."""
	for line in crossings(caves) + islands(caves):
		print('warning:', line, '(with the element caves)' if caves else '')
	quest_ids = {}
	for ch in CHAPTERS:
		for q in told(ch, caves):
			key = ch.key + ':' + q['key']
			if key in quest_ids:
				raise SystemExit('duplicate quest ' + key)
			quest_ids[key] = make_id('quest', (q['was'] or ch.key) + ':' + q['key'])
	ids = set(quest_ids.values())
	files = {}
	side_group = make_id('group', 'side')
	# no chapter has been a side road since 0.94.0 (the ruins chapter went), so the group is only written when one is
	groups = [{'id': side_group, 'title': 'Side Roads', 'icon': 'minecraft:mossy_cobblestone'}]
	files['chapter_groups.snbt'] = {'chapter_groups': groups if any(ch.side for ch in CHAPTERS) else []}
	files['data.snbt'] = {
		'version': 13, 'title': 'Esoterra: Core', 'icon': 'esoterra_core:kiln',
		'default_reward_team': False, 'default_consume_items': False, 'default_autoclaim_rewards': 'disabled',
		'default_quest_shape': 'circle', 'default_quest_disable_jei': False, 'emergency_items_cooldown': 300,
		'drop_loot_crates': False, 'loot_crate_no_drop': {'passive': 4000, 'monster': 600, 'boss': 0},
		'disable_gui': False, 'grid_scale': 0.5, 'pause_game': False, 'lock_message': '',
		'progression_mode': 'linear', 'detection_delay': 20,
	}
	order = {False: 0, True: 0}
	for ch in CHAPTERS:
		quests = []
		seen = {}
		for q in told(ch, caves):
			at = (q['x'], q['y'])
			if at in seen:
				raise SystemExit('%s: %s and %s share a spot' % (ch.key, seen[at], q['key']))
			seen[at] = q['key']
			key = ch.key + ':' + q['key']
			deps = []
			for d in q['deps']:
				full = d if ':' in d else ch.key + ':' + d
				if full not in quest_ids:
					raise SystemExit('%s depends on unknown %s' % (key, full))
				if full.split(':')[0] in ONLY_ENERGISTICS and not ch.energistics:
					raise SystemExit("%s depends on %s, which isn't in every game" % (key, full))
				deps.append(quest_ids[full])
			tasks = []
			for i, t in enumerate(q['tasks']):
				t = dict(t)
				t['id'] = make_id('task', (q['was'] or ch.key) + ':' + q['key'], str(i))
				ids.add(t['id'])
				tasks.append(t)
			out = {
				'id': quest_ids[key], 'title': text(q['title']), 'subtitle': text(q['subtitle']),
				'description': paragraphs(q['desc']), 'x': round(q['x'] * ch.spacing, 4), 'y': round(q['y'] * ch.spacing, 4),
				'tasks': tasks, 'dependencies': deps, 'rewards': [],
			}
			if q['icon']:
				out['icon'] = q['icon']
			if q['shape']:
				out['shape'] = q['shape']
			if q['size']:
				out['size'] = float(q['size'])
			if q['optional']:
				out['optional'] = True
			if q['any_dep']:
				out['dependency_requirement'] = 'one_completed'
			if q['icon_scale']:
				out['icon_scale'] = float(q['icon_scale'])
			quests.append(out)
		chapter = {
			'id': make_id('chapter', ch.key), 'filename': ch.key, 'title': ch.title, 'subtitle': [ch.subtitle],
			'icon': ch.icon, 'group': side_group if ch.side else '', 'order_index': order[ch.side],
			'default_quest_shape': '', 'default_hide_dependency_lines': False, 'quest_links': [],
			'images': [{
				'x': round(i['x'] * ch.spacing, 4), 'y': round(i['y'] * ch.spacing, 4), 'width': float(i['size']),
				'height': float(i['size']), 'rotation': 0.0, 'image': i['image'], 'color': 0xFFFFFF,
				'alpha': i['alpha'], 'order': 0, 'hover': [legacy(text(h)) for h in i['hover']], 'dev': False,
				'click': '#' + quest_ids[ch.key + ':' + i['click']] if i['click'] else '',
				'corner': False,
			} for i in ch.images],
			'quests': quests,
		}
		order[ch.side] += 1
		files['chapters/' + ch.key + '.snbt'] = chapter
	if len(ids) != len(quest_ids) + sum(len(q['tasks']) for ch in CHAPTERS for q in told(ch, caves)):
		raise SystemExit('id clash')
	return files


def written(files):
	"""A book's files as text, and its version: a hash of them all."""
	text_files = {name: snbt(v) + '\n' for name, v in files.items()}
	digest = hashlib.sha1()
	for name in sorted(text_files):
		digest.update(name.encode() + b'\0' + text_files[name].encode('utf-8') + b'\0')
	return text_files, digest.hexdigest()[:16]


def main():
	files, caves_files = build(), build(caves=True)
	if set(files) != set(caves_files):
		raise SystemExit('the two books should have the same chapters')
	# Applied Energistics' chapters go into a folder of their own, to be added to either book
	more = {name: files.pop(name) for name in ['chapters/%s.snbt' % key for key in ONLY_ENERGISTICS]}
	if more != {name: caves_files.pop(name) for name in more}:
		raise SystemExit("a chapter of Applied Energistics' can't say anything else where there are element caves")
	book, version = written(files)
	caves_book, _ = written(caves_files)
	caves_book, caves_version = written({name: caves_files[name] for name, body in caves_book.items() if body != book[name]})
	more, more_version = written(more)
	folders = {CAVES: caves_book, ENERGISTICS: more}
	everything = {**book, **{folder + '/' + name: body for folder, had in folders.items() for name, body in had.items()}}
	for folder in ('chapters', CAVES + '/chapters', ENERGISTICS + '/chapters'):
		os.makedirs(os.path.join(OUT, folder), exist_ok=True)
		for name in os.listdir(os.path.join(OUT, folder)):
			if folder + '/' + name not in everything:
				os.remove(os.path.join(OUT, folder, name))
	for name, body in everything.items():
		with open(os.path.join(OUT, name), 'w', encoding='utf-8', newline='\n') as f:
			f.write(body)
	with open(os.path.join(OUT, 'index.txt'), 'w', encoding='utf-8', newline='\n') as f:
		f.write('# The quest book Esoterra: Core installs for FTB Quests, made by tools/gen_quests.py.\n')
		f.write('book ' + version + '\n')
		for name in sorted(book):
			f.write(name + '\n')
		f.write("# where Esoterra: Depths' caves of single elements are, these in the place of those of the same names\n")
		f.write(CAVES + ' ' + caves_version + '\n')
		for name in sorted(caves_book):
			f.write(CAVES + '/' + name + '\n')
		f.write('# and where Applied Energistics is, these as well\n')
		f.write(ENERGISTICS + ' ' + more_version + '\n')
		for name in sorted(more):
			f.write(ENERGISTICS + '/' + name + '\n')
	plain = [ch for ch in CHAPTERS if not ch.energistics]
	for caves in (False, True):
		print('%d chapters, %d quests%s' % (len(plain), sum(len(told(ch, caves)) for ch in plain),
			' with the element caves, %d chapters its own' % len(caves_book) if caves else ''))
	print('and with Applied Energistics %s' % ', '.join(
		'%s, %d quests' % (ch.title, len(ch.quests)) for ch in CHAPTERS if ch.energistics))


if __name__ == '__main__':
	main()
