<div align="center">

<img src="assets/banner.jpg" alt="SkillsPro 26.2 — Purpur 26.2 RPG Combat & Dungeon Engine" width="100%" />

# SKILLSPRO 26.2

**Next-Generation Minecraft 26.2 RPG Class, Mythic Gear & 5-Tier Dungeon Engine — Featuring the Elite 5: Vergil, Dante, Rei Ayanami, Ornstein & Sauron**

[![Purpur 26.2](https://img.shields.io/badge/Purpur-26.2-00e5ff?style=for-the-badge&logo=minecraft&logoColor=white&labelColor=0d1117)](https://purpurmc.org/)
[![Java 25](https://img.shields.io/badge/Java-25_LTS-f59e0b?style=for-the-badge&logo=openjdk&logoColor=white&labelColor=0d1117)](https://adoptium.net/)
[![Classes](https://img.shields.io/badge/Classes-14_Total_(Elite_5)-a855f7?style=for-the-badge&labelColor=0d1117)](#-the-elite-5-endgame-showcase)
[![Abilities](https://img.shields.io/badge/Elite_Abilities-45_Custom-ff2a85?style=for-the-badge&labelColor=0d1117)](#-elite-5-ability--keybind-reference)
[![Mythic Gear](https://img.shields.io/badge/Mythic_Gear-14_Weapons_·_20_Armors-eab308?style=for-the-badge&labelColor=0d1117)](#-mythic-armory--20-trimmed-elite-armors)
[![Dungeons](https://img.shields.io/badge/Dungeons-5_Tiers_·_Soul_Economy-ef4444?style=for-the-badge&labelColor=0d1117)](#-soul-economy-5-tier-dungeons--combat-dummy)
[![Release](https://img.shields.io/badge/Download-v20.0.0--26.2-2bd999?style=for-the-badge&logo=github&logoColor=white&labelColor=0d1117)](https://github.com/OneEyeAbtin/SkillsPro-26.2/releases/tag/v20.0.0-26.2)

<br/>

[**⚔️ Elite 5 Showcase**](#-the-elite-5-endgame-showcase) · [**📊 Elite Meters & AoEs**](#-elite-5-bossbar-meters--weapon-secondary-hit-aoes) · [**🛡️ 20 Mythic Armors**](#-mythic-armory--20-trimmed-elite-armors) · [**🎮 Ability Reference**](#-elite-5-ability--keybind-reference) · [**🏰 Dungeons & Dummy**](#-soul-economy-5-tier-dungeons--combat-dummy) · [**🧠 Architecture**](#-architecture) · [**🔧 26.2 Engineering**](#-minecraft-262--jdk-25-engineering) · [**🚀 Quick Start**](#-quick-start) · [**📚 Full Docs**](docs/CLASSES.md)

</div>

---

> [!NOTE]
> **Upstream Attribution:** Built on top of the open-source [CryptoMorin/SkillsPro](https://github.com/CryptoMorin/SkillsPro) (`v20.0.0`) RPG engine. This fork modernizes the toolchain for **Purpur / Paper 26.2** on **Java 25**, introduces the **Elite 5 Endgame Class Suite** (**Vergil**, **Dante**, **Rei Ayanami**, **Ornstein**, **Sauron**) with **Lv.1→Lv.100 scaling**, live **practical BossBar meters**, **signature secondary-hit weapon AoEs**, **20 trimmed Netherite-stat Elite Armor pieces** with 4-piece combat set bonuses, a **2-page Soul Shop** (`/skill shop`), a **5-Tier Instanced Dungeon system** with bundled **MythicMobs** boss pack, and a **True DMG & 5s DPS Combat Dummy**.

---

## ⚔️ The Elite 5 Endgame Showcase

Five prestige endgame classes engineered with live combat BossBars, prefix-free combo dispatch, geometric particle choreography, custom armor trims, and native `26.2` weapon hooks:

<table>
  <tr>
    <td width="33.3%" align="center" valign="top">
      <img src="assets/class-vergil.jpg" alt="Vergil — Dark Slayer" width="100%" /><br/>
      <b>⚡ VERGIL</b> <sub><i>(Dark Slayer)</i></sub><br/>
      <sub><b>Weapon:</b> Diamond Yamato · <b>Meter:</b> Concentration</sub><br/>
      <sub>9 abilities · Mirage Blades, Air Trick, Rapid Slash, Doppelganger &amp; Judgement Cut End</sub>
    </td>
    <td width="33.3%" align="center" valign="top">
      <img src="assets/class-dante.jpg" alt="Dante — Legendary Devil Hunter" width="100%" /><br/>
      <b>🔥 DANTE</b> <sub><i>(Devil Hunter)</i></sub><br/>
      <sub><b>Weapon:</b> Rebellion Greatsword · <b>Meter:</b> Style Rank (D→SSS)</sub><br/>
      <sub>9 abilities · Ebony &amp; Ivory, Stinger, Royal Guard, Million Stab &amp; Sin Devil Trigger</sub>
    </td>
    <td width="33.3%" align="center" valign="top">
      <img src="assets/class-rei.jpg" alt="Rei Ayanami — First Child" width="100%" /><br/>
      <b>🔱 REI AYANAMI</b> <sub><i>(First Child)</i></sub><br/>
      <sub><b>Weapon:</b> Spear of Longinus · <b>Meter:</b> Eva-00 Sync Ratio</sub><br/>
      <sub>9 abilities · Lance Pierce, A.T. Field Barrier, Positron Beam &amp; Third Impact</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td width="50%" align="center" valign="top">
      <img src="assets/class-dragoon.jpg" alt="Ornstein — Dragonslayer" width="100%" /><br/>
      <b>🐉 ORNSTEIN</b> <sub><i>(Dragonslayer · Internal ID: <code>dragoon</code>)</i></sub><br/>
      <sub><b>Weapon:</b> Golden Dragonslayer Spear (All 7 Native 26.2 Spears) · <b>Meter:</b> Dragonslayer Momentum</sub><br/>
      <sub>9 abilities · Shift+L Lightning Lunge, Piercing Javelin, Skewer Rush, Phalanx Guard &amp; Dragonfall</sub>
    </td>
    <td width="50%" align="center" valign="top">
      <img src="assets/class-titan.jpg" alt="Sauron — Dark Lord of Mordor" width="100%" /><br/>
      <b>👁️ SAURON</b> <sub><i>(Dark Lord · Internal ID: <code>titan</code>)</i></sub><br/>
      <sub><b>Weapon:</b> Grond, Black Mace of Mordor · <b>Meter:</b> Wrath of Mordor</sub><br/>
      <sub>9 abilities · Instant Wind Launch, Elytra Mace Dive, Gravity Well, Tectonic Leap &amp; Cataclysm</sub>
    </td>
  </tr>
</table>

---

## 📊 Elite 5 BossBar Meters & Weapon Secondary-Hit AoEs

Every Elite 5 class has a **functional combat BossBar meter** that scales cleanly from **Lv. 1 → Lv. 100** with real damage/utility buffs and unmistakable VFX/SFX/ActionBar feedback — paired with a **Signature Secondary-Hit AoE** on every Elite Mythic Weapon (`5,000 Souls` in Page 2 of `/skill shop`):

| Elite Class | Practical BossBar Meter | Meter Combat Buffs (Lv.1 → Lv.100) | Mythic Weapon (`-50% CD`, Undroppable) | Signature Secondary-Hit AoE |
| :--- | :--- | :--- | :--- | :--- |
| **⚡ Vergil** | **Concentration** `0–100%` | Builds on clean hits & dodges; scales up to **+35% skill/crit power**, **+18% damage**, & cyan **Dimension Slash** burst | **Yamato** *(Diamond Sword · Netherite+ stats, `+11.0` dmg, `+12%` spd)* | **Spatial Crescent Rift** (`4.5m` arc) — slashes nearby foes for `100%` hit dmg (`650ms` CD) |
| **🔥 Dante** | **DMC Style Rank** `D → SSS` | Gentle `-12` loss on hit (`2.5s` grace CD); **SSS** grants **+35% dmg**, Speed, Strength, & crimson style sparks | **Rebellion, Devil Greatsword** *(Netherite Sword · `+14.5` dmg, `-2.9` heavy swing, `+0.75` reach, `+65%` sweep, charged **14% Lifesteal** cap `1.5♥`)* | **Crimson Greatsword Arc** (`5.0m` wide sweep) — deals `100%` hit dmg to every mob in front (`650ms` CD) |
| **🔱 Rei Ayanami** | **Eva-00 Sync Ratio** `0–100%` | Scales **+25% lance damage**, **-15% damage taken**, & automatic octagonal **A.T. Field** micro-shields | **Spear of Longinus** *(Trident · Right-click charge blocked, `+11.0` dmg, `+1.25` reach)* | **Helix Pierce Beam** (`6.0m` forward twin-helix) — impales enemies behind target (`650ms` CD) |
| **🐉 Ornstein** | **Dragonslayer Momentum** `0–100%` | Scales **+28% thrust/lunge dmg**, Speed boost, & chained golden lightning crackles | **Dragonslayer Spear** *(Golden Spear · Netherite+ stats, `-1.5` fast jab)* | **Golden Chain Lightning** (`5.5m` jump, up to 4 foes) — arcs for `100%` hit dmg (`650ms` CD) |
| **👁️ Sauron** | **Wrath of Mordor** `0–100%` | Builds on heavy mace impacts; **100% Wrath** ignites foes, **+30% shockwave dmg**, & **-20% dmg taken** | **Grond, Black Mace of Mordor** *(Mace · Breach/Density + heavy kinetic stats)* | **Black Shadow-Flame Shockwave** (`4.8m` radial quake) — scorches & blasts nearby foes (`650ms` CD) |

---

## 🛡️ Mythic Armory & 20 Trimmed Elite Armors

`/skill shop` features a clean **2-page RPG economy**:
- **Page 1 (`Standard Armory`, 1/2):** Consumables (`15–25 Souls`) + **9 Classic Class Mythic Weapons** (`1,000 Souls` each, `-50%` class skill cooldowns, custom geometric auras, undroppable).
- **Page 2 (`Elite Vault`, 2/2):** 5 vertical endgame columns — each with the class's **Elite Mythic Weapon (`5,000 Souls`)** + **4-Piece Trimmed Elite Mythic Armor (`1,500 Souls/pc`)**. All 20 armor pieces share **exact Netherite base stats** (`3/8/6/3` Armor, `3.0` Toughness, `0.1` KB Resist, `Protection V`, `Unbreakable`, `Undroppable`) regardless of base visual material!

| Elite Armor Set | Base Material & Custom Smithing Trims | 4-Piece Combat Set Bonus & Full-Geometry Particle Aura |
| :--- | :--- | :--- |
| **⚡ Dark Slayer** *(Vergil)* | **Diamond** · `SILENCE` / `SPIRE` / `WARD` (`DIAMOND` & `AMETHYST` trim) | **True Motivation:** `Speed II`, `+20%` Crit dmg, automatic **3rd-Hit Mirage Blade** strike, & blade-parry damage reduction + orbiting cyan-violet katana rings |
| **🔥 Devil Trigger** *(Dante)* | **Netherite** · `SILENCE` (`REDSTONE` crimson trim on all 4 pieces) | **Devil Trigger:** `Speed I`, `Regeneration II`, automatic **Sin Burst** explosion below `30% HP`, & behind-the-back crimson-obsidian **Demon Wings** |
| **🔱 Eva-00 Plugsuit** *(Rei)* | **Iron** · Helmet `EYE (IRON)` · Chest `RAISER (NETHERITE)` · Legs `RIB (NETHERITE)` · Boots `WILD (NETHERITE)` | **A.T. Field Matrix:** Nullifies 1 incoming attack completely every `8s` with Absorption shield & golden-orange **Octagonal A.T. Field** particle barrier |
| **🐉 Dragonslayer** *(Ornstein)* | **Golden** · `SPIRE` / `VEX` (`GOLD` & `QUARTZ` royal trim) | **Dragonslayer's Grace:** `Speed I`, bonus lightning shock on spear hits, **Cheat Death** rescue (`60s` CD), & golden storm halo + lightning footwork |
| **👁️ Mordor Dark Plate** *(Sauron)* | **Netherite** · `SILENCE` / `WARD` (`GOLD` & `RESIN` fiery trim) | **One Ring Dominion:** `100%` Fall Immunity, `+14 Max HP`, shadow-flame mace impact rings, & floating blazing **Eye of Barad-dûr** aura overhead |

---

## 🎮 Elite 5 Ability & Keybind Reference

> [!TIP]
> **Key Legend:** `R` = Right-Click · `L` = Left-Click · `Q` = Drop Key *(weapon-locked! Never fires when holding random items)* · `F` = Swap Offhand · `S` = Sneak (`Shift`). All abilities scale cleanly from **Lv. 1 → Lv. 100** and receive **-50% Cooldown Reduction** when holding your matching Mythic Weapon.

<details open>
<summary><b>⚡ Vergil — Dark Slayer (9 Abilities · Swords)</b></summary>

| Ability | Keybind | Unlock | Combat Mechanics |
| :--- | :---: | :---: | :--- |
| **Concentration** *(Passive)* | — | Lv. 0 | Live segmented BossBar; scales crit/ability power & unlocks enhanced Dimension slashes |
| **Phantom Blade** | `R` / `Shift+R` | Lv. 1 | Fires spectral Mirage Blade volleys (`3–6` blades) or orbiting sword storms (`25–45m`) |
| **Trick Action** | `Q` | Lv. 3 | Instant Air Trick teleport (`16–36m`) behind locked target or vertical evasion blink |
| **Judgement Cut** | `L-R` | Lv. 10 | Delayed spherical spatial rift (`3.5–5.5m` radius) slicing every enemy inside |
| **Mirage Edge Slash** | `F-L` | Lv. 15 | Wide piercing crescent spatial wave (`14–34m`) with knockback |
| **Vertical Slash** | `F-R` | Lv. 7 | Rising Upper Slash or airborne Helm Breaker slam |
| **Rapid Slash** | `L-L-R` | Lv. 5 | High-velocity forward katana dash slicing along the full path |
| **Doppelganger** | `F-S` | Lv. 20 | Summons a spectral shadow twin (`10–25s`) mirroring slashes alongside you |
| **Judgement Cut End** *(Ult)* | `L-L-L-R` | Lv. 30 | Freezes a `10–16m` arena in spatial rifts before shattering space for tuned endgame burst |

</details>

<details>
<summary><b>🔥 Dante — Legendary Devil Hunter (9 Abilities · Swords / Greatsword)</b></summary>

| Ability | Keybind | Unlock | Combat Mechanics |
| :--- | :---: | :---: | :--- |
| **Style Rank** *(Passive)* | — | Lv. 0 | Live `D → C → B → A → S → SS → SSS` BossBar (`+35%` dmg at `SSS`, `2.5s` hit-loss grace CD) |
| **Ebony & Ivory** | `R` | Lv. 1 | Rapid alternating twin-pistol raycast shots (`24–44m`) juggling foes midair |
| **Trickster Dash** | `Q` | Lv. 3 | Crimson flash-dash forward or midair **Sky Star** jump (`Shift+Q`) with brief Resistance |
| **Stinger** | `L-R` | Lv. 5 | High-speed Rebellion lunging drill thrust piercing mobs in a crimson spiral |
| **Drive / Overdrive** | `F-L` | Lv. 8 | Launches `2–3` piercing crimson crescent shockwaves (`16–31m`) |
| **Royal Guard** | `F-R` | Lv. 11 | Golden-red guard stance blocking `75–95%` damage and blasting back an explosive **Royal Release** |
| **Million Stab** | `L-L-R` | Lv. 15 | Blinding flurry of rapid crimson greatsword thrusts ending in an explosive knockback finisher |
| **Sword Formation** | `F-S` | Lv. 20 | Summons `4` orbiting Devil Swords automatically firing crimson lances at nearby enemies |
| **Sin Devil Trigger** *(Ult)* | `L-L-L-R` | Lv. 30 | Unfurls giant Demon Wings and unleashes a **5-wave Judgment storm** (`10–16m`) |

</details>

<details>
<summary><b>🔱 Rei Ayanami — First Child (9 Abilities · Trident / Spear of Longinus)</b></summary>

| Ability | Keybind | Unlock | Combat Mechanics |
| :--- | :---: | :---: | :--- |
| **Eva-00 Sync Ratio** *(Passive)* | — | Lv. 0 | Live Sync BossBar scaling lance power, damage reduction, & A.T. Field integrity |
| **Longinus Lance** | `R` | Lv. 1 | Launches a crimson helical energy lance (`28–48m`) piercing armor & shields *(blocks vanilla trident throw)* |
| **A.T. Field Barrier** | `Q` | Lv. 3 | Projects an octagonal golden-orange A.T. Field deflecting attacks & knocking attackers back |
| **Helix Impale** | `L-R` | Lv. 5 | Lunging crimson twin-helix thrust skewering enemies in a line |
| **Positron Beam** | `F-L` | Lv. 8 | Fires a long-range hyper-velocity positron beam searing all targets along its path |
| **A.T. Reflection** | `F-R` | Lv. 12 | Reactive hexagonal field reflecting incoming projectile and melee bursts |
| **Spiral Barrage** | `L-L-R` | Lv. 16 | Rapid 3-stage crimson lance combo spiraling forward |
| **Eva-00 Resonance** | `F-S` | Lv. 20 | Overcharges Sync Ratio to summon an expanding A.T. Field sanctuary buffing defense & energy |
| **Third Impact** *(Ult)* | `L-L-L-R` | Lv. 30 | Summons massive crimson cross-beams across the arena before detonating an LCL shockwave |

</details>

<details>
<summary><b>🐉 Ornstein — Dragonslayer (9 Abilities · All 7 Native 26.2 Spears)</b></summary>

| Ability | Keybind | Unlock | Combat Mechanics |
| :--- | :---: | :---: | :--- |
| **Dragonslayer Momentum** *(Passive)* | — | Lv. 0 | Live golden Momentum BossBar amplifying thrusts, lunges, & dive impacts |
| **Lightning Lunge** | `Shift+L` | Lv. 1 | Supersonic golden-lightning dash thrust dealing **dual weapon + lightning lunge damage** |
| **Piercing Javelin** | `R` | Lv. 1 | Hurls a golden lightning spear (`22–42m`) piercing up to `6` enemies in a line |
| **Vaulting Leap** | `Q` | Lv. 3 | Pole-vaults skyward with directional momentum burst (`Shift+Q` for high vertical launch) |
| **Skewer Rush** | `L-R` | Lv. 5 | Supersonic lance charge impaling and dragging enemies forward along the strike line |
| **Whirlwind Sweep** | `F-L` | Lv. 8 | `360°` sweeping polearm spin (`3.8–5.8m` radius) applying AoE slash + bleeding DoT |
| **Phalanx Guard** | `F-R` | Lv. 12 | Defensive spear brace mitigating `55–85%` damage and countering attackers with lightning |
| **Multi-Thrust** | `L-L-R` | Lv. 16 | Flurry of rapid extended-reach (`4.2–6.0m`) lightning spear jabs |
| **Dragonfall** *(Ult)* | `L-L-L-R` | Lv. 25 | Launches into storm clouds before plunging diagonally like a meteor (`8–12.5m` shockwave) |

</details>

<details>
<summary><b>👁️ Sauron — Dark Lord of Mordor (9 Abilities · Heavy Mace)</b></summary>

| Ability | Keybind | Unlock | Combat Mechanics |
| :--- | :---: | :---: | :--- |
| **Wrath of Mordor** *(Passive)* | — | Lv. 0 | Live `👁 Wrath of Mordor` BossBar + `70–90%` fall mitigation & radial landing shockwaves |
| **Wind Burst** | `R` | Lv. 1 | **Instant upward Wind Charge self-launch** directly underfoot *without looking down* |
| **Elytra Mace Dive** | `Shift+R` / `F-S` | Lv. 3 | **Simulated Elytra-Macing:** steerable high-speed dive triggering a `SONIC_BOOM` velocity-scaled slam + rebound |
| **Gravity Well** | `Q` | Lv. 4 | Creates a `7–11.5m` implosion vortex violently yanking enemies together for follow-up slams |
| **Armor Shatter** | `L-R` | Lv. 7 | Crushing overhead mace blow fracturing enemy defenses (`+20–40%` vulnerability) |
| **Seismic Fissure** | `F-L` | Lv. 11 | Tears a `10–16m` molten shockwave fissure launching enemies skyward |
| **Juggernaut Aegis** | `F-R` | Lv. 15 | Fortifies the Dark Lord (`4–7.5s`), reflecting `DEF`-scaled kinetic shock damage |
| **Tectonic Leap** | `L-L-R` | Lv. 19 | Fast-cooldown heavy vault & ground-pound (`5.0–8.0m` radius) for relentless aerial mace chains |
| **Cataclysm** *(Ult)* | `L-L-L-R` | Lv. 25 | Sky-shattering orbital mace drop obliterating a `9.5–14m` radius in layered shadow-flame sonic rings |

</details>

<details>
<summary><b>📋 Full 14-Class Roster (Elite 5 Endgame + 9 Standard Classes)</b></summary>

| # | Class | Tier | Primary Weapon | Status |
| :-: | :--- | :---: | :--- | :--- |
| 1 | **Vergil** (`vergil`) | 🏆 Elite 5 | Swords *(Diamond Yamato)* | 🆕 Endgame Overhauled |
| 2 | **Dante** (`dante`) | 🏆 Elite 5 | Swords *(Rebellion Greatsword)* | 🆕 Built from Scratch |
| 3 | **Rei Ayanami** (`rei`) | 🏆 Elite 5 | Trident *(Spear of Longinus)* | 🆕 Built from Scratch |
| 4 | **Ornstein** (`dragoon`) | 🏆 Elite 5 | All 7 Native 26.2 Spears *(Golden Dragonslayer)* | 🆕 Built from Scratch |
| 5 | **Sauron** (`titan`) | 🏆 Elite 5 | Heavy Mace *(Grond, Black Mace)* | 🆕 Built from Scratch |
| 6 | **Swordsman** | Standard | Swords | ✅ 26.2 Verified |
| 7 | **Juggernaut** | Standard | Heavy Weapons / Shields | ✅ 26.2 Verified |
| 8 | **Arbalist** | Standard | Crossbows / Bows | ✅ 26.2 Verified |
| 9 | **Mage** | Standard | Staves / Hoes | ✅ 26.2 Verified |
| 10 | **Firemage** | Standard | Staves / Hoes | ✅ 26.2 Verified |
| 11 | **Priest** | Standard | Staves / Hoes | ✅ 26.2 Verified |
| 12 | **Vampire** | Standard | Swords | ✅ 26.2 Verified |
| 13 | **Devourer** | Standard | Axes | ✅ 26.2 Verified |
| 14 | **Eidolon** | Standard | Swords | ✅ 26.2 Verified |

</details>

---

## 🏰 Soul Economy, 5-Tier Dungeons & Combat Dummy

Built directly into `DungeonManager.java` and paired with the bundled [**`mythicmobs-dungeons/`**](mythicmobs-dungeons/) pack (**20 custom dungeon mobs/mini-bosses/bosses + 31 MythicMobs skills + TrainingDummy**):

- **Soul Economy:** Normal overworld mobs accumulate `0.1 Souls` (`10 kills = +1 Soul`), Vanilla Bosses (`Wither`, `Ender Dragon`, `Warden`, `Elder Guardian`) award **`50 Souls`**, and Dungeons scale from **`1–4 Souls/mob`**, **`25–90 Souls/mini-boss`**, and **`100–400 Souls/boss`**!
- **Zero-Stall Wave Engine:** Sealed barrier ceilings, non-teleporting casters, strict entity filtering (ignores skill ArmorStands/displays), automatic boundary leashing, glowing indicators on the last 1–2 mobs, and a 5-tick wave watchdog guarantee phases never soft-lock.
- **Ready-to-Play Commands:**

| Command | Tier | Dungeon Arena | Boss & Custom Moves | Soul Rewards (Mob / Mini-Boss / Boss) |
| :--- | :---: | :--- | :--- | :---: |
| `/dungeons` | Menu | Dungeon Selector | Lists all 5 tiers + `/overworld` return | — |
| `/crypt` | **Tier 1** | Crypt of Fallen Souls | **Crypt Lich King** *(Soul Nova · Necrotic Pull)* | `1` / `25` / **`100`** |
| `/citadel` | **Tier 2** | Mordor Demon Citadel | **Balrog of Mordor** *(Flame Slam · Flame Whip)* | `1` / `40` / **`150`** |
| `/sanctum` | **Tier 3** | Anor Londo Sanctum | **Dragonslayer Ornstein** *(Lightning Dash · Storm Slam)* | `2` / `55` / **`250`** |
| `/abyss` | **Tier 4** | Void Abyss Rift | **Void Overlord Malakor** *(Void Cataclysm · Rift Pull)* | `3` / `75` / **`325`** |
| `/inferno` | **Tier 5** | Inferno Core Sanctum | **Infernal Demon King** *(Meteor Rain · Hellfire Nova)* | `4` / `90` / **`400`** |
| `/overworld` | Return | Safe Return Teleport | Exits any active dungeon back to your Overworld return point | — |

- **Unkillable Combat Dummy (`/mm m spawn TrainingDummy`):** `1,000,000 HP`, zero armor/resistance (100% **True DMG** readout), instant full heal + zero knockback, displaying live **Last Hit**, **5-Second Rolling DPS**, and **Peak Hit** directly in your ActionBar!

---

## 🧠 Architecture

```mermaid
flowchart TB
    Input["Player Input Events<br/>(Click · Drop Q · Swap F · Sneak · ProtocolLib 26.2 Spear STAB)"] --> KB["Prefix-Free KeyBinding Engine<br/>(AbilityListener · 1500ms Spear Window · Weapon-Locked Q)"]
    KB --> Gate{"Class, Weapon & Energy Gate<br/>(Swords · 7 Native 26.2 Spears · Trident · Mace)"}

    Gate --> Elite5["Elite 5 Endgame Modules (45 Abilities)<br/>Vergil · Dante · Rei Ayanami · Ornstein · Sauron"]
    Gate --> Classic["9 Standard Classes<br/>Swordsman · Juggernaut · Arbalist · Mage · Firemage · Priest · Vampire · Devourer · Eidolon"]

    Elite5 & Classic --> Gear["Mythic Gear & Combat Runtime<br/>(MythicWeaponAuraManager · MythicArmorSetManager · Secondary-Hit AoEs · -50% CD)"]
    Gear --> Dungeon["5-Tier Dungeon & Soul Economy Engine<br/>(DungeonManager · BossBar Tracker · Combat Dummy DPS Meter)"]

    Dungeon --> Paper["Purpur / Paper 26.2 API<br/>(Java 25 · Native Spear/Mace/Trident · Armor Trims)"]
    Dungeon --> Hooks["Server Integrations<br/>(ProtocolLib · MythicMobs · InstancedDungeons · ItemsAdder · PlaceholderAPI · TAB · LuckPerms)"]
```

---

## 🔧 Minecraft 26.2 & JDK 25 Engineering

| Component | Upgrade / Fix Implemented |
| :--- | :--- |
| **Toolchain & Runtime** | Upgraded to **JDK 25**, **Gradle 9.9.4**, and **GradleUp Shadow `9.6.1`** with clean fat-JAR shading |
| **26.2 Spear `STAB` ProtocolLib Hook** | Minecraft `26.2` Spears send `ServerboundPlayerActionPacket(Action.STAB)` instead of standard swing events — hooked directly via **ProtocolLib** with a `1500ms` Spear combo window so `L-R`, `L-L-R`, `L-L-L-R`, and `Shift+L` Lightning Lunge fire reliably |
| **Trident Charge Cancel & Weapon-Locked `Q`** | Cancels vanilla trident throwing/charging for **Rei Ayanami** so `R` fires Longinus Lance cleanly; locks `Q` abilities to matching class weapons and makes all 14 Mythic Weapons & 20 Elite Armors **undroppable** |
| **Paper Attack-Cooldown Lifesteal Fix** | Paper resets `getAttackCooldown()` before `EntityDamageByEntityEvent`; **Rebellion Greatsword** Lifesteal & all 5 Elite secondary-hit AoEs run cleanly inside `MythicWeaponAuraManager` with damage/CD gating |
| **XSeries `14.0.0` & Guava Resolution** | Updated abstractions for `26.2` (`MACE`, `SONIC_BOOM`, `WIND_CHARGE`, all 7 `*_SPEAR` materials) and enforced `guava:33.5.0-jre` capability resolution |
| **2-Page Shop & ItemsAdder Commands** | Registered `shop_armor` in `GUIConfig.java` and added optional `commands:` execution on purchase for custom ItemsAdder/cosmetic integration |

---

## 📊 Verified Production Benchmarks

Tested live on a dedicated Ubuntu 24.04 SMP host (`Purpur 26.2`, `Eclipse Temurin JDK 25`, `-Xms7G -Xmx8G`):

| Metric | Measured Result |
| :--- | :--- |
| **Server Software** | `Purpur 26.2` (Paper 26.2) |
| **JVM Runtime** | `Eclipse Temurin JDK 25` (`-XX:+UseCompactObjectHeaders`) |
| **Loaded SkillsPro Classes** | **14 / 14** *(Elite 5 + 9 Standard)* |
| **Mythic Shop Catalog** | **37 Items** *(3 Consumables · 14 Weapons · 20 Trimmed Armors)* |
| **MythicMobs Dungeon Pack** | **20 Custom Mobs/Bosses + Combat Dummy · 31 Custom Skills** |
| **Startup Errors / Warnings** | **0** |
| **Live Server Performance** | **20.0 TPS** (`~5.1–5.6 ms` MSPT) |

---

## 🚀 Quick Start

### 1. Drop-in Installation (Recommended)
Download the pre-compiled `SkillsPro-20.0.0.jar` from the [**v20.0.0-26.2 Release**](https://github.com/OneEyeAbtin/SkillsPro-26.2/releases/tag/v20.0.0-26.2):

```bash
# 1. Install SkillsPro 26.2 (requires ProtocolLib for native 26.2 Spear combos)
cp SkillsPro-20.0.0.jar /path/to/server/plugins/

# 2. (Optional) Install the bundled 5-Tier MythicMobs Dungeon & Combat Dummy pack
cp mythicmobs-dungeons/Mobs/OneEyeDungeons.yml /path/to/server/plugins/MythicMobs/Mobs/
cp mythicmobs-dungeons/Skills/OneEyeDungeonSkills.yml /path/to/server/plugins/MythicMobs/Skills/
```

Restart the server, then try the Elite 5, `/skill shop`, dungeons, and dummy in-game:
```text
/skill select vergil     # or: dante | rei | dragoon (Ornstein) | titan (Sauron)
/skill shop              # 2-Page Armory & Elite Vault
/dungeons                # /crypt | /citadel | /sanctum | /abyss | /inferno | /overworld
/mm m spawn TrainingDummy
```

### 2. Build from Source
Requires **JDK 25** and **Gradle 9.9.4+**:

```bash
git clone https://github.com/OneEyeAbtin/SkillsPro-26.2.git
cd SkillsPro-26.2
gradle shadowJar --no-daemon
# Output JAR -> build/libs/SkillsPro-20.0.0.jar
```

---

## 📚 Documentation

| Document | Contents |
| :--- | :--- |
| [**docs/CLASSES.md**](docs/CLASSES.md) | Complete Lv.1→Lv.100 scaling formulas, BossBar meters, weapon secondary-hit AoEs, 20 armor trims/bonuses, Soul Economy, and 5-Tier Dungeon reference |
| [**docs/BUILD.md**](docs/BUILD.md) | JDK 25 / Gradle 9.9.4 build guide, ProtocolLib dependency setup, MythicMobs pack installation, and deployment checklist |
| [**mythicmobs-dungeons/**](mythicmobs-dungeons/) | Turnkey MythicMobs 5-Tier Dungeon mob/boss pack (`OneEyeDungeons.yml` + `OneEyeDungeonSkills.yml`) including `TrainingDummy` |

---

<div align="center">

<sub>Built &amp; battle-tested for Purpur 26.2 · Maintained by <a href="https://github.com/OneEyeAbtin">OneEyeAbtin</a> · Upstream engine by <a href="https://github.com/CryptoMorin/SkillsPro">CryptoMorin</a></sub>

</div>
