# Technical Specification: Create: Minting (Fork of Minting - Custom Coins)

**Upstream Base:** `Minting - Custom Coins` v`1.0.0` by `brooke-ec` (MIT License, Modrinth `byCUqseH`, inspected in `/workspace/minting-eval/`)  
**Target Platform:** Minecraft `1.21.1`, NeoForge `[21.1.268,)`  
**Target Mod Stack:**
- **Create** `6.0.10` (required: Deployers, Mechanical Presses and a Spout on a belt or Depot)
- **Create: The Factory Must Grow (TFMG)** `1.3.3a-community` (provides `tfmg:steel_ingot` / `#c:ingots/steel` and `tfmg:heavy_plate` / `#c:plates/steel`)
- **Create Deco** `2.1.3` (its decorative nugget-pressed coins are left alone; Create: Minting no longer uses nuggets. See §5.1.)
- **CC: Tweaked** `1.120.2` + optional **CC SmartCard** (future digital banking layer)

**Later update:** Banknotes are specified separately in `create-minting-cash.md`.

> **Status:** Implemented in `mods/create-minting` 1.3.1. The finishing steps (§2.2, Step 2) were added in 1.3.0 at Cam's request. Decisions and findings from the build:
> - `minting:minter` holds the engraver's account ID and name, decided by Cam. Only the ID counts when comparing items, so a renamed player keeps their currency and nobody can take it over with their old name.
> - JEI display recipes must *not* use the `_manual_only` suffix, because Create's JEI category hides those IDs. They never match anything instead.
> - The §4.1 dupe could not be reproduced: upstream's logic conserves items for every click type tested. It was rewritten more simply anyway.
> - After the server config is edited in a running world, minting uses the new count at once, but JEI shows the old one until `/reload` or a restart.
> - Tested in game with TFMG `1.3.3a-community`, Create Deco `2.1.3`, CC: Tweaked `1.120.2` and JEI `19.57.0.449`.

---

## 1. Design Goals

1. **100% survival, zero admin spawning:** Any player can craft an Engraving Table, carve a custom 10×10 emblem onto a hardened steel **Striking Die**, and mint their own currency. Legitimacy comes from the engraved signature and the economy backing it.
2. **Create-native physical Mint:** Replace the GUI-only Coining Press with a 4-step Create line. A steel **Blanking Punch** cuts several unfinished **Planchets** from one metal sheet, each is washed and pressed, then the signed Die strikes it into a coin. The Planchet is the only intermediate item.
3. **Physical security boundary:** The player's signature (`minting:minter`) is locked onto the **Striking Die** at engraving time. Keeping the Die inside a Deployer means **the Mint building itself is the asset to protect**—stolen dies can produce counterfeits until the design is retired.
4. **Clean Elysia denomination ladder:** Support **Copper, Iron, Gold, Brass**, and **Steel** coins out of the box (no netherite tier; netherite stays a store of value like diamonds), with datapack extensibility. Values are set by the economy, not by hard-coded conversion rates.
5. **Fix upstream v1.0.0 bugs:** Patch the partial-pickup dupe/void bug and the dedicated-server `CoinItem.getName()` crash.

---

## 2. Core Mechanics

### 2.1 Engraving Table & Signed Striking Die
- **Block:** `minting:engraving_table` (existing recipe: leather, copper ingots, planks — or tunable via datapack).
- **Die Ingredient Tag (`#minting:die_ingredients`):** Defaults to `{"tag": "c:ingots/steel"}` (`tfmg:steel_ingot` in Elysia, matching real-world hardened tool steel; remains data-driven via tag).
- **Signing on Engraving (`EngravingMenu` / `ServerboundEngravePacket`):**
  - When a player engraves a blank steel ingot into a `minting:striking_die`, the server writes **two** DataComponents onto the die:
    - `minting:shape` — 10×10 bitmap (4 depth levels per pixel, 25 bytes).
    - `minting:minter` — the engraving player's account ID and username (`player.getGameProfile()`).
  - **Re-engraving anti-forgery rule:** Re-engraving an existing die *always* overwrites `minting:minter` with the signature of the player performing the re-engraving, so no player can modify a stolen die's emblem while retaining the original owner's signature.
  - Tooltip on `minting:striking_die` displays the engraver (`Signed by <minter>`) and a preview/indicator that it is ready for a Deployer.
  - Striking Dies have **no durability** and are **not consumed** during minting.

### 2.2 Create Minting Line
Every step is done by a Create machine on a belt or Depot. Minting uses no nuggets.

```text
[Metal Sheet]          (e.g. create:copper_sheet, made as usual by pressing an ingot)
   │  Step 1, Blanking: Deployer holding a steel Blanking Punch (kept in hand)
   ▼
4 × [Unfinished Planchet]  (minting:planchet, components: minting:material + create:sequenced_assembly)
   │  Step 2, Finishing, once per planchet: Spout (50 mB water) → Mechanical Press
   ▼
[Coin Planchet]        (minting:planchet, component: minting:material)
   │  Step 3, Striking: Deployer holding the Signed Striking Die (kept in hand)
   ▼
[Finished Coin]        (minting:coin, components: minting:design + minting:minter)
```

#### Blanking Punch (`minting:blanking_punch`)
- A reusable steel punch-and-die tool. No durability, never consumed, and it carries no signature, so anyone can make and use one.
- Stack size 1.
- Crafting recipe (`data/minting/recipe/blanking_punch.json`), shaped like a punch set into a holder block:

```text
 S      S = #c:ingots/steel
P#P     P = #c:plates/steel
 P      # = create:shaft
```

```json
{
  "type": "minecraft:crafting_shaped",
  "category": "misc",
  "pattern": [" S ", "P#P", " P "],
  "key": {
    "S": { "tag": "c:ingots/steel" },
    "P": { "tag": "c:plates/steel" },
    "#": { "item": "create:shaft" }
  },
  "result": { "id": "minting:blanking_punch", "count": 1 }
}
```

Cost: 1 steel ingot, 3 steel plates (4 steel ingots total) and 1 Create shaft. The ingredients go through the common steel tags, so a datapack can retune the recipe.

#### Step 1: Blanking
- **Base item:** any item matching a registered `minting:material` `ingredient` (a metal sheet, see §3.1).
- **Held tool:** `minting:blanking_punch`, with `keep_held_item = true`.
- **Output:** `N × minting:planchet` (default **4**), each carrying `minting:material` set to that material's registry ID, and `create:sequenced_assembly` at step 0, which marks it as unfinished.
- **Visual:** a flat blank metal disc tinted or textured per material (the coin base texture without relief, or a dedicated `planchet/<material>.png`). Name it per material, e.g. "Copper Planchet". The name lookup must be side-safe (see §4).
- Planchets of the same material stack normally.

**Is 4 right for every material?** Yes, as the default. Every sheet in §3.1 costs exactly one ingot. Because the economy sets each coin's value, one fixed ratio keeps the mint easy to reason about: one ingot makes four coins of that metal. For comparison, the old nugget process made nine coins per ingot, so each coin now carries a bit more metal. The top tier already costs more up front, since TFMG's Heavy Plate takes three presses. If the treasury wants steel coins to feel heavier still, set that one material's count to 2.

**Count options:**
- Server config `blanking.planchets_per_sheet` (NeoForge server config), default `4`, range 1–64.
- An optional per-material field `planchets_per_sheet` in the material JSON overrides the config for that material only, so a datapack can tune one tier.

#### Step 2: Finishing
- One `create:sequenced_assembly` recipe per material, `minting:finishing/<namespace>/<path>`: filling with 50 mB `#minecraft:water` (wash), then pressing (flatten). Cam chose this over a longer line with two presses, to keep it game-friendly.
- The planchet is its own transitional item, so there is no extra item. While it has Create's `create:sequenced_assembly` component it is named "Unfinished Copper Planchet" and shows Create's progress bar and next steps. The press removes the component.
- It runs once per planchet, not once per sheet, so every coin gets the full processing. One bucket of water washes 20 planchets.
- The recipes are generated for every registered material, so datapack materials get them too. A datapack recipe with the same ID replaces the steps.
- Create only supports pressing, filling, deploying and cutting in a sequenced assembly, so an Encased Fan can't be one of the steps.

#### Step 3: Striking
- **Base item:** a finished `minting:planchet` with a valid `minting:material`. Unfinished planchets pass through.
- **Held tool:** a `minting:striking_die` that has both `minting:shape` and `minting:minter`, with `keep_held_item = true`. Blank or unsigned dies do nothing, and the planchet passes through.
- **Output:** `1 × minting:coin` with `minting:design = {material, shape}` (material from the planchet, shape from the die) and `minting:minter` copied from the die.
- The Deployer stamps whoever signed the die it holds. No fake-player ownership logic is needed.

**Depot or belt?**
- Either a **belt** or a **Depot** works for every step. Put the Deployer facing down, two blocks above the belt or Depot, in Use mode. Punch mode and a redstone lock both skip the recipe.
- A single belt under Deployer (Punch), Spout, Press and Deployer (Die) is the suggested mint line. The machines can be right next to each other. A Depot is fine for a small hand-fed mint.
- A Deployer works one item per stroke and holds the rest of a stack, so the four planchets from one sheet are struck one after another automatically.
- Striking produces the finished coin directly, and there is no imprinted-planchet item. It has to be the last step, because Create's sequenced assemblies can't copy the die's design and signature.

**Flavor (optional, not a mechanic):** builders can run the belt past an Encased Fan blowing over a Blaze Burner, with a second fan blowing through water, to look like the annealing and washing stages of a real mint. Planchets have no furnace, smoking, or blasting recipe, so the fans should not change them (read in Create's code, not tested in game).

#### Implementation Notes (Create 6.0.10)
`BeltDeployerCallbacks.activate` passes only the base item and the recipe to `RecipeApplier.applyRecipeOn`, which calls `rollResults(outputs, random)`. The held tool and the base item's components are not available at that point. A custom recipe serializer alone therefore cannot copy the die's components.

- Register a listener on Create's `DeployerRecipeSearchEvent`. No mixin is required. Voltworks' `CircuitInsertion` already uses this pattern in the pack.
- When slot 1 (the held item) is the Punch and slot 0 resolves to a `CoinMaterial`, compute `planchet × N`. Do the same for a signed Die and a valid planchet, computing the finished coin.
- Return a small per-call subclass of `DeployerApplicationRecipe` built with `toolNotConsumed()`. `shouldKeepHeldItem()` is only checked on `ItemApplicationRecipe` instances. Override `rollResults(...)` to return a copy of the precomputed output.
- Use a priority of about 80, between Create's default `50` and sequenced assembly's `100`. CBC uses 25 and Voltworks uses 100 for its own items. The Punch and Die are specific to this mod, so no overlap is expected.
- If the matching fails, add nothing, so the item passes through unprocessed.
- **JEI:** generate `create:deploying` display recipes per material whose `matches()` is always false, so a Deployer can never run them. Don't give them an ID ending in `_manual_only`: Create's JEI category removes those.
- There is no hand-crafting or hand-use path. No step is a `create:item_application` recipe, so coins can only be made by a Deployer.

### 2.3 Manual Coining Press Disposition
- Remove `minting:coining_press` and its recipe, screen, and menu, so all minting goes through the line in §2.2.

---

## 3. Built-In Coin Materials & Cleanup

### 3.1 Built-In Material Registry (`data/minting/minting/material/*.json`)
Each material's `ingredient` is now a metal sheet from the common `#c:plates/*` tags. Materials remain extensible through datapacks.

| Material ID | Ingredient Tag | Sheet in Elysia | How the sheet is made | Role in Elysia |
|---|---|---|---|---|
| `minting:copper` | `#c:plates/copper` | `create:copper_sheet` | Press 1 copper ingot | Base everyday denomination (fix upstream's `item.minting.coin.gold` key) |
| `minting:iron` | `#c:plates/iron` | `create:iron_sheet` | Press 1 iron ingot | Low-mid denomination |
| `minting:gold` | `#c:plates/gold` | `create:golden_sheet` | Press 1 gold ingot | Mid denomination |
| `minting:brass` | `#c:plates/brass` | `create:brass_sheet` | Press 1 brass ingot | High-tier Create/Brass Age denomination |
| `minting:steel` | `#c:plates/steel` | `tfmg:heavy_plate` | Sequenced assembly: 3 presses on 1 `#c:ingots/steel` | Industrial high-tier denomination |

Example:

```json
{
  "name": { "translate": "item.minting.coin.copper" },
  "ingredient": { "tag": "c:plates/copper" },
  "texture": "minting:item/coin/copper",
  "light": 16029312,
  "dark": 6038544
}
```

- **Steel:** TFMG has no item called a steel sheet. `tfmg:heavy_plate` is its entry in `#c:plates/steel`, and `tfmg:unprocessed_heavy_plate` is only the sequenced-assembly transition item, so it is not accepted. Create: Split the Atom 0.7.0 also registers `sta:steel_sheet` in the same tag, with a one-press recipe from `#c:ingots/steel`. Create's Mechanical Press checks sequenced assembly before plain pressing, so TFMG's Heavy Plate recipe takes the steel ingot and `sta:steel_sheet` is effectively unobtainable in survival. Using the tag covers both items either way. `createcasing:shadow_steel_sheet` is a different material (`#c:plates/shadow_steel`) and is not used.
- **Other steel ingots:** `#c:ingots/steel` also includes `createbigcannons:steel_ingot` and `sta:steel_ingot`, so the Die and Punch accept those too. `elysia-final-compat` already steers CBC steel toward TFMG.
- Do not use the broad `#c:plates` tag as an ingredient, because it contains every plate, including cardboard and rubber.
- Ship dedicated 16×16 textures for `brass.png` and `steel.png` (plus planchet textures) directly inside the mod jar. No separate client resource pack is required.
- Suggested shading values:
  - `brass`: `light: 16771235`, `dark: 7031326`
  - `steel`: `light: 12963025`, `dark: 2435632`

### 3.2 No Netherite Tier
Netherite is deliberately **not** a coin material. In this pack it is treated like diamonds: valuable on its own, not something you strike into currency. The fork removes upstream's `minting:netherite` material (`data/minting/minting/material/netherite.json`), its texture and lang keys, and does not add a netherite sheet or `#c:plates/netherite` tag. A server can still add a netherite material back through a datapack if it wants one.

### 3.3 Remove Duplicate Nugget Items & Broken Recipes
- Remove `minting:copper_nugget`, `minting:netherite_nugget`, and all four upstream nugget/ingot conversion recipes (`copper_nugget`, `copper_ingot`, `netherite_nugget`, `netherite_ingot`; upstream mistakenly converted 1 ingot into 1 nugget).
- Also remove upstream's `data/c/tags/item/nuggets.json`, `nuggets/copper.json`, and `nuggets/netherite.json`.
- Create: Minting has no nugget recipes and no nugget ingredients.
- No recipe converts coins or planchets back into sheets or ingots.

---

## 4. Upstream Bug Fixes Required

1. **Partial-Pickup Dupe/Void Bug (`EngravingMenu`):**
   - Upstream v1.0.0 sets remaining input count to the taken output count instead of subtracting it when a player picks up part of an output stack. Fix slot decrement logic to subtract the exact taken amount (and prevent invalid partial/shift-click states).
2. **Dedicated Server `CoinItem.getName()` Crash:**
   - Upstream calls client-only `Minecraft` classes inside `CoinItem.getName()` without side gating. Replace with side-safe `RegistryAccess` / synced material lookup or fallback translation key so server-side calls (e.g., ComputerCraft `getItemDetail()`, Create stock/package inspection) never crash a dedicated server.

---

## 5. Compatibility & Future Digital Banking

- **Create Filters & Logistics:**
  - Create **List Filters with Respect Data enabled** match exact `minting:design` + `minting:minter`, allowing automated vending machines, toll gates, and bank deposit chutes to reject counterfeits.
  - Create Stock Links and Packages preserve full item DataComponents.
- **ComputerCraft & CC SmartCard Integration:**
  - CC inventory `list()` exposes a component hash (`nbt`) that distinguishes genuine coins from counterfeits; with the `CoinItem.getName()` server fix, `getItemDetail()` also works safely on dedicated servers.
  - Physical coins can be deposited into a Create chute/vault attached to a CC SmartCard bank terminal to credit digital accounts, or withdrawn back into physical cash.
- **Worldgen / Mixins:** None required. Zero impact on Elysia's pregenerated 10,000-block world.

### 5.1 Deployer Compatibility Check
I checked the recipes of the installed mods, the four existing Elysia datapacks, and `elysia-final-compat`.
- **Create Deco 2.1.3 has no Deployer recipes at all.** Its only Create recipes are 10 pressing recipes.
- **No existing `create:deploying` or `create:item_application` recipe uses any of these sheets as its base item.** None applies a reusable tool to them.
- Some sequenced assemblies start on these sheets and then deploy a specific, consumed part onto them: precision mechanism, control chip (gold); gyroscopic mechanism, BJT transistors (iron); steel mechanism, capacitor (steel). They need that part in the Deployer, so they do not collide with the Blanking Punch.
- Code-registered Deployer hooks in the pack (CBC munitions, Voltworks circuits, Central Kitchen cutting boards, STA pellet enrichment, CEI grindstone placement) act on their own items or tools.
- Other sheet uses are unaffected: CBC cuts sheets into cartridge sheets, and `elysia-final-compat` presses a brass sheet into a big cartridge sheet.
- Not inspected, but low risk: `cccreate.jar`, `aerocopycats`, `farmerd_naturalist_compat`, `offroadstepup`, the Macaw's furniture and building mods, a few structure mods, and libraries.

### 5.2 Create Deco Coins (Optional Datapack Change)
Create Deco's coins no longer conflict with minting, because Deco presses nuggets and Minting blanks sheets. They can stay as decoration.
- If the pack would rather have no look-alike cash, the Elysia datapack may disable these seven recipes: `createdeco:pressing/coins/{copper,iron,gold,brass,zinc,industrial_iron,netherite}_coin`. Override each with `{"neoforge:conditions": [{"type": "neoforge:false"}]}`, the same pattern `elysia-final-compat` uses.
- Dusty Decorations also has decorative `gold_coins` blocks crafted from gold nuggets. They don't overlap with this process.

---

## 6. Verification Checklist (When Building)
- [x] Engraving a `#c:ingots/steel` ingot produces a `minting:striking_die` with both `minting:shape` and `minting:minter` set to the engraver's account.
- [x] Re-engraving another player's die overwrites `minting:minter` with the new engraver's account.
- [x] The Blanking Punch crafts from steel ingot, steel plates, and a shaft.
- [x] For each of the 5 materials (copper, iron, gold, brass, steel), a Deployer holding the Punch turns 1 sheet into 4 unfinished `minting:planchet` carrying the matching `minting:material`, and the Punch stays in the Deployer.
- [x] No netherite coin material, netherite sheet, or `#c:plates/netherite` tag is registered.
- [x] Changing `blanking.planchets_per_sheet`, or a material's own `planchets_per_sheet`, changes the output count.
- [x] A Deployer holding a signed Die strikes each planchet on a belt or Depot into a custom-rendered `minting:coin` with the Die's `shape` and `minter` and the planchet's material. The Die is not consumed.
- [x] Each planchet has to be washed with water and then pressed, in that order. Lava doesn't wash it, and finished planchets are left alone.
- [x] A signed Die does nothing to an unfinished planchet.
- [x] An unsigned Die, or a planchet without `minting:material`, produces nothing and passes through.
- [x] A belt line (Punch, Spout, Press, Die) runs unattended and turns one sheet into four coins.
- [x] JEI shows all steps, and no display-only recipe ever runs on a Deployer.
- [x] No remaining minting recipe uses nuggets, and nuggets are ignored by the Punch. Create Deco's coin pressing still works if left enabled.
- [x] Two coins with identical 10×10 designs from different engravers do **not** stack, and a Create List Filter (Respect Data ON) accepts only the genuine minter's coin.
- [x] Partial pickups and shift-clicks in `EngravingMenu` neither dupe nor void items.
- [x] Dedicated server safely runs ComputerCraft `getItemDetail()` on a `minting:coin` and a `minting:planchet` with zero client-class errors.
