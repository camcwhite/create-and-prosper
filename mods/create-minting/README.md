<p align="center">
    <img alt="the minting logo" width="500" src="src/main/resources/logo.png">
</p>

**Create: Minting** lets players mint coins with **completely custom designs** on a [Create](https://modrinth.com/mod/create) production line.
It is a fork of [Minting - Custom Coins](https://github.com/brooke-ec/minting) by brooke-ec, made for the Create and Prosper modpack.

## Engraving a die

Put a steel ingot (`#c:ingots/steel`) into an engraving table and draw a design on the 10x10 grid. Pixels are subtracted with left click and added with
right click. The striking die is signed with your account, and engraving an existing die again replaces its signature.

<p>
    <img alt="the engraving table" width="80" src="images/engraving_table.png">
    <img alt="a striking die" width="80" src="images/striking_die.png">
</p>

**Guard your dies.** They never wear out, and anyone holding one can mint coins in your name.

## Minting

1. A **Mechanical Press** flattens a nugget into a planchet.
2. A **Deployer** holding the signed die imprints the planchet. The die is not used up.
3. A second **Mechanical Press** strikes the imprinted planchet into a coin.

Coins carry the design and the signature, so forgeries don't stack with the original and a Create List Filter with *Respect Data* rejects them.

Copper, iron, gold, brass, steel and netherite coins are included. Steel and netherite nuggets have to come from another mod, such as
TFMG and Create Deco.

## Adding materials

Add `data/<namespace>/minting/material/<name>.json` to a data pack. The first pressing recipe is generated from it, and nothing else is required:

```json
{
  "name": { "translate": "item.example.coin.zinc" },
  "ingredient": { "tag": "c:nuggets/zinc" },
  "texture": "example:item/coin/zinc",
  "light": 15527148,
  "dark": 5069144
}
```

If another mod already presses the same nugget into something, disable that recipe, or it may be used instead.
See `data/createdeco/recipe/pressing/coins` in this mod for examples.
