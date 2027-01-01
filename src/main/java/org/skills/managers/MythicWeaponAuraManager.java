package org.skills.managers;

import com.cryptomorin.xseries.XSound;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.skills.abilities.dante.DantePassive;
import org.skills.abilities.dragoon.DragoonPassive;
import org.skills.abilities.rei.ReiPassive;
import org.skills.abilities.titan.TitanPassive;
import org.skills.abilities.vergil.VergilPassive;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsPro;
import org.skills.utils.EntityUtil;
import org.skills.utils.SkillsItemTag;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Class-specific Mythic Weapon manager:
 * 1. Grants 50% skill cooldown reduction ONLY when holding your own class's Mythic Weapon.
 * 2. Renders sleek geometric particle auras strictly at boot-level or behind the player's back.
 * 3. Fires signature Elite 5 Weapon Secondary-Hit AoE effects (same DMG as the weapon hit, 2 ticks later!)
 *    + reliable Rebellion Greatsword Lifesteal!
 */
public final class MythicWeaponAuraManager implements Listener {
    private static int tickStep = 0;
    private static boolean started = false;
    private static final ThreadLocal<ItemStack> PENDING_ITEM = new ThreadLocal<>();
    private static final Map<UUID, Long> WEAPON_PROC_CD = new ConcurrentHashMap<>();
    private static final Set<UUID> IN_WEAPON_PROC = ConcurrentHashMap.newKeySet();

    public MythicWeaponAuraManager() {
    }

    public static void setPendingItem(ItemStack item) {
        PENDING_ITEM.set(item);
    }

    public static void clearPendingItem() {
        PENDING_ITEM.remove();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEliteWeaponHit(EntityDamageByEntityEvent event) {
        if (DamageManager.isSkillDamage()) return;
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;

        Player player = (Player) event.getDamager();
        if (IN_WEAPON_PROC.contains(player.getUniqueId())) return;

        ItemStack held = player.getInventory().getItemInMainHand();
        String weaponId = resolveWeapon(held);
        if (weaponId == null) return;

        // Strict class check: Elite weapon effects & meters ONLY trigger when playing that matching class!
        SkilledPlayer sp = SkilledPlayer.getSkilledPlayer(player);
        if (sp == null || !weaponId.equals("WEAPON_" + sp.getSkillName().toUpperCase(Locale.ENGLISH))) return;

        // Only trigger on the 5 Elite Mythic Weapons (and skip weak spam-clicks < 4.5 dmg!)
        long cdMs;
        switch (weaponId) {
            case "WEAPON_DANTE":   cdMs = 650L; break;
            case "WEAPON_VERGIL":  cdMs = 750L; break;
            case "WEAPON_REI":     cdMs = 650L; break;
            case "WEAPON_DRAGOON": cdMs = 700L; break;
            case "WEAPON_TITAN":   cdMs = 900L; break;
            default: return;
        }

        double hitDmg = event.getDamage();
        if (hitDmg < 4.5) return;

        long now = System.currentTimeMillis();
        Long nextReady = WEAPON_PROC_CD.get(player.getUniqueId());
        if (nextReady != null && now < nextReady) return;
        WEAPON_PROC_CD.put(player.getUniqueId(), now + cdMs);

        LivingEntity primaryTarget = (LivingEntity) event.getEntity();

        // Dante Rebellion Greatsword Lifesteal stays active on charged swings (12% of hit dmg, cap 2.5 HP)
        if ("WEAPON_DANTE".equals(weaponId)) {
            double heal = Math.min(2.5, hitDmg * 0.12);
            AttributeInstance maxAttr = player.getAttribute(Attribute.MAX_HEALTH);
            double maxHp = maxAttr != null ? maxAttr.getValue() : 20.0;
            if (heal > 0.2 && player.getHealth() < maxHp) {
                player.setHealth(Math.min(maxHp, player.getHealth() + heal));
                spawnDust(player.getWorld(), player.getLocation().getX(), player.getLocation().getY() + 1.1, player.getLocation().getZ(), 240, 20, 40, 1.25f);
            }
        }

        // Gate the Elite 5 Signature Double-Hit / Secondary-Slash AoE strictly to MAX BossBar Meter!
        if (!isAtMaxEliteMeter(player, weaponId)) return;

        final double secondHitDmg = hitDmg * ("WEAPON_REI".equals(weaponId) ? 0.85 : 0.70);

        // Fire the signature Secondary-Hit AoE effect 2 ticks later (bypasses i-frames so it acts as a true 2nd hit!)
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (!player.isOnline() || player.isDead()) return;
            IN_WEAPON_PROC.add(player.getUniqueId());
            try {
                triggerEliteSecondaryHit(player, primaryTarget, weaponId, secondHitDmg);
            } finally {
                IN_WEAPON_PROC.remove(player.getUniqueId());
            }
        }, 2L);
    }

    private static boolean isAtMaxEliteMeter(Player player, String weaponId) {
        switch (weaponId) {
            case "WEAPON_VERGIL":  return VergilPassive.getMotivationLevel(player) >= 3;
            case "WEAPON_DANTE":   return DantePassive.isMaxStyle(player);
            case "WEAPON_REI":     return ReiPassive.getSyncProgress(player) >= 0.90;
            case "WEAPON_DRAGOON": return DragoonPassive.getMomentumStacks(player) >= 5;
            case "WEAPON_TITAN":   return TitanPassive.getWrathProgress(player) >= 0.90;
            default:               return false;
        }
    }

    private static void triggerEliteSecondaryHit(Player player, LivingEntity primaryTarget, String weaponId, double dmg) {
        Location eye = player.getEyeLocation();
        World w = eye.getWorld();
        if (w == null) return;
        Location targetLoc = (primaryTarget != null && primaryTarget.isValid())
                ? primaryTarget.getLocation().add(0, 1.0, 0)
                : eye.clone().add(eye.getDirection().normalize().multiply(3.0));

        switch (weaponId) {
            case "WEAPON_DANTE": {
                // Crimson Greatsword Crescent Arc (5.5m wide 140-degree sweep in front of Dante!)
                double yawRad = Math.toRadians(eye.getYaw());
                Vector fwd = new Vector(-Math.sin(yawRad), 0, Math.cos(yawRad)).normalize();
                Location origin = player.getLocation().add(0, 1.1, 0);
                for (int i = -9; i <= 9; i++) {
                    double ang = yawRad + Math.toRadians(i * 7.5);
                    double rx = -Math.sin(ang);
                    double rz = Math.cos(ang);
                    for (double dist = 2.4; dist <= 5.2; dist += 1.4) {
                        spawnDust(w, origin.getX() + rx * dist, origin.getY() + (i * 0.03), origin.getZ() + rz * dist, 245, 25, 35, 1.55f);
                    }
                    if (i % 3 == 0) {
                        w.spawnParticle(Particle.FLAME, origin.getX() + rx * 4.2, origin.getY(), origin.getZ() + rz * 4.2, 1, 0.05, 0.05, 0.05, 0.02);
                    }
                }
                XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withVolume(0.95f).withPitch(0.75f).soundPlayer().atLocation(origin).play();
                for (Entity e : w.getNearbyEntities(origin, 5.8, 3.0, 5.8)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    Vector toE = e.getLocation().toVector().subtract(origin.toVector()).setY(0);
                    if (toE.lengthSquared() > 0.01 && toE.normalize().dot(fwd) < -0.15) continue;
                    LivingEntity le = (LivingEntity) e;
                    le.setNoDamageTicks(0);
                    DamageManager.damage(le, player, dmg);
                    le.setFireTicks(Math.max(le.getFireTicks(), 50));
                }
                break;
            }

            case "WEAPON_VERGIL": {
                // Spatial Judgement Rift (4.5m intersecting cyan slash dome around target!)
                for (int s = -6; s <= 6; s++) {
                    double off = s * 0.45;
                    spawnDust(w, targetLoc.getX() + off, targetLoc.getY() + off * 0.4, targetLoc.getZ(), 0, 235, 255, 1.4f);
                    spawnDust(w, targetLoc.getX() - off * 0.5, targetLoc.getY() + off * 0.5, targetLoc.getZ() + off * 0.6, 120, 245, 255, 1.3f);
                    spawnDust(w, targetLoc.getX(), targetLoc.getY() - off * 0.3, targetLoc.getZ() + off, 25, 130, 255, 1.35f);
                }
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, targetLoc, 14, 1.2, 0.8, 1.2, 0.05);
                XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withVolume(0.85f).withPitch(1.85f).soundPlayer().atLocation(targetLoc).play();
                for (Entity e : w.getNearbyEntities(targetLoc, 4.5, 3.0, 4.5)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    LivingEntity le = (LivingEntity) e;
                    le.setNoDamageTicks(0);
                    DamageManager.damage(le, player, dmg);
                }
                break;
            }

            case "WEAPON_REI": {
                // Revamped Evangelion Longinus Cross-Burst + Twin-Helix Piercing Beam (guaranteed hit on target + 7.5m pierce!)
                Vector dir = eye.getDirection().normalize();
                Vector right = dir.clone().crossProduct(new Vector(0, 1, 0));
                if (right.lengthSquared() < 0.01) right = new Vector(1, 0, 0);
                right.normalize();
                Location start = eye.clone().add(0, -0.25, 0);

                // 1. Twin-Helix Crimson/Gold Longinus lance beam shooting 7.5m forward
                for (int step = 1; step <= 22; step++) {
                    double d = step * 0.34;
                    double swirl = Math.sin(step * 0.75) * 0.48;
                    double vSwirl = Math.cos(step * 0.75) * 0.38;
                    Location centerPt = start.clone().add(dir.clone().multiply(d));
                    spawnDust(w, centerPt.getX() + right.getX() * swirl, centerPt.getY() + vSwirl, centerPt.getZ() + right.getZ() * swirl, 240, 15, 38, 1.55f);
                    spawnDust(w, centerPt.getX() - right.getX() * swirl, centerPt.getY() - vSwirl, centerPt.getZ() - right.getZ() * swirl, 255, 175, 25, 1.3f);
                }

                // 2. Iconic Evangelion Crimson Cross Pillar + Shattering Golden Octagonal A.T. Field around target!
                for (int vy = -2; vy <= 7; vy++) {
                    spawnDust(w, targetLoc.getX(), targetLoc.getY() + vy * 0.42, targetLoc.getZ(), 245, 20, 42, 1.75f);
                }
                for (int hx = -4; hx <= 4; hx++) {
                    spawnDust(w, targetLoc.getX() + right.getX() * (hx * 0.42), targetLoc.getY() + 1.45, targetLoc.getZ() + right.getZ() * (hx * 0.42), 255, 45, 55, 1.65f);
                }
                for (int i = 0; i < 8; i++) {
                    double ang = (i * Math.PI * 2.0) / 8.0;
                    spawnDust(w, targetLoc.getX() + Math.cos(ang) * 2.2, targetLoc.getY() + 0.1, targetLoc.getZ() + Math.sin(ang) * 2.2, 255, 168, 22, 1.55f);
                }
                w.spawnParticle(Particle.END_ROD, targetLoc.clone().add(0, 0.8, 0), 16, 0.6, 1.2, 0.6, 0.06);
                XSound.ITEM_TRIDENT_THUNDER.record().withVolume(0.55f).withPitch(1.55f).soundPlayer().atLocation(targetLoc).play();
                XSound.BLOCK_BEACON_DEACTIVATE.record().withVolume(0.85f).withPitch(1.45f).soundPlayer().atLocation(targetLoc).play();
                player.sendActionBar("§4§l🔱 LONGINUS CROSS PIERCE §8— §6A.T. Field Shatter!");

                // 3. Guaranteed secondary hit on primaryTarget + pierce every mob from 0.5m to 7.5m + 2.8m cross splash!
                Set<UUID> hit = ConcurrentHashMap.newKeySet();
                if (primaryTarget != null && primaryTarget.isValid() && !primaryTarget.isDead() && !EntityUtil.filterEntity(player, primaryTarget)) {
                    hit.add(primaryTarget.getUniqueId());
                    primaryTarget.setNoDamageTicks(0);
                    DamageManager.damage(primaryTarget, player, dmg);
                }
                for (Entity e : w.getNearbyEntities(targetLoc, 2.8, 3.0, 2.8)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    if (!hit.add(e.getUniqueId())) continue;
                    LivingEntity le = (LivingEntity) e;
                    le.setNoDamageTicks(0);
                    DamageManager.damage(le, player, dmg);
                }
                for (double d = 0.6; d <= 7.5; d += 1.1) {
                    Location probe = start.clone().add(dir.clone().multiply(d));
                    for (Entity e : w.getNearbyEntities(probe, 1.8, 2.2, 1.8)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        if (!hit.add(e.getUniqueId())) continue;
                        LivingEntity le = (LivingEntity) e;
                        le.setNoDamageTicks(0);
                        DamageManager.damage(le, player, dmg);
                    }
                }
                break;
            }

            case "WEAPON_DRAGOON": {
                // Ornstein Golden Lightning Cross-Nova (5.0m radius around target!)
                for (int i = 0; i < 20; i++) {
                    double ang = (i * Math.PI * 2.0) / 20.0;
                    spawnDust(w, targetLoc.getX() + Math.cos(ang) * 4.5, targetLoc.getY(), targetLoc.getZ() + Math.sin(ang) * 4.5, 255, 205, 30, 1.5f);
                    if (i % 2 == 0) {
                        spawnDust(w, targetLoc.getX() + Math.cos(ang) * 2.4, targetLoc.getY() + 0.3, targetLoc.getZ() + Math.sin(ang) * 2.4, 255, 248, 175, 1.3f);
                    }
                }
                w.spawnParticle(Particle.ELECTRIC_SPARK, targetLoc, 28, 1.8, 0.7, 1.8, 0.12);
                XSound.ENTITY_LIGHTNING_BOLT_IMPACT.record().withVolume(0.55f).withPitch(1.65f).soundPlayer().atLocation(targetLoc).play();
                for (Entity e : w.getNearbyEntities(targetLoc, 5.0, 3.0, 5.0)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    LivingEntity le = (LivingEntity) e;
                    le.setNoDamageTicks(0);
                    DamageManager.damage(le, player, dmg);
                }
                break;
            }

            case "WEAPON_TITAN": {
                // Sauron Grond Mordor Volcanic Quake (5.5m magma-obsidian ground shockwave!)
                Location ground = targetLoc.clone().add(0, -0.7, 0);
                for (int i = 0; i < 22; i++) {
                    double ang = (i * Math.PI * 2.0) / 22.0;
                    spawnDust(w, ground.getX() + Math.cos(ang) * 5.0, ground.getY() + 0.2, ground.getZ() + Math.sin(ang) * 5.0, 255, 72, 10, 1.65f);
                    spawnDust(w, ground.getX() + Math.cos(ang) * 2.8, ground.getY() + 0.35, ground.getZ() + Math.sin(ang) * 2.8, 45, 10, 12, 1.4f);
                }
                w.spawnParticle(Particle.FLAME, ground.clone().add(0, 0.3, 0), 22, 1.8, 0.3, 1.8, 0.08);
                XSound.ITEM_MACE_SMASH_GROUND.record().withVolume(0.9f).withPitch(0.7f).soundPlayer().atLocation(ground).play();
                for (Entity e : w.getNearbyEntities(ground, 5.5, 3.2, 5.5)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    LivingEntity le = (LivingEntity) e;
                    le.setNoDamageTicks(0);
                    DamageManager.damage(le, player, dmg);
                    le.setFireTicks(Math.max(le.getFireTicks(), 40));
                }
                break;
            }

            default:
                break;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        WEAPON_PROC_CD.remove(id);
        IN_WEAPON_PROC.remove(id);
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
                    } else if (tickStep % 15 == 0 && ("WEAPON_DANTE".equals(weaponId) || "WEAPON_REI".equals(weaponId))) {
                        refreshBalancedWeaponStats(player.getInventory().getItemInMainHand(), weaponId);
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

    /**
     * Automatically updates existing players' Rebellion (-2.55 swing speed) and Spear of Longinus (+13.5 dmg, -1.9 speed)
     * in-place so they don't need to re-buy them from /skill shop after balance updates.
     */
    private static void refreshBalancedWeaponStats(ItemStack item, String weaponId) {
        if (item == null || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        boolean changed = false;

        if ("WEAPON_DANTE".equals(weaponId)) {
            var mods = meta.getAttributeModifiers(Attribute.ATTACK_SPEED);
            boolean needsUpdate = true;
            if (mods != null && !mods.isEmpty()) {
                for (AttributeModifier m : mods) {
                    if (Math.abs(m.getAmount() - (-2.55)) < 0.01) needsUpdate = false;
                }
            }
            if (needsUpdate) {
                meta.removeAttributeModifier(Attribute.ATTACK_SPEED);
                meta.addAttributeModifier(Attribute.ATTACK_SPEED,
                        new AttributeModifier(new NamespacedKey(SkillsPro.get(), "dante_swing_speed"), -2.55,
                                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
                changed = true;
            }
        } else if ("WEAPON_REI".equals(weaponId)) {
            var dmgMods = meta.getAttributeModifiers(Attribute.ATTACK_DAMAGE);
            boolean needsDmg = true;
            if (dmgMods != null && !dmgMods.isEmpty()) {
                for (AttributeModifier m : dmgMods) {
                    if (Math.abs(m.getAmount() - 13.5) < 0.01) needsDmg = false;
                }
            }
            if (needsDmg) {
                meta.removeAttributeModifier(Attribute.ATTACK_DAMAGE);
                meta.addAttributeModifier(Attribute.ATTACK_DAMAGE,
                        new AttributeModifier(new NamespacedKey(SkillsPro.get(), "rei_longinus_dmg"), 13.5,
                                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
                meta.removeAttributeModifier(Attribute.ATTACK_SPEED);
                meta.addAttributeModifier(Attribute.ATTACK_SPEED,
                        new AttributeModifier(new NamespacedKey(SkillsPro.get(), "rei_longinus_spd"), -1.9,
                                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
                changed = true;
            }
        }

        if (changed) {
            item.setItemMeta(meta);
        }
    }
}
