Overhauls the vanilla brewing stand with pack-defined potion formulas. Pack makers choose the effect, form, ingredients, levels, duration and number of bottles per batch.<br>

<span style="color:#d6a100">**AI usage disclaimer:** This mod was developed with AI-agent assistance using [this agent workflow](https://github.com/mahghuuuls/minecraft-1.12.2-mod-agent-workflow). The project owner reviewed the work during development.</span>

## Brewing stand tabs

The stand starts with an empty recipe book. Even vanilla ingredients need a formula before they can be brewed. Each stand holds its own supplies and finished potions. In multiplayer, anyone with access to that stand can contribute ingredients, brew a batch or collect the bottles.

### Brew

Choose a bottle form at the top of the screen: **Drinkable**, **Splash** or **Lingering**. Brew lists the formulas that the stand can pay for in that form, including the empty bottles. The arrows beside a formula let you compare its affordable levels. Hover over the row to check the cost, then click it to open the batch preview.

![Fire Resistance I preview showing a three-minute drinkable potion, one magma cream, three empty bottles and the Brew 3 potions button](https://raw.githubusercontent.com/mahghuuuls/material-alchemy/main/docs/images/brew.png)

Here, **Brew 3 potions** spends one magma cream and three glass bottles. All three bottles go straight to Output. If another player removes enough stock that the stand can no longer pay, the button dims. Hover over it to see which ingredients are short. A batch also needs room for its entire yield. Free up Output space and you can try again with the same supplies.

### Items

The 54 slots above your inventory hold the stand's shared stock. Move your ingredients and empty glass bottles here before opening Brew. Items can stay in the stand between visits, and a hopper can keep it supplied. A player chooses when to brew.

![Items tab with magma cream, glass bottles and other brewing materials in the shared stock above the player inventory](https://raw.githubusercontent.com/mahghuuuls/material-alchemy/main/docs/images/items.png)

### Output

Finished bottles wait in a separate 54-slot inventory. You can shift-click a potion into your inventory, leave bottles for another player or collect them with a hopper. If two players try to brew with the last set of ingredients, the stand charges once and produces one batch.

![Output tab holding the three Fire Resistance potions made in the batch above](https://raw.githubusercontent.com/mahghuuuls/material-alchemy/main/docs/images/output.png)

### Recipes

Search by effect name to see every configured formula for that effect, even at an empty stand. If a pack offers two ways to make drinkable Fire Resistance, both appear here. Use the arrows beside each formula to choose a level. Hover over the row to see the batch yield, duration and full ingredient bill.

![Blaze Distillate II tooltip showing a red 0/1 beside Blaze Rod and green stock counts beside Glowstone Dust and Glass Bottle](https://raw.githubusercontent.com/mahghuuuls/material-alchemy/main/docs/images/recipe-cost.png)

In this pack's **Blaze Distillate II** recipe, the red `0/1` beside Blaze Rod means one more rod is needed. The green `24/3` beside Glass Bottle means the stand has 24 bottles and will use three. Hold Shift and scroll the mouse wheel to read a long bill.

The preview and bottle tooltip use the same duration. For splash potions, **Direct hit** is the duration on the target you hit. Nearby targets can receive less. For lingering potions, **Effect per application** is the duration one cloud application grants. The cloud can apply it again while a target stands inside. Healing and other instant effects show **Instant**.

## Configure brewing formulas

Place one JSON file per formula in `config/materialalchemy/formulas/` and restart the game or server. In multiplayer, the server supplies the catalog. Save this complete example as `fire_resistance.json` to add the drinkable batch pictured above.

```json
{
  "id": "example:fire_resistance",
  "name": "Fire Resistance",
  "effect": "minecraft:fire_resistance",
  "form": "drinkable",
  "baseCost": { "minecraft:magma_cream": 1 },
  "formCost": {},
  "potency": { "level": 1, "cost": {} },
  "duration": { "ticks": 3600, "cost": {} },
  "yield": 3
}
```

- **`id` and `name`** give the formula a unique identifier and the name players see. Use a distinct formula ID and name for an alternative recipe such as Blaze Distillate.
- **`effect` and `form`** select one registered potion effect and one bottle form. A splash or lingering version gets its own file and can have its own price and yield.
- **`baseCost` and `formCost`** list item IDs and quantities paid once per batch. For example, a splash formula can add one gunpowder in `formCost`. The stand also charges one empty glass bottle per finished potion automatically.
- **`potency` and `duration`** set the available levels and the duration shared by all levels of that formula. The example lasts 3,600 ticks, or three minutes. For an instant effect, omit `duration`.
- **`yield`** is the number of identical bottles produced in one brew. The stand checks how many will fit using the finished potion's actual stack limit.

### Share levels and durations

To offer levels I and II at different prices, save these reusable entries in `config/materialalchemy/tiers.json`:

```json
{
  "potency": {
    "basic": { "level": 1, "cost": {} },
    "strong": { "level": 2, "cost": { "minecraft:glowstone_dust": 1 } }
  },
  "duration": {
    "three_minutes": { "ticks": 3600, "cost": {} }
  }
}
```

In the Fire Resistance formula, replace the value of `potency` with `["basic", "strong"]` and the value of `duration` with `"three_minutes"`. Level II now costs one extra glowstone dust per batch. Both levels still make three bottles and last three minutes. The effect itself determines what the higher level does.

If a formula is missing from Recipes, check the game or server log for its ID and the reason it failed. A bad ingredient or tier reference disables the affected formula. Other valid formulas stay available.

## Optional mod interactions

- **Potion Effect Tweaks** can change what potency does. With its Fire Resistance scaling enabled, Fire Resistance I reduces fire and lava damage, and level V reduces them further.
- **Only So Many Potions** applies its configured limits when players use the finished potions. For example, a blocked drink stays in the player's inventory when they reach their effect cap. A thrown splash bottle is spent and can still affect an eligible target beside them.
- **Potion Core** effects can be used in formulas by their registered IDs. For example, install Potion Core to supply the effect for a formula using `potioncore:flight`.
- **PiTweaks** brewing stands carry over their stored items on upgrade. An unfinished brew is canceled and stored fuel charges are cleared. A separate brewing machine, such as the **Inspirations** cauldron, keeps its own recipes.

## Installation

Install Material Alchemy on the server and each client. The supported runtime is Cleanroom for Minecraft 1.12.2 with MixinBooter 12.6 or later. Material Alchemy stands on its own and can be installed alongside Material Enchanting and Material Qualities.

[Source code and configuration guide](https://github.com/mahghuuuls/material-alchemy#configure-a-stand) · [Report an issue](https://github.com/mahghuuuls/material-alchemy/issues)
