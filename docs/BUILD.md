# Build & Deployment Guide (`SkillsPro 26.2`)

## Prerequisites

| Requirement | Verified Version |
| :--- | :--- |
| **JDK** | Eclipse Temurin **JDK 25** |
| **Gradle** | **Gradle 9.9.4+** |
| **Shadow Plugin** | `com.gradleup.shadow` `9.6.1` |
| **Target Server** | Purpur / Paper **26.2** |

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

> [!IMPORTANT]
> Only deploy **one** `SkillsPro-*.jar` into `plugins/`. Do not leave both a thin JAR and a `-all.jar` / shaded JAR in the same server `plugins/` folder.

---

## Dependency & Resolution Notes

- **XSeries `14.0.0`:** Shaded directly via `com.github.cryptomorin:XSeries:14.0.0` for `26.2` enum compatibility (`MACE`, `*_SPEAR`, `WIND_CHARGE`, `SONIC_BOOM`).
- **Guava `33.5.0-jre`:** `build.gradle` enforces `jreRuntimeElements` capability resolution so Spigot/Paper API and WorldEdit/WorldGuard do not collide on Guava Android vs JRE variants.
- **Local Soft-Dependencies:** Optional hook JARs (when not mirrored on Maven Central) live under `local-libs/`.

---

## Server Deployment Checklist

1. Copy `SkillsPro-20.0.0.jar` into `plugins/`.
2. Start Purpur `26.2` once to generate `plugins/SkillsPro/Skills/{vergil,dragoon,titan}.yml`.
3. Verify console startup output reports:
   - `12` classes loaded (`vergil`, `dragoon`, `titan`, plus all 9 classic classes)
   - `514` language statements loaded
   - `0` exceptions or missing material warnings
4. Optional integrations automatically hook on boot: **PlaceholderAPI**, **TAB** (`%skills_skill%`), **MythicMobs**, **WorldGuard**, **Vault**, and **LuckPerms**.
