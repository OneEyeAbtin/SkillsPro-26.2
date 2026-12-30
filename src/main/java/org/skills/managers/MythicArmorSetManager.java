package org.skills.managers;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.skills.abilities.rei.ReiPassive;
import org.skills.utils.EntityUtil;
import org.skills.utils.SkillsItemTag;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Elite 5 Mythic Armor Set Manager:
 * - Detects full 4-piece Elite Armor sets (Vergil, Dante, Rei, Ornstein, Sauron)
 * - Renders signature geometric set-bonus particle auras (strictly boot-level or behind back)
 * - Grants genuine endgame combat set bonuses (A.T. Field Matrix, Devil Trigger, True Motivation,
 *   Dragonslayer's Grace, and One Ring Dominion).
 */
public final class MythicArmorSetManager implements Listener {
    private static int tickStep = 0;
    private static boolean started = false;

    private static final Map<UUID, Long> REI_BLOCK_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DANTE_BURST_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> VERGIL_HIT_COUNT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ORNSTEIN_LIGHTNING_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ORNSTEIN_GUTS_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SAURON_SLAM_CD = new ConcurrentHashMap<>();

    public static void start(Plugin plugin) {
        if (started || plugin == null) return;
        started = true;
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            tickStep = (tickStep + 1) & 0x7FFF;
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.isOnline() || player.isDead() || player.isInvisible()) continue;
                String setId = getEquippedFullSet(player);
                if (setId == null) continue;

                spawnSetAura(player, setId);

                // Refresh passive speed buffs every ~2s
                if (tickStep % 10 == 0) {
                    if ("ARMOR_VERGIL".equals(setId) || "ARMOR_ORNSTEIN".equals(setId)) {
                        applyEffect(player, XPotion.SPEED, 60, 0);
                    }
                }
            }
        }, 25L, 4L);
    }

    public static String resolveArmor(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;

        String tag = SkillsItemTag.get(item);
        if (tag != null && tag.startsWith("ARMOR_")) {
            return tag;
        }

        if (!item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return null;
        String name = meta.getDisplayName();
        if (name.contains("Eva-00") || name.contains("Plugsuit")) return "ARMOR_REI";
        if (name.contains("Devil Trigger") || name.contains("Devil Hunter")) return "ARMOR_DANTE";
        if (name.contains("Dark Slayer")) return "ARMOR_VERGIL";
        if (name.contains("Dragonslayer") || name.contains("Lionplate")) return "ARMOR_ORNSTEIN";
        if (name.contains("Dark Lord") || name.contains("Mordor")) return "ARMOR_SAURON";
        return null;
    }

    public static String getEquippedFullSet(Player player) {
        ItemStack[] armor = player.getInventory().getArmorContents();
        if (armor == null || armor.length < 4) return null;
        String setId = null;
        for (ItemStack piece : armor) {
            String resolved = resolveArmor(piece);
            if (resolved == null) return null;
            if (setId == null) setId = resolved;
            else if (!setId.equals(resolved)) return null;
        }
        return setId;
    }

    private static void applyEffect(Player player, XPotion xpotion, int durationTicks, int amplifier) {
        if (!xpotion.isSupported()) return;
        PotionEffect effect = xpotion.buildPotionEffect(durationTicks, amplifier);
        if (effect != null) player.addPotionEffect(effect);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        String setId = getEquippedFullSet(player);
        // Sauron's One Ring Dominion grants 100% Fall Damage Immunity for endless Elytra Mace dives!
        if ("ARMOR_SAURON".equals(setId)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDefend(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        String setId = getEquippedFullSet(player);
        if (setId == null) return;

        long now = System.currentTimeMillis();

        // REI — A.T. Field Matrix: Negate 1 full attack every 10s with octagonal golden burst!
        if ("ARMOR_REI".equals(setId)) {
            Long next = REI_BLOCK_CD.get(player.getUniqueId());
            if (next == null || now >= next) {
                REI_BLOCK_CD.put(player.getUniqueId(), now + 10_000L);
                event.setCancelled(true);
                World w = player.getWorld();
                Location c = player.getLocation().add(0, 1.0, 0);
                for (int i = 0; i < 8; i++) {
                    double ang = (i * Math.PI * 2.0) / 8.0;
                    spawnDust(w, c.getX() + Math.cos(ang) * 1.4, c.getY(), c.getZ() + Math.sin(ang) * 1.4, 255, 165, 25, 1.35f);
                }
                XSound.BLOCK_BEACON_DEACTIVATE.record().withPitch(1.65f).soundPlayer().atLocation(c).play();
                player.sendActionBar("§6§l⬡ A.T. FIELD MATRIX §8— §eAttack Neutralized!");
                ReiPassive.addSync(player, 15.0);
                if (event.getDamager() instanceof LivingEntity) {
                    LivingEntity atk = (LivingEntity) event.getDamager();
                    Vector push = atk.getLocation().toVector().subtract(player.getLocation().toVector());
                    if (push.lengthSquared() < 0.01) push = new Vector(0, 0.4, 0);
                    atk.setVelocity(push.normalize().multiply(0.95).setY(0.35));
                }
                return;
            }
        }

        // DANTE — Devil Trigger: Combat Regeneration I + automatic Sin Explosion below 30% HP (45s CD)
        if ("ARMOR_DANTE".equals(setId)) {
            applyEffect(player, XPotion.REGENERATION, 80, 0);
            AttributeInstance maxHpAttr = player.getAttribute(Attribute.MAX_HEALTH);
            double maxHp = maxHpAttr != null ? maxHpAttr.getValue() : 20.0;
            if ((player.getHealth() - event.getFinalDamage()) <= maxHp * 0.30) {
                Long next = DANTE_BURST_CD.get(player.getUniqueId());
                if (next == null || now >= next) {
                    DANTE_BURST_CD.put(player.getUniqueId(), now + 45_000L);
                    applyEffect(player, XPotion.RESISTANCE, 80, 1);
                    Location c = player.getLocation().add(0, 1.0, 0);
                    World w = player.getWorld();
                    for (int i = 0; i < 16; i++) {
                        double ang = (i * Math.PI * 2.0) / 16.0;
                        spawnDust(w, c.getX() + Math.cos(ang) * 2.4, c.getY(), c.getZ() + Math.sin(ang) * 2.4, 235, 20, 40, 1.5f);
                    }
                    w.spawnParticle(Particle.FLAME, c, 28, 1.4, 0.5, 1.4, 0.12);
                    XSound.ENTITY_GENERIC_EXPLODE.record().withVolume(0.85f).withPitch(0.85f).soundPlayer().atLocation(c).play();
                    player.sendActionBar("§4§l🔥 DEVIL TRIGGER BURST §8— §cSin Eruption!");
                    for (Entity e : w.getNearbyEntities(c, 6.0, 3.5, 6.0)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        LivingEntity target = (LivingEntity) e;
                        DamageManager.damage(target, player, 12.0);
                        target.setFireTicks(60);
                        Vector push = target.getLocation().toVector().subtract(c.toVector());
                        if (push.lengthSquared() < 0.01) push = new Vector(0, 0.5, 0);
                        target.setVelocity(push.normalize().multiply(1.25).setY(0.45));
                    }
                }
            }
        }

        // ORNSTEIN — Dragonslayer's Grace: Cheat death once every 60s with a golden lightning shockwave!
        if ("ARMOR_ORNSTEIN".equals(setId)) {
            if (event.getFinalDamage() >= player.getHealth()) {
                Long next = ORNSTEIN_GUTS_CD.get(player.getUniqueId());
                if (next == null || now >= next) {
                    ORNSTEIN_GUTS_CD.put(player.getUniqueId(), now + 60_000L);
                    event.setCancelled(true);
                    player.setHealth(Math.min(6.0, player.getAttribute(Attribute.MAX_HEALTH).getValue()));
                    applyEffect(player, XPotion.SPEED, 100, 1);
                    applyEffect(player, XPotion.RESISTANCE, 60, 1);
                    Location c = player.getLocation();
                    c.getWorld().strikeLightningEffect(c);
                    c.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, c.clone().add(0, 1, 0), 30, 1.5, 0.8, 1.5, 0.15);
                    player.sendActionBar("§6§l⚡ DRAGONSLAYER'S GRACE §8— §eDefied Death!");
                    for (Entity e : c.getWorld().getNearbyEntities(c, 5.5, 3.0, 5.5)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        LivingEntity target = (LivingEntity) e;
                        DamageManager.damage(target, player, 10.0);
                        Vector push = target.getLocation().toVector().subtract(c.toVector());
                        if (push.lengthSquared() < 0.01) push = new Vector(0, 0.5, 0);
                        target.setVelocity(push.normalize().multiply(1.2).setY(0.45));
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;
        Player player = (Player) event.getDamager();
        LivingEntity target = (LivingEntity) event.getEntity();
        String setId = getEquippedFullSet(player);
        if (setId == null) return;

        long now = System.currentTimeMillis();
        Material held = player.getInventory().getItemInMainHand().getType();

        // VERGIL — True Motivation: Every 4th melee strike unleashes a free spectral Phantom Blade!
        if ("ARMOR_VERGIL".equals(setId)) {
            int hits = VERGIL_HIT_COUNT.merge(player.getUniqueId(), 1, Integer::sum);
            if (hits >= 4) {
                VERGIL_HIT_COUNT.put(player.getUniqueId(), 0);
                event.setDamage(event.getDamage() + 6.0);
                Location tLoc = target.getLocation().add(0, 1.1, 0);
                spawnDust(tLoc.getWorld(), tLoc.getX(), tLoc.getY(), tLoc.getZ(), 0, 229, 255, 1.4f);
                tLoc.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, tLoc, 8, 0.3, 0.3, 0.3, 0.05);
                XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withPitch(1.75f).soundPlayer().atLocation(tLoc).play();
            }
        }

        // DANTE — Devil Trigger: Combat Regeneration I on hit
        if ("ARMOR_DANTE".equals(setId)) {
            applyEffect(player, XPotion.REGENERATION, 80, 0);
        }

        // REI — Extra Sync Ratio buildup on Trident strike
        if ("ARMOR_REI".equals(setId) && held == Material.TRIDENT) {
            ReiPassive.addSync(player, 2.5);
        }

        // ORNSTEIN — Golden Lightning Spear Strikes (+3 bonus lightning dmg every 2s)
        if ("ARMOR_ORNSTEIN".equals(setId) && held.name().endsWith("_SPEAR")) {
            Long next = ORNSTEIN_LIGHTNING_CD.get(player.getUniqueId());
            if (next == null || now >= next) {
                ORNSTEIN_LIGHTNING_CD.put(player.getUniqueId(), now + 2_000L);
                event.setDamage(event.getDamage() + 3.0);
                Location tLoc = target.getLocation().add(0, 1.0, 0);
                tLoc.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, tLoc, 14, 0.35, 0.5, 0.35, 0.08);
                spawnDust(tLoc.getWorld(), tLoc.getX(), tLoc.getY(), tLoc.getZ(), 255, 200, 40, 1.3f);
                XSound.ENTITY_LIGHTNING_BOLT_IMPACT.record().withVolume(0.35f).withPitch(1.8f).soundPlayer().atLocation(tLoc).play();
            }
        }

        // SAURON — One Ring Dominion: Aerial Mace smashes (>= 3m fall) erupt in Mordor Shadow-Flame!
        if ("ARMOR_SAURON".equals(setId) && held == Material.MACE && player.getFallDistance() >= 3.0f) {
            Long next = SAURON_SLAM_CD.get(player.getUniqueId());
            if (next == null || now >= next) {
                SAURON_SLAM_CD.put(player.getUniqueId(), now + 4_000L);
                Location c = target.getLocation().add(0, 0.4, 0);
                World w = c.getWorld();
                for (int i = 0; i < 16; i++) {
                    double ang = (i * Math.PI * 2.0) / 16.0;
                    spawnDust(w, c.getX() + Math.cos(ang) * 3.2, c.getY(), c.getZ() + Math.sin(ang) * 3.2, 255, 75, 10, 1.5f);
                }
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, c, 20, 1.5, 0.3, 1.5, 0.08);
                XSound.ENTITY_BLAZE_SHOOT.record().withPitch(0.55f).soundPlayer().atLocation(c).play();
                for (Entity e : w.getNearbyEntities(c, 5.0, 3.0, 5.0)) {
                    if (EntityUtil.filterEntity(player, e) || e == target) continue;
                    LivingEntity nearby = (LivingEntity) e;
                    DamageManager.damage(nearby, player, 8.0);
                    nearby.setFireTicks(60);
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        REI_BLOCK_CD.remove(id);
        DANTE_BURST_CD.remove(id);
        VERGIL_HIT_COUNT.remove(id);
        ORNSTEIN_LIGHTNING_CD.remove(id);
        ORNSTEIN_GUTS_CD.remove(id);
        SAURON_SLAM_CD.remove(id);
    }

    private static void spawnSetAura(Player player, String setId) {
        World w = player.getWorld();
        Location base = player.getLocation();
        double x = base.getX();
        double y = base.getY();
        double z = base.getZ();

        double yawRad = Math.toRadians(base.getYaw());
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = -fwdZ;
        double rightZ = fwdX;
        double a = tickStep * 0.32;

        switch (setId) {
            case "ARMOR_REI": {
                // Pulsing golden-orange octagonal A.T. Field panels at boot/waist level
                double r = 1.05 + Math.sin(a * 0.8) * 0.08;
                int offset = tickStep % 2;
                for (int i = 0; i < 4; i++) {
                    double ang = a * 0.28 + ((i * 2 + offset) * Math.PI * 2.0 / 8.0);
                    spawnDust(w, x + Math.cos(ang) * r, y + 0.14, z + Math.sin(ang) * r, 255, 165, 28, 0.95f);
                }
                double bx = x - fwdX * 0.52;
                double bz = z - fwdZ * 0.52;
                spawnDust(w, bx, y + 1.15, bz, 220, 245, 255, 0.85f);
                break;
            }
            case "ARMOR_DANTE": {
                // Blazing Devil Trigger crimson-obsidian wings behind back
                double bx = x - fwdX * 0.50;
                double bz = z - fwdZ * 0.50;
                double flap = Math.sin(a * 1.15) * 0.14;
                int seg = tickStep % 2;
                for (int side = -1; side <= 1; side += 2) {
                    double t = (seg == 0) ? 0.62 : 1.08;
                    double lift = (seg == 0) ? (0.30 + flap) : (0.66 + flap * 1.4);
                    double wx = bx + rightX * (side * t) - fwdX * (t * 0.30);
                    double wz = bz + rightZ * (side * t) - fwdZ * (t * 0.30);
                    spawnDust(w, wx, y + 1.05 + lift, wz, 240, 22, 42, 1.0f);
                    spawnDust(w, wx, y + 0.82 + lift * 0.65, wz, 30, 6, 15, 0.9f);
                }
                break;
            }
            case "ARMOR_VERGIL": {
                // Ice-cyan Yamato crest at feet + spectral cloak shimmer behind back
                for (int i = 0; i < 3; i++) {
                    double ang = a + (i * Math.PI * 2.0 / 3.0);
                    spawnDust(w, x + Math.cos(ang) * 1.02, y + 0.1, z + Math.sin(ang) * 1.02, 0, 229, 255, 0.9f);
                }
                double bx = x - fwdX * 0.55;
                double bz = z - fwdZ * 0.55;
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, bx, y + 1.1, bz, 1, 0.25, 0.25, 0.25, 0.005);
                break;
            }
            case "ARMOR_ORNSTEIN": {
                // Golden Dragonslayer lightning double-coil at boots
                double h = ((tickStep % 10) / 10.0) * 0.9;
                double r = 0.95 - (h * 0.18);
                spawnDust(w, x + Math.cos(a * 1.6) * r, y + 0.1 + h, z + Math.sin(a * 1.6) * r, 255, 195, 35, 0.95f);
                spawnDust(w, x - Math.cos(a * 1.6) * r, y + 0.1 + h, z - Math.sin(a * 1.6) * r, 255, 240, 145, 0.85f);
                w.spawnParticle(Particle.ELECTRIC_SPARK, x - fwdX * 0.45, y + 1.15, z - fwdZ * 0.45, 2, 0.2, 0.25, 0.2, 0.02);
                break;
            }
            case "ARMOR_SAURON": {
                // Volcanic Mordor obsidian-fire floor ring + blazing Eye embers behind shoulders
                for (int i = 0; i < 3; i++) {
                    double ang = a * 0.8 + (i * Math.PI * 2.0 / 3.0);
                    spawnDust(w, x + Math.cos(ang) * 1.05, y + 0.08, z + Math.sin(ang) * 1.05, 255, 72, 10, 1.0f);
                }
                double bx = x - fwdX * 0.55;
                double bz = z - fwdZ * 0.55;
                spawnDust(w, bx, y + 1.35, bz, 255, 110, 10, 1.15f);
                w.spawnParticle(Particle.SMOKE, bx, y + 1.15, bz, 2, 0.22, 0.22, 0.22, 0.01);
                break;
            }
            default:
                break;
        }
    }

    private static void spawnDust(World world, double x, double y, double z, int r, int g, int b, float size) {
        world.spawnParticle(Particle.DUST, x, y, z, 1, 0.02, 0.02, 0.02, 0, new Particle.DustOptions(Color.fromRGB(r, g, b), size));
    }
}
