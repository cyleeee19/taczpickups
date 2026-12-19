# TaCZ Pickups — User & Config Guide

**TaCZ Pickups** (`taczpickups`) replaces Timeless and Classics Zero's (TaCZ) per-caliber ammo crafting loop with an arcade-style, gun-bound ammo system powered by universal **Ammo Pickups** and craftable, melee-recharged **Ammo Boxes** with customizable buffs.

---

## 1. Core Mechanics

### Gun-Bound Reserve Ammo
- Every TaCZ gun stores its own reserve ammo directly on the gun item instead of pulling individual caliber items from your inventory.
- **Initial Ammo:** The first time a gun enters a player's inventory, it is seeded once with:
  - **1 full magazine** loaded in the gun, plus
  - **2 reserve magazines** for standard guns, **1 reserve magazine** for **mgs** and **3 reserve magazines** for **pistols**.
- Guns that normally use `INVENTORY` feed mode are automatically converted to reload from their gun-bound reserve.
- Because individual ammo items are no longer needed, `tacz:ammo` and `tacz:ammo_box` items are hidden from Creative tabs and JEI, and all ammo / `tacz:ammo_box` crafting recipes are removed from vanilla crafting, TaCZ workbenches, third-party gunpack workbenches, and JEI.

---

### Ammo Pickups (`taczpickups:ammo_pickup`)
Universal ammo drops that refill whichever TaCZ gun you are currently holding:
- **How to obtain:** All mobs have a **50%** base chance to drop an Ammo Pickup when killed (scaled by the killer's `taczpickups:ammo_pickup_drop_chance` attribute).
- **How to use:** Hold a TaCZ gun in your main hand and walk over a dropped Ammo Pickup.
- **Behavior:**
  - Pickups are consumed directly into the held gun's reserve ammo.
  - Refills **`0.5` magazines** (rounded up) per pickup by default, capped at the gun's maximum reserve.
  - If your held gun's reserve is already full (or you are not holding a gun), the pickup remains on the ground.
  - Shows a brief **`+N ammo`** flash above the TaCZ ammo HUD and plays a metallic reload sound.
  - Each dropped pickup displays a random TaCZ ammo model for visual variety (stored in `DisplayAmmoId` NBT).

---

### Ammo Boxes (`taczpickups:ammo_box`)
Reusable, hotbar-refilling supply boxes that also grant a tier-specific effect when used.

#### Using & Recharging an Ammo Box
1. **Right-click** an Ammo Box to activate it:
   - Refills the **first 3 guns** in your hotbar (left-to-right; configurable via attribute) by the box's `refill_magazines` multiplier (rounded up, capped at each gun's max reserve).
   - Executes the box's configured commands (e.g. `cattributes` buffs, cleanses, item drops) and applies the **Ammo Box Empowered** HUD indicator if `buff_duration_seconds > 0`.
   - Places **all** Ammo Boxes in your inventory into the **recharging** state and applies the **Ammo Box Recharging** HUD effect for the used box's cooldown duration.
2. **Recharging Conditions:**
   - **Time Cooldown:** Wait for the box's `cooldown_seconds` timer to finish (plays a respawn anchor charge sound when complete).
   - **Melee Requirement:** Deal at least `required_melee_damage` in a **single direct melee attack** (`PLAYER_ATTACK`) while the box is recharging (plays a trident return sound when satisfied).
   - **Both** conditions must be met before the box can be used again.
   - If the time cooldown finishes while the melee requirement is still pending, the Ammo Box item renders a translucent white overlay in your inventory/hotbar as a visual reminder.
   - Attempting to right-click a recharging box plays a shield block sound and fails.

---

## 2. Default Ammo Boxes & Crafting Recipes

All 6 default Ammo Boxes are crafted in a 3×3 crafting table using wooden planks in a **U-shape**, `#forge:tools/swords` in the center, and the box's tier material in the top-middle slot:

```text
[ Plank ] [ Material ] [ Plank ]
[ Plank ] [  Sword   ] [ Plank ]
[ Plank ] [  Plank   ] [ Plank ]
```
*(Plank = `#minecraft:planks`, Sword = `#forge:tools/swords`)*

| Ammo Box (`BoxId`) | Top-Middle Material | Refill (Mags) | Cooldown | Melee Req. | Buff Duration | Effect |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **Copper** (`copper`) | `#forge:ingots/copper` | `1.25` | `20s` | `6.0` | — | Increases reload speed of next reload by **+50%**. |
| **Iron** (`iron`) | `#forge:ingots/iron` | `1.25` | `20s` | `6.0` | `10s` | Increases movement speed by **+25%** for **10s**. |
| **Gold** (`gold`) | `#forge:ingots/gold` | `1.5` | `20s` | `9.0` | — | Drops an **Ammo Pickup** at your feet. |
| **Amethyst** (`amethyst`) | `#forge:gems/amethyst` | `1.5` | `20s` | `9.0` | `10s` | Multiplies melee damage by **x1.5** while falling for **10s**. |
| **Diamond** (`diamond`) | `#forge:gems/diamond` | `2.0` | `20s` | `14.0` | `6s` | Cleanses all negative effects and restores **2 HP/s** for **6s**. |
| **Netherite** (`netherite`) | `#forge:ingots/netherite` | `2.5` | `20s` | `18.0` | — | Increases life steal by **+50%** (capped at **30 HP/s**) for the next shot. |

> **Note:** The default buff commands use **C_attributes** (`cattributes`). Make sure `cattributes` is installed if using the default box configs.

---

## 3. Status Effects

Both effects are pure HUD/inventory indicators (no particles, visible on HUD, and **cannot be cleared with milk**):

| Effect ID | Display Name | Category | Purpose |
| :--- | :--- | :--- | :--- |
| `taczpickups:ammo_box_cooldown` | **Ammo Box Recharging** | Neutral | Tracks remaining time cooldown after using an Ammo Box. |
| `taczpickups:ammo_box_buff` | **Ammo Box Empowered** | Beneficial | Tracks remaining duration of an active timed Ammo Box buff (scaled by `ammo_box_buff_duration_multiplier`). |

---

## 4. Player Attributes

All attributes are registered on players and synced to the client (so item tooltips update live):

| Attribute ID | Default | Range | Description |
| :--- | :---: | :---: | :--- |
| `taczpickups:ammo_box_gun_refills` | `3` | `0` – `1024` | Number of hotbar guns (left-to-right) refilled when using an Ammo Box (floored to int). |
| `taczpickups:ammo_box_buff_duration_multiplier` | `1.0` | `0.0` – `1024.0` | Multiplies `buff_duration_seconds` (for `Ammo Box Empowered`) and `{duration}` / `{duration:N}` / `{duration_int}` placeholders. |
| `taczpickups:ammo_box_buff_effect_multiplier` | `1.0` | `0.0` – `1024.0` | Multiplies `{effect:N}` / `{effect_int:N}` placeholders in Ammo Box commands and tooltips. |
| `taczpickups:pickup_refill_magazines` | `0.5` | `0.0` – `1024.0` | Magazines of reserve ammo granted per Ammo Pickup. |
| `taczpickups:pickup_radius` | `1.0` | `0.0` – `64.0` | Pickup range for Ammo Pickups. Values `> 1.0` magnetically pull/consume nearby pickups within that radius; `0.0` disables picking up Ammo Pickups. |
| `taczpickups:ammo_pickup_drop_chance` | `0.5` | `0.0` – `64.0` | Chance for killed mobs to drop an Ammo Pickup (`0.5` = 50%). Values `> 1.0` guarantee `floor(value)` drops plus the fractional chance for an extra pickup. |

Example attribute modification via vanilla command:
```mcfunction
/attribute @s taczpickups:ammo_box_buff_duration_multiplier base set 1.5
/attribute @s taczpickups:ammo_box_buff_effect_multiplier base set 2.0
```

---

## 5. Commands

Requires permission level **2** (OP / command block):

- **`/taczpickups reload`**  
  Reloads all YAML Ammo Box definitions from disk and syncs them to all connected players.
- **`/taczpickups give <targets> <box_id>`**  
  Gives the specified Ammo Box (with autocomplete for all loaded `box_id`s) to the target player(s).

---

## 6. Customizing & Adding Ammo Boxes (YAML Config)

### Config Location & Syncing
- Ammo Box definitions are loaded from:
  ```text
  config/taczpickups/ammo_boxes/*.yaml   (or *.yml)
  ```
- If the directory does not exist or contains no YAML files, the 6 default configs are generated automatically.
- On multiplayer servers, the server's definitions (names, tooltips, visuals, stats) are automatically synced to clients on login and on `/taczpickups reload`.

### YAML Schema Reference

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `id` | string | filename | Unique lowercase ID stored in `BoxId` NBT (used by `/taczpickups give` and recipes). |
| `sort_order` | int | `0` | Ordering in the TaCZ Pickups Creative tab (ascending, then by `id`). |
| `display_name` | string | `"<Id> Ammo Box"` | Item display name. |
| `name_color` | string / int | `null` (white) | Legacy color name (e.g. `"AQUA"`, `"LIGHT_PURPLE"`), hex string (`"#D87F56"`, `"0xD87F56"`), or RGB integer. |
| `refill_magazines` | float | `1.0` | Magazines of reserve ammo granted to each refilled hotbar gun. |
| `cooldown_seconds` | float | `15.0` | Time cooldown in seconds (`0` disables time cooldown). |
| `required_melee_damage` | float | `5.0` | Minimum single-hit melee damage required to recharge (`0` disables melee requirement). |
| `buff_duration_seconds` | float | `0.0` | Base duration (in seconds) for the **Ammo Box Empowered** HUD effect and `{duration}` placeholder. |
| `commands` | list of strings | `[]` | Commands executed silently as the player (permission level 2) when the box is used. |
| `extra_tooltip` / `extra_tooltips` | string or list | `[]` | Extra gray tooltip line(s) shown on the item. Supports the same scaling placeholders as `commands`. |
| `visuals.body_tint` | color | `"#727D6B"` | Hex/int RGB tint applied to the ammo box body (`tintIndex 0`). |
| `visuals.ring_tint` | color | `"#FFFFFF"` | Hex/int RGB tint applied to the upgrade ring (`tintIndex 1`). |
| `visuals.ring_texture` | ResourceLocation | `"tacz:item/ammo_box/upgrade_ring_iron"` | Texture path used for the upgrade ring on the baked 3D model (e.g. `"minecraft:block/emerald_block"`). |
| `visuals.glint` | boolean | `false` | Whether the item renders with an enchantment glint. |

### Command & Tooltip Placeholders
Placeholders work in both `commands` (formatted up to 4 decimal places) and `extra_tooltip` / `extra_tooltips` (formatted up to 2 decimal places):

| Placeholder | Result |
| :--- | :--- |
| `@s` / `{player}` | The using player (commands only). |
| `{duration}` | `buff_duration_seconds * ammo_box_buff_duration_multiplier` |
| `{duration:N}` | `N * ammo_box_buff_duration_multiplier` |
| `{duration_int}` | `round(buff_duration_seconds * ammo_box_buff_duration_multiplier)` |
| `{duration_int:N}` | `round(N * ammo_box_buff_duration_multiplier)` |
| `{effect:N}` | `N * ammo_box_buff_effect_multiplier` |
| `{effect_int:N}` | `round(N * ammo_box_buff_effect_multiplier)` |

### Example Custom Ammo Box (`config/taczpickups/ammo_boxes/emerald.yaml`)
```yaml
id: emerald
sort_order: 45
display_name: "Emerald Ammo Box"
name_color: "GREEN"
refill_magazines: 1.75
cooldown_seconds: 18
required_melee_damage: 10.0
buff_duration_seconds: 8
commands:
  - "effect give @s minecraft:absorption {duration_int} {effect_int:1} true"
extra_tooltip: "Grants Absorption for {duration}s (level scales by x{effect:1})."
visuals:
  body_tint: "#727D6B"
  ring_tint: "#FFFFFF"
  ring_texture: "minecraft:block/emerald_block"
  glint: true
```
After saving the file, run `/taczpickups reload` and `/taczpickups give @s emerald` to test it in-game.

---

## 7. Compatibility Notes (TaCZ, Gunpacks & JEI)
- **Third-Party Gunpacks:** All gunpacks work out of the box. Guns from any pack receive gun-bound reserve ammo, can be refilled by Ammo Pickups and Ammo Boxes, and have their ammo recipes automatically hidden from any custom gunpack workbenches.
- **JEI:** No JEI dependency is required. When JEI is installed, `tacz:ammo`, `tacz:ammo_box`, all ammo/ammo-box workbench & crafting recipes, and TaCZ's ammo lookup tabs (`GunAmmoQuery` / `AmmoQuery`) are automatically hidden.
- **Gun Data Integrity:** TaCZ's internal `CommonAmmoIndex` is left intact, so all gun ballistics, damage, muzzle velocity, and tooltips continue to work normally.

