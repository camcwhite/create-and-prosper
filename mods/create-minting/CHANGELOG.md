# Changelog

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
