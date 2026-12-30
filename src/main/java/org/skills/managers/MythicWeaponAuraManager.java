package org.skills.managers;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.skills.data.managers.SkilledPlayer;
import org.skills.utils.SkillsItemTag;

import java.util.Locale;

/**
 * Class-specific Mythic Weapon manager:
 * 1. Grants 50% skill cooldown reduction ONLY when holding your own class's Mythic Weapon.
 * 2. Renders sleek geometric particle auras strictly at boot-level or behind the player's back
 *    so they look dramatic in third-person and to other players without ever flooding first-person view.
 */
public final class MythicWeaponAuraManager {
    private static int tickStep = 0;
    private static boolean started = false;
    private static final ThreadLocal<ItemStack> PENDING_ITEM = new ThreadLocal<>();

    public static void setPendingItem(ItemStack item) {
        PENDING_ITEM.set(item);
    }

    public static void clearPendingItem() {
        PENDING_ITEM.remove();
    }

    private MythicWeaponAuraManager() {
    }

    public static void start(Plugin plugin) {
        if (started || plugin == null) return;
        started = true;
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            tickStep = (tickStep + 1) & 0x7FFF;
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.isOnline() || player.isDead() || player.isInvisible()) continue;

                String weaponId = resolveWeapon(player.getInventory().getItemInMainHand());
                if (weaponId == null) {
                    weaponId = resolveWeapon(player.getInventory().getItemInOffHand());
                }
                if (weaponId != null) {
                    if ("WEAPON_DRAGOON".equals(weaponId)) {
                        stripLunge(player.getInventory().getItemInMainHand());
                        stripLunge(player.getInventory().getItemInOffHand());
                    }
                    spawnAura(player, weaponId);
                }
            }
        }, 20L, 4L);
    }

    /**
     * Returns true ONLY if the player is holding the Mythic Weapon that matches their active SkillsPro class.
     */
    public static boolean isHoldingMatchingClassWeapon(SkilledPlayer info) {
        if (info == null) return false;
        Player player = info.getPlayer();
        if (player == null || !player.isOnline()) return false;
        String skillName = info.getSkillName();
        if (skillName == null || skillName.isEmpty() || skillName.equalsIgnoreCase("none")) return false;

        String expected = "WEAPON_" + skillName.toUpperCase(Locale.ENGLISH);
        String pending = resolveWeapon(PENDING_ITEM.get());
        if (expected.equals(pending)) return true;
        String main = resolveWeapon(player.getInventory().getItemInMainHand());
        if (expected.equals(main)) return true;
        String off = resolveWeapon(player.getInventory().getItemInOffHand());
        return expected.equals(off);
    }

    public static String resolveWeapon(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;

        String tag = SkillsItemTag.get(item);
        if (tag != null && tag.startsWith("WEAPON_")) {
            return tag;
        }

        if (!item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return null;
        String name = meta.getDisplayName();
        if (name.contains("Yamato")) return "WEAPON_VERGIL";
        if (name.contains("Rebellion")) return "WEAPON_DANTE";
        if (name.contains("Longinus")) return "WEAPON_REI";
        if (name.contains("Gungnir") || name.contains("Dragonslayer")) return "WEAPON_DRAGOON";
        if (name.contains("Mjolnir") || name.contains("Grond")) return "WEAPON_TITAN";
        if (name.contains("Excalibur")) return "WEAPON_SWORDSMAN";
        if (name.contains("Aegis Breaker")) return "WEAPON_JUGGERNAUT";
        if (name.contains("Starfall")) return "WEAPON_ARBALIST";
        if (name.contains("Astral Spire")) return "WEAPON_MAGE";
        if (name.contains("Solar Flare")) return "WEAPON_FIREMAGE";
        if (name.contains("Seraphim")) return "WEAPON_PRIEST";
        if (name.contains("Crimson Fang")) return "WEAPON_VAMPIRE";
        if (name.contains("Void Maw")) return "WEAPON_DEVOURER";
        if (name.contains("Twinlight")) return "WEAPON_EIDOLON";
        return null;
    }

    private static void spawnAura(Player player, String weaponId) {
        World w = player.getWorld();
        Location base = player.getLocation();
        double x = base.getX();
        double y = base.getY();
        double z = base.getZ();

        // Horizontal facing vectors for clean behind-the-back geometry (never in front of eyes!)
        double yawRad = Math.toRadians(base.getYaw());
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = -fwdZ;
        double rightZ = fwdX;

        double a = tickStep * 0.35;

        switch (weaponId) {
            case "WEAPON_VERGIL": {
                // Rotating 3-point ice-cyan Yamato floor sigil + 2 spectral Mirage Blades behind shoulders
                for (int i = 0; i < 3; i++) {
                    double ang = a + (i * Math.PI * 2.0 / 3.0);
                    double rx = Math.cos(ang) * 0.95;
                    double rz = Math.sin(ang) * 0.95;
                    spawnDust(w, x + rx, y + 0.08, z + rz, 0, 229, 255, 0.85f);
                }
                double bx = x - fwdX * 0.55;
                double bz = z - fwdZ * 0.55;
                double hover = Math.sin(a * 1.4) * 0.12;
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, bx + rightX * 0.58, y + 1.25 + hover, bz + rightZ * 0.58, 1, 0.01, 0.01, 0.01, 0.004);
                w.spawnParticle(Particle.END_ROD, bx - rightX * 0.58, y + 1.25 - hover, bz - rightZ * 0.58, 1, 0.01, 0.01, 0.01, 0.003);
                break;
            }

            case "WEAPON_DANTE": {
                // Sleek crimson-obsidian Demon Mini-Wings cleanly behind the shoulders + hellfire heel embers
                double bx = x - fwdX * 0.48;
                double bz = z - fwdZ * 0.48;
                double flap = Math.sin(a * 1.1) * 0.12;
                int seg = tickStep % 2; // alternate inner/outer wing points for ultra-low particle budget
                for (int side = -1; side <= 1; side += 2) {
                    double t = (seg == 0) ? 0.55 : 0.98;
                    double lift = (seg == 0) ? (0.28 + flap) : (0.58 + flap * 1.4);
                    double wx = bx + rightX * (side * t) - fwdX * (t * 0.28);
                    double wz = bz + rightZ * (side * t) - fwdZ * (t * 0.28);
                    spawnDust(w, wx, y + 1.05 + lift, wz, 232, 18, 42, 0.95f);
                    spawnDust(w, wx, y + 0.85 + lift * 0.7, wz, 35, 8, 18, 0.85f);
                }
                w.spawnParticle(Particle.FLAME, x + Math.cos(a * 2) * 0.55, y + 0.1, z + Math.sin(a * 2) * 0.55, 1, 0.02, 0.02, 0.02, 0.008);
                break;
            }

            case "WEAPON_REI": {
                // Golden-orange octagonal A.T. Field floor vertices + crimson Longinus twin-helix behind back
                int offset = tickStep % 2;
                for (int i = 0; i < 4; i++) {
                    double ang = a * 0.35 + ((i * 2 + offset) * Math.PI * 2.0 / 8.0);
                    spawnDust(w, x + Math.cos(ang) * 0.95, y + 0.08, z + Math.sin(ang) * 0.95, 255, 165, 30, 0.9f);
                }
                double bx = x - fwdX * 0.52;
                double bz = z - fwdZ * 0.52;
                double h = ((tickStep % 10) / 10.0) * 1.15;
                double swirl = Math.sin(a * 1.6) * 0.32;
                spawnDust(w, bx + rightX * swirl, y + 0.45 + h, bz + rightZ * swirl, 225, 18, 38, 1.0f);
                spawnDust(w, bx - rightX * swirl, y + 0.45 + h, bz - rightZ * swirl, 145, 8, 22, 0.95f);
                w.spawnParticle(Particle.END_ROD, bx, y + 1.55, bz, 1, 0.06, 0.06, 0.06, 0.003);
                break;
            }

            case "WEAPON_DRAGOON": {
                // Double-helix golden lightning coil from boots to waist
                double h = ((tickStep % 10) / 10.0) * 0.95;
                double r = 0.88 - (h * 0.2);
                spawnDust(w, x + Math.cos(a * 1.6) * r, y + 0.08 + h, z + Math.sin(a * 1.6) * r, 248, 180, 24, 0.95f);
                spawnDust(w, x - Math.cos(a * 1.6) * r, y + 0.08 + h, z - Math.sin(a * 1.6) * r, 255, 238, 150, 0.85f);
                w.spawnParticle(Particle.ELECTRIC_SPARK, x + Math.cos(a * 1.6) * 0.75, y + 0.15, z + Math.sin(a * 1.6) * 0.75, 2, 0.06, 0.05, 0.06, 0.02);
                break;
            }

            case "WEAPON_TITAN": {
                // Sauron's Grond: Volcanic Mordor obsidian-fire cyclone + expanding magma-shadow floor ring
                double windR = 0.72;
                w.spawnParticle(Particle.SMOKE, x + Math.cos(a * 1.8) * windR, y + 0.14, z + Math.sin(a * 1.8) * windR, 1, 0.03, 0.01, 0.03, 0.01);
                spawnDust(w, x - Math.cos(a * 1.8) * windR, y + 0.12, z - Math.sin(a * 1.8) * windR, 255, 85, 10, 0.95f);
                double pulseR = 0.45 + ((tickStep % 8) / 8.0) * 1.05;
                for (int i = 0; i < 4; i++) {
                    double ang = a * 0.5 + (i * Math.PI * 0.5);
                    spawnDust(w, x + Math.cos(ang) * pulseR, y + 0.06, z + Math.sin(ang) * pulseR, 195, 25, 15, 0.95f);
                }
                break;
            }

            case "WEAPON_SWORDSMAN": {
                // Sovereign golden floor crest
                for (int i = 0; i < 3; i++) {
                    double ang = a + (i * Math.PI * 2.0 / 3.0);
                    spawnDust(w, x + Math.cos(ang) * 0.9, y + 0.08, z + Math.sin(ang) * 0.9, 255, 215, 65, 0.9f);
                }
                w.spawnParticle(Particle.END_ROD, x - fwdX * 0.5, y + 1.0, z - fwdZ * 0.5, 1, 0.15, 0.15, 0.15, 0.005);
                break;
            }

            case "WEAPON_JUGGERNAUT": {
                // Heavy steel-iron hex ground shield ring
                for (int i = 0; i < 3; i++) {
                    double ang = a * 0.6 + (i * Math.PI * 2.0 / 3.0);
                    spawnDust(w, x + Math.cos(ang) * 0.95, y + 0.1, z + Math.sin(ang) * 0.95, 185, 198, 215, 1.05f);
                }
                w.spawnParticle(Particle.ENCHANTED_HIT, x + Math.cos(a) * 0.8, y + 0.25, z + Math.sin(a) * 0.8, 2, 0.06, 0.06, 0.06, 0.01);
                break;
            }

            case "WEAPON_ARBALIST": {
                // Emerald starlight floor trail + quiver glint behind back
                spawnDust(w, x + Math.cos(a) * 0.8, y + 0.1, z + Math.sin(a) * 0.8, 45, 225, 140, 0.85f);
                w.spawnParticle(Particle.GLOW, x - fwdX * 0.5 + rightX * 0.3, y + 1.15, z - fwdZ * 0.5 + rightZ * 0.3, 1, 0.05, 0.05, 0.05, 0.005);
                w.spawnParticle(Particle.HAPPY_VILLAGER, x - Math.cos(a) * 0.8, y + 0.12, z - Math.sin(a) * 0.8, 1, 0.04, 0.04, 0.04, 0.01);
                break;
            }

            case "WEAPON_MAGE": {
                // Arcane floor sigil + rising enchantment runes from boots
                for (int i = 0; i < 3; i++) {
                    double ang = a + (i * Math.PI * 2.0 / 3.0);
                    spawnDust(w, x + Math.cos(ang) * 0.95, y + 0.08, z + Math.sin(ang) * 0.95, 99, 102, 241, 0.9f);
                }
                w.spawnParticle(Particle.ENCHANT, x - fwdX * 0.4, y + 0.9, z - fwdZ * 0.4, 4, 0.35, 0.2, 0.35, 0.3);
                break;
            }

            case "WEAPON_FIREMAGE": {
                // Spinning solar flame corona at boots
                for (int i = 0; i < 2; i++) {
                    double ang = a * 1.4 + (i * Math.PI);
                    w.spawnParticle(Particle.FLAME, x + Math.cos(ang) * 0.85, y + 0.1, z + Math.sin(ang) * 0.85, 1, 0.02, 0.02, 0.02, 0.01);
                    spawnDust(w, x + Math.cos(ang + 0.8) * 0.85, y + 0.08, z + Math.sin(ang + 0.8) * 0.85, 255, 95, 15, 0.95f);
                }
                break;
            }

            case "WEAPON_PRIEST": {
                // Floating golden Seraphim halo cleanly above the head (y + 2.18, never blocks camera!)
                for (int i = 0; i < 3; i++) {
                    double ang = a + (i * Math.PI * 2.0 / 3.0);
                    spawnDust(w, x + Math.cos(ang) * 0.44, y + 2.18, z + Math.sin(ang) * 0.44, 255, 245, 195, 0.75f);
                }
                w.spawnParticle(Particle.END_ROD, x + Math.cos(a) * 0.44, y + 2.18, z + Math.sin(a) * 0.44, 1, 0, 0, 0, 0.002);
                break;
            }

            case "WEAPON_VAMPIRE": {
                // Dark crimson bat-wing silhouette behind back + blood floor mist
                double bx = x - fwdX * 0.5;
                double bz = z - fwdZ * 0.5;
                for (int side = -1; side <= 1; side += 2) {
                    spawnDust(w, bx + rightX * (side * 0.75), y + 1.25 + Math.sin(a) * 0.1, bz + rightZ * (side * 0.75), 195, 8, 32, 1.0f);
                }
                spawnDust(w, x + Math.cos(a) * 0.85, y + 0.08, z + Math.sin(a) * 0.85, 110, 0, 18, 0.95f);
                w.spawnParticle(Particle.CRIMSON_SPORE, x, y + 0.2, z, 2, 0.4, 0.1, 0.4, 0.01);
                break;
            }

            case "WEAPON_DEVOURER": {
                // Abyssal void floor vortex + rising sculk soul
                for (int i = 0; i < 2; i++) {
                    double ang = a * 1.3 + (i * Math.PI);
                    spawnDust(w, x + Math.cos(ang) * 0.9, y + 0.08, z + Math.sin(ang) * 0.9, 115, 35, 215, 0.95f);
                }
                w.spawnParticle(Particle.DRAGON_BREATH, x - Math.cos(a) * 0.75, y + 0.12, z - Math.sin(a) * 0.75, 1, 0.02, 0.02, 0.02, 0.01);
                if (tickStep % 3 == 0) {
                    w.spawnParticle(Particle.SCULK_SOUL, x - fwdX * 0.55, y + 0.4, z - fwdZ * 0.55, 1, 0.1, 0.05, 0.1, 0.015);
                }
                break;
            }

            case "WEAPON_EIDOLON": {
                // Yin-Yang Light & Dark twin chasing floor ring
                double rx = Math.cos(a * 1.4) * 0.92;
                double rz = Math.sin(a * 1.4) * 0.92;
                spawnDust(w, x + rx, y + 0.08, z + rz, 245, 250, 255, 0.9f);
                w.spawnParticle(Particle.END_ROD, x + rx, y + 0.12, z + rz, 1, 0, 0, 0, 0.003);
                spawnDust(w, x - rx, y + 0.08, z - rz, 55, 20, 95, 0.95f);
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, x - rx, y + 0.12, z - rz, 1, 0, 0, 0, 0.005);
                break;
            }

            default:
                break;
        }
    }

    private static void spawnDust(World world, double x, double y, double z, int r, int g, int b, float size) {
        world.spawnParticle(Particle.DUST, x, y, z, 1, 0.02, 0.02, 0.02, 0, new Particle.DustOptions(Color.fromRGB(r, g, b), size));
    }

    private static void stripLunge(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return;
        Enchantment lunge = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("lunge"));
        if (lunge == null) return;
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasEnchant(lunge)) {
            meta.removeEnchant(lunge);
            item.setItemMeta(meta);
        }
    }
}
