# Technical Specification: Cosmonautics: Planetary Expansion — STA + TFMG Fork

**Target Modpack:** **Create and Prosper** — [camcwhite/create-and-prosper](https://github.com/camcwhite/create-and-prosper). This fork is a public pack mod; do not build in Elysia-specific world or goddess lore (Elysia is only Cam's own world and playthrough).  
**Target Upstream:** `Antme08s/planetary_expansion`, branch `origin/cosmonautics-26.12`, commit `59588a1` (version `1.0.5.3`, dated 2026-12-14)  
**Target Platform:** Minecraft `1.21.1`, NeoForge `[21.1.252,)`, Java `21`. STA 0.7.0 requires NeoForge `21.1.252+`; Create: Minting in the same pack repository develops against NeoForge `21.1.268`.  
**Target Mod Stack (Create and Prosper, checked 2026-12-28):**
- **Create: Split the Atom (STA)** — `sta-0.7.0.jar`, v`0.7.0` (mod ID `sta`). Use this version, not the previously inspected 0.7.1.
- **Create: The Factory Must Grow (TFMG), Community Edition** — `tfmg-1.21.1-1.3.3a-community.jar`, v`1.3.3a-community` (mod ID `tfmg`). Replaces the previously inspected TFMG 1.2.0. This edition is not on a Maven repository; use the installed jar locally and do not commit third-party mod jars.
- **Create** — `create-1.21.1-6.0.10.jar`, v`6.0.10`.
- **Create: Cosmonautics** (`rocketnautics`) — `cosmonautics-26.12.310.jar`, v`26.12.310`, with Dimensional Sable `1.0.5` inside it.
- **Sable** — `sable-neoforge-1.21.1-2.0.6.jar`, v`2.0.6`, with nested `sable-companion-common-1.21.1-1.6.0.jar`.
- **Create: Nuclear** — originally inspected `cn.jar` v`2.0.2` (being removed as a dependency; not installed in Create and Prosper).
- **Create Deep Seas** (`create_submarine`) — `create_submarine-3.4.8.jar`, v`3.4.8`; remains required (see Section 7).

> **Epistemic Convention:** Throughout this document, **Verified Facts** are directly confirmed from source files, data JSONs, or JVM bytecode in the inspected jars/repo. **Finalized Decisions** are Cam's locked-in choices (Section 9). Implementation has not started; no fork code has been modified or built. Refreshed on 2026-12-28 against the upstream commit below and the current pack jars.

---

## 1. Upstream Branch & Build System Audit

### 1.1 Branch Comparison (Verified Facts)
| Branch / Ref | Commit | Version | Notes |
|---|---|---|---|
| `origin/main` / `origin/1.0.5` | `b5931e6` / `eb1a2b2` | `1.0.5` | Base 1.0.5 release. |
| `origin/1.0.5.2` | `34dff8f` | `1.0.5.2` | Adds Dimensional Sable 1.1.0 support, frozen ship fixes, Cosmonautics 26.12.310/26.12.332 compatibility. |
| `origin/cosmonautics-26.12` (**Target**) | `59588a1` | `1.0.5.3` | Target branch, still the head of `cosmonautics-26.12` as of 2026-12-28. Adds 27 files (+1,769 / -20 lines over `1.0.5.2`) for ship creature/player transfer, swim fixes, and diagnostics. Identical Create: Nuclear references to `1.0.5.2`. |

*Unverified:* Published CurseForge binary jars for `1.0.5.1` and `1.0.5.2` were not downloaded separately; all analysis is verified against the upstream Git repository branches above.

### 1.2 Build System (Verified Fact — Critical for Forking)
Planetary Expansion does **not** use Gradle. It uses a Python resource generator + shell `javac`/`zip` pipeline:
1. `python3 -I tools/generate.py <vanilla_folder> src/main/resources` — **regenerates all of `src/main/resources`** (including `META-INF/neoforge.mods.toml`, all `data/` JSONs, all `assets/planetary_expansion/lang/*.json`, and `planetary_expansion.mixins.json`).
2. `python3 -I tools/validate.py src/main/resources <vanilla_folder> <cosmonautics_jar_extracted>` — validates generated resources. (Verified: `validate.py` contains zero hardcoded `createnuclear` checks.)
3. `bash tools/build_jar.sh <libraries> <cosmonautics.jar> <create_submarine.jar> <sable.jar> <sable-companion.jar> <create.jar> <create_nested_jars_dir>` — compiles Java 21 sources and packages `build/planetary_expansion-<version>.jar`.

Pass the pack's jars listed above. Extract `sable-companion-common-1.21.1-1.6.0.jar` from `sable-neoforge-1.21.1-2.0.6.jar` (`META-INF/jarjar/`), and extract Flywheel `1.0.6`, Ponder `1.0.82` and Registrate `MC1.21-1.3.0+67` from the Create jar (`META-INF/jarjar/`) into the nested-jars folder. STA and TFMG are used only through data, so the build script does not need to put them on the compile classpath.

**Fork Rule:** Every resource, data, lang, tag, and `neoforge.mods.toml` edit **must be made in `tools/generate.py`** (and then regenerated into `src/main/resources`), never hand-edited in `src/main/resources` alone.

---

## 2. Complete Inventory of Create: Nuclear References (Direct & Indirect)

Verified across all Java files, Mixins (0 references), configs (0 references), advancements (0 references), recipes, loot tables, worldgen, tags, language files, and `neoforge.mods.toml`.

| # | Original Reference | File(s) & Generator Location | Gameplay Purpose & Failure Mode Without CN | Replacement | Reason |
|---|---|---|---|---|---|
| 1 | `modId="createnuclear"` (`type="required"`, `[2.0,)`) | `META-INF/neoforge.mods.toml:63` (`tools/generate.py:5638`) | Hard NeoForge mod dependency. **Blocks game launch** if Create: Nuclear is absent. | Remove the required entry; add `sta` and `tfmg` as `type="required"`, `ordering="AFTER"`. | Eliminates hard CN requirement and guarantees STA & TFMG load before PE data/worldgen. |
| 2 | `createnuclear:generic.irradiated_resistance` | `HazardArmor.java:47` | Adds +0.25 CN radiation resistance per Hazard Armor piece. **Safe no-op** if missing (`BuiltInRegistries.ATTRIBUTE.getHolder` returns empty `Optional`). | Keep the soft optional lookup (harmless no-op without CN); add STA tags (#3 below). | Already crash-safe; keeping it preserves optional CN compat at zero cost. |
| 3 | `data/createnuclear/tags/item/anti_radiation_armor.json` | `src/main/resources/data/createnuclear/tags/item/anti_radiation_armor.json` (`tools/generate.py:1403`) | Marks all 4 Hazard Armor pieces as CN anti-radiation armor (for CN advancements). **Harmless unused tag** if CN is absent. | Remove the CN tag and **add** `data/sta/tags/item/protective_clothing.json` (all 4 pieces) + `data/sta/tags/item/respirators.json` (`hazard_helmet`). | Verified in STA `ProtectiveGear.class` bytecode to grant full STA hazmat suit functionality (Section 6). |
| 4 | `createnuclear:uranium_ore` (configured feature) | `data/.../worldgen/placed_feature/venus/cn_uranium.json` + `neoforge/biome_modifier/venus_createnuclear_ores.json` (`tools/generate.py:1263,1269`) | Venus underground uranium ore (count 20, Y -63..40, trapezoid). **Fails datapack/worldgen loading** if referenced feature does not exist in registry. | Replace feature ref with `sta:uranium_deposit` (rename placed feature to `venus/sta_uranium`, modifier to `venus_sta_tfmg_ores`). | Verified `sta:uranium_deposit` targets `stone_ore_replaceables` / `deepslate_ore_replaceables`, and Venus `default_block` is `minecraft:stone`. |
| 5 | `createnuclear:lead_ore` (configured feature) | `data/.../worldgen/placed_feature/venus/cn_lead.json` (`tools/generate.py:1265`) | Venus underground lead ore (count 32, Y -30..70, trapezoid). **Fails datapack/worldgen loading** if missing. | Replace feature ref with `tfmg:lead_ore` (rename to `venus/tfmg_lead`). | Verified `tfmg:lead_ore` exists in TFMG 1.3.3a-community and targets `stone_ore_replaceables` / `deepslate_ore_replaceables`. |
| 6 | `createnuclear:thorium_ore` (configured feature) | `data/.../worldgen/placed_feature/venus/cn_thorium.json` (`tools/generate.py:1264`) | Venus underground thorium ore (count 24, Y -40..70, trapezoid). **Fails datapack/worldgen loading** if missing. | **Finalized:** replace with `sta:fluorite_deposit` (placed feature `venus/sta_fluorite`). | STA has no thorium. In Create: Nuclear, thorium is a second, weaker reactor fuel rod (`createnuclear:tags/item/fuel.json` lists `uranium_rod` and `thorium_rod`; thorium base heat 16 vs uranium 64). In STA, fluorite is on the fuel path: crushed fluorite is washed into `fluoride`, which the centrifuge combines with yellowcake to make `uranium_hexafluoride`. `sta:fluorite_deposit` only targets `minecraft:stone_ore_replaceables`, which matches Venus's `minecraft:stone` default block. |
| 7 | `createnuclear:nitrate_ore` (configured feature) | `data/.../worldgen/placed_feature/venus/cn_nitrate.json` (`tools/generate.py:1266`) | Venus underground nitrate ore (count 20, Y -63..70, trapezoid). **Fails datapack/worldgen loading** if missing. | **Finalized:** replace with `sta:zirconium_deposit` (placed feature `venus/sta_zirconium`). | TFMG already obtains `tfmg:nitrate_dust` via crushing dirt; adding zirconium gives Venus the full STA reactor ore trio (uranium + fluorite + zirconium). |
| 8 | `createnuclear:raw_lead`, `createnuclear:raw_uranium`, `createnuclear:raw_thorium` | `data/.../loot_table/chests/mars_old_structure_1.json:88,103,118` (`tools/generate.py:2687-2688`) | Mars ruin chest loot (weights 8, 3, 3). **Fails loot table parsing / drops empty** if items are unregistered. | **Finalized:** `tfmg:raw_lead` (w:8, 1–4), `sta:raw_uranium` (w:3, 1–2), and `sta:raw_fluorite` (w:3, 1–2). | Direct 1:1 equivalents for lead & uranium; STA reactor material for the third slot. |
| 9 | `createnuclear:nitrogen` (block) | `NitrogenPocketFeature.java:28` (used by Ice World & Thalassa `nitrogen_pocket` features; `tools/generate.py:637,1041`) | Spawns underground liquid nitrogen pockets surrounded by blue ice on **Ice World** and **Thalassa**. **Silently skips** if missing (`BuiltInRegistries.BLOCK.get` returns `Blocks.AIR`), leaving planets with no nitrogen pockets. | **Finalized:** point to fork-native `planetary_expansion:liquid_nitrogen` block (see Section 5). | Preserves Ice World & Thalassa exploration gameplay and cryogenic lore without requiring CN. |
| 10 | `#c:nitrogen` (fluid tag — **indirect**) | `WarpDriveBlockEntity.java:68`, `SpaceTransporterBlockEntity.java:49`, `DampenerCoreBlockEntity.java:50` | **Warp Drive** (4,000 mB jump / 12,000 mB interstellar / 8,000 mB cooldown), **Space Transporter** (1,000 mB launch), **Inertial Dampener** (optional 45s coolant vs 3min water). **Soft-locks Warp Drive & Space Transporter** if no mod populates `#c:nitrogen`! | **Finalized:** populate `data/c/tags/fluid/nitrogen.json` with fork-native `planetary_expansion:liquid_nitrogen` + flowing, made from air in a TFMG distillation tower (Section 5.4). Add a coolant-grade helper in all 3 machines that also accepts `#c:cooling_fluid` at 2x fluid cost and 2x cooldown time (Section 5.5). | Keeps all 3 ship machines working via `#c:nitrogen`, and lets TFMG cooling fluid serve as a weaker backup coolant. |
| 11 | `#c:ingots/lead` & `planetary_expansion:lead_sheet` (**indirect**) | `recipe/pressing/lead_sheet.json`, `recipe/methane_thruster_mount.json`, `data/c/tags/item/plates/lead.json`, `HazardArmor.java:60` (`tools/generate.py:1834-1840,4908`) | Pressing `#c:ingots/lead` yields `planetary_expansion:lead_sheet`, used in `methane_thruster_mount`. **Recipe collision with TFMG**, which also presses `#c:ingots/lead` into `tfmg:lead_sheet`! | Change `methane_thruster_mount.json` key `L` from `{"item": "planetary_expansion:lead_sheet"}` to `{"tag": "c:plates/lead"}`; remove PE's duplicate pressing recipe, and **remove `planetary_expansion:lead_sheet` entirely** (registration, creative tab, model, textures, lang, tag entry; see Section 4.1). | Eliminates Create pressing collision; TFMG's `tfmg:lead_sheet` is already in `#c:plates/lead` (Section 4). |
| 12 | Lang / Tooltip strings mentioning Create Nuclear | `assets/planetary_expansion/lang/en_us.json` (+ 7 `es_*.json` files; `tools/generate.py`) | `nav.planetary_expansion.body.venus.resources` ("...Create Nuclear...") and `tooltip.planetary_expansion.hazard.piece` / `.set` ("+25% radiation resistance (Create Nuclear)"). **No crash**, but inaccurate UI text. | Update English & Spanish strings in `tools/generate.py` to reference Venus's new STA/TFMG ores and STA's realistic contamination/respirator protection. | Accurate player-facing documentation in Navigation Console and item tooltips. |

---

## 3. Detailed Implementation Changes

### 3.1 `tools/generate.py` (Resource Generator)
1. **Dependencies (`generate.py:5637-5642`):**
   - Remove the `createnuclear` dependency block entirely.
   - Add `sta` (`type="required"`, `versionRange="[0.7,)"`, `ordering="AFTER"`, `side="BOTH"`).
   - Add `tfmg` (`type="required"`, `versionRange="[1.3,)"`, `ordering="AFTER"`, `side="BOTH"`), for TFMG Community Edition 1.3.3a-community and its `tfmg:distillation` recipe type.
   - Change the existing `neoforge` dependency range from `[21.1.1,)` to `[21.1.252,)`, matching STA 0.7.0.
   - Keep `create_submarine` (`type="required"`, `versionRange="[3.4,)"`) unchanged.
2. **Venus Ores (`generate.py:1260-1274`):**
   - Replace `cn` list with STA + TFMG features:
     - `ore("sta_uranium", "sta:uranium_deposit", 12, -63, 40, "minecraft:trapezoid")` *(Note: `sta:uranium_deposit` has size 8–20 vs CN's size 7, so lowering count from 20 to ~10–12 keeps total ore volume balanced while still making Venus rich in uranium!)*
     - `ore("tfmg_lead", "tfmg:lead_ore", 20, -30, 70, "minecraft:trapezoid")` *(TFMG `lead_ore` has size 12 vs CN's default; 20–24 veins/chunk keeps Venus abundant without flooding caves.)*
     - `ore("sta_fluorite", "sta:fluorite_deposit", 14, -40, 70, "minecraft:trapezoid")` *(Finalized replacement for thorium.)*
     - `ore("sta_zirconium", "sta:zirconium_deposit", 14, -63, 70, "minecraft:trapezoid")` *(Finalized replacement for nitrate.)*
   - Rename biome modifier from `venus_createnuclear_ores` to `venus_sta_tfmg_ores`. Rename the four placed features to `venus/sta_uranium`, `venus/tfmg_lead`, `venus/sta_fluorite`, `venus/sta_zirconium`.
   - Keep the biome modifier targeting only `#planetary_expansion:venus_biomes`. Reference the configured features directly, as upstream does; do not copy STA's or TFMG's own placed features, and do not change any Overworld generation. TFMG's configured feature `tfmg:lead_ore` has no config placement filter (the `tfmg:config_boolean` filter is only in TFMG's own placed feature).
3. **Hazard Armor Tags (`generate.py:1402-1406`):**
   - Add `write("data/sta/tags/item/protective_clothing.json", {"replace": False, "values": [rl(f"hazard_{p}") for p in PIECES]})`.
   - Add `write("data/sta/tags/item/respirators.json", {"replace": False, "values": [rl("hazard_helmet")]})`.
   - Remove `data/createnuclear/tags/item/anti_radiation_armor.json` (the `generate.py:1403` write), since Create: Nuclear is no longer a dependency.
4. **Lead Sheet & Methane Thruster Mount (`generate.py:1815, 1832-1840, 4908`):** **Finalized: only `tfmg:lead_sheet` remains.**
   - `generate.py:1815`: remove `"hazard": f"{NS}:lead_sheet",` from `ARMOR_SHEETS` (the dict is unused).
   - `generate.py:1834-1840`: delete the `lead_sheet` texture copy, item model, EN/ES lang entries, `recipe/pressing/lead_sheet` and the `data/c/tags/item/plates/lead.json` write.
   - `generate.py:4908`: change `"L": {"item": rl("lead_sheet")}` to `"L": {"tag": "c:plates/lead"}`.
   - Delete the now-unused source art `tools/designs/lead_sheet.png`.
   - After regeneration, `data/planetary_expansion/recipe/pressing/lead_sheet.json`, `data/c/tags/item/plates/lead.json`, the `lead_sheet` model/texture and the lang keys must be absent; TFMG's own `data/c/tags/item/plates/lead.json` supplies `tfmg:lead_sheet`.
5. **Mars Chest Loot (`generate.py:2683-2688`):**
   - Replace `createnuclear:raw_lead` → `tfmg:raw_lead` (weight 8, 1–4).
   - Replace `createnuclear:raw_uranium` → `sta:raw_uranium` (weight 3, 1–2).
   - Replace `createnuclear:raw_thorium` → `sta:raw_fluorite` (weight 3, 1–2).
6. **Language Strings (`generate.py`):**
   - Update `nav.planetary_expansion.body.venus.resources` (EN & ES) to list `Uranium, fluorite, zirconium (STA), lead (TFMG), iron, copper, gold`.
   - Coolant strings (EN & ES), see Section 5.6.
   - Update `tooltip.planetary_expansion.hazard.piece` (EN & ES) to: `Each piece: -25% Venus heat and acid rain, sealed contamination protection (STA); helmet acts as respirator.`
   - Update `tooltip.planetary_expansion.hazard.set` (EN & ES) to: `Full set: immune to Venus heat and acid rain; full STA hazmat contamination & fallout filtration (does not block direct gamma/neutron rays).`
7. **Liquid Nitrogen Recipe and Tags (`generate.py`):**
   - Add `data/planetary_expansion/recipe/distillation/liquid_nitrogen.json` (TFMG distillation recipe, Section 5.4), gated with a `neoforge:conditions` `mod_loaded: tfmg` condition.
   - Add `data/c/tags/fluid/nitrogen.json` with `planetary_expansion:liquid_nitrogen` and `planetary_expansion:flowing_liquid_nitrogen`, plus the bucket tag, lang, model and texture entries for the new fluid.
8. **Mod Version (`generate.py` `MOD_VERSION`):**
   - Currently `"1.0.5"` in source (line 25), although the committed `neoforge.mods.toml` says `1.0.5.3`; regenerating without changing it would produce a `1.0.5` jar. Set e.g. `1.0.5.3-sta.1` to clearly distinguish fork builds from upstream jars.

### 3.2 Java Changes
- **Liquid nitrogen fluid (finalized):**
  - Add a `LiquidNitrogen.java` registry class mirroring `TitanBlocks.java`'s existing `METHANE_TYPE` / `METHANE` / `METHANE_FLOWING` / `METHANE_BLOCK` / `METHANE_BUCKET` pattern (lines 101-121), plus client fluid renderer registration mirroring `TitanClient.java`, and the bucket in the creative tab (as `TitanBlocks.java:138`).
  - Register it in `PlanetaryExpansion.java`.
  - Update `NitrogenPocketFeature.java:28` from `ResourceLocation.fromNamespaceAndPath("createnuclear", "nitrogen")` to `ResourceLocation.fromNamespaceAndPath(PlanetaryExpansion.MODID, "liquid_nitrogen")`.
- **Coolant-grade helper (finalized):** add one shared helper, e.g. `coolant/CoolantGrade.java`, used by `WarpDriveBlockEntity`, `SpaceTransporterBlockEntity` and `DampenerCoreBlockEntity`:
  - Grades: `NITROGEN` (`#c:nitrogen`, cost multiplier 1, cooldown-time multiplier 1) and `COOLING_FLUID` (`#c:cooling_fluid`, cost multiplier 2, cooldown-time multiplier 2). Check nitrogen first.
  - Each machine's tank filter accepts a fluid if it has a grade (the Dampener keeps accepting water).
  - Costs and cooldown durations are multiplied by the grade of the fluid currently in the tank (Section 5.5).

---

## 4. TFMG Lead Verification & Recipe Collision Analysis (Verified Facts)

Inspected directly from `tfmg-1.21.1-1.3.3a-community.jar` (TFMG Community Edition 1.3.3a-community):
- **Ingot:** `tfmg:lead_ingot` — **confirmed in `data/c/tags/item/ingots/lead.json`** (`#c:ingots/lead`).
- **Sheet/Plate:** `tfmg:lead_sheet` — **confirmed in `data/c/tags/item/plates/lead.json`** (`#c:plates/lead`).
- **Raw Ore:** `tfmg:raw_lead` (in `#c:raw_materials/lead`).
- **Ore Blocks & Worldgen:** `tfmg:lead_ore`, `tfmg:deepslate_lead_ore`, configured feature `tfmg:lead_ore` (`type: minecraft:ore`, `size: 12`, targets `minecraft:stone_ore_replaceables` and `minecraft:deepslate_ore_replaceables`).
- **Pressing Recipe Collision Found:**
  - TFMG defines `data/tfmg/recipe/pressing/lead_ingot.json`: `create:pressing` `#c:ingots/lead` → `tfmg:lead_sheet`.
  - Planetary Expansion defines `data/planetary_expansion/recipe/pressing/lead_sheet.json`: `create:pressing` `#c:ingots/lead` → `planetary_expansion:lead_sheet`.
  - Both recipes have **identical inputs** (`#c:ingots/lead`), causing a non-deterministic Create Mechanical Press conflict. Meanwhile, `planetary_expansion:recipe/methane_thruster_mount.json` currently hardcodes `"item": "planetary_expansion:lead_sheet"`.
  - **Fix:** Change `methane_thruster_mount.json` to accept `"tag": "c:plates/lead"` and remove Planetary Expansion's pressing recipe. TFMG's `tfmg:lead_sheet` will then work seamlessly for the Methane Thruster Mount and all TFMG recipes.

### 4.1 Single Lead Sheet: Finalized Removal Audit
Cam chose to have only `tfmg:lead_sheet` registered. Every reference to `planetary_expansion:lead_sheet` found in upstream commit `59588a1`:

| # | Location | Action |
|---|---|---|
| 1 | `src/main/java/.../armor/HazardArmor.java:60` (`LEAD_SHEET` registration) | Remove |
| 2 | `HazardArmor.java:84` (creative tab list `{LEAD_SHEET, HELMET, ...}`) | Remove `LEAD_SHEET` from the list |
| 3 | `tools/generate.py:1815` (`ARMOR_SHEETS` `hazard` entry, unused dict) | Remove line |
| 4 | `tools/generate.py:1834-1835` (texture copy + item model write) | Remove |
| 5 | `tools/generate.py:1836-1837` (EN/ES lang) | Remove |
| 6 | `tools/generate.py:1838-1839` (pressing recipe) | Remove |
| 7 | `tools/generate.py:1840` (`#c:plates/lead` write) | Remove |
| 8 | `tools/generate.py:4908` (methane thruster mount `L` key) | Change to `{"tag": "c:plates/lead"}` |
| 9 | `data/planetary_expansion/recipe/pressing/lead_sheet.json` | Gone after regeneration |
| 10 | `data/c/tags/item/plates/lead.json` | Gone after regeneration |
| 11 | `data/planetary_expansion/recipe/methane_thruster_mount.json:12`, `assets/.../models/item/lead_sheet.json`, `assets/.../textures/item/lead_sheet.png`, `tools/designs/lead_sheet.png` | Recipe updated via generator; model/textures deleted |
| 12 | `item.planetary_expansion.lead_sheet` in `en_us.json` and 7 `es_*.json` (`es_ar`, `es_cl`, `es_ec`, `es_es`, `es_mx`, `es_uy`, `es_ve`, line 478) | Gone after regeneration |

**Save note:** any `planetary_expansion:lead_sheet` already stored in a world disappears once the item is unregistered.

---

## 5. Nitrogen Deep Dive

### 5.1 What Create: Nuclear's Nitrogen Is & How It Is Obtained (Verified Facts)
In Create: Nuclear 2.0.2 (`cn.jar`):
- Fluid IDs: `createnuclear:nitrogen` (source) and `createnuclear:flowing_nitrogen`, tagged in `#c:nitrogen` (`data/c/tags/fluid/nitrogen.json`), `#createnuclear:nitrogen`, and `#minecraft:water`.
- Bucket: `createnuclear:nitrogen_bucket` (in `#c:buckets/nitrogen`).
- **Crafting Chain in Create: Nuclear:**
  1. Mine `createnuclear:nitrate_ore` → `createnuclear:nitrate`.
  2. Smelt or blast `createnuclear:nitrate` → `createnuclear:nitrogen_concentrate`.
  3. Process `createnuclear:nitrogen_concentrate` with `createnuclear:snow_powder` fan recipe → `createnuclear:cooled_nitrogen_concentrate`.
  4. `create:mixing`: 1× `createnuclear:cooled_nitrogen_concentrate` + 1× `minecraft:ice` → **100 mB `createnuclear:nitrogen`**.

### 5.2 Every Use of Nitrogen in Planetary Expansion (Verified Facts)
| System / File | Lookup Type | Tank & Consumption | Role in Gameplay |
|---|---|---|---|
| **Warp Drive** (`WarpDriveBlockEntity.java:68,70-77`) | Fluid tag `#c:nitrogen` | **32,000 mB** tank. **4,000 mB** per planetary jump, **12,000 mB** per interstellar jump (Stellar Warp Drive), **8,000 mB** to cool down over 1,200 ticks (60 s). | **Mandatory.** Drive cannot jump or cool down after jumping without `#c:nitrogen`. |
| **Space Transporter** (`SpaceTransporterBlockEntity.java:49,52-53`) | Fluid tag `#c:nitrogen` | **8,000 mB** tank. **1,000 mB** per launch. | **Mandatory.** Transporter cannot launch a ship to orbit without `#c:nitrogen`. |
| **Inertial Dampener** (`DampenerCoreBlockEntity.java:50,52,58,100-104`) | Fluid tag `#c:nitrogen` (or `#minecraft:water`) | **8,000 mB** tank. Cooldown modes: **Air** = 12,000 ticks (10 min, 0 mB), **Water** = 3,600 ticks (3 min, 4,000 mB), **Nitrogen** = 900 ticks (45 s, 1,000 mB). | **Optional high-tier upgrade.** Works with air or water, but liquid nitrogen gives 4× faster cooldown than water. |
| **Underground Pockets** (`NitrogenPocketFeature.java:28`) | Hardcoded block `createnuclear:nitrogen` | Hollow ellipsoid pockets framed in Blue Ice: **Ice World** (common, 2/chunk, Y -48..48) and **Thalassa** (uncommon, 1-in-6 chunks, Y -290..-80). | **In-world harvestable source** on cold worlds so players can pump liquid nitrogen instead of crafting it all. |

### 5.3 Availability in STA & TFMG (Verified Facts)
- **Split the Atom 0.7.0:** Contains **no nitrogen or cryogenic coolant**. Its only fluids are `sta:steam`, `sta:mineral_brine`, and `sta:uranium_solution`.
- **TFMG 1.3.3a-community:** Contains **no liquid nitrogen** and **no `#c:nitrogen` tag**. Its relevant fluids/materials are:
  - `tfmg:cooling_fluid` (tagged `#c:cooling_fluid`): crafted via `create:mixing` from **250 mB `minecraft:water` + 1,000 mB `#c:ethylene` (which contains `tfmg:ethylene`) → 250 mB `tfmg:cooling_fluid` (`data/tfmg/recipe/mixing/cooling_fluid.json`)** (ethylene comes from TFMG's petrochemical distillation/cracking chain).
  - `tfmg:air` (tagged `#c:air` and `#tfmg:gas`): pressurized/industrial air.
  - `tfmg:nitrate_dust` (tagged `#c:dusts/saltpeter`): obtained by crushing dirt with a 5% chance (`data/tfmg/recipe/crushing/dirt.json`). Leave this and all other TFMG nitrate and sulfur yields unchanged.
- **Cosmonautics (`rocketnautics`) 26.12.310:** Rocket fuel is the fluid tag `#rocketnautics:rocket_fuel` (lava, gasoline, diesel, kerosene, hydrogen, LPG and others), not a fluid named `rocketnautics:rocket_fuel`. Its oxidizer tag `#rocketnautics:oxidizer` accepts water and `#c:air`. This fork does not need to change either tag; leave both unchanged.

### 5.4 Finalized Approach: Fork-Native Liquid Nitrogen + TFMG Cooling Fluid as Backup
Cam chose to **add fork-native liquid nitrogen and also accept TFMG cooling fluid**, with liquid nitrogen as the better coolant.

**Registration:** `planetary_expansion:liquid_nitrogen` (+ `flowing_liquid_nitrogen`, block, bucket), tagged `#c:nitrogen`. `NitrogenPocketFeature.java` places it in the Ice World and Thalassa pockets.

**Cooling fluid chain in TFMG 1.3.3a-community (Verified Facts):**
1. Crude oil from oil deposits/wells, pumped by a pumpjack.
2. Distillation tower with **6 outputs** and a heated steel tank: 340 mB `#c:crude_oil` (`tfmg:crude_oil`) → 120 heavy oil, 60 diesel, 30 kerosene, **10 naphtha**, 60 gasoline, 60 LPG. Re-distilling 200 mB heavy oil gives 5 mB naphtha.
3. Heated Chemical Vat + industrial mixer (`tfmg:vat`, heat level 2): 500 mB naphtha → 250 mB ethylene + 250 mB propylene.
4. Create mixing: 250 mB water + 1,000 mB ethylene → 250 mB `tfmg:cooling_fluid`.

That is roughly 272 mB crude per 1 mB cooling fluid, so cooling fluid is expensive.

**Finalized recipe:** TFMG distillation tower: **1,000 mB `#c:air` → 250 mB `planetary_expansion:liquid_nitrogen` + 60 mB `create_submarine:oxygen`**. This is how real nitrogen is made: fractional distillation of air. `tfmg:air` comes from TFMG Air Intakes (`tfmg:air_intake`, rotation-powered). The oxygen is the fluid that Create Deep Seas (already required) puts in `#c:oxygen`; the fork adds no oxygen fluid of its own.

`data/planetary_expansion/recipe/distillation/liquid_nitrogen.json`:
```json
{
  "neoforge:conditions": [
    {
      "type": "neoforge:mod_loaded",
      "modid": "tfmg"
    }
  ],
  "type": "tfmg:distillation",
  "ingredients": [
    {
      "type": "neoforge:tag",
      "tag": "c:air",
      "amount": 1000
    }
  ],
  "processing_time": 600,
  "results": [
    {
      "id": "planetary_expansion:liquid_nitrogen",
      "amount": 250
    },
    {
      "id": "create_submarine:oxygen",
      "amount": 60
    }
  ]
}
```

**TFMG distillation facts (Verified in 1.3.3a-community, bytecode and in-game test):**
- The tower only runs a recipe whose number of results **equals** its number of outputs. This recipe needs exactly **2** Steel Distillation Outputs; with 1 or 3, nothing happens. Outputs on more levels are not needed.
- Results fill the outputs from the bottom up: nitrogen in the lower one, oxygen in the upper one. The outputs stand on the Steel Distillation Controller with an Industrial Pipe between them.
- The steel tank must be at least **2 blocks tall per output**, so 4 tall here. A 1x1 tank is enough for up to 3 outputs.
- The tank must be heated. Each lit Blaze Burner under it adds 1 to the heat level, and a batch takes `processing_time` / heat ticks.
- Each output holds 8,000 mB. If the oxygen output fills up, the tower stops unless the oxygen is drained or that output is set to "Void Excess Fluid".

**Measured time for one Warp Drive jump (4,000 mB nitrogen, 16,000 mB air):**

| Tower | Air supply | Time |
|---|---|---|
| 2x2x4 tank, 4 burners | one Air Intake at 256 RPM (6 mB/t) | 2,770 ticks (2 min 19 s) |
| 2x2x4 tank, 4 burners | unlimited | 2,462 ticks (2 min 3 s) |
| 3x3x4 tank, 9 burners | unlimited | 1,224 ticks (1 min 1 s) |
| 1x1x4 or 2x2x4 tank, 1 burner | unlimited | about 8 min (2,250 mB in 5,940 ticks) |

**Why not a Chemical Vat:** the first version was a centrifuge vat recipe (air + cooling fluid + packed ice). It never ran: the vat runs the first matching recipe, and TFMG's `data/tfmg/recipe/vat/neon.json` (1,000 mB `#c:air` + centrifuge → 1 mB `tfmg:neon`) took the air in every test, even with all nitrogen inputs present. The neon recipe stays untouched.

### 5.5 Coolant Grades in the Three Ship Machines (Finalized)
All three machines accept both `#c:nitrogen` and `#c:cooling_fluid`. `#c:nitrogen` keeps today's stats; `#c:cooling_fluid` uses **2x fluid cost** and **2x cooldown time**.

| Machine | Tank | Action | `#c:nitrogen` | `#c:cooling_fluid` |
|---|---|---|---|---|
| **Warp Drive** | 32,000 mB | Planetary jump | 4,000 mB | 8,000 mB |
| | | Interstellar jump | 12,000 mB | 24,000 mB |
| | | Post-jump cooldown | 8,000 mB over 1,200 ticks (60 s) | 16,000 mB over 2,400 ticks (120 s) |
| **Space Transporter** | 8,000 mB | Launch or descent | 1,000 mB | 2,000 mB |
| **Inertial Dampener** | 8,000 mB | Full cooldown | 1,000 mB / 900 ticks (45 s) | 2,000 mB / 1,800 ticks (90 s) |

The Dampener's existing tiers stay: air 0 mB / 12,000 ticks, water 4,000 mB / 3,600 ticks. Cooling fluid sits between water and nitrogen. All cooling-fluid amounts fit the tanks (largest: 24,000 mB in the 32,000 mB Warp tank).

Implementation notes:
- Warp Drive: scale `JUMP_MB`, `INTERSTELLAR_MB` and `COOL_MB` by the cost multiplier and `COOL_TICKS` by the time multiplier; the readiness checks (`status()`, `interstellarProblem`) must use the scaled jump cost.
- Space Transporter: scale `LAUNCH_MB`; refunds return whatever fluid was drained, so no change there.
- Dampener: add `COOLING_FLUID(1800, 2000)` to the `Coolant` enum and return it from `coolantOf` when the fluid is in `#c:cooling_fluid`.
- A tank holds one fluid at a time, so the two coolants cannot mix.

### 5.6 Coolant Text (Finalized)
Change player-facing "nitrogen" strings to "coolant" (or name both fluids) in `tools/generate.py`, EN + ES. Known keys: `warp_nitrogen`, `warp_needs_coolant`, `warp_needs_n2_interstellar`, `nitrogen`, `status.no_coolant`, `status.needs_nitrogen`, `transporter_summary`, plus `warp_summary`. Also update these machine descriptions, which the same test covers: `message.planetary_expansion.transporter_failed`, `block.planetary_expansion.inertial_dampener_coolant_port.desc` / `.desc2` / `.needs`, `block.planetary_expansion.warp_drive.needs3`, and `block.planetary_expansion.space_transporter.needs2` / `.needs3`. `status.needs_nitrogen` currently says "Needs 4000 mB"; make it generic ("Needs coolant") or show the cost for the fluid in the tank, since cooling fluid needs twice as much.

---

## 6. STA Radiation Protection Verification (Verified Bytecode)

Inspected directly from `net/multyfora/sta/radiation/ProtectiveGear.class` and its callers in `sta-0.7.0.jar` v`0.7.0` (the values are the same as in the previously inspected 0.7.1):

- **Tag 1:** `sta:protective_clothing` (`data/sta/tags/item/protective_clothing.json`, currently holds `sta:hazmat_hood`, `sta:hazmat_suit`, `sta:hazmat_trousers`, `sta:hazmat_boots`).
  - `ProtectiveGear.sealed(ItemStack)` checks `stack.is(PROTECTIVE_CLOTHING)`.
  - `ProtectiveGear.catches(ItemStack)` returns **`0.97`** (`SEALED_CATCH`) for tagged pieces vs **`0.50`** (`CLOTH_CATCH`) for ordinary armor and `0.0` for bare slots.
  - Per-slot body coverage: `HEAD = 0.12`, `CHEST = 0.42`, `LEGS = 0.32`, `FEET = 0.14` (sum = `1.00`).
  - `ProtectiveGear.sealedPieces(Player)` counts tagged armor pieces for `RadiationNetwork.status(...)`.
- **Tag 2:** `sta:respirators` (`data/sta/tags/item/respirators.json`, currently holds `sta:hazmat_hood`).
  - `ProtectiveGear.inhalation(ItemStack)` returns **`0.05`** (`RESPIRATOR_PASS`) when the helmet is tagged, blocking **95% of inhaled radioactive dust/fallout**.
- **Realistic Behavior Confirmed:** `ProtectiveGear` is called only by `RadiationProcessor.updateContamination(...)` and `RadiationNetwork.status(...)`. Neither STA's Hazmat Suit nor Hazard Armor blocks direct penetrating gamma/neutron radiation (which STA models realistically via distance and physical block `Shielding`).
- **Conclusion:** Adding all 4 Hazard Armor pieces to `#sta:protective_clothing` **and** `planetary_expansion:hazard_helmet` to `#sta:respirators` makes Planetary Expansion's Hazard Armor **100% functionally equivalent** to STA's Hazmat Suit, while preserving its Venus heat and acid rain immunity.

---

## 7. Dependencies & Deep Seas (`create_submarine`) Audit (Verified Facts)

- **Deep Seas (`create_submarine`) MUST remain required.** Unlike Create: Nuclear, Planetary Expansion directly imports Deep Seas classes in Java and applies Mixins to them:
  - `DeepSeasOxygenCompat.java` directly imports `com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker` and bridges Deep Seas' sealed ship compartments into Cosmonautics' vacuum breathing and Planetary Expansion's storm shelter system.
  - `DiverPressureMixin.java` and `DiverPressureAccessor.java` directly Mixin into `com.maxenonyme.createsubmarine.submarine.system.DiverPressure` to give Sea Diver Armor 600 m safe depth.
  - `tools/build_jar.sh` requires `create_submarine.jar` on the compile classpath.
  - `oxygen/FixedSources.java` also imports `com.maxenonyme.createsubmarine.CreateSubmarine` and `com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity`. All of these classes, and the `DiverPressure` methods targeted by the mixins, exist in Deep Seas 3.4.8.
  - Since Create and Prosper already includes Deep Seas 3.4.8, keeping `create_submarine` required has zero downside.

**Updated `neoforge.mods.toml` Dependency Summary:**
- Required: `neoforge [21.1.252,)`, `minecraft [1.21.1]`, `create [6.0,)`, `rocketnautics [0,)`, `sable [2.0.3,)`, `create_submarine [3.4,)`, `sta [0.7,)`, `tfmg [1.3,)`
- Transitive requirements already in the pack: Cosmonautics and Deep Seas require Create Aeronautics (`aeronautics`, bundled 1.3.3); Deep Seas also requires Simulated (`simulated`, bundled with Aeronautics). STA requires Ruminate (`ruminate`, 0.7.1) on the client. No separate dependency entries are needed for these.
- This fork adds no electrical machinery and keeps using Create rotation.
- Removed: `createnuclear [2.0,)`

---

## 8. Fork Maintenance Notes

1. **GPL-3.0-or-later Compliance:**
   - Planetary Expansion is licensed under **GPL-3.0-or-later** (`LICENSE` in repo root).
   - If the fork is ever shared or published (even to friends on a server), you must: retain the `LICENSE` file and upstream copyright notices (`Antme08`), clearly state your modifications and dates in modified files/README/CHANGELOG, and make the complete corresponding source code available under GPL-3.0-or-later. (Private personal single-player use has no distribution obligation, though keeping clean attribution is good practice.)
2. **Staying Synced with Upstream (`Antme08s/planetary_expansion`):**
   - The Create and Prosper repository keeps each custom mod in its own independently built directory under `mods/`, with its own license, version and changelog, and imports forks with `git subtree`. Specs live in `docs/specs/`. If this fork is added there, preserve its GPL-3.0-or-later license, don't copy code between mods with different licenses, and use a separate git worktree for each agent. Pin the initial import to commit `59588a1`.
   - Use this refreshed specification, not the older draft currently at `docs/specs/cosmonautics-expansion.md` in that repository.
   - Keep fork commits isolated on a dedicated branch (e.g., `sta-tfmg-fork`) branched from `origin/cosmonautics-26.12`.
   - Separate changes into clean, small commits: (1) `tools/generate.py` deps/ores/loot/tags/lang/lead sheet, (2) `LiquidNitrogen` fluid + `NitrogenPocketFeature`, (3) coolant-grade helper in the three ship machines, (4) regenerated `src/main/resources`. This makes `git rebase origin/cosmonautics-26.12` straightforward whenever upstream releases a fix or makes Create: Nuclear optional officially.
   - Always edit `tools/generate.py` and re-run `generate.py` + `validate.py` before `build_jar.sh`. The generator deletes and recreates its output directory, so removed files do not survive regeneration.
3. **Cosmonautics & Sable Compatibility:**
   - Upstream `1.0.5.3` (`cosmonautics-26.12`) supports Cosmonautics `26.12.310` and `26.12.332+` as well as Sable `2.0.3+`. Create and Prosper uses **Cosmonautics `26.12.310`** and **Sable `2.0.6`**; compile against those jars with `tools/build_jar.sh`.
   - Cosmonautics `26.12.310` includes **Dimensional Sable `1.0.5`** (`dev.egg` package). Use that built-in legacy path (`DimensionalSableCompat.LEGACY`). The separately installed Dimensional Sable `1.1.0` is not in the pack and should not be added.
   - Planetary Expansion itself is not yet in the current mod list. Install the fork on both the client and the server, and do not install the upstream Planetary Expansion jar alongside it.

4. **Create and Prosper Rules:**
   - **No changes to Overworld generation.** A 10,000-block radius of Cam's Elysia world is already pregenerated. The ore and nitrogen changes in this fork apply only to newly generated chunks on Venus, Ice World and Thalassa; do not add Overworld features or retrofit existing chunks.
   - Keep progression realistic and preserve Create's spatial and logistics limits: the nitrogen process uses rotation-powered air intakes, piped fluids and a heated distillation tower.
   - Do not add jetpacks or sophisticated storage systems. The existing suit flight stays (Section 11).
   - If any electrical integration is ever added, TFMG electricity is for low-voltage systems and Electro Energetics (`1.21.1-1.1.5`) is for the city grid.
   - Leave TFMG nitrate and sulfur yields unchanged, and leave the 10,000-block Hose Pulley infinite lava rule unchanged.

---

## 9. Finalized Decisions
Cam confirmed all four decisions:

1. **Nitrogen and cooling fluid:** register `planetary_expansion:liquid_nitrogen` (`#c:nitrogen`) and place it in the Ice World and Thalassa pockets. Make it in a TFMG distillation tower with 2 outputs: 1,000 mB `#c:air` → 250 mB liquid nitrogen + 60 mB `create_submarine:oxygen`. TFMG's neon recipe stays untouched. The Warp Drive, Space Transporter and Inertial Dampener accept both `#c:nitrogen` and `#c:cooling_fluid`; cooling fluid costs 2x the fluid and takes 2x the cooldown time. Strings say "coolant". (Sections 5.4–5.6)
2. **Venus ores:** `sta:uranium_deposit`, `tfmg:lead_ore`, `sta:fluorite_deposit` (replaces thorium), `sta:zirconium_deposit` (replaces nitrate).
3. **Mars chest (`mars_old_structure_1`):** `tfmg:raw_lead` (weight 8, 1–4), `sta:raw_uranium` (weight 3, 1–2), and `sta:raw_fluorite` (weight 3, 1–2).
4. **Lead sheet:** remove `planetary_expansion:lead_sheet` completely; only `tfmg:lead_sheet` remains, and the methane thruster mount uses `#c:plates/lead`. (Section 4.1)

---

## 10. Testing Checklist

### Build & Boot
- [ ] `python3 -I tools/generate.py <vanilla> src/main/resources` exits 0 with no errors.
- [ ] `python3 -I tools/validate.py src/main/resources <vanilla> <cosmonautics_extracted>` passes cleanly.
- [ ] `bash tools/build_jar.sh ...` compiles with JDK 21 and outputs `build/planetary_expansion-1.0.5.3-sta.1.jar`.
- [ ] Create and Prosper boots cleanly on NeoForge 1.21.1 (`21.1.252+`) with **Create 6.0.10 + STA 0.7.0 + TFMG 1.3.3a-community + Deep Seas 3.4.8 + Cosmonautics 26.12.310 + Sable 2.0.6 + Aeronautics 1.3.3 + fork jar** and **without Create: Nuclear**.
- [ ] Zero datapack / worldgen / loot-table / recipe load errors in `logs/latest.log`.

### Worldgen & Loot
- [ ] Visit Venus (fresh chunk): verify `sta:uranium_ore`, `tfmg:lead_ore`, `sta:fluorite_ore` and `sta:zirconium_ore` generate underground in Venus stone without console errors.
- [ ] Confirm the fork adds no Overworld generation, including in the pregenerated 10,000-block radius of Elysia.
- [ ] Visit Mars: locate `mars_old_structure_1` chest (or run `/loot give @s loot planetary_expansion:chests/mars_old_structure_1`) and verify `tfmg:raw_lead`, `sta:raw_uranium`, and `sta:raw_fluorite` drop cleanly.
- [ ] Visit Ice World & Thalassa: verify underground `planetary_expansion:liquid_nitrogen` pockets generate with blue ice borders and can be bucketed/pumped into Create Fluid Tanks.

### Recipes & Lead
- [ ] Press `tfmg:lead_ingot` under a Create Mechanical Press: verify it deterministically outputs `tfmg:lead_sheet` (no collision).
- [ ] Craft `planetary_expansion:methane_thruster_mount` using `tfmg:lead_sheet` via JEI/crafting table.
- [ ] Verify `planetary_expansion:lead_sheet` no longer exists (`/give @s planetary_expansion:lead_sheet` fails) and JEI lists only one lead sheet.

### Nitrogen & Ship Machines
- [ ] Load the world and confirm `planetary_expansion:recipe/distillation/liquid_nitrogen.json` loads without errors.
- [ ] Run both air recipes side by side: a centrifuge vat with only 1,000 mB air still makes 1 mB `tfmg:neon`, and a heated distillation tower with 2 outputs and a tank 4 blocks tall turns 1,000 mB air into 250 mB `planetary_expansion:liquid_nitrogen` (tagged `#c:nitrogen`) + 60 mB `create_submarine:oxygen`.
- [ ] **Warp Drive** on nitrogen: tank fills to 32,000 mB, planetary jump uses 4,000 mB, interstellar jump 12,000 mB, cooldown 8,000 mB over 60 s.
- [ ] **Warp Drive** on cooling fluid: planetary jump uses 8,000 mB, interstellar jump 24,000 mB, cooldown 16,000 mB over 120 s.
- [ ] **Space Transporter**: launch uses 1,000 mB nitrogen or 2,000 mB cooling fluid.
- [ ] **Inertial Dampener**: nitrogen 45 s / 1,000 mB, cooling fluid 90 s / 2,000 mB, water 3 min / 4,000 mB.
- [ ] Tooltips and status messages say "coolant" (EN and ES), with no leftover "nitrogen" wording where cooling fluid also applies.

### STA Radiation & Hazard Armor
- [ ] Inspect Hazard Armor tooltips and Venus Navigation Console resource text: verify no "Create Nuclear" text remains.
- [ ] Equip full **Hazard Armor** in an STA fallout/contamination test zone (with STA Dosimeter `sta:dosimeter` / Blood Test Kit `sta:diagnostic_kit`): verify `#sta:protective_clothing` (4/4 sealed pieces) catches 97% of surface contamination and `#sta:respirators` (helmet) cuts inhalation dose by 95%, matching STA's Hazmat Suit.
- [ ] Verify Hazard Armor still grants full Venus heat and acid rain immunity.

---

## 11. Resolved Questions

1. **Suit flight:** Cam decided on 2026-12-28 to leave the suits as they are. Cosmonautics already has jetpacks, and their recipes will be adjusted elsewhere, not in this fork.
2. **Neon overlap:** liquid nitrogen moved from the vat to a distillation tower (Section 5.4).
