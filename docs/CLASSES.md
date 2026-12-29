# Classes & Scaling Reference (`SkillsPro 26.2`)

Complete formula, stat, and YAML configuration reference for the three new **Minecraft 26.2** classes included in `SkillsPro-20.0.0.jar`.

All formulas are live-configurable in `plugins/SkillsPro/Skills/{vergil,dragoon,titan}.yml`.

---

## ⚡ Vergil (`vergil.yml`)

- **Archetype:** High-tempo spatial swordmaster with Concentration management
- **Primary Stats:** `INT`, `DEX`
- **Health Scaling:** `min(20 + (lvl / 2), 60)` (up to 30 hearts at Lv. 80+)
- **Energy System:** `concentration` · Max: `lvl + 25` · Regen: `%skills_max_energy% / 40`
- **BossBar:** `BLUE` `SEGMENTED_6` (`&3Concentration&8: &b%skills_skill_vergil_concentration_level%`)
- **Weapons:** `WOODEN_SWORD`, `STONE_SWORD`, `IRON_SWORD`, `GOLDEN_SWORD`, `DIAMOND_SWORD`, `NETHERITE_SWORD`

| Ability | Key | Req Lv | Max Lv | Energy | Cooldown | Scaling Formulas |
| :--- | :---: | :-: | :-: | :-: | :--- | :--- |
| `vergil-passive` | Passive | 0 | 3 | — | — | Gain: `4 + (lvl * 2)` · Loss: `max(6 - lvl, 2)` |
| `phantom-blade` | `R` | 1 | 5 | 2 | `max(2 - (lvl * 0.2), 1)` | Dmg: `4 + (lvl * 1.5) + (int * 0.25)` · Range: `25 + (lvl * 4)` · Blades: `min(3 + lvl, 6)` |
| `trick-action` | `Q` | 3 | 5 | 2 | `max(4 - (lvl * 0.4), 1)` | Range: `16 + (lvl * 4)` · Dist: `10 + (lvl * 2)` · Up: `5 + lvl` |
| `rapid-slash` | `LLR` | 5 | 5 | 5 | `max(7 - (lvl * 0.5), 3)` | Dmg: `3 + (lvl * 1.2) + (dex * 0.2)` · Dash: `1.6 + (lvl * 0.15)` · Hits: `3 + lvl` |
| `vertical-slash` | `FR` | 7 | 5 | 4 | `max(6 - (lvl * 0.4), 3)` | Dmg: `4 + (lvl * 1.5) + (dex * 0.2)` · Range: `2.5 + (lvl * 0.3)` · Idle: `6` |
| `judgement-cut` | `LR` | 10 | 5 | 6 | `max(6 - (lvl * 0.4), 2)` | Dmg: `6 + (lvl * 2.0) + (int * 0.35)` · Range: `18 + (lvl * 3)` · Radius: `3.5 + (lvl * 0.4)` |
| `mirage-edge-slash` | `FL` | 15 | 5 | 6 | `max(7 - (lvl * 0.5), 3)` | Dmg: `6 + (lvl * 2.0) + (int * 0.35)` · Dist: `14 + (lvl * 4)` · KB: `0.9 + (lvl * 0.15)` |
| `doppelganger` | `FS` | 20 | 5 | 10 | `max(25 - (lvl * 2), 12)` | Duration: `10 + (lvl * 3)s` · Dmg: `5 + (lvl * 1.5) + (int * 0.25)` · HP: `30 + (lvl * 10)` |
| `judgement-cut-end` | `LLLR` | 30 | 3 | 18 | `max(45 - (lvl * 5), 25)` | Dmg: `18 + (lvl * 6) + (int * 0.6)` · Radius: `10 + (lvl * 2)` |

---

## 🐉 Dragoon (`dragoon.yml`)

- **Archetype:** High-mobility aerial spear lancer built natively around Minecraft `26.2` Spears
- **Primary Stats:** `DEX`, `STR`
- **Health Scaling:** `min(20 + (lvl / 2), 56)` (up to 28 hearts)
- **Energy System:** `mana` · Max: `lvl + 25` · Regen: `1 + 0.06 * lvl`
- **Weapons:** `WOODEN_SPEAR`, `STONE_SPEAR`, `COPPER_SPEAR`, `IRON_SPEAR`, `GOLDEN_SPEAR`, `DIAMOND_SPEAR`, `NETHERITE_SPEAR`

| Ability | Key | Req Lv | Max Lv | Energy | Cooldown | Scaling Formulas |
| :--- | :---: | :-: | :-: | :-: | :--- | :--- |
| `dragoon-passive` | Passive | 0 | 3 | — | — | Momentum Gain: `10 + (lvl * 3)` |
| `piercing-javelin` | `R` | 1 | 5 | 3 | `max(3 - (lvl * 0.25), 1.5)` | Dmg: `5 + (lvl * 1.6) + (dex * 0.22)` · Range: `22 + (lvl * 4)` · Pierce: `min(2 + lvl, 6)` |
| `vaulting-leap` | `Q` | 3 | 5 | 3 | `max(5 - (lvl * 0.5), 2)` | Power: `1.2 + (lvl * 0.12)` · Height: `0.85 + (lvl * 0.08)` |
| `skewer-rush` | `LR` | 5 | 5 | 5 | `max(7 - (lvl * 0.5), 3.5)` | Dmg: `6 + (lvl * 1.8) + (str * 0.22)` · Dash: `1.55 + (lvl * 0.12)` · Range: `2.4 + (lvl * 0.2)` |
| `whirlwind-sweep` | `FL` | 8 | 5 | 6 | `max(8 - (lvl * 0.5), 4)` | Dmg: `5 + (lvl * 1.5) + (dex * 0.2)` · Bleed: `1.0 + (lvl * 0.4)` · Radius: `3.8 + (lvl * 0.4)` |
| `phalanx-guard` | `FR` | 12 | 5 | 5 | `max(10 - (lvl * 0.8), 5)` | Reduction: `min(55 + (lvl * 6), 85)%` · Counter: `5 + (lvl * 1.8) + (str * 0.2)` · Idle: `6` |
| `multi-thrust` | `LLR` | 16 | 5 | 7 | `max(9 - (lvl * 0.6), 4.5)` | Dmg/hit: `2.5 + (lvl * 0.8) + (dex * 0.14)` · Hits: `min(4 + lvl, 8)` · Reach: `4.2 + (lvl * 0.35)` |
| `dragonfall` | `LLLR` | 25 | 3 | 16 | `max(40 - (lvl * 5), 22)` | Dmg: `16 + (lvl * 5) + (str * 0.45) + (dex * 0.3)` · Radius: `8 + (lvl * 1.5)` |

---

## 💥 Titan (`titan.yml`)

- **Archetype:** Wind-charged aerial Mace bruiser with simulated Elytra-macing & shockwave crowd control
- **Primary Stats:** `STR`, `DEF`
- **Health Scaling:** `min(24 + (lvl / 2), 68)` (up to 34 hearts)
- **Energy System:** `mana` · Max: `lvl + 25` · Regen: `1 + 0.05 * lvl`
- **Weapon:** `MACE`

| Ability | Key | Req Lv | Max Lv | Energy | Cooldown | Scaling Formulas |
| :--- | :---: | :-: | :-: | :-: | :--- | :--- |
| `titan-passive` | Passive | 0 | 3 | — | — | Radius: `2.8 + (lvl * 0.6)` · Shockwave: `2.5 + (lvl * 1.0) + (str * 0.15)` · Fall Red: `min(70 + (lvl * 7), 90)%` |
| `wind-burst` | `R` | 1 | 5 | 3 | `max(3.5 - (lvl * 0.3), 1.5)` | Dmg: `4 + (lvl * 1.1) + (str * 0.15)` · Launch: `1.25 + (lvl * 0.08)` · Instant self-launch without looking down |
| `elytra-dive` | `Shift+R` / `FS` | 3 | 5 | 6 | `max(7 - (lvl * 0.6), 3.5)` | Dmg: `10 + (lvl * 2.5) + (str * 0.35)` · Radius: `3.8 + (lvl * 0.45)` · Speed: `1.5 + (lvl * 0.1)` |
| `gravity-well` | `Q` | 4 | 5 | 5 | `max(9 - (lvl * 0.6), 5)` | Radius: `7 + (lvl * 0.9)` · Dmg: `2 + (lvl * 0.8) + (str * 0.12)` · Pull: `0.62 + (lvl * 0.06)` |
| `armor-shatter` | `LR` | 7 | 5 | 6 | `max(8 - (lvl * 0.5), 4)` | Dmg: `7 + (lvl * 2.0) + (str * 0.3)` · Vulnerability: `+20 + (lvl * 4)%` for `4.5 + (lvl * 0.6)s` |
| `seismic-fissure` | `FL` | 11 | 5 | 6 | `max(8 - (lvl * 0.5), 4.5)` | Dmg: `7 + (lvl * 1.8) + (str * 0.28)` · Range: `10 + (lvl * 1.2)` · Knockup: `0.65 + (lvl * 0.05)` |
| `juggernaut-aegis` | `FR` | 15 | 5 | 6 | `max(14 - (lvl * 1.0), 8)` | Duration: `4 + (lvl * 0.7)s` · Reflect: `3.5 + (lvl * 1.2) + (def * 0.2)` |
| `tectonic-leap` | `LLR` | 19 | 5 | 8 | `max(5.5 - (lvl * 0.35), 3)` | Dmg: `9 + (lvl * 2.2) + (str * 0.35)` · Radius: `5.0 + (lvl * 0.6)` · Halved cooldown for aerial chaining |
| `cataclysm` | `LLLR` | 25 | 3 | 18 | `max(45 - (lvl * 5), 25)` | Dmg: `18 + (lvl * 5.5) + (str * 0.55)` · Radius: `9.5 + (lvl * 1.5)` |

---

## Source Locations

- **Vergil:** `src/main/java/org/skills/abilities/vergil/` (9 ability classes)
- **Dragoon:** `src/main/java/org/skills/abilities/dragoon/` (8 ability classes)
- **Titan:** `src/main/java/org/skills/abilities/titan/` (9 ability classes, including `TitanWindBurst.java` & `TitanElytraDive.java`)
- **Configs:** `src/main/resources/Skills/{vergil,dragoon,titan}.yml`
