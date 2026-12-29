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

Every step is done by a Create machine over a belt or depot:

1. A Deployer holding a **blanking punch** cuts a metal sheet into four unfinished planchets.
2. A Mechanical Press raises the rim of each planchet.
3. A Spout washes it with 250 mB of water.
4. A second Mechanical Press flattens it, which finishes the planchet.
5. A Deployer holding your **signed die** strikes the planchet into a coin.

Unfinished planchets have a progress bar, and their tooltip lists the steps that are left. Neither tool is used up. One belt running under all five
machines makes a complete mint.

<p>
    <img alt="the blanking punch" width="80" src="images/blanking_punch.png">
    <img alt="copper, iron, gold, brass and steel planchets" width="375" src="images/planchets.png">
</p>

The blanking punch is crafted from a steel ingot, three steel plates and a shaft. Copper, iron, gold, brass and steel coins are included. Steel has
to come from another mod, such as TFMG, whose Heavy Plate is the steel sheet.

Coins carry the design and the signature, so forgeries don't stack with the original and a Create List Filter with *Respect Data* rejects them. Don't go
by the name in the tooltip alone, as names can change hands.

## Settings

`blanking.planchets_per_sheet` in the server config sets how many planchets come from one sheet, 4 by default.

## Adding materials

Add `data/<namespace>/minting/material/<name>.json` to a data pack:

```json
{
  "name": { "translate": "item.example.coin.zinc" },
  "ingredient": { "tag": "c:plates/zinc" },
  "texture": "example:item/coin/zinc",
  "light": 15527148,
  "dark": 5069144,
  "planchets_per_sheet": 2
}
```

`planchets_per_sheet` is optional and overrides the server config. The planchet is called "Zinc Planchet" after the file name, unless a resource pack
translates `planchet.<namespace>.<name>`.

New materials go through the same steps. To change the steps between blanking and striking, add a `create:sequenced_assembly` recipe named
`minting:finishing/<namespace>/<name>`. [This one](src/gametest/resources/data/minting/recipe/finishing/minting_gametest/token.json) only presses the planchet once.
