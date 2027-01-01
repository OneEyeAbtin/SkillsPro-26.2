# Elite 5 Classes, Scaling, Mythic Gear & Dungeons Reference (`SkillsPro 26.2`)

Complete reference for all **5 Elite Endgame Classes** (`Vergil`, `Dante`, `Rei Ayanami`, `Ornstein`, `Sauron`), their **Lv.1 → Lv.100** balanced scaling formulas, live **Elite BossBar Meters**, **Mythic Weapons** (with `-50%` cooldowns & signature secondary-hit AoEs), **20 Trimmed Elite Armor Sets**, **Soul Economy**, and **5-Tier Ready-to-Play Dungeons**.

All class formulas are live-configurable in `plugins/SkillsPro/Skills/{Vergil,Dante,Rei,Dragoon,Titan}.yml`.

> **Unlock Cost:** All 9 Standard Classes are **Free (`0 Souls`)**. Each of the **Elite 5** costs **`3,000 Souls`** to unlock, with Mythic Weapons at **`5,000 Souls`** and Elite Armor pieces at **`1,500 Souls/piece`** (`6,000 Souls` per full 4-piece set).

---

## ⚡ 1. Vergil (`Vergil.yml`) — *Devil May Cry*

- **Primary Stats:** `INT`, `DEX` · **Max HP:** `min(20 + (lvl / 2), 60)` · **Weapons:** Swords (`Diamond` **Yamato**)
- **Elite Meter (`Concentration`):** Live tiered BossBar (`Lv.0 → Lv.3 MAX MOTIVATION`); builds on sword hits & calmly walking near hostile mobs (`+3%/s`).
  - **Lv.3 MAX:** `+18% → +32%` damage (scales Lv.1→100), Speed II, Haste II, and `18%–30%` proc chance for a **cyan X-slash Motivation Cut** (`+4 → +7` follow-up dmg).
- **Mythic Weapon (`Yamato` — `DIAMOND_SWORD`, Netherite stats, `+9.5 Dmg`, `-50% CD`):** Secondary hit unleashes a **`4.5m` Spatial Judgement Rift** slicing all nearby enemies for 100% weapon hit damage.
- **4-Piece Armor (`Dark Slayer Coat` — Diamond, `SILENCE + QUARTZ` trim, Netherite base stats):** Speed II, Haste I, `+10%` crit, **3rd-Hit Mirage Barrage** (`3` glowing cyan blades, `+8` follow-up + `6` splash), **Yamato Parry** (`12s` CD, `-50%` hit + `8` counter-slash), `-60%` Concentration loss on hit.

| Ability | Key | Req Lv | Energy | Cooldown | Scaling Highlights (Balanced Lv.1→100) |
| :--- | :---: | :-: | :-: | :--- | :--- |
| `phantom-blade` | `R` / `Shift+R` | 1 | 2 | `max(2 - lvl*0.2, 1)` | `3.2 + lvl*1.1 + int*0.2 + L*0.04` · up to `8` blades |
| `trick-action` | `Q` | 3 | 2 | `max(4 - lvl*0.4, 1)` | Air Trick blink `16–36m` (locked to Swords) |
| `rapid-slash` | `LLR` | 5 | 5 | `max(7 - lvl*0.5, 3)` | `2.2 + lvl*0.9 + dex*0.16 + L*0.03` · up to `9` hits |
| `vertical-slash` | `FR` | 7 | 4 | `max(6 - lvl*0.4, 3)` | `3.2 + lvl*1.2 + dex*0.16 + L*0.06` · Upper / Helm Breaker |
| `judgement-cut` | `LR` | 10 | 6 | `max(6 - lvl*0.4, 2)` | `4.8 + lvl*1.5 + int*0.26 + L*0.08` · 3× Perfect Chain |
| `mirage-edge-slash` | `FL` | 15 | 6 | `max(7 - lvl*0.5, 3)` | `4.8 + lvl*1.5 + int*0.26 + L*0.08` · `14–34m` wave |
| `doppelganger` | `FS` | 20 | 10 | `max(25 - lvl*2, 12)` | `4.0 + lvl*1.2 + int*0.2 + L*0.05` · `10–25s` shadow clone |
| `judgement-cut-end` | `LLLR` | 30 | 18 | `max(45 - lvl*5, 25)` | `14 + lvl*4.5 + int*0.45 + L*0.16` · `10–16m` arena freeze |

---

## 🔥 2. Dante (`Dante.yml`) — *Devil May Cry*

- **Primary Stats:** `STR`, `DEX` · **Max HP:** `min(22 + (lvl / 2), 64)` · **Weapons:** Swords (**Rebellion, Devil Greatsword**)
- **Elite Meter (`DMC Style Rank`):** Live BossBar (`D → C → B → A → S → SS → SSS`); gentle cooldown-gated loss (`-3%` / `-1.5%` in Devil Trigger armor, `2.5s` CD).
  - **`SSS` Style:** `+25% → +45%` damage, Speed II, Strength I, `+4 → +7` Energy refund/hit, and `32%` chance for visible **Ebony & Ivory Twin Ricochet** (`+4 → +8` dmg).
- **Mythic Weapon (`Rebellion, Devil Greatsword` — `NETHERITE_SWORD`, `+14.5 Dmg`, `-2.9` heavy swing, `+0.75` reach, `+65%` sweep, `-50% CD`):** Secondary hit unleashes a **`5.5m` 140° Crimson Crescent Arc** + **14% Greatsword Lifesteal** (capped `1.5♥` per charged cleave).
- **4-Piece Armor (`Devil Trigger Regalia` — Netherite, `SILENCE + REDSTONE` trim):** Blazing 22-point Devil Trigger Wings, Speed I, Strength I, Fire Resistance, & **Sin Devil Burst** below `35% HP` (`45s` CD, `+2.5♥` heal + `14` AoE hellfire nova).

| Ability | Key | Req Lv | Energy | Cooldown | Scaling Highlights |
| :--- | :---: | :-: | :-: | :--- | :--- |
| `ebony-ivory` | `R` | 1 | 2 | `max(2.2 - lvl*0.25, 1.0)` | `2.5 + lvl*0.8 + dex*0.14 + L*0.03` · up to `9` shots |
| `trickster-dash` | `Q` | 3 | 2 | `max(4.0 - lvl*0.45, 1.5)` | Crimson dash / midair Sky Star (locked to Swords) |
| `stinger` | `LR` | 5 | 5 | `max(6.0 - lvl*0.5, 2.5)` | `6.5 + lvl*1.8 + str*0.28 + L*0.10` · spiral drill thrust |
| `drive` | `FL` | 8 | 6 | `max(7.0 - lvl*0.5, 3.0)` | `5.5 + lvl*1.6 + str*0.24 + L*0.09` · up to `4` shockwaves |
| `royal-guard` | `FR` | 11 | 5 | `max(8.0 - lvl*0.6, 4.0)` | `75–95%` block + explosive Royal Release counter |
| `million-stab` | `LLR` | 15 | 6 | `max(7.5 - lvl*0.55, 3.5)` | `2.4 + lvl*0.75 + dex*0.15 + L*0.03` · up to `11` thrusts |
| `sword-formation` | `FS` | 20 | 9 | `max(22 - lvl*2, 10)` | `4.5 + lvl*1.4 + str*0.22 + L*0.07` · orbiting Devil Swords |
| `sin-devil-trigger` | `LLLR` | 30 | 18 | `max(45 - lvl*5, 25)` | `20 + lvl*6 + str*0.55 + dex*0.3 + L*0.22` · 5-wave Judgment |

---

## 🔱 3. Rei Ayanami (`Rei.yml`) — *Neon Genesis Evangelion*

- **Primary Stats:** `INT`, `DEX` · **Max HP:** `min(22 + (lvl / 2), 62)` · **Weapon:** `TRIDENT` (**Spear of Longinus** — vanilla charge disabled!)
- **Elite Meter (`Eva-00 Sync Ratio`):** Live BossBar (`0% → 100%`).
  - **`≥30%`:** Passive **A.T. Field** cuts incoming hits by `12–28%` with a visible golden octagon flash.
  - **`≥90%` MAX:** `+15% → +30%` damage, Speed II, and `+2 → +5` bonus A.T. Field piercing damage per Trident strike.
- **Mythic Weapon (`Spear of Longinus` — `TRIDENT`, `+9.5 Dmg`, `+1.25` reach, `-50% CD`):** Secondary hit fires a **`6.5m` Crimson & Gold Twin-Helix Piercing Beam** straight through targets behind your strike.
- **4-Piece Armor (`Eva-00 Plugsuit` — Iron base w/ Netherite stats; `EYE/IRON` · `RAISER/NETHERITE` · `RIB/NETHERITE` · `WILD/NETHERITE` trims):** Floating vertical concentric A.T. Field octagon crest + **A.T. Field Matrix** (`8s` CD: nullifies 1 full attack, reflects `10` dmg, heals `2♥`, `+20%` Sync) + Absorption II at `≥90%` Sync.

| Ability | Key | Req Lv | Energy | Cooldown | Scaling Highlights |
| :--- | :---: | :-: | :-: | :--- | :--- |
| `longinus-throw` | `R` | 1 | 3 | `max(3.5 - lvl*0.35, 1.4)` | `4.2 + lvl*1.1 + int*0.18 + L*0.05` · pierces up to `8` foes |
| `at-field-step` | `Q` | 3 | 2 | `max(4.5 - lvl*0.45, 1.8)` | Octagonal phase blink / Sneak+Q sky jump (locked to Trident) |
| `spiral-pierce` | `LR` | 5 | 5 | `max(6.5 - lvl*0.5, 2.8)` | `5.4 + lvl*1.4 + dex*0.22 + L*0.07` · corkscrew impale dash |
| `at-field-pulse` | `FL` | 8 | 5 | `max(7.0 - lvl*0.5, 3.0)` | `4.8 + lvl*1.2 + int*0.18 + L*0.06` · repels foes & deletes projectiles |
| `at-field-barrier` | `FR` | 11 | 6 | `max(9.5 - lvl*0.7, 4.5)` | `3–5.5s` Resistance III octagonal shield + crimson spike reflect |
| `lance-barrage` | `LLR` | 15 | 7 | `max(8.0 - lvl*0.55, 3.5)` | `2.4 + lvl*0.7 + int*0.14 + L*0.03` · up to `9` homing lances |
| `unit-zero-resonance` | `FS` | 20 | 9 | `max(22 - lvl*2, 10)` | `3.6 + lvl*1.0 + int*0.18 + L*0.05` · orbital Longinus shards |
| `third-impact` | `LLLR` | 30 | 18 | `max(45 - lvl*5, 25)` | `16 + lvl*5 + int*0.42 + dex*0.22 + L*0.16` · Crimson Cross meteor |

---

## ⚡ 4. Ornstein (`Dragoon.yml`) — *Dark Souls*

- **Primary Stats:** `DEX`, `STR` · **Max HP:** `min(22 + (lvl / 2), 62)` · **Weapons:** All 7 Native `26.2` Spears (`Golden` **Dragonslayer Spear**)
- **Minecraft 26.2 Spear `STAB` ProtocolLib Hook:** Intercepts `ServerboundPlayerActionPacket(Action.STAB)` + dedicated `1,500ms` Spear combo window so `LR`, `FL`, `LLR`, `LLLR`, and `Shift+L` work flawlessly on Purpur `26.2`.
- **Elite Meter (`Dragonslayer Momentum`):** Live BossBar (`0/5 → 5/5`); builds on Spear hits & sprinting.
  - **`5/5` MAX:** `+20% → +40%` damage, Speed II, Golden Lightning Shock (`+4 → +10` dmg + arcs to nearby foe at Lv.50+), and `+2.5 → +4.5` Energy refund!
- **Mythic Weapon (`Dragonslayer Spear` — `GOLDEN_SPEAR`, Netherite stats, `+11.0 Dmg`, `-1.5` fast jab, `+1.5` reach, `-50% CD`):** Secondary hit triggers a **`5.0m` Golden Lightning Cross-Nova** around the target.
- **4-Piece Armor (`Dragonslayer Lionplate` — Gold base w/ Netherite stats, `WARD + REDSTONE` trim):** Golden lightning wings + double helix, Speed II, Jump Boost I, **Chain Lightning** (`1.5s` CD, 3 targets, `+6` dmg), and **Second Wind** (`45s` CD: cheat death at `5♥` + `16` AoE lightning).

| Ability | Key | Req Lv | Energy | Cooldown | Scaling Highlights |
| :--- | :---: | :-: | :-: | :--- | :--- |
| `lightning-lunge` | `Shift+L` | 1 | 3 | `max(3.6 - lvl*0.4, 1.6)` | **Dual Damage:** full Spear melee hit + `5.0 + lvl*1.6 + dex*0.24 + L*0.08` lightning burst! |
| `piercing-javelin` | `R` | 1 | 3 | `max(3 - lvl*0.25, 1.5)` | `5 + lvl*1.6 + dex*0.22 + L*0.07` · pierces up to `8` foes |
| `vaulting-leap` | `Q` | 3 | 3 | `max(5 - lvl*0.5, 2)` | Pole-vault leap / Sneak+Q back-flip (locked to Spears) |
| `skewer-rush` | `LR` | 5 | 5 | `max(7 - lvl*0.5, 3.5)` | `6 + lvl*1.8 + str*0.22 + L*0.10` · dragging lance charge |
| `whirlwind-sweep` | `FL` | 8 | 6 | `max(8 - lvl*0.5, 4)` | `5 + lvl*1.5 + dex*0.2 + L*0.09` · `360°` spin + bleed |
| `phalanx-guard` | `FR` | 12 | 5 | `max(10 - lvl*0.8, 5)` | `55–85%` damage block + lightning counter-thrust |
| `multi-thrust` | `LLR` | 16 | 7 | `max(9 - lvl*0.6, 4.5)` | `2.5 + lvl*0.8 + dex*0.14 + L*0.03` · up to `11` rapid stabs |
| `dragonfall` | `LLLR` | 25 | 16 | `max(40 - lvl*5, 22)` | `16 + lvl*5 + str*0.45 + dex*0.3 + L*0.22` · meteor dive + 8 spears |

---

## 💥 5. Sauron (`Titan.yml`) — *Lord of the Rings*

- **Primary Stats:** `STR`, `DEF` · **Max HP:** `min(24 + (lvl / 2), 68)` · **Weapon:** `MACE` (**Grond, Black Mace of Mordor**)
- **Elite Meter (`👁 Wrath of Mordor`):** Live BossBar (`0% → 100%`); builds on Mace hits (`+10%`), fall-smashes (`+22%`), Gravity Well (`+15%`), & taking hits (`+7%`).
  - **`≥30%`:** `+8%→+15%` DMG & `-10%→-22%` damage taken · **`≥60%`:** `+15%→+27%` DMG, Resistance I, ignites foes · **`≥90%` EYE OF SAURON:** `+25%→+45%` DMG, Resistance I + Strength I, **`1.5×` aerial shockwave radius + Wither II**!
- **Mythic Weapon (`Grond, Black Mace of Mordor` — `MACE`, `+10.0 Dmg`, `+6 HP`, `+20` Safe Fall, `-50% CD`):** Secondary hit unleashes a **`5.5m` Mordor Volcanic Quake** scorching all nearby foes.
- **4-Piece Armor (`Dark Lord's Plate` — Netherite, `SILENCE + GOLD` trim):** Hovering **Blazing Eye of Sauron** behind shoulders + molten boot ring, **100% Fall Damage Immunity**, Strength I, Fire Res, **Mordor Shadow-Flame Mace Slams** (`+14` AoE + heals `1.5♥`/enemy), & **Dark Lord's Terror** (`10s` CD: Wither II + Blindness on attackers).

| Ability | Key | Req Lv | Energy | Cooldown | Scaling Highlights |
| :--- | :---: | :-: | :-: | :--- | :--- |
| `wind-burst` | `R` | 1 | 3 | `max(3.5 - lvl*0.3, 1.5)` | Instant skyward self-launch without looking down |
| `elytra-dive` | `Shift+R` / `FS` | 3 | 6 | `max(7 - lvl*0.6, 3.5)` | Steerable Elytra Mace dive-bomb + `SONIC_BOOM` rebound |
| `gravity-well` | `Q` | 4 | 5 | `max(9 - lvl*0.6, 5)` | Mordor vortex yanking enemies together + `+15%` Wrath |
| `armor-shatter` | `LR` | 7 | 6 | `max(8 - lvl*0.5, 4)` | `+20–40%` vulnerability debuff + shield breaker |
| `seismic-fissure` | `FL` | 11 | 6 | `max(8 - lvl*0.5, 4.5)` | `10–16m` ground rupture knocking enemies skyward |
| `juggernaut-aegis` | `FR` | 15 | 6 | `max(14 - lvl*1.0, 8)` | Ironclad damage reflection stance |
| `tectonic-leap` | `LLR` | 19 | 8 | `max(5.5 - lvl*0.35, 3)` | Height-scaled heavy leap & shockwave slam |
| `cataclysm` | `LLLR` | 25 | 18 | `max(45 - lvl*5, 25)` | Orbital Mace meteor drop obliterating `9.5–14m` |

---

## 🏰 Built-in 5-Tier Dungeons, Soul Economy & Combat Dummy

- **Soul Economy (`SoulEconomyManager.java`):**
  - Normal Hostile Mobs: **`0.1 Soul`** (`1/10 → 10/10` guaranteed `+1 Soul`)
  - Vanilla Bosses (`Wither`, `Ender Dragon`, `Warden`, `Elder Guardian`): **`50 Souls`**
  - Dungeon Mobs: **`1–4 Souls`** · Wave 2 Mini-Bosses: **`25–90 Souls`** · Final Bosses: **`100–400 Souls`**
- **Ready-to-Play Commands (`DungeonManager.java` + `mythicmobs-dungeons/`):**
  - `/dungeons` · `/crypt` (Tier 1) · `/citadel` (Tier 2) · `/sanctum` (Tier 3) · `/abyss` (Tier 4) · `/inferno` (Tier 5) · `/overworld` (`/ow`, `/leave`)
- **Combat Dummy True DMG & DPS Meter:**
  - `/mm m spawn TrainingDummy` — 100% unkillable, zero-resistance, knockback-immune dummy displaying live **True DMG**, **rolling 5s DPS**, and **Max Hit** on your ActionBar & nameplate!
