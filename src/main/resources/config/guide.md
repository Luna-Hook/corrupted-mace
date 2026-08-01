# Corruption Plugin — Configuration Guide

## Overview

The Corruption plugin adds a corruption mechanic to any item in Minecraft. Corrupted items have:
- **Time-limited lifespan** (configurable per item type, in days)
- **Enchantment restrictions** (blocklist, probability, or weighted modes)
- **Special property limits** (e.g. max block places, max armor equips)

The plugin has two modules:
- `corrupteditems/` — Core corruption module (always active)
- `corruptedsounds/` — Ambient sound module (disabled by default)

---

## Folder Structure

```
plugins/Corruption/
├── guide.md                          ← this file
├── corrupteditems/
│   ├── config.yml                    ← master config for items module
│   └── items/
│       ├── mace.yml                  ← one file per item type
│       └── elytra.yml
└── corruptedsounds/
    └── config.yml                    ← sounds module config
```

---

## corrupteditems/config.yml

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `enabled` | boolean | true | Master toggle |
| `default_corruption_duration_days` | int | 7 | Duration for items without explicit config |
| `scan_interval_ticks` | int | 1200 | Inventory scan interval (20 ticks = 1 sec) |
| `show_pickup_messages` | boolean | true | Message on pickup of corrupted item |

---

## Item Config Files (corrupteditems/items/*.yml)

Each file in this folder configures one material type.

### Basic Fields

```yaml
material: DIAMOND_PICKAXE    # Bukkit Material enum name (required)
enabled: true                  # Whether this item type can be corrupted
corruption_duration_days: 30  # How long before the item expires
```

### Enchantment Modes

Three modes are available, set via `enchantments.mode`:

#### Mode: blocklist (simple)

```yaml
enchantments:
  mode: blocklist
  blocked:
    - MENDING
    - UNBREAKING
```

Simply blocks specific enchantments. All unlisted enchants pass through.

---

#### Mode: probability (per-enchantment chance)

```yaml
enchantments:
  mode: probability
  rules:
    MENDING:
      probability: 0.0                         # 0% chance (always blocked)
    UNBREAKING:
      allowed: true
      probability: 0.5                         # 50% chance to work
      max_level: 3
      min_level: 1
    default:
      allowed: true
      probability: 1.0                         # all other enchants always work
```

Each rule can have:
| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `allowed` | boolean | true | Whether this enchant can ever appear |
| `probability` | double | 1.0 | Chance (0.0 - 1.0) this enchant passes |
| `min_level` | int | 1 | Minimum allowed level |
| `max_level` | int | 2147483647 | Maximum allowed level |
| `level_probabilities` | map | {} | Weighted level selection |

Level probabilities example:
```yaml
UNBREAKING:
  probability: 1.0
  max_level: 3
  level_probabilities:
    1: 0.5    # 50% chance of level 1
    2: 0.3    # 30% chance of level 2
    3: 0.2    # 20% chance of level 3
```

---

#### Mode: weighted (pool-based enchant selection)

```yaml
enchantments:
  mode: weighted
  pools:
    - weight: 50
      name: "common"
      min_enchantments: 1
      max_enchantments: 2
      enchants:
        UNBREAKING:
          weight: 40
          max_level: 3
        EFFICIENCY:
          weight: 40
          max_level: 4
        FORTUNE:
          weight: 20
          max_level: 3
    - weight: 30
      name: "rare"
      min_enchantments: 1
      max_enchantments: 1
      enchants:
        MENDING:
          weight: 50
          max_level: 1
        SILK_TOUCH:
          weight: 50
          max_level: 1
```

When a weighted item is enchanted, the plugin:
1. Selects a pool (random, weighted by `weight`)
2. Selects N enchants from the pool (between `min_enchantments` and `max_enchantments`, weighted by each enchant's `weight`)
3. Replaces the vanilla enchantment result entirely

---

### Special Properties

Special properties allow you to limit how many times an item can be used in specific ways. When the limit is reached, the item is consumed by the corruption.

All properties are optional — set them in the `special:` section:

```yaml
special:
  max_place_count: 64      # Blocks: how many times this block can be placed
  max_equip_count: 50      # Armor: how many times it can be equipped/unequipped
  max_use_count: 500       # Tools/Weapons: how many uses (attacks, breaks)
  max_eat_count: 20        # Food: how many times it can be eaten
  max_shot_count: 100      # Bows/Crossbows: how many arrows can be shot
  max_fish_count: 30       # Fishing Rods: how many casts
  max_shear_count: 40      # Shears: how many times used
```

#### Complete Example (Diamond Pickaxe)

```yaml
material: DIAMOND_PICKAXE
enabled: true
corruption_duration_days: 30
enchantments:
  mode: probability
  rules:
    MENDING:
      probability: 0.0
    UNBREAKING:
      probability: 0.5
      max_level: 3
    default:
      probability: 1.0
special:
  max_use_count: 500
```

---

## corruptedsounds/config.yml

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `enabled` | boolean | false | Master toggle |
| `interval_ticks` | int | 200 | Ticks between sound events (20 = 1 sec) |
| `sounds` | list of strings | [...] | Bukkit Sound enum names |
| `volume_min` | double | 0.3 | Minimum volume (0.0 - 1.0) |
| `volume_max` | double | 0.8 | Maximum volume |
| `pitch_min` | double | 0.6 | Minimum pitch (0.5 - 2.0) |
| `pitch_max` | double | 1.4 | Maximum pitch |
| `spawn_radius_min` | int | 5 | Min distance from player (blocks) |
| `spawn_radius_max` | int | 20 | Max distance from player |

Plays random sounds from the list at random positions around each online player. No chat messages — purely ambient.

---

## Commands

| Command | Permission | Description |
|---------|-----------|-------------|
| `/corruption` | — | Show help |
| `/corruption reload` | corruption.reload | Reload all item configs |
| `/corruption give <player> <material> [days]` | corruption.give | Give a corrupted item |
| `/corruption check` | corruption.check | Show corruption info for held item |
| `/corruption guide` | corruption.guide | Generate this guide in config folder |
| `/corruption sounds reload` | corruption.sounds.reload | Reload sounds config |

---

## Adding New Items

1. Create a new `.yml` file in `corrupteditems/items/` (e.g. `diamond_sword.yml`)
2. Set `material: DIAMOND_SWORD`
3. Configure duration, enchantment mode, and special properties
4. Run `/corruption reload`
5. Any DIAMOND_SWORD picked up or crafted will now be corrupted

---

## Backward Compatibility

Items corrupted by the old `CorruptedMace` plugin (v1.x) are automatically migrated on first load. Old PDC keys (`corruptedmace:*`) are detected and converted to the new `corruption:*` namespace.
