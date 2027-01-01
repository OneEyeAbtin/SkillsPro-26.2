# Build & Deployment Guide (`SkillsPro 26.2`)

## Prerequisites

| Requirement | Verified Version |
| :--- | :--- |
| **JDK** | Eclipse Temurin **JDK 25** |
| **Gradle** | **Gradle 9.9.4+** |
| **Shadow Plugin** | `com.gradleup.shadow` `9.6.1` |
| **Target Server** | Purpur / Paper **26.2** |
| **Recommended Soft-Deps** | **ProtocolLib `5.4.0+`** *(required for 26.2 Spear `STAB` combos)* · **MythicMobs `5.14+`** *(5-Tier Dungeons & Combat Dummy)* |

---

## Compiling from Source

```bash
git clone https://github.com/OneEyeAbtin/SkillsPro-26.2.git
cd SkillsPro-26.2

# Build shaded production plugin JAR
gradle shadowJar --no-daemon
```

The shaded artifact is output to:
```text
build/libs/SkillsPro-20.0.0.jar
```

A pre-compiled, production-verified JAR is also attached to the [**v20.0.0-26.2 GitHub Release**](https://github.com/OneEyeAbtin/SkillsPro-26.2/releases/tag/v20.0.0-26.2).

> [!IMPORTANT]
> Only deploy **one** `SkillsPro-*.jar` into `plugins/`. Do not leave both a thin JAR and a `-all.jar` / shaded JAR in the same server `plugins/` folder.

---

## Dependency & Resolution Notes

- **XSeries `14.0.0`:** Shaded directly via `com.github.cryptomorin:XSeries:14.0.0` for `26.2` enum compatibility (`MACE`, `*_SPEAR`, `WIND_CHARGE`, `SONIC_BOOM`).
- **ProtocolLib `5.4.0`:** Declared as `compileOnly` from `https://repo.dmulloy2.net/repository/public/`. Used by `AbilityListener.java` to intercept Minecraft `26.2`'s `ServerboundPlayerActionPacket(Action.STAB)` so Ornstein (`dragoon`) Spear combos (`L-R`, `L-L-R`, `L-L-L-R`, `Shift+L`) work seamlessly.
- **Guava `33.5.0-jre`:** `build.gradle` enforces `jreRuntimeElements` capability resolution so Spigot/Paper API and WorldEdit/WorldGuard do not collide on Guava Android vs JRE variants.
- **Local Soft-Dependencies:** Optional hook JARs (when not mirrored on Maven Central) live under `local-libs/`.

---

## Server Deployment Checklist

1. Download `SkillsPro-20.0.0.jar` from the GitHub Release (or copy your freshly built `build/libs/SkillsPro-20.0.0.jar`) into `plugins/`.
2. Install **ProtocolLib** in `plugins/` for native Minecraft `26.2` Spear combo detection.
3. *(Optional — 5-Tier Dungeons & Combat Dummy)* Install **MythicMobs** and copy:
   - `mythicmobs-dungeons/Mobs/OneEyeDungeons.yml` → `plugins/MythicMobs/Mobs/`
   - `mythicmobs-dungeons/Skills/OneEyeDungeonSkills.yml` → `plugins/MythicMobs/Skills/`
4. Start Purpur `26.2` once to generate `plugins/SkillsPro/config.yml`, `guis/en/{shop,shop_armor}.yml`, and all 14 `Skills/*.yml` definitions.
5. Verify console startup output reports:
   - **14** classes loaded (`vergil`, `dante`, `rei`, `dragoon` [Ornstein], `titan` [Sauron], plus all 9 classic classes)
   - `Spear STAB` ProtocolLib hook active
   - **0** exceptions or missing material warnings
6. Optional integrations automatically hook on boot: **ProtocolLib**, **MythicMobs**, **InstancedDungeons**, **ItemsAdder**, **PlaceholderAPI**, **TAB** (`%skills_skill%`), **WorldGuard**, **Vault**, and **LuckPerms**.
