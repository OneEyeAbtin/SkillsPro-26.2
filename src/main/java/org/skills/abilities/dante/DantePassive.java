package org.skills.abilities.dante;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.skills.abilities.Ability;
import org.skills.api.events.ClassChangeEvent;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsPro;
import org.skills.main.locale.MessageHandler;

import java.awt.Color;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Dante Passive: DMC Style Rank meter (D -> C -> B -> A -> S -> SS -> SSS).
 * Builds on aggressive sword & ability chains, decays out of combat or on hit,
 * and amplifies all Dante sword & ability damage up to +35% at SSS!
 */
public class DantePassive extends Ability {
    public static final Map<UUID, BossBar> STYLE_BARS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_COMBAT = new ConcurrentHashMap<>();

    private static final Cache<UUID, Long> LAST_ATTACK = CacheBuilder.newBuilder()
            .expireAfterWrite(400, TimeUnit.MILLISECONDS).build();
    private static final Cache<UUID, Long> STYLE_LOSS_CD = CacheBuilder.newBuilder()
            .expireAfterWrite(2500, TimeUnit.MILLISECONDS).build();

    public static String getStyleRankLabel(double progress) {
        if (progress >= 0.92) return "&c&lSSS &4&lSMOKIN' SEXY STYLE!";
        if (progress >= 0.78) return "&6&lSS &eSavage!";
        if (progress >= 0.64) return "&e&lS &6Stylish!";
        if (progress >= 0.48) return "&d&lA &5Apocalyptic";
        if (progress >= 0.32) return "&b&lB &3Brutal";
        if (progress >= 0.16) return "&a&lC &2Carnage";
        return "&7&lD &8Dismal";
    }

    private static double getLevelFactor(Player player) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        return info == null ? 0.0 : Math.min(100.0, Math.max(0.0, info.getLevel())) / 100.0;
    }

    public static double getStyleDamageMultiplier(Player player) {
        BossBar bar = STYLE_BARS.get(player.getUniqueId());
        if (bar == null) return 1.0;
        double p = bar.getProgress();
        double lf = getLevelFactor(player);
        if (p >= 0.92) return 1.25 + (0.20 * lf); // SSS: +25% -> +45%
        if (p >= 0.78) return 1.18 + (0.14 * lf); // SS:  +18% -> +32%
        if (p >= 0.64) return 1.12 + (0.10 * lf); // S:   +12% -> +22%
        if (p >= 0.48) return 1.08 + (0.06 * lf); // A:   +8%  -> +14%
        if (p >= 0.32) return 1.04 + (0.04 * lf); // B:   +4%  -> +8%
        return 1.0;
    }

    public DantePassive() {
        super("Dante", "passive");
    }

    static {
        // Style Rank buffs + decay (every 2 seconds)
        Bukkit.getScheduler().runTaskTimer(SkillsPro.get(), () -> {
            long now = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                BossBar bar = STYLE_BARS.get(player.getUniqueId());
                if (bar == null) continue;

                double p = bar.getProgress();
                if (p >= 0.92) {
                    applyEffect(player, XPotion.SPEED, 60, 1);
                    applyEffect(player, XPotion.STRENGTH, 60, 0);
                } else if (p >= 0.64) {
                    applyEffect(player, XPotion.SPEED, 60, 0);
                }

                Long last = LAST_COMBAT.get(player.getUniqueId());
                if (p > 0 && (last == null || now - last > 7500L)) {
                    bar.setProgress(Math.max(0.0, p - 0.03));
                    updateVisual(bar);
                }
            }
        }, 40L, 40L);

        // Crisp crimson-gold Style Rank floor sparks at S-rank and above
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(235, 22, 48), 1.15f).withCount(3).offset(0.55, 0.15, 0.55);
        ParticleDisplay flame = ParticleDisplay.of(XParticle.FLAME)
                .withCount(3).offset(0.5, 0.25, 0.5).withExtra(0.025);

        Bukkit.getScheduler().runTaskTimerAsynchronously(SkillsPro.get(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                BossBar bar = STYLE_BARS.get(player.getUniqueId());
                if (bar != null && bar.getProgress() >= 0.64) {
                    Location loc = player.getLocation().add(0, 0.2, 0);
                    crimson.spawn(loc);
                    if (bar.getProgress() >= 0.92) {
                        flame.spawn(loc);
                    }
                }
            }
        }, 20L, 4L);
    }

    private static void applyEffect(Player player, XPotion xpotion, int durationTicks, int amplifier) {
        if (!xpotion.isSupported()) return;
        PotionEffect effect = xpotion.buildPotionEffect(durationTicks, amplifier);
        if (effect != null) player.addPotionEffect(effect);
    }

    private static void updateVisual(BossBar bar) {
        double p = bar.getProgress();
        if (p >= 0.92) bar.setColor(BarColor.RED);
        else if (p >= 0.64) bar.setColor(BarColor.YELLOW);
        else if (p >= 0.48) bar.setColor(BarColor.PURPLE);
        else if (p >= 0.16) bar.setColor(BarColor.BLUE);
        else bar.setColor(BarColor.WHITE);

        bar.setTitle(MessageHandler.colorize("&4&lStyle&8: " + getStyleRankLabel(p)));
    }

    public static void addStyle(Player player, double amount) {
        if (amount == 0) return;

        BossBar bar = STYLE_BARS.get(player.getUniqueId());
        if (bar == null) {
            bar = Bukkit.createBossBar(MessageHandler.colorize("&4&lStyle&8: &7&lD &8Dismal"), BarColor.WHITE, BarStyle.SEGMENTED_6);
            bar.setProgress(0.0);
            bar.addPlayer(player);
            STYLE_BARS.put(player.getUniqueId(), bar);
        }

        if (amount != Integer.MAX_VALUE) {
            bar.setProgress(Math.min(1.0, Math.max(0.0, bar.getProgress() + (amount / 100.0))));
            if (amount > 0) LAST_COMBAT.put(player.getUniqueId(), System.currentTimeMillis());
        }
        updateVisual(bar);
    }

    public static void removeStyleMeter(UUID id) {
        BossBar bar = STYLE_BARS.remove(id);
        LAST_COMBAT.remove(id);
        if (bar != null) bar.removeAll();
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onSkillChange(ClassChangeEvent event) {
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (event.getInfo().getSkill().hasAbility(this)) {
                Player player = event.getInfo().getPlayer();
                if (player != null && player.isOnline()) addStyle(player, Integer.MAX_VALUE);
            } else {
                removeStyleMeter(event.getInfo().getId());
            }
        }, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(event.getPlayer());
        if (info.getSkill().hasAbility(this)) {
            addStyle(event.getPlayer(), Integer.MAX_VALUE);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeStyleMeter(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onStyleCombat(EntityDamageByEntityEvent event) {
        if (!commonDamageCheckup(event)) {
            Player player = (Player) event.getDamager();
            SkilledPlayer info = checkup(player);
            if (info != null && player.getInventory().getItemInMainHand().getType().name().endsWith("_SWORD")) {
                double mult = getStyleDamageMultiplier(player);
                if (mult > 1.0) event.setDamage(event.getDamage() * mult);

                if (LAST_ATTACK.getIfPresent(player.getUniqueId()) == null) {
                    double gain = getScaling(info, "gain");
                    if (gain <= 0) gain = 9.0;
                    addStyle(player, gain);
                    // Practical S / SS / SSS bonus: visible Energy refund + visible Ebony & Ivory twin ricochet shots at S+!
                    BossBar sBar = STYLE_BARS.get(player.getUniqueId());
                    if (sBar != null) {
                        double sp = sBar.getProgress();
                        double lf = getLevelFactor(player);
                        if (sp >= 0.92) {
                            info.chargeEnergy(4.0 + (3.0 * lf));
                            if (event.getEntity() instanceof org.bukkit.entity.LivingEntity
                                    && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < 0.32) {
                                org.bukkit.entity.LivingEntity target = (org.bukkit.entity.LivingEntity) event.getEntity();
                                final double shotDmg = 4.0 + (4.0 * lf);
                                Location start = player.getEyeLocation().add(0, -0.35, 0);
                                Location end = target.getLocation().add(0, 1.1, 0);
                                org.bukkit.util.Vector diff = end.toVector().subtract(start.toVector());
                                for (int s = 1; s <= 10; s++) {
                                    Location pt = start.clone().add(diff.clone().multiply(s / 10.0));
                                    pt.getWorld().spawnParticle(org.bukkit.Particle.DUST, pt, 1, 0.02, 0.02, 0.02, 0,
                                            new org.bukkit.Particle.DustOptions(s % 2 == 0 ? org.bukkit.Color.fromRGB(245, 245, 255) : org.bukkit.Color.fromRGB(35, 25, 35), 1.3f));
                                }
                                com.cryptomorin.xseries.XSound.ENTITY_FIREWORK_ROCKET_BLAST.record().withVolume(0.75f).withPitch(1.65f).soundPlayer().atLocation(start).play();
                                player.sendActionBar("§4§l🔥 SSS RICOCHET §8— §eTwin Shot + Energy Refund!");
                                Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                                    if (target.isValid() && !target.isDead()) {
                                        target.setNoDamageTicks(0);
                                        org.skills.managers.DamageManager.damage(target, player, shotDmg);
                                        target.getWorld().spawnParticle(org.bukkit.Particle.FLAME, target.getLocation().add(0, 1.1, 0), 10, 0.3, 0.3, 0.3, 0.05);
                                    }
                                }, 2L);
                            }
                        } else if (sp >= 0.78) {
                            info.chargeEnergy(2.5 + (2.0 * lf));
                        } else if (sp >= 0.64) {
                            info.chargeEnergy(1.5 + (1.5 * lf));
                        }
                    }
                    LAST_ATTACK.put(player.getUniqueId(), System.currentTimeMillis());
                }
            }
        }

        // Gentle, cooldown-gated Style loss on hit (max once per 2.5s, only -3%, or -1.5% in Devil Trigger armor!)
        if (!commonDamageCheckupReverse(event)) {
            Player victim = (Player) event.getEntity();
            SkilledPlayer victimInfo = checkup(victim);
            if (victimInfo != null && !DanteRoyalGuard.isGuarding(victim) && event.getFinalDamage() >= 1.0) {
                if (STYLE_LOSS_CD.getIfPresent(victim.getUniqueId()) == null) {
                    STYLE_LOSS_CD.put(victim.getUniqueId(), System.currentTimeMillis());
                    double loss = 3.0;
                    if ("ARMOR_DANTE".equals(org.skills.managers.MythicArmorSetManager.getEquippedFullSet(victim))) {
                        loss = 1.5;
                    }
                    addStyle(victim, -loss);
                }
            }
        }
    }
}
