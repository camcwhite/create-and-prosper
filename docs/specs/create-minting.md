# Technical Specification: Create: Minting (Fork of Minting - Custom Coins)

**Upstream Base:** `Minting - Custom Coins` v`1.0.0` by `brooke-ec` (MIT License, Modrinth `byCUqseH`, inspected in `/workspace/minting-eval/`)  
**Target Platform:** Minecraft `1.21.1`, NeoForge `[21.1.268,)`  
**Target Mod Stack:**
- **Create** `6.0.10` (required — Mechanical Press, Deployer, belts, Sequenced Assembly)
- **Create: The Factory Must Grow (TFMG)** `1.3.3a-community` (provides `tfmg:steel_ingot` / `#c:ingots/steel` and `tfmg:steel_nugget` / `#c:nuggets/steel`)
- **Create Deco** (provides `createdeco:netherite_nugget` / `#c:nuggets/netherite`)
- **CC: Tweaked** `1.120.2` + optional **CC SmartCard** (future digital banking layer)

> **Status:** Implemented in `mods/create-minting` 1.1.0. Findings from the build:
> - NeoForge minimum raised to 21.1.268, which is what the pack runs.
> - `minting:minter` holds the engraver's account id and name instead of just the username described below. Only the id counts when comparing items.
> - Create Deco presses the same nuggets into its own coins. The mod disables those five recipes.
> - The section 4.1 dupe could not be reproduced: upstream's logic conserves items for every click type tested. It was rewritten more simply anyway.
> - Tested in game with TFMG `1.3.3a-community`, Create Deco `2.1.3` and CC: Tweaked `1.120.2`.
> - Create Big Cannons tags its steel scrap as `#c:nuggets/steel`, so steel scrap can be minted into steel coins too.

---

## 1. Design Goals

1. **100% survival, zero admin spawning:** Any player can craft an Engraving Table, carve a custom 10×10 emblem onto a hardened steel **Striking Die**, and mint their own currency. Legitimacy comes from the engraved signature and the economy backing it.
2. **Create-native physical Mint:** Replace the GUI-only Coining Press with a 3-step Create belt assembly line using **Planchets** as an intermediary item.
3. **Physical security boundary:** The player's signature (`minting:minter`) is locked onto the **Striking Die** at engraving time. Keeping the Die inside a Deployer means **the Mint building itself is the asset to protect**—stolen dies can produce counterfeits until the design is retired.
4. **Clean Elysia denomination ladder:** Support **Copper, Iron, Gold, Brass, Steel**, and **Netherite** (super high-tier) coins out of the box, with datapack extensibility.
5. **Fix upstream v1.0.0 bugs:** Patch the partial-pickup dupe/void bug and the dedicated-server `CoinItem.getName()` crash.

---

## 2. Core Mechanics

### 2.1 Engraving Table & Signed Striking Die
- **Block:** `minting:engraving_table` (existing recipe: leather, copper ingots, planks — or tunable via datapack).
- **Die Ingredient Tag (`#minting:die_ingredients`):** Defaults to `{"tag": "c:ingots/steel"}` (`tfmg:steel_ingot` in Elysia, matching real-world hardened tool steel; remains data-driven via tag).
- **Signing on Engraving (`EngravingMenu` / `ServerboundEngravePacket`):**
  - When a player engraves a blank steel ingot into a `minting:striking_die`, the server writes **two** DataComponents onto the die:
    - `minting:shape` — 10×10 bitmap (4 depth levels per pixel, 25 bytes).
    - `minting:minter` — the engraving player's username (`player.getGameProfile().getName()`).
  - **Re-engraving anti-forgery rule:** Re-engraving an existing die *always* overwrites `minting:minter` with the username of the player performing the re-engraving, so no player can modify a stolen die's emblem while retaining the original owner's signature.
  - Tooltip on `minting:striking_die` displays the engraver (`Signed by <minter>`) and a preview/indicator that it is ready for a Deployer.
  - Striking Dies have **no durability** and are **not consumed** during minting.

### 2.2 Three-Step Create Minting Line
All three steps run on a standard Create belt (or Depot):

```text
[Metal Nugget]
   │  Step 1: Mechanical Press (create:pressing)
   ▼
[Coin Planchet]  (minting:planchet, component: minting:material)
   │  Step 2: Deployer holding Signed Striking Die (custom minting:stamp_planchet / DeployerApplicationRecipe)
   ▼
[Imprinted Planchet]  (minting:imprinted_planchet, components: minting:design + minting:minter)
   │  Step 3: Mechanical Press (create:pressing — preserves components)
   ▼
[Finished Coin]  (minting:coin, components: minting:design + minting:minter)
```

#### Step 1 — Blanking (`create:pressing`)
- **Input:** Any item matching a registered `minting:material` `ingredient` (e.g., `#c:nuggets/copper`, `#c:nuggets/brass`, `#c:nuggets/steel`).
- **Output:** 1× `minting:planchet` with component `minting:material` set to that material's registry ID.
- **Visual:** Flat blank metal disc tinted/textured per material (reusing the coin base texture without relief, or dedicated `planchet/<material>.png`).

#### Step 2 — Die Imprinting (Custom Create Deployer Recipe)
- **Why custom code is required:** Standard Create JSON `create:deploying` recipes cannot copy dynamic DataComponents (`minting:shape`, `minting:minter`) from the held tool onto the output item.
- **Implementation:** Register a custom recipe type/serializer (extending Create's `DeployerApplicationRecipe` / custom processing handler for `minting:planchet` + `minting:striking_die`):
  - Requires `keep_held_item = true` (the Striking Die stays in the Deployer's hand).
  - Requires the held `minting:striking_die` to have valid `minting:shape` and `minting:minter` components (blank/unsigned dies are rejected).
  - Copies `minting:material` from the input `minting:planchet` and `minting:shape` + `minting:minter` from the held `minting:striking_die` onto the output `minting:imprinted_planchet` as `minting:design = {material, shape}` and `minting:minter`.
  - No fake-player ownership hacks needed—the Deployer stamps whoever signed the Die it holds.

#### Step 3 — Final Strike (`create:pressing` with Component Preservation)
- **Input:** `minting:imprinted_planchet`
- **Output:** 1× `minting:coin` with the exact `minting:design` and `minting:minter` components preserved from the imprinted planchet.
- **Implementation:** Custom pressing recipe serializer (extending Create's `PressingRecipe`) that forwards `minting:design` and `minting:minter` from the input `minting:imprinted_planchet` to the output `minting:coin`.

### 2.3 Manual Coining Press Disposition
- **Default recommendation:** Remove `minting:coining_press` (and its recipe/screen/menu) so all minting goes through Create's Mechanical Press + Deployer line. *(Alternatively, keep it behind a disabled-by-default config flag if early manual minting is ever wanted.)*

---

## 3. Built-In Coin Materials & Cleanup

### 3.1 Built-In Material Registry (`data/minting/minting/material/*.json`)
All six materials use common `#c:nuggets/*` tags and remain extensible via datapack:

| Material ID | Ingredient Tag | Display Name | Role in Elysia |
|---|---|---|---|
| `minting:copper` | `#c:nuggets/copper` | Copper Coin | Base everyday denomination (fixes upstream `item.minting.coin.gold` bug) |
| `minting:iron` | `#c:nuggets/iron` | Iron Coin | Low-mid denomination |
| `minting:gold` | `#c:nuggets/gold` | Gold Coin | Mid denomination |
| `minting:brass` | `#c:nuggets/brass` | Brass Coin | High-tier Create/Brass Age denomination |
| `minting:steel` | `#c:nuggets/steel` | Steel Coin | Industrial/modern high-tier denomination |
| `minting:netherite` | `#c:nuggets/netherite` | Netherite Coin | Super high-tier treasury / reserve denomination |

- Ship dedicated 16×16 textures for `brass.png` and `steel.png` (plus planchet/imprinted overlays) directly inside the mod jar—no separate client resource pack required.
- Suggested shading values:
  - `brass`: `light: 16771235`, `dark: 7031326`
  - `steel`: `light: 12963025`, `dark: 2435632`

### 3.2 Remove Duplicate Nugget Items & Broken Recipes
- Remove `minting:copper_nugget`, `minting:netherite_nugget`, and all four upstream nugget/ingot conversion recipes (`copper_nugget`, `copper_ingot`, `netherite_nugget`, `netherite_ingot` — upstream mistakenly converted 1 ingot into 1 nugget).
- Rely on `#c:nuggets/copper` (Create) and `#c:nuggets/netherite` (Create Deco).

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

---

## 6. Verification Checklist (When Building)
- [x] Engraving a `#c:ingots/steel` ingot produces a `minting:striking_die` with both `minting:shape` and `minting:minter` set to the engraver's username.
- [x] Re-engraving another player's die overwrites `minting:minter` with the new engraver's username.
- [x] Full 3-step Create belt line (Mechanical Press → Deployer with Signed Die → Mechanical Press) converts all 6 nugget types into custom-rendered coins with the Die's `shape` and `minter`, without consuming the Die.
- [x] Two coins with identical 10×10 designs from different engravers do **not** stack, and a Create List Filter (Respect Data ON) accepts only the genuine minter's coin.
- [x] Partial pickups and shift-clicks in `EngravingMenu` neither dupe nor void items.
- [x] Dedicated server safely runs ComputerCraft `getItemDetail()` on a `minting:coin` with zero client-class errors.
