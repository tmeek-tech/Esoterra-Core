"""
The chemical works' liquids and gases, drawn afresh (0.88.0, Taran's ask of 2026-12-01: "Can you make all the fluids
in this mod look good? Molten metals are already done and the types of water should just get the water textures.").

Until then every chemical was the same pattern of crossing sine waves in its colours, with a dotted line along every
crest: it read as plaid, block after block. Now each is drawn as what it is, in vanilla's way, which shows a liquid as a
flat body with a few soft lights moving on it, never as a pattern. Salt water, warm water and cold water are no longer
drawn here at all: they use vanilla's own water textures, tinted (ChemicalFluidType), and molten sodium is a metal,
drawn by gen_molten.py.

The kinds (KIND of each LOOKS entry):

- `clear`: a thin liquid, see-through as water is: its body nearly flat, short soft lights drifting on it as on
  vanilla's water, ripples running along a flowing one. Solvents, spirits, acids and solutions.
- `oily`: a clear liquid that is thick or oily: broader, slower swells, each lit softly along its top. Oils, syrups and
  the heavy acids.
- `tar`: a dark, opaque liquid: a glossy body, the sky caught softly on the slow swells that face the light. Coal tar
  and its cuts, crude oil and its heavy cuts, ferric chloride.
- `milky`: a cloudy, opaque liquid: long soft bands of lighter and darker turning slowly in it.
- `melt`: a hot melt that glows, drawn as gen_molten draws a hot metal, with its own ramp.
- `boiling`: a cryogenic liquid, clear and boiling: a clear body with a few small bubbles rising and bursting.
- `gas`: no surface at all, only a haze, thicker and thinner as it turns and drifts. Gases are only ever seen in tanks,
  pipes and JEI, so they are drawn thick enough to see there.

A `hot` liquid (the steel column's warm cuts, hot vinegar, hot coolant) has faint steam drifting off it.

Every noise repeats across the texture and round the loop (gen_molten's Noise), so the textures tile and loop. The
still texture loops in 32 frames, blended; the flowing one is the same surface drawn out along its fall, scrolling a
pixel a frame. Textures are not tinted: each is drawn in its own colours, and its average is what FluidColours reads.
"""
import random

from PIL import Image

from gen_molten import Fbm, _clamp, _mix, _rgb, _smooth

STILL_FRAMES = 32
FLOW_FRAMES = 32
# how many ticks a frame shows, by kind: thin liquids run quickly, thick ones slowly
STILL_FRAMETIME = {'clear': 3, 'oily': 4, 'tar': 5, 'milky': 4, 'melt': 3, 'boiling': 2, 'gas': 4}
FLOW_FRAMETIME = {'clear': 1, 'oily': 2, 'tar': 3, 'milky': 2, 'melt': 2, 'boiling': 1, 'gas': 2}


def _scale(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c)


def _toward(c, target, t):
    return _mix(c, target, _clamp(t))


# ------------------------------------------------------------------------------------------------ looks

# each liquid: its kind; its body's colour; how opaque its body is (`alpha`, solid if left out: a liquid that isn't
# Chemical.clear stands solid in the world, so it is drawn solid everywhere); the colour of the light it catches
# (`light`, else its body's, paled); a melt's deeper colour, in its troughs (`deep`); how glossy a tar is (`gloss`);
# an oil's sheen (`film`); steam off a hot one (`hot`); and whether it generates in pools (`pool`), its still texture
# then drawn as POOL draws it. Gases: their haze's colour and how opaque it is thinnest and thickest (`alpha` = thin,
# thick).
LOOKS = {
    # ----- the Furnace's byproducts (0.11.0 to 0.14.0)
    'coal_tar': {'kind': 'tar', 'body': 0x2B241E, 'light': 0x8C8A92},
    'wood_spirit': {'kind': 'clear', 'body': 0xD2C29A, 'alpha': 170},
    'ferric_chloride': {'kind': 'tar', 'body': 0x6A3412, 'light': 0xC88A52},
    'caustic_soda': {'kind': 'clear', 'body': 0xDCE6E6, 'alpha': 165, 'light': 0xFFFFFF},
    'bauxite_liquor': {'kind': 'milky', 'body': 0xC27E48},
    'ethanol': {'kind': 'clear', 'body': 0xD6E2E8, 'alpha': 150},
    'ethylene_dichloride': {'kind': 'oily', 'body': 0xDDE6CC, 'alpha': 160},
    'hydrochloric_acid': {'kind': 'clear', 'body': 0xE0E2B6, 'alpha': 160},
    'ethylene_glycol': {'kind': 'oily', 'body': 0xD2E4DC, 'alpha': 160},
    'coolant': {'kind': 'clear', 'body': 0x3CC43A, 'alpha': 200, 'light': 0xC8FFB4},
    'hot_coolant': {'kind': 'clear', 'body': 0x86D876, 'alpha': 190, 'light': 0xF0FFE4, 'hot': True},
    'molten_salt': {'kind': 'melt', 'body': 0xF6A23E, 'light': 0xFFF0C0, 'deep': 0xE06A1C},
    'wash': {'kind': 'milky', 'body': 0xD6CA96, 'alpha': 225},
    'acetone': {'kind': 'clear', 'body': 0xE0EAF0, 'alpha': 140},
    'methanol': {'kind': 'clear', 'body': 0xD8E4EE, 'alpha': 145},
    'vinegar': {'kind': 'clear', 'body': 0xD8BC80, 'alpha': 175},
    'formaldehyde': {'kind': 'clear', 'body': 0xE2EADA, 'alpha': 150},
    # ----- coal tar's cuts (0.31.0, 0.32.0)
    'light_oil': {'kind': 'oily', 'body': 0xD4BE6C, 'alpha': 185},
    'carbolic_oil': {'kind': 'tar', 'body': 0x7A4824, 'light': 0xD8A470},
    'strained_carbolic_oil': {'kind': 'tar', 'body': 0x94603A, 'light': 0xE4B888},
    'creosote': {'kind': 'tar', 'body': 0x40301E, 'light': 0xA0906C},
    'pitch': {'kind': 'tar', 'body': 0x262220, 'light': 0x9A98A0, 'gloss': 1.2},
    'sodium_phenolate': {'kind': 'clear', 'body': 0xDCC8AE, 'alpha': 170},
    'phenol': {'kind': 'oily', 'body': 0xEEDAD2, 'alpha': 175},
    'hot_carbolic_oil': {'kind': 'tar', 'body': 0x905628, 'light': 0xE4B07A, 'hot': True},
    'hot_creosote': {'kind': 'tar', 'body': 0x503A22, 'light': 0xB09C74, 'hot': True},
    'hot_vinegar': {'kind': 'clear', 'body': 0xE0C48A, 'alpha': 170, 'hot': True},
    # ----- crude oil and its cuts (0.33.0)
    # crude oil black, not brown (0.99.0, Taran: "Can you make crude oil more black and less brown?"), its lights a
    # touch softer (`gloss`) so that on a body this dark they stand out from it no more than before
    'crude_oil': {'kind': 'tar', 'body': 0x1E1D1C, 'light': 0x8C8C90, 'gloss': 0.75, 'film': True, 'pool': True},
    'naphtha': {'kind': 'clear', 'body': 0xEADEB6, 'alpha': 160},
    'kerosene': {'kind': 'clear', 'body': 0xE6DCAE, 'alpha': 165},
    'diesel': {'kind': 'oily', 'body': 0xD6B656, 'alpha': 190},
    'heavy_oil': {'kind': 'tar', 'body': 0x46341C, 'light': 0xA89068, 'film': True},
    'bitumen': {'kind': 'tar', 'body': 0x221E1C, 'light': 0x8A8890, 'gloss': 1.2},
    'fuel_oil': {'kind': 'tar', 'body': 0x342818, 'light': 0x988A70, 'film': True},
    'hot_kerosene': {'kind': 'clear', 'body': 0xEADCA6, 'alpha': 160, 'hot': True},
    'hot_diesel': {'kind': 'oily', 'body': 0xDCBC5E, 'alpha': 185, 'hot': True},
    'hot_heavy_oil': {'kind': 'tar', 'body': 0x584222, 'light': 0xB8A076, 'film': True, 'hot': True},
    # ----- liquid air (0.34.0)
    'liquid_air': {'kind': 'boiling', 'body': 0xA8CAEE, 'alpha': 175},
    'liquid_nitrogen': {'kind': 'boiling', 'body': 0xD2E2F2, 'alpha': 160},
    # ----- the dyes, acids and sulfur (0.35.0)
    'nitric_acid': {'kind': 'clear', 'body': 0xEEE6B4, 'alpha': 160},
    'nitrobenzene': {'kind': 'oily', 'body': 0xE4C878, 'alpha': 185},
    'aniline': {'kind': 'oily', 'body': 0xD4B88E, 'alpha': 180},
    'bleach': {'kind': 'clear', 'body': 0xE2E8B0, 'alpha': 160},
    'chloroacetic_acid': {'kind': 'clear', 'body': 0xDEE4D2, 'alpha': 150},
    'indigo_melt': {'kind': 'melt', 'body': 0xE6B828, 'light': 0xFFF0A8, 'deep': 0xC48A10},
    'diazo_salt': {'kind': 'clear', 'body': 0xEAE0A0, 'alpha': 165},
    'nitro_diazo_salt': {'kind': 'clear', 'body': 0xE8C86C, 'alpha': 175},
    'naphthyl_diazo_salt': {'kind': 'clear', 'body': 0xD2A694, 'alpha': 175},
    'benzal_chloride': {'kind': 'oily', 'body': 0xDAE2D0, 'alpha': 160},
    'benzaldehyde': {'kind': 'oily', 'body': 0xEAE2BC, 'alpha': 165},
    'dimethylaniline': {'kind': 'oily', 'body': 0xE4D6A0, 'alpha': 170},
    'sulfuric_acid': {'kind': 'oily', 'body': 0xE4E4D6, 'alpha': 165},
    'foul_soda': {'kind': 'milky', 'body': 0xB8BE7C},
    'soda_ash_solution': {'kind': 'clear', 'body': 0xDEE6E4, 'alpha': 160, 'light': 0xFFFFFF},
    'molten_sulfur': {'kind': 'melt', 'body': 0xEE9A1A, 'light': 0xFFE08A, 'deep': 0xC8620E},
    'mixed_acid': {'kind': 'oily', 'body': 0xEAE2C2, 'alpha': 165},
    'naphthalenesulfonic_acid': {'kind': 'oily', 'body': 0xA67E4E},
    # ----- Power Grid's parts (0.40.0)
    'crude_trichlorosilane': {'kind': 'clear', 'body': 0xCEC6B0, 'alpha': 170},
    'trichlorosilane': {'kind': 'clear', 'body': 0xE2E6E4, 'alpha': 145},
    # ----- the rocket (0.46.0, 0.54.0)
    'liquid_oxygen': {'kind': 'boiling', 'body': 0x8CB6EC, 'alpha': 185},
    'liquid_hydrogen': {'kind': 'boiling', 'body': 0xDCE8F6, 'alpha': 145},
    # ----- the off-roader (0.48.0): latex, milky white
    'latex': {'kind': 'milky', 'body': 0xECE6D6},
    # ----- gasoline engines (0.55.0)
    'gasoline': {'kind': 'clear', 'body': 0xEEA45A, 'alpha': 180},

    # ----- gases: a haze, its colour, and how opaque it is where thinnest and thickest
    'chlorine': {'kind': 'gas', 'body': 0xC2D46A, 'alpha': (155, 195)},
    'hydrogen': {'kind': 'gas', 'body': 0xE2EAF6, 'alpha': (105, 145)},
    'ethylene': {'kind': 'gas', 'body': 0xEEE2CE, 'alpha': (115, 155)},
    'vinyl_chloride': {'kind': 'gas', 'body': 0xDCD4E6, 'alpha': (117, 157)},
    'hydrogen_chloride': {'kind': 'gas', 'body': 0xE0E6DC, 'alpha': (130, 170)},
    'pressurized_steam': {'kind': 'gas', 'body': 0xF2F4F6, 'alpha': (180, 220)},
    'titanium_tetrachloride': {'kind': 'gas', 'body': 0xF0ECDA, 'alpha': (130, 170)},
    'carbon_dioxide': {'kind': 'gas', 'body': 0xE6EAEE, 'alpha': (103, 143)},
    'sour_gas': {'kind': 'gas', 'body': 0xE2DCAA, 'alpha': (123, 163)},
    'fuel_gas': {'kind': 'gas', 'body': 0xE6EAEE, 'alpha': (103, 143)},
    'air': {'kind': 'gas', 'body': 0xE8EEF6, 'alpha': (95, 135)},
    'hot_compressed_air': {'kind': 'gas', 'body': 0xF6E8DA, 'alpha': (130, 170)},
    'compressed_air': {'kind': 'gas', 'body': 0xDEE8F4, 'alpha': (130, 170)},
    'nitrogen': {'kind': 'gas', 'body': 0xE4EAF2, 'alpha': (95, 135)},
    'hot_compressed_nitrogen': {'kind': 'gas', 'body': 0xF2E6DC, 'alpha': (130, 170)},
    'compressed_nitrogen': {'kind': 'gas', 'body': 0xDCE4F0, 'alpha': (130, 170)},
    'oxygen': {'kind': 'gas', 'body': 0xD4E2FA, 'alpha': (103, 143)},
    'argon': {'kind': 'gas', 'body': 0xE4DEF2, 'alpha': (103, 143)},
    'ammonia': {'kind': 'gas', 'body': 0xEAEEDA, 'alpha': (110, 150)},
    'nitrogen_dioxide': {'kind': 'gas', 'body': 0x9A5222, 'alpha': (177, 217)},
    'sulfur_dioxide': {'kind': 'gas', 'body': 0xDEDCD0, 'alpha': (115, 155)},
    'sulfur_trioxide': {'kind': 'gas', 'body': 0xF4F2EC, 'alpha': (160, 200)},
    'hydrogen_sulfide': {'kind': 'gas', 'body': 0xE8E4C4, 'alpha': (110, 150)},
    'neon': {'kind': 'gas', 'body': 0xF0D8CC, 'alpha': (110, 150)},
    'hot_compressed_oxygen': {'kind': 'gas', 'body': 0xF2E4E0, 'alpha': (130, 170)},
    'compressed_oxygen': {'kind': 'gas', 'body': 0xD2E0F6, 'alpha': (130, 170)},
    'blast_furnace_gas': {'kind': 'gas', 'body': 0xCECCC4, 'alpha': (130, 170)},
    'hot_blast': {'kind': 'gas', 'body': 0xF8E2C8, 'alpha': (133, 173)},
    'hot_compressed_hydrogen': {'kind': 'gas', 'body': 0xF2ECE6, 'alpha': (117, 157)},
    'compressed_hydrogen': {'kind': 'gas', 'body': 0xE0EAF6, 'alpha': (117, 157)},
    'helium_3': {'kind': 'gas', 'body': 0xF2EAF4, 'alpha': (97, 137)},
    'butadiene': {'kind': 'gas', 'body': 0xEAE4D8, 'alpha': (115, 155)},
    # ----- silicon wafers (0.116.0): hydrofluoric acid as clear as water, with a faint green-grey cast; photoresist a
    # clear amber varnish, thick and glossy, as the first positive resists were
    'hydrofluoric_acid': {'kind': 'clear', 'body': 0xDEE8E2, 'alpha': 150, 'light': 0xFFFFFF},
    'photoresist': {'kind': 'oily', 'body': 0xC07A2C, 'alpha': 200, 'light': 0xF2C27A},
    # ----- the old metals (0.121.0): mercury vapour can't be seen, so it is the faintest silver shimmer; arsenic fumes
    # are a thick white smoke (mercury itself is drawn as a molten metal, gen_molten)
    'mercury_vapour': {'kind': 'gas', 'body': 0xDCE0E6, 'alpha': (90, 130)},
    'arsenic_fumes': {'kind': 'gas', 'body': 0xF2F0EA, 'alpha': (175, 215)},
    # ----- the light metals (0.122.0): bittern a clear, faintly yellow brine, as it stands in salt pans; the molten
    # chlorides glow as molten salt does, each a little hotter in colour than the last as their melting points climb
    # (magnesium's 714 C to barium's 962 C); potassium vapour a thin lilac haze, the colour its flame burns (potassium
    # itself is drawn as a molten metal, gen_molten)
    'bittern': {'kind': 'clear', 'body': 0xE6DEB4, 'alpha': 170, 'light': 0xFFFFFF},
    'molten_magnesium_chloride': {'kind': 'melt', 'body': 0xEC8A3A, 'light': 0xFFF0C0, 'deep': 0xC85A1A},
    'molten_calcium_chloride': {'kind': 'melt', 'body': 0xF0963C, 'light': 0xFFF0C0, 'deep': 0xD4621A},
    'molten_strontium_chloride': {'kind': 'melt', 'body': 0xF4AA48, 'light': 0xFFF0C0, 'deep': 0xDE721E},
    'molten_barium_chloride': {'kind': 'melt', 'body': 0xF8BC56, 'light': 0xFFF4CC, 'deep': 0xE68424},
    'potassium_vapour': {'kind': 'gas', 'body': 0xD6C2EA, 'alpha': (80, 120)},
    # ----- the salts and the air (0.123.0): bromine liquor bittern gone orange with the bromine freed in it; bromine a
    # dark red-brown liquid, glossy and heavy, opaque in a block as it is in a bottle; spent bittern paler than bittern,
    # its bromine gone; kelp liquor a murky olive, as a seaweed soak is (tan read as bromine liquor beside it); crude
    # krypton a cryogenic liquid, clear with a faint lilac cast; krypton and xenon colourless gases, drawn as the
    # faintest grey and blue-grey hazes
    'bromine_liquor': {'kind': 'clear', 'body': 0xE8A448, 'alpha': 185, 'light': 0xFFE8B8},
    'bromine': {'kind': 'tar', 'body': 0x7A2614, 'light': 0xD8866A, 'gloss': 0.9},
    'spent_bittern': {'kind': 'clear', 'body': 0xE6E2CC, 'alpha': 160, 'light': 0xFFFFFF},
    'kelp_liquor': {'kind': 'clear', 'body': 0x9A9258, 'alpha': 190, 'light': 0xE4DEAA},
    'crude_krypton': {'kind': 'boiling', 'body': 0xD2CCEA, 'alpha': 165},
    'krypton': {'kind': 'gas', 'body': 0xE4E2EA, 'alpha': (95, 135)},
    'xenon': {'kind': 'gas', 'body': 0xD8E0F2, 'alpha': (100, 140)},
    # ----- the refinery leftovers (0.124.0): spent liquor a clear amber, browned by the bauxite's humus as the real
    # thing is; vanadate liquor a clear yellow; zinc liquor a clear, faintly green grey with the calcine's iron, paler
    # and colourless once purified; the residue's liquor a yellow-brown iron chloride, and what the still leaves of it a
    # paler straw; germanium chloride a colourless liquid; selenium dioxide a yellow-green vapour; telluride liquor a
    # clear wine red, as sodium telluride in water is
    'spent_liquor': {'kind': 'clear', 'body': 0xD6B07A, 'alpha': 180, 'light': 0xFFF0D2},
    'vanadate_liquor': {'kind': 'clear', 'body': 0xE8C244, 'alpha': 180, 'light': 0xFFF2B4},
    'zinc_liquor': {'kind': 'clear', 'body': 0xCAD6BA, 'alpha': 165, 'light': 0xFFFFFF},
    'purified_zinc_liquor': {'kind': 'clear', 'body': 0xE4EAE8, 'alpha': 150, 'light': 0xFFFFFF},
    'residue_liquor': {'kind': 'clear', 'body': 0xC6942E, 'alpha': 200, 'light': 0xF8D892},
    'germanium_chloride': {'kind': 'clear', 'body': 0xEEF0F0, 'alpha': 140, 'light': 0xFFFFFF},
    'indium_liquor': {'kind': 'clear', 'body': 0xE2CE90, 'alpha': 175, 'light': 0xFFF6D8},
    'selenium_dioxide': {'kind': 'gas', 'body': 0xD6DE9E, 'alpha': (120, 160)},
    'telluride_liquor': {'kind': 'clear', 'body': 0x8C3C6C, 'alpha': 200, 'light': 0xE2A4CA},
    # ----- what stage 4's elements are for (0.125.0): vanadium electrolyte the clear deep blue of vanadyl sulfate, the
    # colour the Flow Cell's sight glasses show of its positive side when flat
    'vanadium_electrolyte': {'kind': 'clear', 'body': 0x2A5FC4, 'alpha': 205, 'light': 0x9CC0F4},
    # ----- the platinum metals (0.126.0): aqua regia a clear orange, coloured by the nitrosyl chloride and chlorine it
    # gives off; platinum liquor the orange-red of chloroplatinic acid, palladium liquor a browner red, rhodium liquor
    # rose; osmium tetroxide a faint yellowish vapour, ruthenium's a stronger golden one; methane colourless
    'aqua_regia': {'kind': 'clear', 'body': 0xE89A3C, 'alpha': 175, 'light': 0xFFE0A8},
    'platinum_liquor': {'kind': 'clear', 'body': 0xCC6626, 'alpha': 195, 'light': 0xFFC892},
    'palladium_liquor': {'kind': 'clear', 'body': 0xA4562E, 'alpha': 200, 'light': 0xF0B48C},
    'rhodium_liquor': {'kind': 'clear', 'body': 0xC4466A, 'alpha': 195, 'light': 0xF6AEC4},
    'osmium_tetroxide': {'kind': 'gas', 'body': 0xEEE8B8, 'alpha': (105, 145)},
    'ruthenium_tetroxide': {'kind': 'gas', 'body': 0xE6B652, 'alpha': (115, 155)},
    'methane': {'kind': 'gas', 'body': 0xEAEEF0, 'alpha': (95, 135)},
    # ----- the hard metals (0.127.0): carbon monoxide colourless; nickel carbonyl a colourless vapour with the faint
    # straw of the liquid; fluorine the pale yellow it was named for seeing; molybdenite's fumes a white smoke of
    # sulfur dioxide and rhenium oxide; manganese liquor the palest pink of manganese sulfate, cobalt liquor the rose red
    # of cobalt's, rhenium liquor nearly colourless; potassium bifluoride a clear melt barely above water's boiling point
    'carbon_monoxide': {'kind': 'gas', 'body': 0xECEEF0, 'alpha': (95, 135)},
    'nickel_carbonyl': {'kind': 'gas', 'body': 0xEEEAD2, 'alpha': (105, 145)},
    'fluorine': {'kind': 'gas', 'body': 0xEEE8A0, 'alpha': (120, 160)},
    'molybdenite_fumes': {'kind': 'gas', 'body': 0xE2DED0, 'alpha': (120, 160)},
    'manganese_liquor': {'kind': 'clear', 'body': 0xF0CCD6, 'alpha': 160, 'light': 0xFFF4F6},
    'cobalt_liquor': {'kind': 'clear', 'body': 0xC8506E, 'alpha': 195, 'light': 0xF6B4C6},
    'rhenium_liquor': {'kind': 'clear', 'body': 0xECE8D0, 'alpha': 150, 'light': 0xFFFFFF},
    'potassium_bifluoride': {'kind': 'clear', 'body': 0xE4ECE6, 'alpha': 170, 'light': 0xFFFFFF},
    # ----- the pegmatites (0.128.0): the sulfate liquors clear and nearly colourless, lepidolite's with the faintest
    # pink of its mica, pollucite's a faint warm grey; the hydroxides clear; molten lithium chloride a melt glowing a
    # little cooler than magnesium chloride's, as it melts lower, at 605 C; rubidium's and caesium's vapours thin hazes
    # the colours their flames burn, red-violet and blue-violet, as potassium's is; phosphorus pentafluoride and
    # ethylene oxide colourless gases; ethylene carbonate a clear, oily liquid; the electrolyte the faint straw it
    # takes in a cell
    'lithium_liquor': {'kind': 'clear', 'body': 0xE8EEF0, 'alpha': 150, 'light': 0xFFFFFF},
    'lepidolite_liquor': {'kind': 'clear', 'body': 0xEEDCE8, 'alpha': 160, 'light': 0xFFF6FA},
    'pollucite_liquor': {'kind': 'clear', 'body': 0xE8E4DA, 'alpha': 160, 'light': 0xFFFFFF},
    'alum_liquor': {'kind': 'clear', 'body': 0xECECE6, 'alpha': 150, 'light': 0xFFFFFF},
    'rubidium_hydroxide': {'kind': 'clear', 'body': 0xEAEEEE, 'alpha': 145, 'light': 0xFFFFFF},
    'caesium_hydroxide': {'kind': 'clear', 'body': 0xEEEEEA, 'alpha': 145, 'light': 0xFFFFFF},
    'molten_lithium_chloride': {'kind': 'melt', 'body': 0xE87C34, 'light': 0xFFECBA, 'deep': 0xBE5016},
    'rubidium_vapour': {'kind': 'gas', 'body': 0xE2C2E2, 'alpha': (80, 120)},
    'caesium_vapour': {'kind': 'gas', 'body': 0xCCCCF0, 'alpha': (80, 120)},
    'phosphorus_pentafluoride': {'kind': 'gas', 'body': 0xEEF0EE, 'alpha': (100, 140)},
    'ethylene_oxide': {'kind': 'gas', 'body': 0xF0F0EC, 'alpha': (90, 130)},
    'ethylene_carbonate': {'kind': 'oily', 'body': 0xEEEEE6, 'alpha': 150, 'light': 0xFFFFFF},
    'lithium_electrolyte': {'kind': 'clear', 'body': 0xEEEAD0, 'alpha': 160, 'light': 0xFFFFF4},
    # ----- the rare earths (0.129.0): monazite's and xenotime's liquors clear, the faint pinkish grey and warm yellow
    # their mixed chlorides take; zirconium's a plain clear; columbite's yellowed by its iron; red mud's the rusty
    # orange-brown of ferric chloride. The bank's element liquors are as clear as their chlorides are in water: most
    # nearly colourless, praseodymium's leek green, neodymium's lilac, samarium's and dysprosium's pale yellows,
    # holmium's warm yellow, erbium's rose and thulium's pale green, so a running bank shows bands of them. The soap is a
    # foaming brown water, naphthenic acid a dark oil, the extractant that acid thinned in kerosene, a pale straw oil;
    # the two tetrachlorides white vapours
    'monazite_liquor': {'kind': 'clear', 'body': 0xEDE5E2, 'alpha': 160, 'light': 0xFFFAF8},
    'light_rare_earth_liquor': {'kind': 'clear', 'body': 0xE6E0EA, 'alpha': 160, 'light': 0xFFFAFF},
    'heavy_rare_earth_liquor': {'kind': 'clear', 'body': 0xF0E8D8, 'alpha': 160, 'light': 0xFFFCF4},
    'zirconium_liquor': {'kind': 'clear', 'body': 0xEEF0EC, 'alpha': 150, 'light': 0xFFFFFF},
    'columbite_liquor': {'kind': 'clear', 'body': 0xE6DEC2, 'alpha': 165, 'light': 0xFFF8E6},
    'red_mud_liquor': {'kind': 'clear', 'body': 0xB8653E, 'alpha': 205, 'light': 0xE89C6C},
    'lanthanum_liquor': {'kind': 'clear', 'body': 0xEEEEEA, 'alpha': 150, 'light': 0xFFFFFF},
    'praseodymium_liquor': {'kind': 'clear', 'body': 0xCFE8AA, 'alpha': 175, 'light': 0xFFFFFF},
    'neodymium_liquor': {'kind': 'clear', 'body': 0xD9C2E2, 'alpha': 175, 'light': 0xFFFFFF},
    'samarium_liquor': {'kind': 'clear', 'body': 0xF0E8BC, 'alpha': 160, 'light': 0xFFFFFF},
    'gadolinium_liquor': {'kind': 'clear', 'body': 0xEEEEEE, 'alpha': 145, 'light': 0xFFFFFF},
    'terbium_liquor': {'kind': 'clear', 'body': 0xF0EBE8, 'alpha': 150, 'light': 0xFFFFFF},
    'dysprosium_liquor': {'kind': 'clear', 'body': 0xEBEFC6, 'alpha': 160, 'light': 0xFFFFFF},
    'holmium_liquor': {'kind': 'clear', 'body': 0xF0E2B6, 'alpha': 170, 'light': 0xFFFFFF},
    'erbium_liquor': {'kind': 'clear', 'body': 0xF2D2DC, 'alpha': 175, 'light': 0xFFFFFF},
    'thulium_liquor': {'kind': 'clear', 'body': 0xDAEBDA, 'alpha': 165, 'light': 0xFFFFFF},
    'ytterbium_liquor': {'kind': 'clear', 'body': 0xEEEEE8, 'alpha': 145, 'light': 0xFFFFFF},
    'lutetium_liquor': {'kind': 'clear', 'body': 0xEDEEF0, 'alpha': 145, 'light': 0xFFFFFF},
    'yttrium_liquor': {'kind': 'clear', 'body': 0xEFF0F0, 'alpha': 145, 'light': 0xFFFFFF},
    'scandium_liquor': {'kind': 'clear', 'body': 0xEFEFEC, 'alpha': 145, 'light': 0xFFFFFF},
    'hafnium_liquor': {'kind': 'clear', 'body': 0xEEEEF0, 'alpha': 145, 'light': 0xFFFFFF},
    'niobium_liquor': {'kind': 'clear', 'body': 0xEDEFEA, 'alpha': 145, 'light': 0xFFFFFF},
    'tantalum_liquor': {'kind': 'clear', 'body': 0xEEEDEF, 'alpha': 145, 'light': 0xFFFFFF},
    'naphthenic_soap': {'kind': 'milky', 'body': 0xC49A5E},
    'naphthenic_acid': {'kind': 'oily', 'body': 0x8A6632, 'alpha': 225, 'light': 0xB08A4E},
    'extractant': {'kind': 'oily', 'body': 0xE4D29C, 'alpha': 170, 'light': 0xFFF6D6},
    'zirconium_tetrachloride': {'kind': 'gas', 'body': 0xF2F0EA, 'alpha': (110, 150)},
    'hafnium_tetrachloride': {'kind': 'gas', 'body': 0xF0F0EE, 'alpha': (110, 150)},
    # ----- the uranium ores (0.131.0): uranium liquor the clear lemon yellow of uranyl sulfate, with its faint green;
    # the tailings liquor a murky grey-tan, the leach residue's fine silt still in it; protactinium's, actinium's and
    # radium's liquors clear and nearly colourless, radium's and actinium's with the faintest blue; the emanation,
    # radon and helium colourless gases, drawn as the faintest hazes
    'uranium_liquor': {'kind': 'clear', 'body': 0xDCE07A, 'alpha': 180, 'light': 0xFFFCC8},
    'tailings_liquor': {'kind': 'clear', 'body': 0xB6B0A4, 'alpha': 205, 'light': 0xE2DCCE},
    'protactinium_liquor': {'kind': 'clear', 'body': 0xEEEEE8, 'alpha': 150, 'light': 0xFFFFFF},
    'actinium_liquor': {'kind': 'clear', 'body': 0xE4ECF8, 'alpha': 155, 'light': 0xFFFFFF},
    'radium_solution': {'kind': 'clear', 'body': 0xE2ECF8, 'alpha': 155, 'light': 0xFFFFFF},
    'radium_emanation': {'kind': 'gas', 'body': 0xEEF0F6, 'alpha': (95, 135)},
    'radon': {'kind': 'gas', 'body': 0xF2ECEE, 'alpha': (95, 135)},
    'helium': {'kind': 'gas', 'body': 0xF6F0EC, 'alpha': (90, 130)},
    # ----- the accelerator (0.134.0): helium squeezed, warm and then cooled, as the other gases are; and liquid helium,
    # the coldest liquid there is, clear with the faintest blue, boiling
    'hot_compressed_helium': {'kind': 'gas', 'body': 0xF4EEEA, 'alpha': (110, 150)},
    'compressed_helium': {'kind': 'gas', 'body': 0xF2EEEC, 'alpha': (110, 150)},
    'liquid_helium': {'kind': 'boiling', 'body': 0xF2F4FA, 'alpha': 125},
    # ----- the graphite pile (0.132.0): spent fuel's liquor a murky green-brown, the uranyl's yellow under the fission
    # products' brown; the waste darker still and nearly opaque; plutonium's an olive brown, neptunium's the neptunyl's
    # green, technetium's clear; promethium's and americium's pinks, the one rose and the other paler; curium's,
    # einsteinium's and fermium's almost colourless, einsteinium's with a faint rose; berkelium's a yellow-green,
    # californium's emerald; the target liquors murky as spent fuel's, the plutonium one browner, the curium one paler;
    # polonium's a pale yellow, its bismuth chloride's
    'spent_fuel_liquor': {'kind': 'clear', 'body': 0x7E7A4C, 'alpha': 215, 'light': 0xB8B47C},
    'fission_waste_liquor': {'kind': 'clear', 'body': 0x5A4630, 'alpha': 232, 'light': 0x8C7454},
    'plutonium_liquor': {'kind': 'clear', 'body': 0x7C6A3A, 'alpha': 200, 'light': 0xB49E64},
    'neptunium_liquor': {'kind': 'clear', 'body': 0x7FB07A, 'alpha': 175, 'light': 0xC2E6B6},
    'technetium_liquor': {'kind': 'clear', 'body': 0xF0EEF2, 'alpha': 140, 'light': 0xFFFFFF},
    'promethium_liquor': {'kind': 'clear', 'body': 0xF2C6D2, 'alpha': 165, 'light': 0xFFE8EE},
    'americium_liquor': {'kind': 'clear', 'body': 0xF2D0D0, 'alpha': 160, 'light': 0xFFF0EE},
    'curium_liquor': {'kind': 'clear', 'body': 0xF2F0E2, 'alpha': 150, 'light': 0xFFFFF6},
    'berkelium_liquor': {'kind': 'clear', 'body': 0xD8E2A0, 'alpha': 170, 'light': 0xF4FAD2},
    'californium_liquor': {'kind': 'clear', 'body': 0x66C48C, 'alpha': 180, 'light': 0xB4ECC8},
    'einsteinium_liquor': {'kind': 'clear', 'body': 0xF0DCE4, 'alpha': 155, 'light': 0xFFF4F8},
    'fermium_liquor': {'kind': 'clear', 'body': 0xEEEEF0, 'alpha': 145, 'light': 0xFFFFFF},
    'plutonium_target_liquor': {'kind': 'clear', 'body': 0x8C7444, 'alpha': 210, 'light': 0xC4AC78},
    'curium_target_liquor': {'kind': 'clear', 'body': 0xB4B094, 'alpha': 200, 'light': 0xE2DECA},
    'polonium_liquor': {'kind': 'clear', 'body': 0xF2EAB8, 'alpha': 165, 'light': 0xFFFAE0},
    # the pile's uses (0.133.0): neptunium's green browned by the plutonium-238 in it, and plutonium-238's olive
    'neptunium_target_liquor': {'kind': 'clear', 'body': 0x6E8A5A, 'alpha': 205, 'light': 0xA8C094},
    'plutonium_238_liquor': {'kind': 'clear', 'body': 0x8A6E3C, 'alpha': 205, 'light': 0xC4A46C},
}

# drawn with vanilla's water textures, tinted (Chemical.waterTint), so nothing is drawn for them here
WATERS = ('salt_water', 'warm_water', 'cold_water')


def _seed(name):
    return 2600 + sum(ord(c) * (i + 1) for i, c in enumerate(name))


# ------------------------------------------------------------------------------------------------ fields

# the noise each kind is drawn from: cells across 16 px for each octave, the octaves' weights, how many times each
# turns over round the loop, how many times as many cells down as across, and how far it is warped. A thin liquid is
# drawn in bands that run across a still texture (`band`), long and thin, as vanilla's water is, so that tiled they
# join into long ripples rather than showing a pattern block after block; a thick one's are broader and fewer
# (`broad`), and a dark or cloudy one's longer still (`long`). A gas is a haze (`haze`) in tones so close that no shape
# stands out to repeat; an oil's sheen (`film`) and a hot liquid's steam (`steam`) are fields of their own. A liquid
# that generates in pools is drawn in small short ripples (`ripple`), three across a block, that never join from one
# block to the next. Down a flowing texture everything is drawn out along the fall.
STILL_FIELDS = {
    'band': ((2, 4), (1, 0.45), (2, 3), 3.0, 1.5),
    'long': ((1, 2), (1, 0.45), (2, 3), 5.0, 1.0),
    'broad': ((2, 3), (1, 0.4), (1, 2), 2.2, 1.5),
    'haze': ((2, 4), (1, 0.5), (1, 2), 2.0, 2.0),
    'film': ((1, 2), (1, 0.5), (1, 1), 1.0, 2.0),
    'steam': ((2, 4), (1, 0.5), (1, 2), 2.5, 1.0),
    'ripple': ((3, 6), (1, 0.4), (1, 2), 2.0, 1.0),
}
FLOW_FIELDS = {
    'band': ((3, 6), (1, 0.45), (1, 1), 0.25, 1.0),
    'long': ((2, 4), (1, 0.45), (1, 1), 0.3, 1.0),
    'broad': ((2, 4), (1, 0.4), (1, 1), 0.3, 1.5),
    'haze': ((2, 4), (1, 0.5), (1, 1), 0.5, 2.0),
    'film': ((1, 2), (1, 0.5), (1, 1), 0.5, 2.0),
    'steam': ((2, 4), (1, 0.5), (1, 1), 0.4, 1.0),
}


class Fields:
    """The noise a liquid is drawn from, sampled at every pixel of every frame, so that its tones can be set by share:
    how much of the surface each covers, as vanilla's water is drawn in a few flat tones."""

    def __init__(self, seed, w, h, frames, config):
        self.w, self.h, self.frames = w, h, frames
        self.fbm = {name: Fbm(seed + 10 * i, w, h, cells, weights, turns, sy, warp)
                    for i, (name, (cells, weights, turns, sy, warp)) in enumerate(config.items())}
        self.cache = {}

    def grid(self, name, drift=(0, 0)):
        """The field at every pixel of every frame, as [frame][y][x]."""
        key = name, drift
        if key not in self.cache:
            fbm = self.fbm[name]
            self.cache[key] = [[[fbm(x + 0.5, y + 0.5, f / self.frames, drift) for x in range(self.w)]
                                for y in range(self.h)] for f in range(self.frames)]
        return self.cache[key]


def _cuts(grid, shares):
    """The values above which each share of a field lies."""
    flat = sorted(v for fr in grid for row in fr for v in row)
    n = len(flat)
    return [flat[min(n - 1, int(n * (1 - s)))] for s in shares]


def _step(v, cuts):
    """How many of the cuts v is at or above."""
    return sum(1 for c in cuts if v >= c)


def _even(grid):
    """A field with each frame's row and column means taken out, so that no row or column is lighter on average than
    another: what would otherwise join into lines from one block to the next when the texture is tiled."""
    out = []
    for fr in grid:
        h, w = len(fr), len(fr[0])
        mean = sum(map(sum, fr)) / (w * h)
        rows = [sum(row) / w - mean for row in fr]
        cols = [sum(fr[y][x] for y in range(h)) / h - mean for x in range(w)]
        out.append([[fr[y][x] - rows[y] - cols[x] for x in range(w)] for y in range(h)])
    return out


# ------------------------------------------------------------------------------------------------ the kinds

# how each kind is drawn: the field its tones follow; its tones, brightest last, each the share of the surface at that
# tone or brighter, how far it goes from the body towards the light, and how much less see-through it is there
# (vanilla's water is 42% a shade lighter, 14% lighter, 6% and 2.5% lighter still); its shades, each the share at
# that shade or darker and how dark (a melt's go towards its deeper colour instead); and its body's tone, under the
# mean so that the lights bring it back up.
STYLES = {
    'clear': {'field': 'band', 'tones': ((0.42, 0.1, 0.0), (0.14, 0.3, 0.08), (0.06, 0.5, 0.18), (0.025, 0.75, 0.35)),
              'base': 0.94},
    'boiling': {'field': 'band', 'tones': ((0.42, 0.1, 0.0), (0.14, 0.3, 0.08), (0.06, 0.5, 0.18), (0.025, 0.75, 0.35)),
                'base': 0.94},
    'oily': {'field': 'broad', 'tones': ((0.34, 0.1, 0.0), (0.11, 0.28, 0.1), (0.035, 0.55, 0.25)),
             'shades': ((0.16, 0.94),), 'base': 0.96},
    'melt': {'field': 'band', 'tones': ((0.42, 0.12, 0.0), (0.14, 0.3, 0.05), (0.06, 0.5, 0.1), (0.025, 0.8, 0.2)),
             'shades': ((0.2, 0.35),)},
    'tar': {'field': 'long', 'tones': ((0.3, 0.07, 0), (0.1, 0.16, 0), (0.03, 0.34, 0)), 'shades': ((0.3, 0.9),)},
    'milky': {'field': 'long', 'tones': ((0.4, 0.3, 0), (0.12, 0.6, 0)), 'shades': ((0.25, 0.96),)},
}
# a liquid that generates in pools (crude oil, in Exploration Remix's Seep Beds), whose still texture is seen tiled
# across many blocks at once: a tar's swells drawn long and as wide as a block join from block to block into lines
# across the pool (Taran, 2026-12-02: "tweak the crude oil texture so that when it tiles it doesn't have a bunch of
# lines through it"), so its surface is drawn in small short ripples instead, softer lit, and evened out (`even`):
# every row and column of each frame as light as the next on average, so that nothing joins into a line, across the
# pool or down it. Its flowing texture is drawn as its kind's.
POOL = {'field': 'ripple', 'even': True, 'tones': ((0.3, 0.05, 0), (0.1, 0.12, 0), (0.03, 0.22, 0)),
        'shades': ((0.3, 0.92),)}
# a flowing texture's lights and shades, as a share of a still one's
FLOW_SOFT = 0.7
# gas: four thicknesses of haze, each a share of it
GAS_TONES = (0.6, 0.3, 0.1)
# steam off a hot liquid: a few soft wisps
STEAM_TONES = ((0.2, 0.07, 0.06), (0.06, 0.13, 0.12))


def _light(look):
    return _rgb(look['light']) if 'light' in look else _mix(_rgb(look['body']), (255, 255, 255), 0.65)


def _draw(look, f, drift, soft=1.0, style=None):
    """Every frame of a liquid's surface, as [frame][y][x] of (r, g, b, a); `soft` scales its lights and shades down,
    for a flowing texture, whose streaks would otherwise hatch a spreading pool; `style` draws it otherwise than its
    kind (POOL)."""
    kind = look['kind']
    body = _rgb(look['body'])
    W, H = f.w, f.h
    out = [[[None] * W for _ in range(H)] for _ in range(f.frames)]
    if kind == 'gas':
        a0, a1 = look['alpha']
        g = f.grid('haze', drift)
        cuts = _cuts(g, GAS_TONES)
        for k in range(f.frames):
            for y in range(H):
                for x in range(W):
                    t = _step(g[k][y][x], cuts) / len(GAS_TONES)
                    col = _toward(_scale(body, 0.97), (255, 255, 255), 0.1 * t)
                    out[k][y][x] = col + (round(a0 + (a1 - a0) * t),)
        return out
    style = style or STYLES[kind]
    alpha = look.get('alpha', 255)
    light = _light(look)
    gloss = look.get('gloss', 1.0)
    tones = style['tones']
    shades = style.get('shades', ())
    g = f.grid(style['field'])
    if style.get('even'):
        g = _even(g)
    cuts = _cuts(g, [s for s, _, _ in tones])
    shade_cuts = _cuts(g, [1 - s for s, _ in shades])
    base = _scale(body, style.get('base', 1.0))
    film = f.grid('film') if look.get('film') else None
    deep = _rgb(look['deep']) if 'deep' in look else None
    for k in range(f.frames):
        for y in range(H):
            for x in range(W):
                v = g[k][y][x]
                sky = light
                if film:
                    # an oil's sheen, shifting from bronze to blue-green across the pool
                    q = _smooth(-0.3, 0.3, film[k][y][x])
                    sky = _mix(_mix(light, (0xB0, 0x98, 0x6C), 0.3), _mix(light, (0x6C, 0x9C, 0x9C), 0.3), q)
                n = _step(v, cuts)
                col, a = base, alpha
                if n:
                    _, t, lift = tones[n - 1]
                    col, a = _toward(base, sky, t * gloss * soft), alpha + (255 - alpha) * lift * soft
                else:
                    m = sum(1 for c in shade_cuts if v < c)
                    if m:
                        dark = shades[m - 1][1]
                        # a melt's troughs go towards its deeper colour, anything else's a shade darker
                        col = _toward(base, deep, dark * soft) if deep else _scale(base, 1 - (1 - dark) * soft)
                out[k][y][x] = col + (round(a),)
    return out


def _steam(f, out):
    """Faint wisps of steam drifting off a hot liquid, over what is drawn."""
    g = f.grid('steam', (1, 0))
    cuts = _cuts(g, [s for s, _, _ in STEAM_TONES])
    for k in range(f.frames):
        for y in range(f.h):
            for x in range(f.w):
                n = _step(g[k][y][x], cuts)
                if n:
                    _, t, lift = STEAM_TONES[n - 1]
                    px = out[k][y][x]
                    out[k][y][x] = _toward(px[:3], (250, 250, 250), t) + (round(px[3] + (255 - px[3]) * lift),)


def _bubbles(look, seed, out, w, h, count=5, rise=3):
    """A boiling liquid's bubbles over what is drawn: each a bright point rising a few pixels with a fainter one
    below it, gone when it bursts. Each forms at its own place and moment, round the loop."""
    rnd = random.Random(seed)
    light = _mix(_rgb(look['body']), (255, 255, 255), 0.85)
    frames = len(out)
    for _ in range(count):
        bx, by = rnd.randrange(w), rnd.randrange(h)
        start, life = rnd.randrange(frames), rnd.randrange(frames // 5, frames // 3)
        for age in range(life):
            k = (start + age) % frames
            y = (by - round(rise * age / life)) % h
            for dy, t in ((0, 0.6), (1, 0.25)):
                px = out[k][(y + dy) % h][bx]
                out[k][(y + dy) % h][bx] = _toward(px[:3], light, t) + (round(px[3] + (255 - px[3]) * t * 0.6),)


# ------------------------------------------------------------------------------------------------ textures

def _image(frames):
    w, h = len(frames[0][0]), len(frames[0])
    img = Image.new('RGBA', (w, h * len(frames)))
    for k, fr in enumerate(frames):
        for y in range(h):
            for x in range(w):
                img.putpixel((x, h * k + y), fr[y][x])
    return img


def still(name):
    """A liquid's still texture: STILL_FRAMES frames of 16 x 16 one under another, turning round a loop."""
    look = LOOKS[name]
    kind = look['kind']
    f = Fields(_seed(name), 16, 16, STILL_FRAMES, STILL_FIELDS)
    out = _draw(look, f, (1, 0), style=POOL if look.get('pool') else None)
    if look.get('hot'):
        _steam(f, out)
    if kind == 'boiling':
        _bubbles(look, _seed(name) + 7, out, 16, 16)
    return _image(out)


def flow(name):
    """A liquid's flowing texture: FLOW_FRAMES frames of 32 x 32, its surface drawn out down the fall and scrolling
    down a pixel a frame, so it loops."""
    look = LOOKS[name]
    f = Fields(_seed(name) + 100, 32, 32, 1, FLOW_FIELDS)
    out = _draw(look, f, (0, 0), FLOW_SOFT)
    if look.get('hot'):
        _steam(f, out)
    base = out[0]
    return _image([[base[(y - k * 32 // FLOW_FRAMES) % 32] for y in range(32)] for k in range(FLOW_FRAMES)])


def still_meta(name):
    return {'animation': {'frametime': STILL_FRAMETIME[LOOKS[name]['kind']], 'interpolate': True}}


def flow_meta(name):
    return {'animation': {'frametime': FLOW_FRAMETIME[LOOKS[name]['kind']]}}
