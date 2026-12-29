<div align="center">

<img src="assets/banner.jpg" alt="SkillsPro 26.2 — Purpur 26.2 RPG Combat Engine" width="100%" />

# SKILLSPRO 26.2

**Next-Generation Minecraft 26.2 RPG Class & Combo Engine — Featuring Vergil, Dante, Dragoon & Titan**

[![Purpur 26.2](https://img.shields.io/badge/Purpur-26.2-00e5ff?style=for-the-badge&logo=minecraft&logoColor=white&labelColor=0d1117)](https://purpurmc.org/)
[![Java 25](https://img.shields.io/badge/Java-25_LTS-f59e0b?style=for-the-badge&logo=openjdk&logoColor=white&labelColor=0d1117)](https://adoptium.net/)
[![Classes](https://img.shields.io/badge/Classes-13_Total_(4_New)-a855f7?style=for-the-badge&labelColor=0d1117)](#-class-showcase)
[![Abilities](https://img.shields.io/badge/New_Abilities-35_Custom-ff2a85?style=for-the-badge&labelColor=0d1117)](#-ability--keybind-reference)
[![Release](https://img.shields.io/badge/Download-v20.0.0--26.2-2bd999?style=for-the-badge&logo=github&logoColor=white&labelColor=0d1117)](https://github.com/OneEyeAbtin/SkillsPro-26.2/releases/tag/v20.0.0-26.2)

<br/>

[**⚔️ Class Showcase**](#-class-showcase) · [**🎮 Keybinds & Kits**](#-ability--keybind-reference) · [**🧠 Architecture**](#-architecture) · [**🔧 26.2 Upgrades**](#-minecraft-262--jdk-25-engineering) · [**📊 Benchmarks**](#-verified-production-benchmarks) · [**🚀 Quick Start**](#-quick-start) · [**📚 Docs**](docs/CLASSES.md)

</div>

---

> [!NOTE]
> **Upstream Attribution:** Built on top of the open-source [CryptoMorin/SkillsPro](https://github.com/CryptoMorin/SkillsPro) (`v20.0.0`) RPG engine. This fork modernizes the toolchain for **Purpur / Paper 26.2** on **Java 25**, completes **Vergil**, adds **Dante** (DMC Style Rank BossBar + 9 abilities), **Dragoon** (all 7 native `26.2` Spears), **Titan** (Mace + Wind Charge + Elytra Dive), and introduces **13 Mythic Class Weapons** (`/skill shop`) with **-50% Class Skill Cooldowns** and **custom geometric particle auras**.

---

## ⚔️ Class Showcase

Three bespoke high-mobility combat classes engineered with live resource BossBars, prefix-free input combo dispatch, particle choreography, and native `26.2` weapon mechanics:

<table>
  <tr>
    <td width="33.3%" align="center" valign="top">
      <img src="assets/class-vergil.jpg" alt="Vergil — Yamato Swordmaster" width="100%" /><br/>
      <b>⚡ VERGIL</b><br/>
      <sub><b>Weapon:</b> Swords · <b>Resource:</b> Concentration BossBar</sub><br/>
      <sub>9 abilities · Mirage Blades, Air Trick, Rapid Slash, Doppelganger &amp; Judgement Cut End</sub>
    </td>
    <td width="33.3%" align="center" valign="top">
      <img src="assets/class-dragoon.jpg" alt="Dragoon — Skyborne Spear Lancer" width="100%" /><br/>
      <b>🐉 DRAGOON</b><br/>
      <sub><b>Weapon:</b> All 7 Native 26.2 Spears · <b>Resource:</b> Momentum</sub><br/>
      <sub>8 abilities · Piercing Javelin, Vaulting Leap, Skewer Rush, Phalanx Guard &amp; Dragonfall</sub>
    </td>
    <td width="33.3%" align="center" valign="top">
      <img src="assets/class-titan.jpg" alt="Titan — Wind-Charged Mace Juggernaut" width="100%" /><br/>
      <b>💥 TITAN</b><br/>
      <sub><b>Weapon:</b> Heavy Mace · <b>Resource:</b> Kinetic Momentum</sub><br/>
      <sub>9 abilities · Instant Wind Launch, Elytra Mace Dive, Gravity Well, Tectonic Leap &amp; Cataclysm</sub>
    </td>
  </tr>
</table>

---

## 🎮 Ability & Keybind Reference

> [!TIP]
> **Key Legend:** `R` = Right-Click · `L` = Left-Click · `Q` = Drop Key · `F` = Swap Offhand (`F`) · `S` = Sneak (`Shift`). All combos use **prefix-free sequences** so fast chained attacks never collide.

### ⚡ Vergil — *Motivation & Spatial Blade Master*
`Stats: INT / DEX` · `Max HP: up to 60` · `Weapons: Wooden → Netherite Swords`

| Ability | Keybind | Unlock | Cooldown | Energy | Combat Mechanics |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Concentration** *(Passive)* | — | Lv. 0 | — | Passive | Live segmented BossBar (`SEGMENTED_6`); builds on clean hits/dodges, decays on damage taken, scales ability potency |
| **Phantom Blade** | `R` / `Shift+R` | Lv. 1 | `1.0–2.0s` | `2` | Summons `3–6` spectral Mirage Blades (`25–45m` range); fires single volleys or orbiting burst storms |
| **Trick Action** | `Q` | Lv. 3 | `1.0–4.0s` | `2` | Instant Air Trick teleport (`16–36m`) behind locked target or upward evasion (`5–10m`) |
| **Rapid Slash** | `L-L-R` | Lv. 5 | `3.0–7.0s` | `5` | High-velocity forward sword dash delivering `3–8` rapid spatial slashes along the trajectory |
| **Vertical Slash** | `F-R` | Lv. 7 | `3.0–6.0s` | `4` | Rising Upper Slash / airborne Helm Breaker slam with heavy vertical launch (`idle: 6`) |
| **Judgement Cut** | `L-R` | Lv. 10 | `2.0–6.0s` | `6` | Detonates a delayed spherical spatial rift (`3.5–5.5m` radius, `18–33m` range) slicing all caught enemies |
| **Mirage Edge Slash** | `F-L` | Lv. 15 | `3.0–7.0s` | `6` | Launches a wide crescent energy wave (`14–34m` travel) piercing enemies with strong knockback |
| **Doppelganger** | `F-S` | Lv. 20 | `12–25s` | `10` | Manifests a spectral shadow twin (`30–80 HP`, `10–25s`) that hunts and mirrors slashes alongside you |
| **Judgement Cut End** *(Ult)* | `L-L-L-R` | Lv. 30 | `25–45s` | `18` | Locks a `10–16m` arena in time-freeze rifts before shattering space for massive `INT`-scaled burst damage |

---

### 🔥 Dante — *The Legendary Devil Hunter (DMC Style Rank Engine)*
`Stats: STR / DEX` · `Max HP: up to 64` · `Weapons: Wooden → Netherite Swords`

| Ability | Keybind | Unlock | Cooldown | Energy | Combat Mechanics |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Style Rank** *(Passive)* | — | Lv. 0 | — | Passive | Live DMC Style BossBar (`D → C → B → A → S → SS → SSS`); grants Speed/Strength & up to **+35% damage at SSS** |
| **Ebony & Ivory** | `R` | Lv. 1 | `1.0–2.2s` | `2` | Rapid `3–6` alternating dark/ivory twin-pistol raycast shots (`24–44m`) juggling foes midair |
| **Trickster Dash** | `Q` | Lv. 3 | `1.5–4.0s` | `2` | Crimson flash-dash forward or midair **Sky Star** jump (`Sneak+Q`/airborne) with brief Resistance & fall immunity |
| **Stinger** | `L-R` | Lv. 5 | `2.5–6.0s` | `5` | High-speed Rebellion lunging drill thrust piercing enemies in a crimson spiral with heavy knockback |
| **Drive / Overdrive** | `F-L` | Lv. 8 | `3.0–7.0s` | `6` | Launches `2–3` piercing crimson shockwave crescents (`16–31m`) slicing through all mobs in a line |
| **Royal Guard** | `F-R` | Lv. 11 | `4.0–8.0s` | `5` | Golden-red guard stance (`1.6–2.85s`) blocking `75–95%` damage and blasting back an explosive **Royal Release** counter |
| **Million Stab** | `L-L-R` | Lv. 15 | `3.5–7.5s` | `6` | Blinding flurry of `5–9` rapid crimson thrusts ending in an explosive knockback finisher |
| **Sword Formation** | `F-S` | Lv. 20 | `10–22s` | `9` | Summons `4` orbiting Devil Swords (`10–22.5s`) automatically launching piercing crimson lances at nearby foes |
| **Sin Devil Trigger** *(Ult)* | `L-L-L-R` | Lv. 30 | `25–45s` | `18` | Unfurls giant crimson-obsidian Demon Wings, grants Speed & Resistance, and unleashes a **5-wave Judgment storm** (`10–16m`) |

---

### ⚔️ Mythic Class Armory (`/skill shop`)
Every single one of the **13 classes** has a bespoke Unbreakable Mythic Weapon in `/skill shop` (**Yamato**, **Rebellion**, **Gungnir**, **Mjolnir**, **Excalibur**, **Aegis Breaker**, **Starfall Crossbow**, **Staff of the Astral Spire**, **Solar Flare Scepter**, **Seraphim Crosier**, **Crimson Fang**, **Void Maw Cleaver**, **Twinlight Astral Blade**) featuring:
- **-50% Skill Cooldown Reduction** *(only when holding YOUR matching class's weapon — works on every keybind including `Q` and `F`)*
- **Custom Geometric Particle Auras** *(boot-level sigils, behind-the-back Demon Wings, halos, and tectonic floor rings — never blocks first-person view)*

---

### 🐉 Dragoon — *Supersonic Native 26.2 Spear Lancer*
`Stats: DEX / STR` · `Max HP: up to 56` · `Weapons: WOODEN / STONE / COPPER / IRON / GOLDEN / DIAMOND / NETHERITE_SPEAR`

| Ability | Keybind | Unlock | Cooldown | Energy | Combat Mechanics |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Aerial Momentum** *(Passive)* | — | Lv. 0 | — | Passive | Tracks sprint, leap, and fall velocity to amplify spear thrust damage and empower dive impacts |
| **Piercing Javelin** | `R` | Lv. 1 | `1.5–3.0s` | `3` | Hurls a high-velocity spectral spear (`22–42m` range) piercing up to `6` targets in a line |
| **Vaulting Leap** | `Q` | Lv. 3 | `2.0–5.0s` | `3` | Pole-vaults skyward with directional momentum burst (`Sneak+Q` for high vertical launch) |
| **Skewer Rush** | `L-R` | Lv. 5 | `3.5–7.0s` | `5` | Supersonic lance charge impaling and dragging enemies forward along the strike line |
| **Whirlwind Sweep** | `F-L` | Lv. 8 | `4.0–8.0s` | `6` | `360°` sweeping polearm spin (`3.8–5.8m` radius) applying AoE slash + bleeding DoT |
| **Phalanx Guard** | `F-R` | Lv. 12 | `5.0–10.0s` | `5` | Defensive spear brace mitigating `55–85%` incoming damage and countering attackers |
| **Multi-Thrust** | `L-L-R` | Lv. 16 | `4.5–9.0s` | `7` | Flurry of `4–8` rapid extended-reach (`4.2–6.0m`) lightning-fast spear jabs |
| **Dragonfall** *(Ult)* | `L-L-L-R` | Lv. 25 | `22–40s` | `16` | Launches high into storm clouds before plunging diagonally like a meteor (`8–12.5m` shockwave crater) |

---

### 💥 Titan — *Wind-Charged Mace & Elytra Dive Juggernaut*
`Stats: STR / DEF` · `Max HP: up to 68` · `Weapon: MACE`

| Ability | Keybind | Unlock | Cooldown | Energy | Combat Mechanics |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Heavy Momentum** *(Passive)* | — | Lv. 0 | — | Passive | Reduces fall damage (`70–90%`), restores energy on mace hits, and triggers radial landing shockwaves (`2.8–4.6m`) |
| **Wind Burst** | `R` | Lv. 1 | `1.5–3.5s` | `3` | **Instant upward Wind Charge self-launch** right under your feet *without needing to look down*, knocking nearby mobs back |
| **Elytra Mace Dive** | `Shift+R` / `F-S` | Lv. 3 | `3.5–7.0s` | `6` | **Simulated Elytra-Macing:** vaults into a steerable high-speed glide that triggers a `SONIC_BOOM` velocity-scaled mace smash + rebound bounce |
| **Gravity Well** | `Q` | Lv. 4 | `5.0–9.0s` | `5` | Creates a `7–11.5m` implosion vortex violently yanking enemies together to set up AoE mace slams |
| **Armor Shatter** | `L-R` | Lv. 7 | `4.0–8.0s` | `6` | Crushing overhead mace blow that fractures defenses (`+20–40%` bonus vulnerability for `4.5–7.5s`) |
| **Seismic Fissure** | `F-L` | Lv. 11 | `4.5–8.0s` | `6` | Slams the earth to tear a `10–16m` shockwave line launching enemies straight into the air |
| **Juggernaut Aegis** | `F-R` | Lv. 15 | `8.0–14.0s` | `6` | Fortifies the Titan for `4–7.5s`, reflecting `DEF`-scaled kinetic shock damage back at attackers |
| **Tectonic Leap** | `L-L-R` | Lv. 19 | `3.0–5.5s` | `8` | Fast-cooldown heavy vault & ground-pound (`5.0–8.0m` radius) — tuned for relentless aerial mace chains |
| **Cataclysm** *(Ult)* | `L-L-L-R` | Lv. 25 | `25–45s` | `18` | Sky-shattering orbital mace meteor drop obliterating a `9.5–14m` radius in layered sonic rings |

<details>
<summary><b>📋 Full 13-Class Roster (9 Classic + 4 New Classes)</b></summary>

| # | Class | Archetype | Status |
| :-: | :--- | :--- | :--- |
| 1 | **Vergil** | Spatial Swordmaster (Yamato / Concentration) | 🆕 Completed & Expanded |
| 2 | **Dante** | Devil Hunter (Rebellion / Style Rank `D→SSS`) | 🆕 Built from Scratch |
| 3 | **Dragoon** | Aerial Spear Lancer (All 7 Native 26.2 Spears) | 🆕 Built from Scratch |
| 4 | **Titan** | Wind-Charged Mace & Elytra Diver | 🆕 Built from Scratch |
| 5 | **Swordsman** | Classic Blade Fighter | ✅ 26.2 Verified |
| 6 | **Juggernaut** | Heavy Tank / Shield Bruiser | ✅ 26.2 Verified |
| 7 | **Arbalist** | Precision Crossbow / Ranged Marksman | ✅ 26.2 Verified |
| 8 | **Mage** | Arcane Spellcaster | ✅ 26.2 Verified |
| 9 | **Firemage** | Pyromancer / Area Burn | ✅ 26.2 Verified |
| 10 | **Priest** | Holy Support / Healer | ✅ 26.2 Verified |
| 11 | **Vampire** | Lifesteal Blood Assassin | ✅ 26.2 Verified |
| 12 | **Devourer** | Void Predator / Sustain | ✅ 26.2 Verified |
| 13 | **Eidolon** | Dual-Form Light & Dark Shapeshifter | ✅ 26.2 Verified |

</details>

---

## 🧠 Architecture

```mermaid
flowchart TB
    Input["Player Input Events<br/>(Right/Left Click · Drop Q · Swap F · Sneak)"] --> KB["Prefix-Free KeyBinding Engine<br/>(org.skills.abilities.KeyBinding)"]
    KB --> Gate{"Weapon & Energy Gate<br/>(Swords · 7 Native 26.2 Spears · Mace)"}

    Gate --> Vergil["Vergil Module (9 Abilities)<br/>Concentration BossBar · Spatial Rifts"]
    Gate --> Dragoon["Dragoon Module (8 Abilities)<br/>Aerial Momentum · 26.2 Spear Suite"]
    Gate --> Titan["Titan Module (9 Abilities)<br/>Wind Launch · Elytra Dive · Sonic Slam"]
    Gate --> Classic["9 Classic Classes<br/>Swordsman · Mage · Vampire · Eidolon · etc."]

    Vergil & Dragoon & Titan & Classic --> Runtime["SkillsPro 20.0.0 Core Runtime<br/>(XSeries 14.0.0 · Caffeine · YAML Formulas)"]

    Runtime --> Paper["Purpur / Paper 26.2 API<br/>(Java 25 · Native WindCharge / Mace / Spear)"]
    Runtime --> Hooks["Ecosystem Hooks<br/>(PlaceholderAPI · TAB · MythicMobs · WorldGuard · Vault)"]
```

---

## 🔧 Minecraft 26.2 & JDK 25 Engineering

| Component | Upgrade / Fix Implemented |
| :--- | :--- |
| **Toolchain & Runtime** | Upgraded to **JDK 25**, **Gradle 9.9.4**, and **GradleUp Shadow `9.6.1`** with clean fat-JAR shading |
| **XSeries `14.0.0`** | Updated material, particle, and sound abstractions for full `26.2` enum compatibility (`MACE`, `SONIC_BOOM`, `WIND_CHARGE`, all 7 `*_SPEAR` materials) |
| **Guava Conflict Resolution** | Enforced `com.google.guava:guava:33.5.0-jre` capability resolution across Spigot, WorldEdit, and WorldGuard |
| **Prefix-Free Input Dispatch** | Eliminated combo collisions across `R`, `Shift+R`, `Q`, `LR`, `FL`, `FR`, `LLR`, `FS`, and `LLLR` |
| **Titan Shift+R / Wind Launch** | Instant self-launch on `R` without requiring downward pitch; dedicated `TitanElytraDive` controller with steerable dive velocity & rebound bounce |
| **Language & Config Integrity** | Verified **514 language statements** loaded cleanly across all 12 classes with zero missing keys or console warnings |

---

## 📊 Verified Production Benchmarks

Tested live on a dedicated Ubuntu 24.04 SMP server running **115 active plugins** simultaneously (including Slimefun6 + 50+ addons, MythicMobs 5.14, LuckPerms, Plan, TAB, Chunky, and FarmControl):

| Metric | Measured Result |
| :--- | :--- |
| **Server Software** | `Purpur 26.2-2633` (Paper 26.2) |
| **JVM Runtime** | `Eclipse Temurin JDK 25` (`-XX:+UseCompactObjectHeaders`) |
| **Host Hardware** | Intel Core i5-6400 (4c/4t) · Ubuntu 24.04 LTS |
| **Loaded SkillsPro Classes** | **12 / 12** (`514` language entries) |
| **Startup Errors / Warnings** | **0** |
| **Live Server TPS** | **20.0 TPS** (1m / 5m / 15m) |
| **Median Tick Time (MSPT)** | **21.2 ms** (`16–18%` CPU usage under 115 plugins) |

---

## 🚀 Quick Start

### 1. Drop-in Installation (Recommended)
Download the pre-compiled `SkillsPro-20.0.0.jar` from the [**v20.0.0-26.2 Release**](https://github.com/OneEyeAbtin/SkillsPro-26.2/releases/tag/v20.0.0-26.2):

```bash
# Drop into your Purpur / Paper 26.2 plugins directory
cp SkillsPro-20.0.0.jar /path/to/server/plugins/
```

Restart the server, then pick a class in-game:
```text
/skill select vergil
/skill select dragoon
/skill select titan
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
| [**docs/CLASSES.md**](docs/CLASSES.md) | Exact YAML scaling formulas, energy costs, cooldown equations, and stat modifiers for Vergil, Dragoon & Titan |
| [**docs/BUILD.md**](docs/BUILD.md) | JDK 25 / Gradle 9.9.4 build instructions, dependency resolution notes, and Purpur 26.2 deployment checklist |

---

<div align="center">

<sub>Built &amp; battle-tested for Purpur 26.2 · Maintained by <a href="https://github.com/OneEyeAbtin">OneEyeAbtin</a> · Upstream engine by <a href="https://github.com/CryptoMorin/SkillsPro">CryptoMorin</a></sub>

</div>
