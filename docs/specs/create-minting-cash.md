# Design Specification: Create: Minting — Cash Update (Banknotes)

**Scope:** A later update to Create: Minting (`SPEC.md`). Nothing here is needed for the coin release.  
**Target:** Minecraft `1.21.1`, NeoForge, Create `6.0.10`, TFMG `1.3.3a-community`, CC: Tweaked `1.120.2`.  
**Setting:** The industrial-age currency tier above coins. Coins remain the everyday small change, and banknotes carry larger values. Both are backed by the Diamond Reserve Vault.

> **Status:** Design draft. Numeric capacities and recipe amounts are starting proposals.

---

## 1. Design Goals
1. **Every note is an individual bill.** Each banknote has its own serial. Notes never stack.
2. **Wallets make that playable.** Holders carry many notes in one inventory slot and show a total value.
3. **Industrial production.** Notes need flax fiber, aluminum wire, TFMG chemistry, and a steel printing plate, and the press is controlled by a computer.
4. **Same principle as coins.** Anyone can engrave a plate and print their own notes. The issuer comes from the plate, and a bank decides what it will honor.
5. **Few new items.** Each new item has one clear job.

---

## 2. The Banknote (`minting:banknote`)

The note has `max_stack_size = 1` and stores these components:

| Component | Type | Meaning |
|---|---|---|
| `minting:serial` | 64-bit integer, shown in a fixed readable format (e.g. `A00001234` or base-32) | Unique ID of this one note |
| `minting:minter` | string (reused from coins) | Issuer, copied from the printing plate |
| `minting:denomination` | positive integer | Face value, copied from the plate |
| `minting:note_design` | `{shape, series, thread}` | 10×10 emblem from the plate, a series label for the print run, and `metal` or `warded` for the security thread |

Implementation can pack these into one `minting:note` record. Either way, expose all four fields.

- The tooltip shows the denomination, issuer, series, and serial.
- The texture is a small bill with the emblem and denomination drawn on it, reusing the coin-emblem renderer where practical.
- Names and tooltips must be safe on a dedicated server, the same fix as coins.
- A note with no serial, such as one taken from the creative menu, is treated as a blank and is worthless.
- The mod does not fix which denominations exist. The issuer chooses them, for example 1, 5, 10, 20, 50, and 100.

---

## 3. Note Holders

| Holder | ID | Capacity (proposal) | Holds | Use |
|---|---|---|---|---|
| Wallet | `minting:wallet` | 32 notes | Any mix | Everyday carry |
| Bill Clip | `minting:bill_clip` | 100 notes | One issuer and one denomination only | A bank-strapped bundle, the bulk unit of cash |
| Cash Case | `minting:cash_case` | 512 notes | Any mix | Transporting payroll or merchant takings |
| Bank Strongbox | `minting:bank_strongbox` | 8,192 notes | Any mix | Placed block; the bank's cash store and computer interface |

The Bill Clip fills the Money Bundle role. A single-denomination bundle makes counting and feeding notes through logistics easier.

### 3.1 Using Holders
- **Bundle-style insertion:** right-click a note onto a holder, or a holder onto notes, in any inventory to put the note in.
- **GUI:** using the holder opens a grouped list showing issuer, denomination, count, and subtotal. Click to withdraw one note, shift-click to withdraw a group, or drag notes in. An "insert all" action pulls loose notes from the player's inventory.
- **Withdrawal limit:** withdrawn notes are separate items, so the GUI should withdraw only as many as fit in free inventory slots, and never drop the overflow on the floor.
- **Notes only.** Holders cannot hold coins, other items, or other holders.
- Holders are stack size 1, and a fill bar shows how full they are.
- Suggested recipes:
  - Wallet: `minecraft:leather` + `minecraft:string`
  - Bill Clip: `minecraft:paper` + `#c:plates/brass`
  - Cash Case: `#c:plates/aluminum` + `minecraft:leather` + `create:precision_mechanism`
  - Bank Strongbox: `tfmg:steel_casing` + `create:item_vault` + `create:precision_mechanism` + `tfmg:circuit_board`

### 3.2 Tooltip
- Total face value, note count and capacity, for example `1,340 · 27/32 notes`.
- One subtotal per issuer when the contents come from more than one issuer. Never add different issuers into one total.
- Holding Shift lists subtotals by denomination.
- The total is face value only. The tooltip does not claim the notes passed a bank check.

### 3.3 Storage Format
Store contents in a `minting:note_storage` component grouped by issuer, denomination, and design, with each group keeping a packed array of serials. This avoids repeating the emblem for every note.

For the Strongbox, keep the full contents in server data and send only summaries to clients until someone opens the GUI. Avoid syncing thousands of serials to every nearby player.

### 3.4 Hoppers, Funnels, and Create Logistics
- **Loose notes** take one slot each, so a 27-slot chest holds 27 notes and a hopper moves them one at a time. Moving loose notes over long distances is impractical on purpose.
- **Portable holders** travel as one ordinary item. Hoppers, funnels, chutes, belts, and Create Packages move the whole holder and keep its contents. Nothing can pull an individual note out of a holder sitting in a chest.
- **Bank Strongbox** is a container:
  - Hopper or funnel input inserts loose notes.
  - Output can extract loose notes, filtered by issuer and denomination.
  - A holder slot lets automation drop in a Wallet, Bill Clip, or Cash Case. The Strongbox empties that holder into storage, or fills it on request, then ejects the holder.
  - It has an optional lock so only the issuer's notes are accepted.
- **Note Press** output can feed straight into an adjacent Strongbox or into a Bill Clip sitting in the press's holder slot, so a print run doesn't need hundreds of empty slots.
- Because each note has a different serial, a Create List Filter with Respect Data enabled only matches one exact note. Add Create item attributes for **issuer**, **denomination**, and **series** so Attribute Filters and the Strongbox can sort notes. Applying the Strongbox's own accept policy (§5) is the reliable option.
- Create: Additional Logistics already has a Cash Register block, but it is a Stock Ticker with a sales ledger and has no link to banknotes.

### 3.5 ComputerCraft Access
Plain CC: Tweaked inventory calls only report an `nbt` component hash. The update ships a `DetailProvider` on `VanillaDetailRegistries.ITEM_STACK`, so `getItemDetail(slot)` on any inventory adds a `minting` table:

```lua
-- loose note
detail.minting = { serial = "00001234", issuer = "Cam", denomination = 20, series = "C", thread = "metal", design = "<emblem hash>" }

-- holder
detail.minting = { holder = "wallet", count = 27, capacity = 32,
                   totals = { Cam = 540 } }
```

- Keep holder details to a summary so a normal `getItemDetail` stays small. The full list of serials comes from the Strongbox peripheral.
- The Strongbox also exposes a `minting_strongbox` peripheral through `PeripheralCapability`:
  - `getSummary()`: totals by issuer and denomination
  - `listNotes(group, offset, limit)`: paginated serials
  - `hasSerial(serial)`
  - `dispense(issuer, denomination, count)`: moves notes into the holder slot or output
  - `inspectHolder()` / `pageHolder(offset, limit)`: reads the holder in the holder slot
  - `acceptHolder()` / `rejectHolder()`
  - `retire(serials)`: destroys listed notes held in the Strongbox (see §5.2)
  - Events: `minting_note_inserted`, `minting_holder_arrived`
- The same provider can also expose `material`, `design`, and `minter` for coins, which helps bank terminals.

---

## 4. Printing Chain

New production items: **Fiber Pulp**, **Note Paper**, **Security Ink** (fluid), and the reusable **Printing Plate**. The security thread uses an existing item.

```text
Flax + water ── Mixer ──> Fiber Pulp ── Press ──> Note Paper ─┐
Aluminum wire (TFMG) ─────────────────────────────────────────────┤
TFMG chemicals ── Chemical Vat ──> Security Ink (fluid) ──────────┼──> Note Press ──> Banknote
Signed Printing Plate (reusable, in the press) ───────────────────┤     (only during a computer-authorized run)
```

### 4.1 Fiber Pulp and Note Paper
Purpose: the durable substrate that no ordinary paper can replace.

- The pack has **no cotton**. Supplementaries adds **flax**: `supplementaries:flax` (`#c:fiber/flax`). Flax seeds can drop from dungeon, mineshaft, shipwreck, and pillager outpost chests, which matters on Elysia's pregenerated map.
- A tag `#minting:note_fibers` holds `#c:fiber/flax` plus optional `#c:fiber/cotton` and `#c:crops/cotton`, so another pack's cotton would also work. If Supplementaries flax is turned off, fall back to `farmersdelight:canvas`.
- **Mixer (`create:mixing`, heated):** 4 × `#minting:note_fibers` + 250 mB water → 2 × `minting:fiber_pulp`.
- **Press (`create:pressing`):** 1 `minting:fiber_pulp` → 4 × `minting:note_paper`.
- This is separate from Create's `create:pulp`, which presses into cardboard. Flax is not in `#create:pulpifiable`, so the recipes don't overlap.

### 4.2 Security Thread
Purpose: the metallic strip woven into each note. It is consumed directly by the Note Press, so there is no threaded-paper intermediate.

- **Metal thread:** `tfmg:aluminum_wire` (`#c:wires/aluminum`), currently made by stonecutting an aluminum ingot into 2 wire.
- There is **no gold wire** in the pack. Electro Energetics has `electroenergetics:electrum_wire`, but its recipe only loads when something is in `#c:nuggets/electrum`, and nothing is. Put `#c:wires/gold` in `#minting:security_threads` as an optional entry for other packs.
- The press consumes 1 wire per 16 notes.
- **Optional magic variant:** `minting:warded_thread`, made in the Mixer from `crittersandcompanions:silk` + `runeandreagent:luminous_ivy` + `runeandreagent:gold_powder`. A note made with it records `thread = "warded"` and has a faint shimmer on its strip, a nod to the goddess in Elysia's money. The recipe only loads when Rune & Reagent is present. Warded thread changes the look and the recorded design and gives no extra security on its own.

### 4.3 Security Ink
Purpose: the TFMG-made ink that ties banknotes to the chemical and oil industry.

- New fluid `minting:security_ink`.
- **TFMG Chemical Vat (`tfmg:vat`, `tfmg:mixer`):** 250 mB `#c:naphtha` (solvent) + 1 `#c:dusts/coal_coke` (carbon black) + 1 `tfmg:bitumen` (binder) → 250 mB security ink.
- Pipe the ink into the Note Press tank. Each note uses 5 mB.

### 4.4 Printing Plate (`minting:printing_plate`)
Purpose: the reusable, signed master that decides whose note is printed and what it is worth.

- Engraved on the existing Engraving Table from `#c:plates/steel` (`tfmg:heavy_plate`, added to a `#minting:plate_ingredients` tag). The table gains a denomination field when a plate blank is inserted.
- Stores `minting:shape`, `minting:minter`, and `minting:denomination`.
- Re-engraving follows the Striking Die rule: the person re-engraving becomes the issuer.
- The plate is not consumed. Keep one plate per denomination.
- An extra `tfmg:sulfuric_acid` etching step could be added later. Leave it out of the first version to keep the chain short.

### 4.5 Note Press (`minting:note_press`)
Purpose: the only source of serial-numbered notes.

- Inputs: note paper, security thread, security ink (fluid tank), one printing plate, and an output or holder slot.
- Powered by Create rotation. Casting it as a kinetic block keeps it inside the Create factory layout.
- It is idle unless an authorized print run is active.
- Breaking the press drops the plate and cancels the run. Serials already printed stay valid.
- Suggested recipe (`create:mechanical_crafting`): `tfmg:steel_casing`, `tfmg:steel_mechanism`, `tfmg:circuit_board`, `create:mechanical_press`, and `computercraft:computer_advanced` or `computercraft:wired_modem_full`.

### 4.6 Note Press Peripheral (`minting_note_press`)

```lua
press.getStatus()        -- { plate = {issuer, denomination, design}, paper, thread, ink, rpm, run }
press.authorizeRun(count, series [, token])  -- returns runId, firstSerial, lastSerial
press.printNext([n])     -- optional manual stepping if step mode is chosen
press.cancelRun()
press.getRun()           -- progress: printed, remaining
```

- `authorizeRun` reserves a contiguous range of serials from a world-saved counter (`SavedData`), so no two presses in the world ever issue the same serial. The computer calls this to authorize the run and immediately logs the returned range to its ledger.
- During the run, each printed note fires `minting_note_printed(runId, serial)`. `minting_run_complete` fires at the end. Serials in a cancelled run that were never printed are discarded and never reused.
- Only the computer that authorized the run controls it. If that computer detaches or reboots, the run stops.
- Limit each run with a config cap, for example 1,024 notes.
- The optional `token` is any short label the bank wants stored with the series, useful for matching ledgers.
- Example bank flow: check the Diamond Reserve Vault, calculate how much new face value is allowed, call `authorizeRun(200, "Series-C")`, and write the range, issuer, denomination, design hash, and time to a ledger file on disk.

---

## 5. Security

### 5.1 Why Notes Are Hard to Forge
1. **The issuer is signed at engraving.** Only a signed Printing Plate can set `minting:minter` on a note. Another player can print identical art, but it carries their own name.
2. **Only the Note Press creates serials,** and only during a run a computer authorized.
3. **The bank checks its own serial registry.** If someone steals a plate and runs it from their own computer, those notes carry the rightful issuer but have serials the bank never logged. At deposit, the bank rejects any note whose serial is missing from its ledger or whose issuer, denomination, or design doesn't match the logged run.

Hand-to-hand trades between players only get the first two protections. A player can trust the issuer name, but only a bank or a bank-connected checker can confirm the serial.

Notes made with commands or creative tools are caught the same way, because their serials are not in the ledger.

### 5.2 Double-Spend and Duplication Detection
The bank ledger stores one state per serial, which can be kept compactly as ranges plus exceptions:

- `circulating`: printed, or paid back out.
- `held`: in bank custody.
- `retired`: destroyed or withdrawn from circulation.

On deposit the bank checks every serial:
- unknown serial or mismatched fields: **reject** as counterfeit;
- state `held` or `retired`: **quarantine** as a duplicate, raise an alert, and credit nothing;
- the same serial twice inside one holder: quarantine both;
- state `circulating`: mark it `held` and credit the account.

On payout, mark the paid-out serials `circulating` before releasing them. Commit ledger writes before moving notes, and reconcile the Strongbox contents against the ledger after a restart.

Limit: a duplicate passed between two players is only caught when it reaches the bank. When the second copy arrives, the bank flags it, but it cannot tell which player made the copy. Retiring old or damaged notes in the Strongbox (`retire`) also permanently invalidates any copies of those serials.

Revoking a stolen plate's design or a whole series is a ledger action, so no world change is needed.

---

## 6. Connection to CC SmartCard Banking
CC SmartCard (`cc_smartcard`, checked against 0.6.0) is not in the current mod list. It provides `smart_card` and `smart_card_reader`. The reader peripheral includes `hasCard()`, `getCardId()`, `getLabel()`, `isIssued()`, `issueSource()`, and `call()`.

- An account lives on the bank computer and is linked to a card ID, optionally with a challenge-response program on the card.
- **Deposit:** place a holder in the Strongbox and insert the card. The bank validates the serials and credits the account.
- **Withdrawal:** the card authenticates, the bank debits the account, and the Strongbox fills a holder with notes.
- Coins can use the same accounts, with a coin chute beside the Strongbox.
- The serial ledger and the account ledger should sit on the same protected bank computer and be backed up together.

---

## 7. Open Questions
1. Should denominations be free-form or limited to a config list?
2. Should wallets also hold coins, or should coins stay a separate coin pouch or loose stacks?
3. Are the proposed capacities (32 / 100 / 512 / 8,192) right for how much cash circulates?
4. Should the Bill Clip exist separately, or is Wallet + Cash Case + Strongbox enough?
5. Should Fiber Pulp stay as its own item, or should the Mixer turn flax, water, and wire straight into Note Paper for a shorter chain?
6. Is TFMG Chemical Vat the right place for ink, or is a heated Create Mixer using TFMG fluids enough?
7. Is the warded Rune & Reagent variant wanted, and should it do anything besides change the appearance?
8. Should the Strongbox dispatch notes automatically when accepted, or wait for the computer to approve each deposit (recommended)?
9. Should worn or retired notes be recyclable for materials?
10. What should one unit of note value mean relative to coins and to diamonds? The bank sets this in its Lua program, not the mod.
11. Should a note checker exist for shops so merchants can verify serials over a rednet link without depositing?

---

## 8. Verification Checklist (When Building)
- [ ] Flax → Fiber Pulp → Note Paper works, and Security Ink is produced in a TFMG Chemical Vat.
- [ ] Engraving a Printing Plate stores shape, issuer, and denomination. Re-engraving replaces the issuer.
- [ ] The Note Press prints nothing without an authorized run, and stops if its authorizing computer detaches.
- [ ] Every printed note has a unique serial across multiple presses and across server restarts.
- [ ] Two notes never stack.
- [ ] Each holder respects its capacity, the Bill Clip accepts only one issuer and denomination, and holders reject non-notes.
- [ ] Holder tooltips total face value separately for each issuer.
- [ ] Hoppers, funnels, belts, and Packages move whole holders with their contents intact.
- [ ] The Strongbox accepts, dispenses, fills, and empties holders without duplicating or losing notes.
- [ ] `getItemDetail` shows the `minting` table for notes and holders on a dedicated server.
- [ ] A note whose serial isn't in the ledger is rejected, and a duplicated serial is quarantined.
- [ ] A cancelled run's unused serials are never reused.
- [ ] The Note Press and Strongbox work correctly when CC: Tweaked is absent by staying idle where they need a computer.
- [ ] A SmartCard deposit and withdrawal round-trip credits and debits the right account.
