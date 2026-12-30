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
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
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
 * - Auto-applies iconic Armor Trims to all 5 Elite Sets
 * - Renders full, crisp, eye-pleasing geometric auras strictly behind the back or at boot level
 *   (Devil Trigger Wings, A.T. Field Octagon Shield, Yamato Mirage Blades, Ornstein Lightning Wings, Eye of Sauron)
 * - Grants empowered endgame 4-piece combat set bonuses!
 */
public final class MythicArmorSetManager implements Listener {
    private static int tickStep = 0;
    private static boolean started = false;

    private static final Map<UUID, Long> REI_BLOCK_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> REI_ABSORB_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DANTE_BURST_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DANTE_SIPHON_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> VERGIL_HIT_COUNT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> VERGIL_PARRY_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ORNSTEIN_LIGHTNING_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ORNSTEIN_GUTS_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SAURON_SLAM_CD = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SAURON_TERROR_CD = new ConcurrentHashMap<>();

    public static void start(Plugin plugin) {
        if (started || plugin == null) return;
        started = true;
        // Run every 2 ticks (10 FPS) for buttery-smooth, crisp geometric particle formations!
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            tickStep = (tickStep + 1) & 0x7FFF;
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.isOnline() || player.isDead() || player.isInvisible()) continue;

                // Ensure equipped Elite pieces always carry their iconic Armor Trim
                if (tickStep % 20 == 0) {
                    ItemStack[] armor = player.getInventory().getArmorContents();
                    boolean changed = false;
                    for (int i = 0; i < armor.length; i++) {
                        if (applyTrimIfMissing(armor[i])) changed = true;
                    }
                    if (changed) player.getInventory().setArmorContents(armor);
                }

                String setId = getEquippedFullSet(player);
                if (setId == null) continue;

                spawnSetAura(player, setId);

                // Refresh passive endgame set buffs every 2 seconds (20 ticks = 10 steps)
                if (tickStep % 10 == 0) {
                    switch (setId) {
                        case "ARMOR_VERGIL":
                            applyEffect(player, XPotion.SPEED, 65, 1);   // Speed II
                            applyEffect(player, XPotion.HASTE, 65, 0);   // Haste I
                            break;
                        case "ARMOR_ORNSTEIN":
                            applyEffect(player, XPotion.SPEED, 65, 1);       // Speed II
                            applyEffect(player, XPotion.JUMP_BOOST, 65, 0);  // Jump Boost I
                            break;
                        case "ARMOR_DANTE":
                            applyEffect(player, XPotion.FIRE_RESISTANCE, 80, 0);
                            break;
                        case "ARMOR_SAURON":
                            applyEffect(player, XPotion.FIRE_RESISTANCE, 80, 0);
                            applyEffect(player, XPotion.STRENGTH, 65, 0);    // Strength I
                            break;
                        case "ARMOR_REI":
                            applyEffect(player, XPotion.WATER_BREATHING, 80, 0);
                            if (player.isInWater()) applyEffect(player, XPotion.DOLPHINS_GRACE, 80, 0);
                            if (ReiPassive.getSyncProgress(player) >= 0.90) {
                                long now = System.currentTimeMillis();
                                Long nextAbs = REI_ABSORB_CD.get(player.getUniqueId());
                                if (nextAbs == null || now >= nextAbs) {
                                    REI_ABSORB_CD.put(player.getUniqueId(), now + 15_000L);
                                    applyEffect(player, XPotion.ABSORPTION, 320, 1); // 4 golden shield hearts!
                                }
                            }
                            break;
                        default:
                            break;
                    }
                }
            }
        }, 20L, 2L);
    }

    /**
     * Applies (or upgrades) the exact per-piece iconic ArmorTrim for each of the Elite 5 sets.
     */
    public static boolean applyTrimIfMissing(ItemStack item) {
        if (item == null || item.getType().isAir()) return false;
        String setId = resolveArmor(item);
        if (setId == null) return false;
        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof ArmorMeta)) return false;
        ArmorMeta armorMeta = (ArmorMeta) meta;

        ArmorTrim desired = getTrimForItem(setId, item.getType());
        if (desired == null) return false;
        if (armorMeta.hasTrim()) {
            ArmorTrim cur = armorMeta.getTrim();
            if (cur != null && cur.getMaterial().equals(desired.getMaterial()) && cur.getPattern().equals(desired.getPattern())) {
                return false;
            }
        }
        armorMeta.setTrim(desired);
        item.setItemMeta(armorMeta);
        return true;
    }

    public static ArmorTrim getTrimForItem(String setId, Material mat) {
        if (setId == null) return null;
        String matName = mat == null ? "" : mat.name();
        switch (setId) {
            case "ARMOR_VERGIL":
                return new ArmorTrim(TrimMaterial.QUARTZ, TrimPattern.SILENCE);
            case "ARMOR_DANTE":
                return new ArmorTrim(TrimMaterial.REDSTONE, TrimPattern.SILENCE);
            case "ARMOR_REI":
                if (matName.endsWith("_HELMET"))     return new ArmorTrim(TrimMaterial.IRON, TrimPattern.EYE);
                if (matName.endsWith("_CHESTPLATE")) return new ArmorTrim(TrimMaterial.NETHERITE, TrimPattern.RAISER);
                if (matName.endsWith("_LEGGINGS"))   return new ArmorTrim(TrimMaterial.NETHERITE, TrimPattern.RIB);
                if (matName.endsWith("_BOOTS"))      return new ArmorTrim(TrimMaterial.NETHERITE, TrimPattern.WILD);
                return new ArmorTrim(TrimMaterial.NETHERITE, TrimPattern.RAISER);
            case "ARMOR_ORNSTEIN":
                return new ArmorTrim(TrimMaterial.REDSTONE, TrimPattern.WARD);
            case "ARMOR_SAURON":
                return new ArmorTrim(TrimMaterial.GOLD, TrimPattern.SILENCE);
            default:
                return null;
        }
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

    private static void healPlayer(Player player, double amount) {
        AttributeInstance maxAttr = player.getAttribute(Attribute.MAX_HEALTH);
        double maxHp = maxAttr != null ? maxAttr.getValue() : 20.0;
        player.setHealth(Math.min(maxHp, player.getHealth() + amount));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        if ("ARMOR_SAURON".equals(getEquippedFullSet(player))) {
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

        // 1. REI — A.T. Field Matrix (8s CD): Full attack nullification + vertical octagon flash + 10 reflect dmg + 2 Hearts heal + +20% Sync!
        if ("ARMOR_REI".equals(setId)) {
            Long next = REI_BLOCK_CD.get(player.getUniqueId());
            if (next == null || now >= next) {
                REI_BLOCK_CD.put(player.getUniqueId(), now + 8_000L);
                event.setCancelled(true);
                healPlayer(player, 4.0);
                World w = player.getWorld();
                Location c = player.getLocation().add(0, 1.1, 0);
                for (int ring = 1; ring <= 2; ring++) {
                    double r = ring * 0.95;
                    for (int i = 0; i < 8; i++) {
                        double ang = (i * Math.PI * 2.0) / 8.0;
                        spawnDust(w, c.getX() + Math.cos(ang) * r, c.getY(), c.getZ() + Math.sin(ang) * r, 255, 165, 20, 1.5f);
                        spawnDust(w, c.getX() + Math.cos(ang) * r, c.getY() + 0.5, c.getZ() + Math.sin(ang) * r, 255, 100, 15, 1.2f);
                    }
                }
                XSound.BLOCK_BEACON_DEACTIVATE.record().withPitch(1.65f).soundPlayer().atLocation(c).play();
                player.sendActionBar("§6§l⬡ A.T. FIELD MATRIX §8— §eNullified + Reflected!");
                ReiPassive.addSync(player, 20.0);
                if (event.getDamager() instanceof LivingEntity) {
                    LivingEntity atk = (LivingEntity) event.getDamager();
                    DamageManager.damage(atk, player, 10.0);
                    Vector push = atk.getLocation().toVector().subtract(player.getLocation().toVector());
                    if (push.lengthSquared() < 0.01) push = new Vector(0, 0.4, 0);
                    atk.setVelocity(push.normalize().multiply(1.2).setY(0.42));
                }
                return;
            }
        }

        // 2. VERGIL — Yamato Spatial Parry (12s CD): Halves incoming hit & blinks cyan counter-slash (8 dmg)!
        if ("ARMOR_VERGIL".equals(setId)) {
            Long next = VERGIL_PARRY_CD.get(player.getUniqueId());
            if (next == null || now >= next) {
                VERGIL_PARRY_CD.put(player.getUniqueId(), now + 12_000L);
                event.setDamage(event.getDamage() * 0.50);
                XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withPitch(1.8f).soundPlayer().atLocation(player.getLocation()).play();
                player.sendActionBar("§b§l⚡ YAMATO PARRY §8— §f-50% Hit + Counter Slash!");
                if (event.getDamager() instanceof LivingEntity) {
                    LivingEntity atk = (LivingEntity) event.getDamager();
                    DamageManager.damage(atk, player, 8.0);
                    Location t = atk.getLocation().add(0, 1.1, 0);
                    for (int i = -4; i <= 4; i++) {
                        spawnDust(t.getWorld(), t.getX() + i * 0.18, t.getY() + i * 0.12, t.getZ(), 0, 235, 255, 1.4f);
                    }
                }
            }
        }

        // 3. DANTE — Devil Trigger: Balanced Strength I + Sin Devil Burst below 35% HP (45s CD, +2.5 Hearts heal + 14 AoE dmg)
        if ("ARMOR_DANTE".equals(setId)) {
            applyEffect(player, XPotion.STRENGTH, 90, 0);
            AttributeInstance maxHpAttr = player.getAttribute(Attribute.MAX_HEALTH);
            double maxHp = maxHpAttr != null ? maxHpAttr.getValue() : 20.0;
            if ((player.getHealth() - event.getFinalDamage()) <= maxHp * 0.35) {
                Long next = DANTE_BURST_CD.get(player.getUniqueId());
                if (next == null || now >= next) {
                    DANTE_BURST_CD.put(player.getUniqueId(), now + 45_000L);
                    healPlayer(player, 5.0);
                    applyEffect(player, XPotion.RESISTANCE, 80, 1);
                    Location c = player.getLocation().add(0, 1.0, 0);
                    World w = player.getWorld();
                    for (int i = 0; i < 24; i++) {
                        double ang = (i * Math.PI * 2.0) / 24.0;
                        spawnDust(w, c.getX() + Math.cos(ang) * 3.2, c.getY(), c.getZ() + Math.sin(ang) * 3.2, 240, 20, 40, 1.6f);
                    }
                    w.spawnParticle(Particle.FLAME, c, 45, 2.0, 0.7, 2.0, 0.15);
                    XSound.ENTITY_GENERIC_EXPLODE.record().withVolume(0.95f).withPitch(0.8f).soundPlayer().atLocation(c).play();
                    player.sendActionBar("§4§l🔥 SIN DEVIL BURST §8— §c+2.5 Hearts & Hellfire Nova!");
                    for (Entity e : w.getNearbyEntities(c, 6.5, 3.5, 6.5)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        LivingEntity target = (LivingEntity) e;
                        DamageManager.damage(target, player, 14.0);
                        target.setFireTicks(80);
                        Vector push = target.getLocation().toVector().subtract(c.toVector());
                        if (push.lengthSquared() < 0.01) push = new Vector(0, 0.5, 0);
                        target.setVelocity(push.normalize().multiply(1.3).setY(0.5));
                    }
                }
            }
        }

        // 4. ORNSTEIN — Dragonslayer's Second Wind (45s CD): Cheat death at 5 Hearts + real lightning strikes (16 AoE dmg)!
        if ("ARMOR_ORNSTEIN".equals(setId)) {
            if (event.getFinalDamage() >= player.getHealth()) {
                Long next = ORNSTEIN_GUTS_CD.get(player.getUniqueId());
                if (next == null || now >= next) {
                    ORNSTEIN_GUTS_CD.put(player.getUniqueId(), now + 45_000L);
                    event.setCancelled(true);
                    AttributeInstance maxAttr = player.getAttribute(Attribute.MAX_HEALTH);
                    player.setHealth(Math.min(10.0, maxAttr != null ? maxAttr.getValue() : 20.0));
                    applyEffect(player, XPotion.SPEED, 120, 2);      // Speed III
                    applyEffect(player, XPotion.RESISTANCE, 100, 1); // Resistance II
                    Location c = player.getLocation();
                    c.getWorld().strikeLightningEffect(c);
                    c.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, c.clone().add(0, 1, 0), 45, 2.0, 1.0, 2.0, 0.18);
                    player.sendActionBar("§6§l⚡ DRAGONSLAYER'S SECOND WIND §8— §eDefied Death!");
                    for (Entity e : c.getWorld().getNearbyEntities(c, 7.0, 3.5, 7.0)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        LivingEntity target = (LivingEntity) e;
                        c.getWorld().strikeLightningEffect(target.getLocation());
                        DamageManager.damage(target, player, 16.0);
                        Vector push = target.getLocation().toVector().subtract(c.toVector());
                        if (push.lengthSquared() < 0.01) push = new Vector(0, 0.5, 0);
                        target.setVelocity(push.normalize().multiply(1.35).setY(0.5));
                    }
                }
            }
        }

        // 5. SAURON — Dark Lord's Terror (10s CD): Attackers get Wither II + Blindness + shadow-flame knockback!
        if ("ARMOR_SAURON".equals(setId) && event.getDamager() instanceof LivingEntity) {
            Long next = SAURON_TERROR_CD.get(player.getUniqueId());
            if (next == null || now >= next) {
                SAURON_TERROR_CD.put(player.getUniqueId(), now + 10_000L);
                LivingEntity atk = (LivingEntity) event.getDamager();
                applyEffect(atk, XPotion.WITHER, 60, 1);
                applyEffect(atk, XPotion.BLINDNESS, 40, 0);
                atk.setFireTicks(60);
                Vector push = atk.getLocation().toVector().subtract(player.getLocation().toVector());
                if (push.lengthSquared() < 0.01) push = new Vector(0, 0.4, 0);
                atk.setVelocity(push.normalize().multiply(1.0).setY(0.35));
                Location t = atk.getLocation().add(0, 1.0, 0);
                t.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, t, 14, 0.4, 0.5, 0.4, 0.06);
                XSound.ENTITY_WITHER_HURT.record().withVolume(0.6f).withPitch(0.7f).soundPlayer().atLocation(t).play();
            }
        }
    }

    private static void applyEffect(LivingEntity entity, XPotion xpotion, int durationTicks, int amplifier) {
        if (!xpotion.isSupported()) return;
        PotionEffect effect = xpotion.buildPotionEffect(durationTicks, amplifier);
        if (effect != null) entity.addPotionEffect(effect);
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

        // 1. VERGIL — +20% Melee Crit + Visible 3rd-Hit Mirage Blade Barrage (+12 follow-up dmg bypassing i-frames!)
        if ("ARMOR_VERGIL".equals(setId)) {
            event.setDamage(event.getDamage() * 1.20);
            int hits = VERGIL_HIT_COUNT.merge(player.getUniqueId(), 1, Integer::sum);
            if (hits >= 3) {
                VERGIL_HIT_COUNT.put(player.getUniqueId(), 0);
                applyEffect(target, XPotion.SLOWNESS, 45, 1);
                player.sendActionBar("§b§l⚡ MIRAGE BARRAGE §8(§f3rd Strike — +12 Bonus Dmg!§8)");

                Location origin = player.getEyeLocation();
                Location tLoc = target.getLocation().add(0, 1.1, 0);
                World w = tLoc.getWorld();
                // Draw 3 glowing cyan Mirage Blade lances slicing from Vergil's shoulders straight through the target!
                Vector right = origin.getDirection().clone().setY(0).crossProduct(new Vector(0, 1, 0));
                if (right.lengthSquared() < 0.01) right = new Vector(1, 0, 0);
                right.normalize();
                for (int b = -1; b <= 1; b++) {
                    Location start = origin.clone().add(right.clone().multiply(b * 0.75)).add(0, 0.35 - Math.abs(b) * 0.15, 0);
                    Vector diff = tLoc.toVector().subtract(start.toVector());
                    int steps = 10;
                    for (int s = 1; s <= steps; s++) {
                        Location pt = start.clone().add(diff.clone().multiply(s / (double) steps));
                        spawnDust(w, pt.getX(), pt.getY(), pt.getZ(), 0, 235, 255, 1.25f);
                    }
                }
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, tLoc, 16, 0.4, 0.45, 0.4, 0.08);
                XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withVolume(0.95f).withPitch(1.75f).soundPlayer().atLocation(tLoc).play();
                XSound.ITEM_TRIDENT_THROW.record().withVolume(0.8f).withPitch(1.9f).soundPlayer().atLocation(tLoc).play();

                // Apply follow-up Mirage Blade damage 2 ticks later bypassing i-frames so the player visibly chunks the enemy!
                Bukkit.getScheduler().runTaskLater(org.skills.main.SkillsPro.get(), () -> {
                    if (target.isValid() && !target.isDead()) {
                        target.setNoDamageTicks(0);
                        DamageManager.damage(target, player, 12.0);
                    }
                    int splash = 0;
                    for (Entity e : w.getNearbyEntities(tLoc, 4.5, 2.5, 4.5)) {
                        if (splash >= 2) break;
                        if (EntityUtil.filterEntity(player, e) || e == target) continue;
                        LivingEntity near = (LivingEntity) e;
                        near.setNoDamageTicks(0);
                        DamageManager.damage(near, player, 8.0);
                        splash++;
                    }
                }, 2L);
            }
        }

        // 2. DANTE — Balanced Devil Trigger Siphon (2.0s CD: 1.5 HP normally, 2.5 HP at S/SS/SSS Style!) + Strength I
        if ("ARMOR_DANTE".equals(setId)) {
            applyEffect(player, XPotion.STRENGTH, 90, 0);
            Long nextSiphon = DANTE_SIPHON_CD.get(player.getUniqueId());
            if (nextSiphon == null || now >= nextSiphon) {
                DANTE_SIPHON_CD.put(player.getUniqueId(), now + 2_000L);
                double styleMult = org.skills.abilities.dante.DantePassive.getStyleDamageMultiplier(player);
                double healAmt = (styleMult >= 1.18) ? 2.5 : 1.5; // 0.75 heart normally, 1.25 hearts at S+ Style!
                healPlayer(player, healAmt);
                Location t = target.getLocation().add(0, 1.0, 0);
                spawnDust(t.getWorld(), t.getX(), t.getY(), t.getZ(), 240, 25, 45, 1.1f);
            }
        }

        // 3. REI — +30% faster Sync Ratio buildup on Trident strike
        if ("ARMOR_REI".equals(setId) && held == Material.TRIDENT) {
            ReiPassive.addSync(player, 4.0);
        }

        // 4. ORNSTEIN — Golden Chain Lightning on Spear hits (jumps to up to 3 foes for +6 dmg each, 1.5s CD!)
        if ("ARMOR_ORNSTEIN".equals(setId) && held.name().endsWith("_SPEAR")) {
            Long next = ORNSTEIN_LIGHTNING_CD.get(player.getUniqueId());
            if (next == null || now >= next) {
                ORNSTEIN_LIGHTNING_CD.put(player.getUniqueId(), now + 1_500L);
                event.setDamage(event.getDamage() + 6.0);
                Location tLoc = target.getLocation().add(0, 1.0, 0);
                tLoc.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, tLoc, 20, 0.45, 0.6, 0.45, 0.1);
                spawnDust(tLoc.getWorld(), tLoc.getX(), tLoc.getY(), tLoc.getZ(), 255, 210, 45, 1.5f);
                XSound.ENTITY_LIGHTNING_BOLT_IMPACT.record().withVolume(0.45f).withPitch(1.75f).soundPlayer().atLocation(tLoc).play();
                int chains = 0;
                for (Entity e : tLoc.getWorld().getNearbyEntities(tLoc, 5.5, 3.0, 5.5)) {
                    if (chains >= 3) break;
                    if (EntityUtil.filterEntity(player, e) || e == target) continue;
                    LivingEntity chainTarget = (LivingEntity) e;
                    DamageManager.damage(chainTarget, player, 6.0);
                    Location cLoc = chainTarget.getLocation().add(0, 1.0, 0);
                    cLoc.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, cLoc, 12, 0.3, 0.4, 0.3, 0.08);
                    spawnDust(cLoc.getWorld(), cLoc.getX(), cLoc.getY(), cLoc.getZ(), 255, 235, 120, 1.3f);
                    chains++;
                }
            }
        }

        // 5. SAURON — One Ring Dominion: Aerial Mace smashes (>= 2.5m fall) trigger 7m Mordor Cataclysm (+14 AoE + heal 1.5 Hearts/enemy!)
        if ("ARMOR_SAURON".equals(setId) && held == Material.MACE && player.getFallDistance() >= 2.5f) {
            Long next = SAURON_SLAM_CD.get(player.getUniqueId());
            if (next == null || now >= next) {
                SAURON_SLAM_CD.put(player.getUniqueId(), now + 2_500L);
                Location c = target.getLocation().add(0, 0.4, 0);
                World w = c.getWorld();
                for (int i = 0; i < 24; i++) {
                    double ang = (i * Math.PI * 2.0) / 24.0;
                    spawnDust(w, c.getX() + Math.cos(ang) * 4.5, c.getY(), c.getZ() + Math.sin(ang) * 4.5, 255, 70, 10, 1.7f);
                    spawnDust(w, c.getX() + Math.cos(ang) * 2.4, c.getY() + 0.3, c.getZ() + Math.sin(ang) * 2.4, 40, 10, 10, 1.4f);
                }
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, c, 32, 2.0, 0.4, 2.0, 0.1);
                XSound.ENTITY_BLAZE_SHOOT.record().withVolume(1.0f).withPitch(0.55f).soundPlayer().atLocation(c).play();
                int hitCount = 1;
                for (Entity e : w.getNearbyEntities(c, 7.0, 3.5, 7.0)) {
                    if (EntityUtil.filterEntity(player, e) || e == target) continue;
                    LivingEntity nearby = (LivingEntity) e;
                    DamageManager.damage(nearby, player, 14.0);
                    nearby.setFireTicks(80);
                    applyEffect(nearby, XPotion.WITHER, 60, 1);
                    hitCount++;
                }
                healPlayer(player, Math.min(10.0, hitCount * 3.0));
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        REI_BLOCK_CD.remove(id);
        REI_ABSORB_CD.remove(id);
        DANTE_BURST_CD.remove(id);
        DANTE_SIPHON_CD.remove(id);
        VERGIL_HIT_COUNT.remove(id);
        VERGIL_PARRY_CD.remove(id);
        ORNSTEIN_LIGHTNING_CD.remove(id);
        ORNSTEIN_GUTS_CD.remove(id);
        SAURON_SLAM_CD.remove(id);
        SAURON_TERROR_CD.remove(id);
    }

    /**
     * Full, eye-pleasing geometric auras strictly behind the back or at boot level (100% clear first-person view!).
     */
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

        // Anchor cleanly behind shoulders (never in front of eyes)
        double bx = x - fwdX * 0.58;
        double bz = z - fwdZ * 0.58;
        double a = tickStep * 0.16;

        switch (setId) {
            case "ARMOR_DANTE": {
                // Full 14-point arched Crimson-Obsidian Devil Trigger Wings behind both shoulders!
                double flap = Math.sin(a * 1.2) * 0.12;
                double[][] wingPts = {
                        // Upper sweeping bone arch (span, height, backPull)
                        {0.28, 1.32, 0.05}, {0.55, 1.56, 0.14}, {0.88, 1.76, 0.25}, {1.22, 1.88, 0.38}, {1.50, 1.80, 0.48},
                        // Mid crimson feathers
                        {0.68, 1.32, 0.20}, {1.05, 1.46, 0.34}, {1.35, 1.42, 0.44},
                        // Lower obsidian membrane tips
                        {0.52, 1.02, 0.18}, {0.85, 1.08, 0.28}, {1.12, 1.00, 0.38}
                };
                for (int side = -1; side <= 1; side += 2) {
                    for (int p = 0; p < wingPts.length; p++) {
                        double span = wingPts[p][0];
                        double lift = wingPts[p][1] + (flap * span);
                        double pull = wingPts[p][2];
                        double wx = bx + rightX * (side * span) - fwdX * pull;
                        double wz = bz + rightZ * (side * span) - fwdZ * pull;
                        if (p < 5) {
                            // Blazing crimson-scarlet wing bone
                            spawnDust(w, wx, y + lift, wz, 245, 22, 42, 1.1f);
                        } else if (p < 8) {
                            // Bright molten-orange inner flare
                            spawnDust(w, wx, y + lift, wz, 255, 75, 20, 0.95f);
                        } else {
                            // Dark obsidian-crimson membrane edge
                            spawnDust(w, wx, y + lift, wz, 65, 8, 22, 1.0f);
                        }
                    }
                }
                // Subtle rising hellfire embers at boot ring
                double fx = Math.cos(a * 2.2) * 0.72;
                double fz = Math.sin(a * 2.2) * 0.72;
                w.spawnParticle(Particle.FLAME, x + fx, y + 0.1, z + fz, 1, 0.02, 0.02, 0.02, 0.01);
                w.spawnParticle(Particle.FLAME, x - fx, y + 0.1, z - fz, 1, 0.02, 0.02, 0.02, 0.01);
                break;
            }

            case "ARMOR_REI": {
                // 1) Floating vertical Concentric Golden-Orange A.T. Field Octagon Crest cleanly behind back!
                double pulse = 1.0 + Math.sin(a * 1.4) * 0.06;
                double outerR = 0.88 * pulse;
                double innerR = 0.50 * pulse;
                double cy = y + 1.25;
                for (int i = 0; i < 8; i++) {
                    double ang = a * 0.35 + (i * Math.PI * 2.0 / 8.0);
                    double ca = Math.cos(ang);
                    double sa = Math.sin(ang);
                    // Outer golden-amber octagon vertices & midpoints
                    spawnDust(w, bx + rightX * (ca * outerR), cy + sa * outerR, bz + rightZ * (ca * outerR), 255, 165, 22, 1.05f);
                    // Inner bright solar-orange octagon
                    spawnDust(w, bx + rightX * (ca * innerR), cy + sa * innerR, bz + rightZ * (ca * innerR), 255, 95, 15, 0.9f);
                }
                // 2) Full 8-point rotating floor A.T. Field octagon at boots
                for (int i = 0; i < 8; i++) {
                    double ang = -a * 0.4 + (i * Math.PI * 2.0 / 8.0);
                    spawnDust(w, x + Math.cos(ang) * 1.05, y + 0.08, z + Math.sin(ang) * 1.05, 255, 185, 45, 0.95f);
                }
                break;
            }

            case "ARMOR_VERGIL": {
                // 1) 4 Floating Spectral Cyan Mirage Blades fanned in a clean halo-arc behind shoulders!
                double hover = Math.sin(a * 1.5) * 0.08;
                double[] bladeAngles = {-1.05, -0.42, 0.42, 1.05};
                for (int b = 0; b < bladeAngles.length; b++) {
                    double ang = bladeAngles[b];
                    double span = Math.sin(ang) * 1.15;
                    double lift = 1.38 + Math.cos(ang) * 0.55 + ((b % 2 == 0) ? hover : -hover);
                    double wx = bx + rightX * span - fwdX * 0.12;
                    double wz = bz + rightZ * span - fwdZ * 0.12;
                    // Render each vertical spectral blade (tip, core, hilt)
                    spawnDust(w, wx, y + lift + 0.24, wz, 140, 248, 255, 0.95f);
                    spawnDust(w, wx, y + lift, wz, 0, 215, 255, 1.15f);
                    spawnDust(w, wx, y + lift - 0.22, wz, 25, 95, 225, 0.95f);
                }
                // 2) Rotating 6-point Ice-Cyan Yamato Star Floor Sigil
                for (int i = 0; i < 6; i++) {
                    double ang = a * 0.8 + (i * Math.PI * 2.0 / 6.0);
                    spawnDust(w, x + Math.cos(ang) * 1.05, y + 0.08, z + Math.sin(ang) * 1.05, 0, 229, 255, 0.95f);
                }
                if (tickStep % 2 == 0) {
                    w.spawnParticle(Particle.SOUL_FIRE_FLAME, bx, y + 1.15, bz, 1, 0.3, 0.25, 0.3, 0.005);
                }
                break;
            }

            case "ARMOR_ORNSTEIN": {
                // 1) Radiant Golden Dragonslayer Lightning Arcs behind both shoulders!
                double[][] arcPts = {
                        {0.35, 1.28, 0.08}, {0.68, 1.52, 0.18}, {1.02, 1.70, 0.28}, {1.34, 1.62, 0.38},
                        {0.75, 1.22, 0.22}, {1.12, 1.32, 0.34}
                };
                for (int side = -1; side <= 1; side += 2) {
                    for (int p = 0; p < arcPts.length; p++) {
                        double jitter = ((tickStep + p) % 2 == 0 ? 0.04 : -0.04);
                        double wx = bx + rightX * (side * arcPts[p][0]) - fwdX * arcPts[p][2];
                        double wz = bz + rightZ * (side * arcPts[p][0]) - fwdZ * arcPts[p][2];
                        if (p % 2 == 0) {
                            spawnDust(w, wx, y + arcPts[p][1] + jitter, wz, 255, 205, 30, 1.1f);
                        } else {
                            spawnDust(w, wx, y + arcPts[p][1] - jitter, wz, 255, 245, 175, 0.95f);
                        }
                    }
                }
                // 2) Twin ascending Golden Lightning Helices around boots/legs
                for (int k = 0; k < 4; k++) {
                    double t = ((tickStep * 0.08) + k * 0.25) % 1.0;
                    double h = t * 1.15;
                    double ang = a * 2.4 + (t * Math.PI * 2.0);
                    double r = 0.98 - (t * 0.25);
                    spawnDust(w, x + Math.cos(ang) * r, y + 0.08 + h, z + Math.sin(ang) * r, 255, 195, 25, 0.95f);
                    spawnDust(w, x - Math.cos(ang) * r, y + 0.08 + h, z - Math.sin(ang) * r, 255, 240, 140, 0.85f);
                }
                if (tickStep % 2 == 0) {
                    w.spawnParticle(Particle.ELECTRIC_SPARK, bx, y + 1.35, bz, 3, 0.55, 0.3, 0.55, 0.03);
                }
                break;
            }

            case "ARMOR_SAURON": {
                // 1) Blazing Flaming Eye of Sauron hovering cleanly behind upper back!
                double ey = y + 1.52;
                double ex = x - fwdX * 0.68;
                double ez = z - fwdZ * 0.68;
                // Almond fiery orange-gold eye outline (12 points)
                for (int i = 0; i < 12; i++) {
                    double ang = (i * Math.PI * 2.0) / 12.0;
                    double ox = Math.cos(ang) * 0.72;
                    double oy = Math.sin(ang) * 0.36;
                    spawnDust(w, ex + rightX * ox, ey + oy, ez + rightZ * ox, 255, 90, 10, 1.15f);
                }
                // Blazing golden inner iris + vertical black-crimson slit pupil
                for (int s = -2; s <= 2; s++) {
                    spawnDust(w, ex, ey + (s * 0.12), ez, 18, 5, 8, 1.1f);
                }
                spawnDust(w, ex + rightX * 0.22, ey, ez + rightZ * 0.22, 255, 185, 20, 1.05f);
                spawnDust(w, ex - rightX * 0.22, ey, ez - rightZ * 0.22, 255, 185, 20, 1.05f);

                // 2) Rotating Molten Mordor Obsidian-Fire Ring at boots
                for (int i = 0; i < 8; i++) {
                    double ang = a * 0.9 + (i * Math.PI * 2.0 / 8.0);
                    int rCol = (i % 2 == 0) ? 255 : 55;
                    int gCol = (i % 2 == 0) ? 65 : 10;
                    int bCol = (i % 2 == 0) ? 8 : 12;
                    spawnDust(w, x + Math.cos(ang) * 1.08, y + 0.08, z + Math.sin(ang) * 1.08, rCol, gCol, bCol, 1.05f);
                }
                if (tickStep % 2 == 0) {
                    w.spawnParticle(Particle.SMOKE, ex, ey - 0.25, ez, 2, 0.35, 0.2, 0.35, 0.01);
                }
                break;
            }

            default:
                break;
        }
    }

    private static void spawnDust(World world, double x, double y, double z, int r, int g, int b, float size) {
        world.spawnParticle(Particle.DUST, x, y, z, 1, 0.01, 0.01, 0.01, 0, new Particle.DustOptions(Color.fromRGB(r, g, b), size));
    }
}
