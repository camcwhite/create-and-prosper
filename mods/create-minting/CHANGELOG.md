# Changelog

## 1.4.0

### Changed
- The blanking punch turns one nugget (`#c:nuggets/*`) into one planchet, instead of cutting a sheet into several. Data packs that add materials have to
  change their ingredient.

### Removed
- The `blanking.planchets_per_sheet` setting and the `planchets_per_sheet` field of materials. Both are ignored if they are still there.

## 1.3.1

### Changed
- Washing a planchet takes 50 mB of water instead of 250 mB, so a bucket is enough for 20 coins.

## 1.3.0

### Changed
- The blanking punch now cuts unfinished planchets. Each has to be washed with 250 mB of water in a Spout, then pressed, before a die can strike it. Create's progress bar and tooltip show what is left to do, and there is no new item. Planchets made in earlier versions count as finished.

### Added
- Data packs can change these steps for a material, with a sequenced assembly recipe named `minting:finishing/<namespace>/<name>`.

## 1.2.1

### Fixed
- Planchets, coins and the striking die couldn't be found by searching in JEI. Planchets and the die are now in the creative tabs too.

## 1.2.0

### Added
- Blanking punch, a reusable steel tool. A Deployer holding it cuts one metal sheet into four planchets.
- `blanking.planchets_per_sheet` server setting, and an optional `planchets_per_sheet` for each material.
- Both minting steps are shown in JEI for every material.

### Changed
- A Deployer holding a signed die now strikes planchets straight into coins, so minting no longer needs a Mechanical Press.
- Coins are made from sheets (`#c:plates/*`) instead of nuggets. Data packs that add materials have to change their ingredient.
- Create Deco's own nugget coins can be pressed again.

### Removed
- Netherite coins, and the imprinted planchet.

## 1.1.0

First release of the Create and Prosper fork, based on Minting - Custom Coins 1.0.0 by brooke-ec.

### Added
- Coins are minted by a Mechanical Press, a Deployer holding a striking die, then a second Mechanical Press.
- Striking dies are signed with the account of whoever engraves them, and re-engraving replaces the signature.
- Brass and steel coins.
- In-game tests.

### Changed
- Requires Create 6.0.10+ and NeoForge 21.1.268+.
- Dies are made from steel (`#c:ingots/steel`) instead of netherite.
- Coins are signed with the minter's account id instead of just their name, so a name change can't be used to forge a currency.
- `/minting modify minter` takes a player instead of any text.
- `/minting render` commands run on the client only.
- Create Deco no longer presses copper, iron, gold, brass or netherite nuggets into its own coins, as that took priority over minting.

### Removed
- The coining press, and the copper and netherite nuggets along with their recipes.

### Fixed
- Reading a coin's name on a dedicated server used client-only code.
- Copper coins were called gold coins.
- In singleplayer, drawing in the engraving table could change dies already taken from it.
- Spent input in the engraving table is now worked out from what is left in the output.
