# SuperFlatCore

Minecraft Forge 1.20.1 core mod for the pack **Diamond Continent Jiahao Version**.

Current version: `1.5.11`

EAEP-related features and their actual in-game entry points are listed in [EAEP_FEATURES.md](EAEP_FEATURES.md).

## Features

- **EAEP content fallback:** Ports the pack's ExtendedAE Plus 1.6.4 wireless transmitters, channel/virtual crafting cards, mirror provider and binding tool, and 4/16/64/256/1024x crafting accelerators, plus the configurable ME Extended Pattern Provider page multiplier (`eaepExtendedPatternProviderPageMultiplier`, default `2` pages / `72` slots, range `1`–`64`) from ExtendedAE Plus `3a02575` (v1.5.5). Items and blocks use `superflatcore:*` IDs. Without EAEP, legacy `extendedae_plus:*` names resolve to the same Core objects and existing saves migrate through Forge missing mappings, preserving NBT. Recipes, models and Chinese names are included. The EMI inventory overlay includes the original bottom-left toggle. When EAEP is installed, all these fallback registrations, hooks and resources are disabled. See [EAEP_FEATURES.md](EAEP_FEATURES.md) for usage and provenance.

- **Steel Component Assembly Line:** An 11 x 3 x 3, fully rotatable multiblock with a fixed parallel limit of 32 and standard non-perfect electric overclocking. Its `superflatcore:component_assembly_line` recipe type accepts up to nine unordered item inputs, one fluid input and one item output. On recipe reload or synchronization, assembler recipes producing GT motors, pistons, pumps, conveyors, robot arms, field generators, emitters or sensors are copied here with their original assembler duration and EU/t. The machine applies a 0.9x EU/t multiplier with integer rounding before overclocking and parallel power checks, plus a 2x runtime penalty; the recipe viewer shows the original assembler power and time. Original assembler recipes, ingredients, quantities, conditions and output NBT are preserved. Copies reflect the final scripted recipes and are rebuilt without accumulating multipliers. The structure requires exactly nine ULV input buses, accepting any mix of GTCEu standard buses and GTMThings huge buses (`gtmthings:ulv_huge_item_import_bus`), one single-fluid input hatch, one item output bus, one energy hatch, one muffler and one maintenance hatch. Muffler tier limits the output component tier: MV components require an MV or higher muffler even when their recipe consumes LV power. Recipe voltage, overclocking and combined parallel EU demand are governed by the energy hatch. A full or obstructed muffler pauses work without consuming tick inputs or discarding batch progress. No machine tooltip is supplied.

- **Tool Welding Assembler:** LV-and-up single-block machines with the assembler front overlay, nine item input slots, one item output and two fluid input tanks. GT's generated manual tools (including flint tools, mallets and plungers), electric tools and netherite upgrades are redirected here. Original material quantities and output NBT are retained; crafting-tool catalysts are removed. Vanilla stick ingredients are replaced with `gtceu:treated_wood_rod`. Manual recipes use ULV, electric recipes use their tool tier, at 80% of nominal tier voltage (rounded to integer EU/t) for 100 ticks without overclocking. Diamond harvest level and higher produces two alternatives: 576 mB tin or 288 mB soldering alloy. Every electric tool recipe additionally consumes 288 mB polyethylene. Configured circuits distinguish manual tool shapes with identical remaining materials. Electric assembly transfers the input power unit's capacity and charge; netherite upgrades retain the base tool's NBT. Machine crafting uses `ABC/DED/FGF`: conveyor, robot arm, pump, two emitters, hull, two single cables, and a double steel plate. Components follow the machine tier; the double steel plate is fixed. Recipe-viewer titles are localized and voltage prefixes use GT's tier colors.

- **GTNN Component Assembly Line:** Corrects the component tier lookup after GT's missing-tier fallbacks are expanded, so LV components retain LV recipe voltage and casing requirements instead of being promoted to MAX.

### Machines and parts

- **Soft mallet control:** A normal strike immediately pauses the current recipe and per-tick energy/fluid use, preserving progress and already consumed inputs as in [legacy GregTech](https://github.com/GregTechCEu/GregTech/blob/52c04cd7bf03e5749a653580c12ef5856cc12e31/src/main/java/gregtech/api/capability/impl/AbstractRecipeLogic.java#L217). A sneaking strike lets the current cycle finish before stopping. Striking a paused machine resumes it. Each shutdown mode uses its corresponding pause message.
- **Angel Block:** Ports AngelBlockRenewed's midair building block. Right-click air to place it 4.5 blocks along the player's view, or place it normally against a block. It breaks instantly and returns to the player's inventory in survival. Includes the original texture under the MIT license; crafting recipes are supplied by the pack. Source: [LaidBackSloth/AngelBlockRenewed](https://github.com/LaidBackSloth/AngelBlockRenewed).
- GTM's Large Assembling Factory also accepts the pack's `gtceu:ae_assembler` recipe type.
- GT singleblock steam, gas, and combustion generators, plus GTNN rocket engines and naquadah reactors, produce up to `2 × tier voltage` EU/t and output 2A at their existing voltage. Their existing output tooltip reports this doubled EU/t while retaining the voltage tier. Fuel use scales with generation at the original efficiency.
- **GT output through Pipez:** Prevents GT's EU-to-FE adapter from stalling when its buffered remainder is smaller than a destination's minimum energy packet. The adapter probes buffered energy together with incoming packets and retains GT's existing energy accounting.
- **Pipez round-robin power:** Uses real transfer probes and finite buffer room when GregFluxology and Curvy Pipes wrap GT machines, so full destinations do not reserve simulated energy and starve other machines.
- **Combustion Generator fuel:** GregTech combustion generators accept 4 mB of `gtceu:creosote` for 12 ticks (0.6 seconds) at 32 EU/t, generating 384 EU per batch.
- **Large Coke Oven:** An 11x11x11 multiblock using existing GT coke oven recipes with up to 32 parallel operations, without adding EU consumption or changing recipe duration. Coke bricks in the lower B positions accept item/fluid input and output parts; the top E position requires exactly one muffler hatch. The controller and formed hatches use the GT coke-brick casing appearance.
- **Wind Generator:** A GregTech-style Mekanism wind generator that outputs EU. It requires open sky and Y >= 0. Height efficiency rises from 35% at Y=0 to 100% at Y=128, then remains at 100%. Output is `base output × height efficiency × rotor wind output`. The rotor slot accepts SFC wind rotors. Defaults are 60 EU/t base output, 6 durability lost per second while generating, and 2 per second when wind is available but the buffer is full; all three values are configurable.
- **Mana Oppressor:** A GT multiblock with Botania mana infusion and mana oppression modes. It consumes `technicalflowers:mana` at 1 mB per mana. Its mana input hatch has a single spark slot in the left GUI sidebar. Installing a spark enables input from mana bursts and nearby mana pools with sparks in the selected color network (white by default), using Botania's 12-block scan range and up to 1,000 mana per pool per tick. Isolated sparks are excluded. The hatch creates no spark entity and never sends mana back; removing the spark or filling the hatch stops network intake. Infusion uses recipe pedestals without consuming them, runs for 40 ticks, supports item-count and mixed-recipe parallel processing, and cannot use a parallel hatch. Oppression mode uses its own recipe type and parallel hatches. The machine has no EU input or output. Both modes display mana requirements in the machine GUI and JEI.
- **Heat Exchanger:** Adds a GT multiblock recipe type for heat exchange recipes.
- **Mineral processing:** Adds Isa Mill recipes for raw and mined ores using soapstone or aluminium grinding balls, with no circuit requirement and a 2% or 1% chance to consume the matching ball. Adds flotation, single-fluid-output dehydration with red mud, sodium and potassium ethylxanthate synthesis, and the full turpentine production chain.
- **LuV ceramic:** Adds black-green naquadah oxide ceramic (NqO) and its powder, raw block, sintered block and plate forms. Powder production, raw block production and sintering recipes are supplied by pack scripts. Cutting a sintered block yields nine plates. LuV recipes that select ceramic by tier now use these plates. Raw ceramic names append only the blank suffix, avoiding duplicate ceramic words in Chinese.
- **Black hole rendering:** Copies and validates world camera matrices before later render passes can alter them. Invalid camera frames are skipped, and compositor errors retry after a short delay; one failed frame no longer disables the effect until the world is reloaded.
- **IV Supercritical Steam Turbine:** Includes a turbine casing and a built-in recipe that consumes 1,280 mB of supercritical steam per 30 ticks, generates 128 EU/t, and returns 8 mB of distilled water.
- **Radioactive fluid handling:** Adds Create-connected radioactive tanks (16,000 mB per block) and GT radioactive fluid input/output hatches (256,000 mB). Radiation is released when stored radioactive fluid is spilled or relevant storage is dismantled; AE2 storage and AtomicEmbersDecayed reactor integrations are also supported.
- **GT parts:** Adds configurable automatic maintenance hatches, LV-and-up dual input/output hatches, high-amperage and wireless energy/laser hatches, mana and radioactive fluid hatches, and GT cover attachments for infinite water and air intake.

### World resources

- New singleplayer worlds use the built-in Diamond Continent template, spawning inside the starter house at exactly `2, -6, -2`, without a half-block offset or randomized surface placement. The diamond ore terrain continues beyond the starter house and pit. The template includes the house's containers, machines and hanging item frame. Normal difficulty and cheats on are the defaults, and the World tab is hidden.
- Adds small, medium, large, and full clusters for earth, wood, water, fire, and metal corundum. Breaking a full cluster always drops 2-3 matching GT gems, independent of tool and Fortune.
- Create spouts can grow clusters by pouring at least 325 mB of mana. The first growth requires the matching Botania metamorphic stone above its corresponding base block; later stages can also grow on blackstone. Stage growth chances are 75%, 65%, and 55%. Each successful pour has a 22% chance to turn the metamorphic stone into blackstone.

| Element | Base block |
| --- | --- |
| Water | `botania:manasteel_block` |
| Wood | `botania:mana_diamond_block` |
| Fire | `tconstruct:pig_iron_block` |
| Earth | `embers:dawnstone_block` |
| Metal | `ars_nouveau:source_gem_block` |
- Replaces Botania's Terrestrial Agglomeration Plate structure. When formed, a mana-glass Menger sponge appears above the plate, tilted 45 degrees, rotating and changing color, with its size cycling between 1.75x and 2.5x.

### Mod integrations

- **GT ore crushing:** Triples crushed-ore outputs in GTCEu's generated ore-block and raw-ore hammering and macerating recipes, retaining existing material and ore-variant multipliers. Gem outputs, byproducts, smelting, processing time, energy cost and later processing stages retain their original values.
- **Bookmark ingredient preference:** Without ExtendedAE Plus (`extendedae_plus`), JEI/EMI pattern filling prefers bookmarked items and fluids in bookmark order, retaining NBT. With EAEP installed, its implementation takes over and Core only adapts its bookmark lookup to EMI's JEMI overlay. Craftable general circuits retain their higher priority in both modes.
- **AE2 network stock display:** When ExtendedAE Plus is absent, displays stored amounts and craftable markers in JEI and EMI while a powered AE2 wireless terminal on the player is connected. The common `ae2NetworkStockOverlay` setting controls the fallback; when ExtendedAE Plus is installed, SuperFlatCore automatically disables its own synchronization and rendering so EAEP remains the sole implementation.
- **AE2 pattern upload:** When ExtendedAE Plus is absent, adds an upload arrow beside the encoding button. JEI/EMI recipe transfers prefill the provider search from the recipe category, with editable aliases and recipe-type mappings. Enable **Auto-upload unique match** in the picker to send the pattern to the single matching provider group when encoding; hold Shift while encoding to retain it in the terminal. The picker supports pinned provider groups, a hideable mapping editor and a mapping manager. Same-name providers share a choice and fall back to another free slot; duplicates return a blank pattern. Shift-click the arrow to retrieve the last upload. Provider inventory filters are respected, including crafting-only assembler matrices. No upload-core block is added. With EAEP installed, Core's upload UI, recipe hooks, menu mixin and server operations are disabled so EAEP handles the feature.
- **General circuit encoding preference:** JEI/EMI recipe transfer into AE2 patterns prefers the 15 `kubejs:general_circuit_*` items (ULV through MAX) when the matching circuit is craftable in the terminal's network. Only valid recipe alternatives are considered; amounts and NBT are preserved. This rule also applies when EAEP is installed and takes priority over recipe-viewer bookmarks.
- **GT model registration:** Uses a thread-safe listener list during parallel mod construction, preventing startup crashes and lost renderer registrations when covers and other models initialize concurrently.
- **Infinite Programmed Circuit Cell:** `superflatcore:infinite_programmed_circuit_cell` supplies all 33 GT programmed circuits (configurations 0-32) without depletion through AE2 drives and chests. Each variant reports `Long.MAX_VALUE` (about 9.22E), matching ExtendedAE's infinity cells. Positive stock sums cap at that value so multiple infinity cells or additional finite stock cannot wrap to negative quantities. Only those exact circuit variants are accepted as returns. Uses ExtendedAE's infinity-cell item texture, drive model and configured idle energy cost.
- **Automatic circuit configuration:** Inserting GT programmed circuits (0-32) into single-block machines or item input buses replaces their ghost circuit configuration, accepting the supplied stack and retaining one ghost copy like GTLCore. Ordinary input slots remain available for materials, even when switching configurations with full inputs. Simulation does not change the circuit or supplied stack; recipe checks never consume the ghost circuit. Existing input filters, output-side restrictions and controllers that disable circuit slots remain effective. Dual input hatches inherit this behavior.
- **Pattern provider blocking:** Follows GTLCore by excluding GT programmed circuits from blocking-mode input checks, so a configured ghost circuit in a machine or input bus does not prevent the next batch. Applies to AE2, ExtendedAE and AdvancedAE providers. Other item and fluid inputs still block normally; encoded circuit inputs are still delivered.
- **ME Beam Former:** Extends the straight-line connection range of both the block and cable part from 32 to 128 blocks. Omni beam bindings allow up to 128 blocks on each axis. Straight-beam facing and obstruction checks and wireless energy tower limits retain their original behavior.
- **AE2 Crafting Co-Processing Unit:** Sneak-right-click disassembly returns `kubejs:general_circuit_ev` instead of an Engineering Processor, retaining the Crafting Unit and original return quantities.
- **Tinkers' Construct:** Completes the server's melting and casting recipes after KubeJS finishes loading, before clients receive them. Temperature adjustments apply to GT-only materials, with aluminum explicitly set to 1250 C across melting, tool parts and material casting (both aluminum/aluminium names and fluid tags). Other native Tinkers materials keep each existing recipe temperature, including parts and composites using GT fluids; supplementary GT item forms use the matching Tinkers molten-fluid temperature. Loaded recipe objects and their display caches are not rewritten afterward.
- **Pack recipe restrictions:** Removes all three Iron Furnaces generator categories (`ironfurnaces:generator_regular`, `generator_blasting`, and `generator_smoking`), including dynamically generated fuel/food entries; IFEU dragon/dragon-star generator, infuser, and structure-information categories; Industrial Foregoing biofuel recipes; selected Mekanism processing categories; and Tinkers' Construct modifiers, tool building, and modifier worktable recipes from EMI. Corresponding registered processing recipes are removed on reload and synchronization. Industrial Foregoing machine-output displays retain only meat, pink slime, and dry rubber. Mekanism fission reactors no longer check or form their multiblock structure, and nutritional liquifiers no longer generate food recipes.
- **Botania and Ars Nouveau:** Sets Source Jar capacity to 128,000 Source, adds Botania wand interactions to the Dominion Wand, launches a fireball when Fire Essence is used, and connects Botania infusion recipes to the Mana Oppressor. Dominion Wand spark interactions use Botania's native handler, without depending on private transfer field names that differ between Botania 448 and 456.
- **Botania Extrapolated Bucket:** Accepts and voids up to 2,147,483,647 mB per fluid transfer instead of 1,000 mB, matching its existing reported capacity.
- **Technical Flowers:** Functional flowers in Botania's `botania:floating_flowers` block tag can also draw mana from fluid pipes adjacent to their sides, using Technical Flowers' own pipe checks and mana conversion.
- **Occultism:** Its dimensional mineshaft uses GTNN's dimension ore pool instead of its original drops; raw bauxite and raw coal are excluded. Otherstone trades require blackstone, Otherworld Tree trades require a Pure Daisy, and Manasteel Shears are needed to obtain leaves from Otherworld Leaves.
- Occultism's outdated miner-result recipes are hidden from EMI because the Dimensional Mineshaft now uses GTNN's dimension-specific ore pool.
- **Mekanism and AtomicEmbersDecayed:** Prevents Mekanism Energized Smelters from generating vanilla smelting recipes. Adds a standard reactor structure and Mekanism radiation handling for radioactive fluids and reactor accidents; EzUnclear can gate reactor accidents behind its confirmation flow.
- **MoreBurners:** The Ember Burner attempts to consume `100 ×` its configured Ember Cost every five seconds, then runs for five seconds. A running burner can heat an Embers Mini Boiler below it.
- **Create, GregTech, and Industrial Foregoing:** Adds wind rotor material recipes and corundum growth; updates the Infinity Nuke ignition item and Latex Processing Unit fluid; hides selected automatically generated Industrial Foregoing recipes from JEI.
- Industrial Foregoing speed, efficiency, processing, and range addons work in upgrade slots even when obtained without NBT. Their original upgrade values are initialized when needed, preserving existing item data and the machines' restrictions on duplicate or unsupported upgrades.
- This also applies to Industrial Foregoing: Extra Upgrades (`ifeu`) tier 3-6 speed, efficiency, and processing addons, with their original upgrade values.
- **Mob Slaughter Factory:** Doubles Industrial Foregoing Pink Slime output (`2 ×`, clamped at `Integer.MAX_VALUE`) for both animals and non-animals while leaving Liquid Meat output, energy cost, working speed, and tank capacities unchanged.
- **Other integrations:** RainRot drink effects and a 64-item Data Pearl stack limit; GTNN mining output; AE2 radioactive-fluid restrictions; Super Factory Manager catalyst display; GT multiblock preview panning; spring bounce behavior; and TIAB/Jade machine effect displays.
- **Merged Diamond Core fixes:** AE2 pattern amount limits and ExtendedAE Infinity Cell handling; GT parallel hatch initialization; Pipez energy transfer into GT machines; GTMThings wireless FE input; BetterGTAE pattern hatch/assembler behavior; EMI recipe filling for TConstruct crafting stations and Botania fluid outputs; and fixes for ME Requester fields, GTMQOL data-stick rendering, and Industrial Foregoing JEI subtype lookup.
- **GTMQOL fluid bars:** Restores Forge item decorators after Reliable Recount (`o123456789`) draws its compact stack counts, so tank capacity bars and other registered decorations render again.

### Player features and recipe tools

- **Pack update check:** Uses `0.2.4` as the installed pack version when checking the update manifest in the background. The reminder shows the installed and latest versions, with a clickable release download link and a note about obtaining test builds in the QQ group.
- **Chat flight:** Send `中国人能飞` in chat to enable and immediately enter creative-style flight, or `曼巴out` to stop it. No operator permission is required, and the player's game mode stays unchanged. Flight permission persists through reconnects, respawns, and dimension changes until disabled. Normal flight controls still apply, and disabling the feature preserves Creative/Spectator mode flight permission.
- **`/spawn`:** Teleports a player to the Overworld world spawn, moving upward only if the standing space is obstructed. Works at any distance and from other dimensions without operator permission or consuming an item, with Botania world seed sound and particles.
- **Structure Detect:** Reports GT multiblock formation errors and highlights the problem position. Sneak-right-clicking air toggles Cable Facades disguise rendering.
- **Employee Companion:** Summons and manages Minopp employee projections.
- **Machine Soul effects:** Adds machine speed effects triggered by the corresponding potion effects; Jade can show the multiplier and remaining time.
- **Don't Touch Me:** A staged client-side prank item with visual effects and a final local-client crash.
- Exposes `GTRecipeModifiers.MULTIPLERECIPE` for multi-recipe batch processing and `GTRecipeModifiers.PROPORTIONAL_INPUT` for integer-multiple input batches.

## Configuration

Common configuration file: `config/superflatcore-common.toml`.

| Setting | Default | Description |
| --- | ---: | --- |
| `mercifulMode` | `false` | **仁慈模式 (Merciful Mode):** enables GMC/SFC dust-to-fluid melting conversions for materials that require a blast furnace, subject to the existing HV melting limit. Other melting forms, non-blast dust and casting recipes retain their existing rules. Restart the game or run `/reload` on the server after changing this setting. |
| `windGeneratorBaseProduction` | 64 EU/t | Wind Generator base output |
| `windGeneratorActiveRotorWear` | 6 per second | Rotor durability loss while generating |
| `windGeneratorFullRotorWear` | 2 per second | Rotor durability loss while the energy buffer is full and wind conditions are met |
| `intSizedMEInterface` | `true` | **int大小的ME接口：** sets AE ME interface item capacity to 2,147,483,647; disable it to restore AE2's default stack-size limit. Changes apply when the config reloads; restart is not required. |
| `eaepExtendedPatternProviderPageMultiplier` | `2` | **扩展样板供应器页数倍率：** when ExtendedAE Plus is absent, sets the page multiplier (`1`–`64`, 36 slots per page; default `2` pages = 72 slots) for ME Extended Pattern Provider blocks and cable parts, with left-toolbar pagination buttons and page indicator. Also scales Mirror Pattern Provider capacity. Restart or reload the world after changing; server and client must match in multiplayer. |

## Build

```bat
.\gradlew.bat clean build
```

The jar is generated in `build/libs`.

## Required dependencies

SFC is a modpack core mod and is not intended to run without its companion mods. Required mod IDs and version ranges are declared in `src/main/resources/META-INF/mods.toml`.

- **Platform:** Minecraft `1.20.1`, Forge `47+`
- **GregTech:** GTCEu (`gtceu`) `7.5.3+`, GTMThings (`gtmthings`), GTNN (`gtnn`) `1.3.9+`, GTM QOL (`gtmqol`)
- **Technology:** Create `6.0.8+`, Mekanism and Mekanism Generators `10.4.16+`, AE2 `15.4.10+`, ExtendedAE (`expatternprovider`), ME Beam Former `1.3.0+`, Industrial Foregoing `3.5.21+`, IFEU, Pipez, BetterGTAE
- **Optional integration:** ExtendedAE Plus (`extendedae_plus`) `1.6.4+`; its integrations activate only when the mod is installed.
- **Magic and resources:** Botania, Ars Nouveau, Occultism `1.158.0+`, Embers `1.4.7+`, Technical Flowers `1.3.1+`, MoreBurners `1.20.1-0.3.5+`, AtomicEmbersDecayed, EzUnclear, RainRot
- **Other integrations:** Minopp, ME Requester, GTMQOL, Time in a Bottle `4.0.4+`, Curios `5.14.1+`, Jade `11.13.1+`, Beyond Dimensions `0.4.17+`, Super Factory Manager
- **Client-side required mods:** Cable Facades `2.1.3+`, JEI, EMI `1.1.24+`, Tinkers' Construct, Mantle, Reliable Recount (`o123456789`) `1.0.3+`
- **Recipe restrictions:** Iron Furnaces `4.1.8+`; Tinkers' Construct is also required on the server.
- **Diamond Continent template:** Create: Connected and FTB Quests supply blocks and items in the starter house.
