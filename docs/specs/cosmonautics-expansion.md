# Technical Specification: Cosmonautics: Planetary Expansion — STA + TFMG Fork

**Target Upstream:** `Antme08s/planetary_expansion`, branch `origin/cosmonautics-26.12`, commit `59588a1` (version `1.0.5.3`, dated 2026-12-14)  
**Target Platform:** Minecraft `1.21.1`, NeoForge `[21.1.1,)`  
**Target Mod Stack:**
- **Create: Split the Atom (STA)** — inspected `sta.jar` v`0.7.1`
- **Create: The Factory Must Grow (TFMG)** — inspected `tfmg-1.2.0.jar` v`1.2.0` (NeoForge 1.21.1)
- **Create: Nuclear** — inspected `cn.jar` v`2.0.2` (being removed as a dependency)
- **Create: Deep Seas** (`create_submarine`) — remains required (see Section 7)

> **Epistemic Convention:** Throughout this document, **Verified Facts** are directly confirmed from source files, data JSONs, or JVM bytecode in the inspected jars/repo. **Recommendations** and **Open Decisions** are design proposals for Cam to approve before implementation.

---

## 1. Upstream Branch & Build System Audit

### 1.1 Branch Comparison (Verified Facts)
| Branch / Ref | Commit | Version | Notes |
|---|---|---|---|
| `origin/main` / `origin/1.0.5` | `b5931e6` / `eb1a2b2` | `1.0.5` | Base 1.0.5 release. |
| `origin/1.0.5.2` | `34dff8f` | `1.0.5.2` | Adds Dimensional Sable 1.1.0 support, frozen ship fixes, Cosmonautics 26.12.310/26.12.332 compatibility. |
| `origin/cosmonautics-26.12` (**Target**) | `59588a1` | `1.0.5.3` | Newest branch. Adds 27 files (+1,769 / -20 lines over `1.0.5.2`) for ship creature/player transfer, swim fixes, and diagnostics. Identical Create: Nuclear references to `1.0.5.2`. |

*Unverified:* Published CurseForge binary jars for `1.0.5.1` and `1.0.5.2` were not downloaded separately; all analysis is verified against the upstream Git repository branches above.

### 1.2 Build System (Verified Fact — Critical for Forking)
Planetary Expansion does **not** use Gradle. It uses a Python resource generator + shell `javac`/`zip` pipeline:
1. `python3 -I tools/generate.py <vanilla_folder> src/main/resources` — **regenerates all of `src/main/resources`** (including `META-INF/neoforge.mods.toml`, all `data/` JSONs, all `assets/planetary_expansion/lang/*.json`, and `planetary_expansion.mixins.json`).
2. `python3 -I tools/validate.py src/main/resources <vanilla_folder> <cosmonautics_jar_extracted>` — validates generated resources. (Verified: `validate.py` contains zero hardcoded `createnuclear` checks.)
3. `bash tools/build_jar.sh <libraries> <cosmonautics.jar> <create_submarine.jar> <sable.jar> <sable-companion.jar> <create.jar> <create_nested_jars_dir>` — compiles Java 21 sources and packages `build/planetary_expansion-<version>.jar`.

**Fork Rule:** Every resource, data, lang, tag, and `neoforge.mods.toml` edit **must be made in `tools/generate.py`** (and then regenerated into `src/main/resources`), never hand-edited in `src/main/resources` alone.

---

## 2. Complete Inventory of Create: Nuclear References (Direct & Indirect)

Verified across all Java files, Mixins (0 references), configs (0 references), advancements (0 references), recipes, loot tables, worldgen, tags, language files, and `neoforge.mods.toml`.

| # | Original Reference | File(s) & Generator Location | Gameplay Purpose & Failure Mode Without CN | Proposed Replacement | Reason |
|---|---|---|---|---|---|
| 1 | `modId="createnuclear"` (`type="required"`, `[2.0,)`) | `META-INF/neoforge.mods.toml:63` (`tools/generate.py:5638`) | Hard NeoForge mod dependency. **Blocks game launch** if Create: Nuclear is absent. | Remove required entry (or set `type="optional"`); add `sta` and `tfmg` as `type="required"`, `ordering="AFTER"`. | Eliminates hard CN requirement and guarantees STA & TFMG load before PE data/worldgen. |
| 2 | `createnuclear:generic.irradiated_resistance` | `HazardArmor.java:47` | Adds +0.25 CN radiation resistance per Hazard Armor piece. **Safe no-op** if missing (`BuiltInRegistries.ATTRIBUTE.getHolder` returns empty `Optional`). | Keep soft optional lookup (harmless) **or** remove if strictly STA-only; add STA tags (#3 below). | Already crash-safe; keeping it preserves optional CN compat at zero cost. |
| 3 | `data/createnuclear/tags/item/anti_radiation_armor.json` | `src/main/resources/data/createnuclear/tags/item/anti_radiation_armor.json` (`tools/generate.py:1403`) | Marks all 4 Hazard Armor pieces as CN anti-radiation armor (for CN advancements). **Harmless unused tag** if CN is absent. | Remove CN tag (or keep harmlessly) and **add** `data/sta/tags/item/protective_clothing.json` (all 4 pieces) + `data/sta/tags/item/respirators.json` (`hazard_helmet`). | Verified in STA `ProtectiveGear.class` bytecode to grant full STA hazmat suit functionality (Section 6). |
| 4 | `createnuclear:uranium_ore` (configured feature) | `data/.../worldgen/placed_feature/venus/cn_uranium.json` + `neoforge/biome_modifier/venus_createnuclear_ores.json` (`tools/generate.py:1263,1269`) | Venus underground uranium ore (count 20, Y -63..40, trapezoid). **Fails datapack/worldgen loading** if referenced feature does not exist in registry. | Replace feature ref with `sta:uranium_deposit` (rename placed feature to `venus/sta_uranium`, modifier to `venus_nuclear_ores`). | Verified `sta:uranium_deposit` targets `stone_ore_replaceables` / `deepslate_ore_replaceables`, and Venus `default_block` is `minecraft:stone`. |
| 5 | `createnuclear:lead_ore` (configured feature) | `data/.../worldgen/placed_feature/venus/cn_lead.json` (`tools/generate.py:1265`) | Venus underground lead ore (count 32, Y -30..70, trapezoid). **Fails datapack/worldgen loading** if missing. | Replace feature ref with `tfmg:lead_ore` (rename to `venus/tfmg_lead`). | Verified `tfmg:lead_ore` exists in TFMG 1.2.0 and targets `stone_ore_replaceables` / `deepslate_ore_replaceables`. |
| 6 | `createnuclear:thorium_ore` (configured feature) | `data/.../worldgen/placed_feature/venus/cn_thorium.json` (`tools/generate.py:1264`) | Venus underground thorium ore (count 24, Y -40..70, trapezoid). **Fails datapack/worldgen loading** if missing. | Replace with `sta:fluorite_deposit` (or `sta:zirconium_deposit`; see Open Decision #2). | STA has no thorium; fluorite (needed for UF6 enrichment) and zirconium (needed for fuel rods) are STA's other reactor ores. |
| 7 | `createnuclear:nitrate_ore` (configured feature) | `data/.../worldgen/placed_feature/venus/cn_nitrate.json` (`tools/generate.py:1266`) | Venus underground nitrate ore (count 20, Y -63..70, trapezoid). **Fails datapack/worldgen loading** if missing. | Replace with `sta:zirconium_deposit` (or remove; see Open Decision #2). | TFMG already obtains `tfmg:nitrate_dust` via crushing dirt; adding zirconium gives Venus the full STA reactor ore trio (uranium + fluorite + zirconium). |
| 8 | `createnuclear:raw_lead`, `createnuclear:raw_uranium`, `createnuclear:raw_thorium` | `data/.../loot_table/chests/mars_old_structure_1.json:88,103,118` (`tools/generate.py:2687-2688`) | Mars ruin chest loot (weights 8, 3, 3). **Fails loot table parsing / drops empty** if items are unregistered. | `tfmg:raw_lead` (w:8, 1–4), `sta:raw_uranium` (w:3, 1–2), and `sta:raw_zirconium` or `sta:raw_fluorite` (w:3, 1–2). | Direct 1:1 equivalents for lead & uranium; STA reactor material for the third slot. |
| 9 | `createnuclear:nitrogen` (block) | `NitrogenPocketFeature.java:28` (used by Ice World & Thalassa `nitrogen_pocket` features; `tools/generate.py:637,1041`) | Spawns underground liquid nitrogen pockets surrounded by blue ice on **Ice World** and **Thalassa**. **Silently skips** if missing (`BuiltInRegistries.BLOCK.get` returns `Blocks.AIR`), leaving planets with no nitrogen pockets. | **Recommended (Option A):** Point to fork-native `planetary_expansion:liquid_nitrogen` block (see Section 5). | Preserves Ice World & Thalassa exploration gameplay and cryogenic lore without requiring CN. |
| 10 | `#c:nitrogen` (fluid tag — **indirect**) | `WarpDriveBlockEntity.java:68`, `SpaceTransporterBlockEntity.java:49`, `DampenerCoreBlockEntity.java:50` | **Warp Drive** (4,000 mB jump / 12,000 mB interstellar / 8,000 mB cooldown), **Space Transporter** (1,000 mB launch), **Inertial Dampener** (optional 45s coolant vs 3min water). **Soft-locks Warp Drive & Space Transporter** if no mod populates `#c:nitrogen`! | **Recommended (Option A):** Populate `data/c/tags/fluid/nitrogen.json` with fork-native `planetary_expansion:liquid_nitrogen` + flowing, craftable via Create/TFMG recipe (Section 5). | Keeps all 3 ship machines working cleanly via standard `#c:nitrogen` tag. |
| 11 | `#c:ingots/lead` & `planetary_expansion:lead_sheet` (**indirect**) | `recipe/pressing/lead_sheet.json`, `recipe/methane_thruster_mount.json`, `data/c/tags/item/plates/lead.json`, `HazardArmor.java:60` (`tools/generate.py:1834-1840,4908`) | Pressing `#c:ingots/lead` yields `planetary_expansion:lead_sheet`, used in `methane_thruster_mount`. **Recipe collision with TFMG**, which also presses `#c:ingots/lead` into `tfmg:lead_sheet`! | Change `methane_thruster_mount.json` key `L` from `{"item": "planetary_expansion:lead_sheet"}` to `{"tag": "c:plates/lead"}`; remove PE's duplicate pressing recipe (keep item registered for world-save safety or remove if starting fresh). | Eliminates Create pressing collision; TFMG's `tfmg:lead_sheet` is already in `#c:plates/lead` (Section 4). |
| 12 | Lang / Tooltip strings mentioning Create Nuclear | `assets/planetary_expansion/lang/en_us.json` (+ 7 `es_*.json` files; `tools/generate.py`) | `nav.planetary_expansion.body.venus.resources` ("...Create Nuclear...") and `tooltip.planetary_expansion.hazard.piece` / `.set` ("+25% radiation resistance (Create Nuclear)"). **No crash**, but inaccurate UI text. | Update English & Spanish strings in `tools/generate.py` to reference Venus's new STA/TFMG ores and STA's realistic contamination/respirator protection. | Accurate player-facing documentation in Navigation Console and item tooltips. |

---

## 3. Detailed Implementation Changes

### 3.1 `tools/generate.py` (Resource Generator)
1. **Dependencies (`generate.py:5637-5642`):**
   - Change `createnuclear` block: either remove entirely or set `type="optional"`.
   - Add `sta` (`type="required"`, `versionRange="[0.7,)"`, `ordering="AFTER"`, `side="BOTH"`).
   - Add `tfmg` (`type="required"`, `versionRange="[1.2,)"`, `ordering="AFTER"`, `side="BOTH"`).
   - Keep `create_submarine` (`type="required"`, `versionRange="[3.4,)"`) unchanged.
2. **Venus Ores (`generate.py:1260-1274`):**
   - Replace `cn` list with STA + TFMG features:
     - `ore("sta_uranium", "sta:uranium_deposit", 12, -63, 40, "minecraft:trapezoid")` *(Note: `sta:uranium_deposit` has size 8–20 vs CN's size 7, so lowering count from 20 to ~10–12 keeps total ore volume balanced while still making Venus rich in uranium!)*
     - `ore("tfmg_lead", "tfmg:lead_ore", 20, -30, 70, "minecraft:trapezoid")` *(TFMG `lead_ore` has size 12 vs CN's default; 20–24 veins/chunk keeps Venus abundant without flooding caves.)*
     - `ore("sta_fluorite", "sta:fluorite_deposit", 14, -40, 70, "minecraft:trapezoid")` *(Recommended replacement for thorium.)*
     - `ore("sta_zirconium", "sta:zirconium_deposit", 14, -63, 70, "minecraft:trapezoid")` *(Recommended replacement for nitrate.)*
   - Rename biome modifier from `venus_createnuclear_ores` to `venus_sta_tfmg_ores`.
3. **Hazard Armor Tags (`generate.py:1402-1406`):**
   - Add `write("data/sta/tags/item/protective_clothing.json", {"replace": False, "values": [rl(f"hazard_{p}") for p in PIECES]})`.
   - Add `write("data/sta/tags/item/respirators.json", {"replace": False, "values": [rl("hazard_helmet")]})`.
   - Optionally remove `data/createnuclear/tags/item/anti_radiation_armor.json` (or keep it harmlessly for optional CN compat).
4. **Lead Sheet & Methane Thruster Mount (`generate.py:1832-1840, 4905-4911`):**
   - In `recipe/methane_thruster_mount`, change `"L": {"item": rl("lead_sheet")}` to `"L": {"tag": "c:plates/lead"}`.
   - Remove `data("recipe/pressing/lead_sheet", ...)` so Create's Mechanical Press deterministically outputs `tfmg:lead_sheet` from `#c:ingots/lead`.
   - Keep `HazardArmor.LEAD_SHEET` registered (or remove if strictly fresh worlds) and keep `data/c/tags/item/plates/lead.json` pointing to `planetary_expansion:lead_sheet` only if the item stays registered.
5. **Mars Chest Loot (`generate.py:2683-2688`):**
   - Replace `createnuclear:raw_lead` → `tfmg:raw_lead` (weight 8, 1–4).
   - Replace `createnuclear:raw_uranium` → `sta:raw_uranium` (weight 3, 1–2).
   - Replace `createnuclear:raw_thorium` → `sta:raw_zirconium` or `sta:raw_fluorite` (weight 3, 1–2).
6. **Language Strings (`generate.py`):**
   - Update `nav.planetary_expansion.body.venus.resources` (EN & ES) to list `Uranium, fluorite, zirconium (STA), lead (TFMG), iron, copper, gold` (matching final Venus ore choice).
   - Update `tooltip.planetary_expansion.hazard.piece` (EN & ES) to: `Each piece: -25% Venus heat and acid rain, sealed contamination protection (STA); helmet acts as respirator.`
   - Update `tooltip.planetary_expansion.hazard.set` (EN & ES) to: `Full set: immune to Venus heat and acid rain; full STA hazmat contamination & fallout filtration (does not block direct gamma/neutron rays).`
7. **Mod Version (`generate.py` `MOD_VERSION`):**
   - Set e.g. `1.0.5.3-sta.1` to clearly distinguish fork builds from upstream jars.

### 3.2 Java Changes
- **If Option A (Fork-Native Liquid Nitrogen) is chosen (Recommended):**
  - Add a `LiquidNitrogen.java` registry class (mirroring `TitanBlocks.java`'s existing `METHANE_TYPE` / `METHANE` / `METHANE_FLOWING` / `METHANE_BLOCK` / `METHANE_BUCKET` pattern) + client fluid renderer registration (mirroring `TitanClient.java`).
  - Register it in `PlanetaryExpansion.java`.
  - Update `NitrogenPocketFeature.java:28` from `ResourceLocation.fromNamespaceAndPath("createnuclear", "nitrogen")` to `ResourceLocation.fromNamespaceAndPath(PlanetaryExpansion.MODID, "liquid_nitrogen")` (or fall back to `createnuclear:nitrogen` if present).
  - Add `data/c/tags/fluid/nitrogen.json` containing `planetary_expansion:liquid_nitrogen` and `planetary_expansion:flowing_liquid_nitrogen`.
  - Add Create/TFMG production recipe(s) in `tools/generate.py` (see Section 5.4).
  - `WarpDriveBlockEntity`, `SpaceTransporterBlockEntity`, and `DampenerCoreBlockEntity` require **zero Java changes** because they already check `#c:nitrogen`!
- **If Option B (Re-target to `#c:cooling_fluid`) is chosen instead:**
  - Change `NITROGEN` `TagKey<Fluid>` in `WarpDriveBlockEntity.java:68`, `SpaceTransporterBlockEntity.java:49`, and `DampenerCoreBlockEntity.java:50` to `c:cooling_fluid` (or a custom `planetary_expansion:warp_coolant` tag containing both `#c:nitrogen` and `#c:cooling_fluid`).
  - Update all nitrogen tooltips/messages in `tools/generate.py` to say "Cooling fluid" / "Coolant".
  - Disable `NitrogenPocketFeature` on Ice World & Thalassa (or replace with another worldgen feature).

---

## 4. TFMG Lead Verification & Recipe Collision Analysis (Verified Facts)

Inspected directly from `tfmg-1.2.0.jar`:
- **Ingot:** `tfmg:lead_ingot` — **confirmed in `data/c/tags/item/ingots/lead.json`** (`#c:ingots/lead`).
- **Sheet/Plate:** `tfmg:lead_sheet` — **confirmed in `data/c/tags/item/plates/lead.json`** (`#c:plates/lead`).
- **Raw Ore:** `tfmg:raw_lead` (in `#c:raw_materials/lead`).
- **Ore Blocks & Worldgen:** `tfmg:lead_ore`, `tfmg:deepslate_lead_ore`, configured feature `tfmg:lead_ore` (`type: minecraft:ore`, `size: 12`, targets `minecraft:stone_ore_replaceables` and `minecraft:deepslate_ore_replaceables`).
- **Pressing Recipe Collision Found:**
  - TFMG defines `data/tfmg/recipe/pressing/lead_ingot.json`: `create:pressing` `#c:ingots/lead` → `tfmg:lead_sheet`.
  - Planetary Expansion defines `data/planetary_expansion/recipe/pressing/lead_sheet.json`: `create:pressing` `#c:ingots/lead` → `planetary_expansion:lead_sheet`.
  - Both recipes have **identical inputs** (`#c:ingots/lead`), causing a non-deterministic Create Mechanical Press conflict. Meanwhile, `planetary_expansion:recipe/methane_thruster_mount.json` currently hardcodes `"item": "planetary_expansion:lead_sheet"`.
  - **Fix:** Change `methane_thruster_mount.json` to accept `"tag": "c:plates/lead"` and remove Planetary Expansion's pressing recipe. TFMG's `tfmg:lead_sheet` will then work seamlessly for the Methane Thruster Mount and all TFMG recipes.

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
- **Split the Atom 0.7.1:** Contains **no nitrogen or cryogenic coolant**. Its only fluids are `sta:steam`, `sta:mineral_brine`, and `sta:uranium_solution`.
- **TFMG 1.2.0:** Contains **no liquid nitrogen** and **no `#c:nitrogen` tag**. Its relevant fluids/materials are:
  - `tfmg:cooling_fluid` (tagged `#c:cooling_fluid`): crafted via `create:mixing` from **250 mB `minecraft:water` + 1,000 mB `tfmg:ethylene` → 250 mB `tfmg:cooling_fluid`** (ethylene comes from TFMG's petrochemical distillation/cracking chain).
  - `tfmg:air` (tagged `#c:air` and `#tfmg:gas`): pressurized/industrial air.
  - `tfmg:nitrate_dust` (tagged `#c:dusts/saltpeter`): obtained by crushing dirt (`data/create/recipe/crushing/dirt.json`).
- **Cosmonautics (`rocketnautics`):** Uses `rocketnautics:rocket_fuel`; no nitrogen fluid referenced in Planetary Expansion.

### 5.4 Replacement Options & Recommendation
| Option | Description | Pros | Cons |
|---|---|---|---|
| **Option A (Recommended): Fork-Native `planetary_expansion:liquid_nitrogen`** | Register `planetary_expansion:liquid_nitrogen` (following `TitanBlocks.java`'s existing `methane` pattern), tag it in `#c:nitrogen`, point `NitrogenPocketFeature` to it, and add a realistic Create/TFMG cryogenic recipe (e.g., `create:mixing` `1,000 mB tfmg:air` + `2× minecraft:blue_ice` → `250 mB planetary_expansion:liquid_nitrogen`, or `tfmg:nitrate_dust` + `minecraft:packed_ice` → `100 mB`). | Zero changes to Warp Drive, Space Transporter, or Dampener logic; keeps Ice World & Thalassa nitrogen pockets; keeps all tooltips/lore coherent; 100% compatible with any other mod that adds `#c:nitrogen`; fits Cam's realistic automation aesthetic (air liquefaction on Earth/Overworld, or mining cryo-pockets on Ice World/Thalassa!). | Adds ~80 lines of standard NeoForge fluid registration Java + 1 fluid texture & bucket icon. |
| **Option B: Re-target to `tfmg:cooling_fluid` (`#c:cooling_fluid`)** | Change the 3 ship machines to accept `#c:cooling_fluid` instead of `#c:nitrogen`, update tooltips to "Cooling Fluid", and disable `NitrogenPocketFeature`. | Zero new fluids/blocks/items; ties Warp Drive & Transporter directly into TFMG's oil-refining → ethylene → cooling fluid logistics chain. | Loses Ice World & Thalassa underground cryo-pockets; ethylene glycol antifreeze makes less sci-fi sense as a warp superconductor coolant than liquid nitrogen. |
| **Option C: Hybrid Coolant Tag** | Implement Option A's `planetary_expansion:liquid_nitrogen` AND change the 3 ship machines to check a custom tag `#planetary_expansion:warp_coolant` containing `#c:nitrogen` (and optionally `#c:cooling_fluid`). | Maximum flexibility: players can automate either TFMG cooling fluid or cryogenic liquid nitrogen (or pump it on Ice World/Thalassa). | Slightly blurs the distinct roles of TFMG engine coolant vs. cryogenic warp coolant. |

**Recommendation:** **Option A** (with `tfmg:air` + `minecraft:blue_ice` or `packed_ice` cryo-condensation via Create Mixing / TFMG Vat, plus natural pockets on Ice World & Thalassa). It gives Cam a rewarding, realistic Create + TFMG air-liquefaction factory on the Overworld *and* a reason to build pumping outposts on Ice World and Thalassa.

---

## 6. STA Radiation Protection Verification (Verified Bytecode)

Inspected directly from `net/multyfora/sta/radiation/ProtectiveGear.class` and its callers in `sta.jar` v`0.7.1`:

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
  - Since Cam already includes Deep Seas in his modpack, keeping `create_submarine` required has zero downside.

**Updated `neoforge.mods.toml` Dependency Summary:**
- Required: `neoforge [21.1.1,)`, `minecraft [1.21.1]`, `create [6.0,)`, `rocketnautics [0,)`, `sable [2.0.3,)`, `create_submarine [3.4,)`, `sta [0.7,)`, `tfmg [1.2,)`
- Optional (or removed): `createnuclear [2.0,)`

---

## 8. Fork Maintenance Notes

1. **GPL-3.0-or-later Compliance:**
   - Planetary Expansion is licensed under **GPL-3.0-or-later** (`LICENSE` in repo root).
   - If the fork is ever shared or published (even to friends on a server), you must: retain the `LICENSE` file and upstream copyright notices (`Antme08`), clearly state your modifications and dates in modified files/README/CHANGELOG, and make the complete corresponding source code available under GPL-3.0-or-later. (Private personal single-player use has no distribution obligation, though keeping clean attribution is good practice.)
2. **Staying Synced with Upstream (`Antme08s/planetary_expansion`):**
   - Keep fork commits isolated on a dedicated branch (e.g., `sta-tfmg-fork`) branched from `origin/cosmonautics-26.12`.
   - Separate changes into clean, small commits: (1) `tools/generate.py` deps/ores/loot/tags/lang, (2) `LiquidNitrogen` fluid + `NitrogenPocketFeature`, (3) regenerated `src/main/resources`. This makes `git rebase origin/cosmonautics-26.12` straightforward whenever upstream releases a fix or makes Create: Nuclear optional officially.
   - Always edit `tools/generate.py` and re-run `generate.py` + `validate.py` before `build_jar.sh`.
3. **Cosmonautics & Sable Compatibility:**
   - Upstream `1.0.5.3` (`cosmonautics-26.12`) supports Cosmonautics `26.12.310` and `26.12.332+` as well as Dimensional Sable `1.1.0` (installed separately) and Sable `2.0.3+`. Verify Cam's installed Cosmonautics/Sable versions match those jars when compiling with `tools/build_jar.sh`.

---

## 9. Open Decisions for Cam

1. **Nitrogen Approach (Section 5.4):**
   - **Option A (Recommended):** Fork-native `planetary_expansion:liquid_nitrogen` (tagged `#c:nitrogen`), generated in Ice World & Thalassa pockets + craftable via Create/TFMG cryogenic recipe.
   - **Option B:** Re-target Warp Drive, Space Transporter, and Inertial Dampener to `tfmg:cooling_fluid` (`#c:cooling_fluid`) and drop underground nitrogen pockets.
   - **Option C:** Both (hybrid tag accepting `#c:nitrogen` and `#c:cooling_fluid`).
   - *If Option A/C:* Preferred Overworld crafting recipe? (Proposal: `create:mixing` `1,000 mB tfmg:air` + `2× minecraft:blue_ice` → `250 mB planetary_expansion:liquid_nitrogen`, or `tfmg:nitrate_dust` + `minecraft:packed_ice` → `100 mB`.)
2. **Venus Replacement for Thorium & Nitrate Ores (Section 3.1):**
   - Proposal: Replace `cn_thorium` with `sta:fluorite_deposit` and `cn_nitrate` with `sta:zirconium_deposit` (giving Venus STA's full reactor trio: uranium, fluorite, zirconium + TFMG lead). Alternative: only uranium + lead on Venus, keeping fluorite & zirconium Overworld-exclusive.
3. **Mars Chest Loot 3rd Slot (Section 3.1):**
   - Replace `createnuclear:raw_thorium` with `sta:raw_zirconium`, `sta:raw_fluorite`, or remove the 3rd entry?
4. **`planetary_expansion:lead_sheet` Item:**
   - Remove the item entirely (cleanest for a fresh/unvisited space save) or keep it registered without a pressing recipe (prevents missing-item warnings if any existing save already holds it)?

---

## 10. Testing Checklist

### Build & Boot
- [ ] `python3 -I tools/generate.py <vanilla> src/main/resources` exits 0 with no errors.
- [ ] `python3 -I tools/validate.py src/main/resources <vanilla> <cosmonautics_extracted>` passes cleanly.
- [ ] `bash tools/build_jar.sh ...` compiles with JDK 21 and outputs `build/planetary_expansion-1.0.5.3-sta.1.jar`.
- [ ] Modpack boots cleanly on NeoForge 1.21.1 with **STA + TFMG + Deep Seas + Cosmonautics + fork jar** and **without Create: Nuclear**.
- [ ] Zero datapack / worldgen / loot-table / recipe load errors in `logs/latest.log`.

### Worldgen & Loot
- [ ] Visit Venus (fresh chunk): verify `sta:uranium_ore`, `tfmg:lead_ore`, and chosen 3rd/4th ores generate underground in Venus stone without console errors.
- [ ] Visit Mars: locate `mars_old_structure_1` chest (or run `/loot give @s loot planetary_expansion:chests/mars_old_structure_1`) and verify `tfmg:raw_lead`, `sta:raw_uranium`, and chosen 3rd item drop cleanly.
- [ ] Visit Ice World & Thalassa (if Option A/C): verify underground `liquid_nitrogen` pockets generate with blue ice borders and can be bucketed/pumped into Create Fluid Tanks.

### Recipes & Lead
- [ ] Press `tfmg:lead_ingot` under a Create Mechanical Press: verify it deterministically outputs `tfmg:lead_sheet` (no collision).
- [ ] Craft `planetary_expansion:methane_thruster_mount` using `tfmg:lead_sheet` via JEI/crafting table.

### Nitrogen & Ship Machines
- [ ] Produce liquid nitrogen via the chosen Create/TFMG recipe (if Option A/C) and verify the fluid is tagged `#c:nitrogen`.
- [ ] Pipe fluid into **Warp Drive** (verify tank fills to 32,000 mB, planetary jump consumes 4,000 mB, cooldown consumes 8,000 mB), **Space Transporter** (8,000 mB tank, launch consumes 1,000 mB), and **Inertial Dampener** (8,000 mB tank, 45 s nitrogen cooldown vs 3 min water cooldown).

### STA Radiation & Hazard Armor
- [ ] Inspect Hazard Armor tooltips and Venus Navigation Console resource text: verify no "Create Nuclear" text remains.
- [ ] Equip full **Hazard Armor** in an STA fallout/contamination test zone (with STA Dosimeter/Diagnostic Kit): verify `#sta:protective_clothing` (4/4 sealed pieces) catches 97% of surface contamination and `#sta:respirators` (helmet) cuts inhalation dose by 95%, matching STA's Hazmat Suit.
- [ ] Verify Hazard Armor still grants full Venus heat and acid rain immunity.
