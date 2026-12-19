## Carpet XTS Addition · Rule Documentation (English)

> All rules default to vanilla behavior. **They only take effect when explicitly enabled.**

---

## Category Reference

| Category       | Meaning                                                                                                 |
|----------------|---------------------------------------------------------------------------------------------------------|
| `XTS`          | Carpet XTS Addition rules                                                                               |
| `SURVIVAL`     | Gameplay-facing; expands what is possible in Survival mode                                              |
| `COMMAND`      | Command; add commands to Minecraft                                                                      |
| `EXPERIMENTAL` | Experimental; semantics and implementation may change between versions — test on a staging server first |
| `FEATURE`      | New Feature; add some new features to Minecraft                                                         |

---

## Rule List

### (Creative Flight) `creativeFlight`

Allows Survival mode players to fly like in Creative mode.

Equip an **elytra** and hold a **firework rocket** to take off. Fuel consumption is governed by
`creativeFlightFuelBase`. If you run out of fuel or aren't wearing an elytra, you fall immediately.

- Type: `boolean`
- Default: `false`
- Options: `false`, `true`
- Categories: `XTS`, `SURVIVAL`

---

### (Creative Flight Fuel Base) `creativeFlightFuelBase`

A firework rocket of duration (charge count) **N** provides `creativeFlightFuelBase × (2 + N)` game ticks (gt) of flight
fuel.

Examples (default base `10`):

- 1-charge rocket → 10 × 3 = **30 gt** (~1.5 s)
- 3-charge rocket → 10 × 5 = **50 gt** (~2.5 s)

- Type: `int`
- Default: `10`
- Categories: `XTS`, `SURVIVAL`

---

### (Creative Flight Fall Has Damage) `creativeFlightFallHasDamage`

> This rule is **not** about granting fall-damage immunity while flying.

Controls whether falling from height still deals fall damage under creative flight.

- `true` (default): after creative flight ends, fall damage is applied as normal
- `false`: fall damage is not dealt when flight ends — note that this does **not** grant immunity to any other source of
  damage

Best used together with `creativeFlight`.

- Type: `boolean`
- Default: `true`
- Options: `false`, `true`
- Categories: `XTS`, `SURVIVAL`

---

### (Fake Player Control) `fakePlayerControl`

> Ported from the [`player control`](https://github.com/XiaotianNB666/playercontrol) mod

Controls who is allowed to control fake players.

#### When enabled

`/player <player> control` lets you take control of a fake player (real-player control has some issues).

- Type: `String`
- Default: `false`
- Options: `false`, `0`, `1`, `2`, `3`, `4`, `ops`
- Categories: `XTS`, `EXPERIMENTAL`

---

### (TP Command Collection) `tpCommandCollection`

Enable tp-related commands like `/tpa` `/home` `/sethome` `/delhome` `/back` *(Maybe completed)*

- Type: `String`
- Default: `false`
- Options: `false`, `0`, `1`, `2`, `3`, `4`, `ops`
- Categories: `XTS`, `COMMAND`

---

### (Better Armor Trims) `betterArmorTrims`

~~Make armor trims great again.~~

Piglins will not attack players wearing **gold-trimmed** armor.

- Type: `boolean`
- Default: `true`
- Options: `false`, `true`
- Categories: `XTS`, `SURVIVAL`

---

### (Reload Command Reload Server Properties) `reloadServerProperties`

Using '/reload' command can reload most of the properties in 'server.properties'.

- Type: `boolean`
- Default: `true`
- Options: `false`, `true`
- Categories: `XTS`, `COMMAND`, `FEATURE`

---

### (Restart Server Command) `restartServerCommand`

Add '/restart' command.

Only works in dedicated server.

- Type: `String`
- Default: `false`
- Options: `false`, `0`, `1`, `2`, `3`, `4`, `ops`
- Categories: `XTS`, `COMMAND`

---

### (Restart Server Script Path) `restartServerScriptPath`

Path to the restart script.

Warning: Make sure the script path you enter here is **TRUSTWORTHY**!

- Type: `String`
- Default: `none`
- Options: `none`
- Categories: `XTS`

---

### (Enable Sections) `enableSections`

> Sections are this mod's framework for **overriding rules by area**: you define a region in the world, and certain Carpet rules take a different value **only inside that region**, while the global rule value still applies outside.

When enabled, unlocks the `/section` command for creating and managing sections and setting per-section rule overrides.

- Type: `boolean`
- Default: `false`
- Options: `false`, `true`
- Categories: `XTS`, `EXPERIMENTAL`

---

## Sections

> Sections are controlled by the `enableSections` master switch. While it is off, `/section` is unavailable.

### Core Concepts

- **Section**: a spatial region in a world, with a unique name, shape, dimension and render colour.
- **Shapes**:
    - `aabb`: axis-aligned box, defined by two opposite corners `from` and `to`;
    - `sphere`: sphere, defined by a centre `center` and a `radius`.
- **Dimension**: a section only applies to the dimension it was created in.
- **Priority**: lower value means higher priority. Currently, sections created by command always have priority `10` (no command to change it; with the overlap rule below, same-point conflicts normally cannot happen).
- **Overlap limit**: a new section must not share any volume with an existing section in the same dimension (box–sphere intersection counts), otherwise it fails with `Section overlaps an existing section`.
- **Rule override**: only registered rules can be overridden per section. Unset rules fall back to the global Carpet rule value.

### Section Rules Available

Only rules that have been **registered** can be overridden per section. Built-in support:

| Rule             | Description                                            |
|------------------|--------------------------------------------------------|
| `creativeFlight` | Override the creative-flight switch inside the section |

> When **carpet-tis-addition** is installed, an extra TIS rule is registered:
>
> | Rule                  | Description                                            |
> |-----------------------|--------------------------------------------------------|
> | `observerNoDetection` | Make observers ignore block changes inside the section |

### `/section` Command

> Requires `enableSections` to be `true`. `create`, `remove`, `render`, setting rules and `refresh all` require permission level (default `2`). `list`, `info`, querying rules and `refresh` are available to everyone.

| Command                                                   | Description                                                    |
|-----------------------------------------------------------|----------------------------------------------------------------|
| `/section create aabb <name> <from> <to> [color]`         | Create a box section (corners are auto-normalised)             |
| `/section create sphere <name> <center> <radius> [color]` | Create a sphere section (radius 0.1~100000)                    |
| `/section remove <name>`                                  | Delete a section and its rule overrides                        |
| `/section list`                                           | List all sections and their shapes                             |
| `/section info <name>`                                    | Show a section's shape, dimension, render state and rules      |
| `/section render`                                         | Show the active render count for the current player            |
| `/section render <name> on\|off`                          | Toggle rendering for a section (per player; requires a player) |
| `/section render <name> color <color>`                    | Change a section's render colour (requires a player)           |
| `/section rule <name> <rule> [value]`                     | Query or set a rule override (omit value to query)             |
| `/section refresh`                                        | Refresh section rendering for the current player               |
| `/section refresh all`                                    | Reload rendering for all players                               |

- `name` must be a single word (no spaces). `from`/`to`/`center` are coordinate arguments and support relative syntax like `~ ~ ~`.
- `color` uses Minecraft's colour argument (e.g. `red`, `blue`).
- Default render colour is `0x40FFFFFF` (semi-transparent white, ARGB).
- A section's dimension is always the creator's current dimension.
- Common errors: `Section already exists`, `Section not found`, `Rule not found`, `Section overlaps an existing section`, `This command can only be used by a player`.

### Data Storage

- Section shapes are saved with the world (in `SectionSavedData` in the overworld).
- Rule overrides are stored in `<world>/sections/<name>.conf`, one `rule=value` per line:

```properties
creativeFlight=true
```

- Values are parsed as `true/false` → integer → double → string.
- The `.conf` file can be edited by hand; check it with `/section rule <name> <rule>`. `/section refresh all` only refreshes rendering and does **not** reload the config.
- Removing a section with `/section remove` also removes its rule overrides.

### Example

Create an area at spawn where creative flight is always allowed:

```mcfunction
/carpet enableSections true
/section create aabb spawn ~-10 ~ ~-10 ~10 ~20 ~10 blue
/section rule spawn creativeFlight true
/section render spawn on
```

Outside the section, `creativeFlight` still follows the global rule (off by default).
