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
            .expireAfterWrite(450, TimeUnit.MILLISECONDS).build();

    public static String getStyleRankLabel(double progress) {
        if (progress >= 0.92) return "&c&lSSS &4&lSMOKIN' SEXY STYLE!";
        if (progress >= 0.78) return "&6&lSS &eSavage!";
        if (progress >= 0.64) return "&e&lS &6Stylish!";
        if (progress >= 0.48) return "&d&lA &5Apocalyptic";
        if (progress >= 0.32) return "&b&lB &3Brutal";
        if (progress >= 0.16) return "&a&lC &2Carnage";
        return "&7&lD &8Dismal";
    }

    public static double getStyleDamageMultiplier(Player player) {
        BossBar bar = STYLE_BARS.get(player.getUniqueId());
        if (bar == null) return 1.0;
        double p = bar.getProgress();
        if (p >= 0.92) return 1.35; // SSS
        if (p >= 0.78) return 1.25; // SS
        if (p >= 0.64) return 1.18; // S
        if (p >= 0.48) return 1.12; // A
        if (p >= 0.32) return 1.06; // B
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

        // Crimson Style aura at S-rank and above
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(220, 20, 45), 1.0f).withCount(2).offset(0.35, 0.3, 0.35);
        ParticleDisplay flame = ParticleDisplay.of(XParticle.FLAME)
                .withCount(1).offset(0.35, 0.4, 0.35).withExtra(0.015);

        Bukkit.getScheduler().runTaskTimerAsynchronously(SkillsPro.get(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                BossBar bar = STYLE_BARS.get(player.getUniqueId());
                if (bar != null && bar.getProgress() >= 0.64) {
                    Location loc = player.getLocation().add(0, 0.85, 0);
                    crimson.spawn(loc);
                    if (bar.getProgress() >= 0.92) {
                        flame.spawn(loc);
                    }
                }
            }
        }, 20L, 5L);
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
                    if (gain <= 0) gain = 6.0;
                    addStyle(player, gain);
                    // Practical S / SS / SSS bonus: stylish strikes refund Energy so you can chain combos endlessly!
                    BossBar sBar = STYLE_BARS.get(player.getUniqueId());
                    if (sBar != null) {
                        double sp = sBar.getProgress();
                        if (sp >= 0.92) info.chargeEnergy(5.0);
                        else if (sp >= 0.78) info.chargeEnergy(3.5);
                        else if (sp >= 0.64) info.chargeEnergy(2.0);
                    }
                    LAST_ATTACK.put(player.getUniqueId(), System.currentTimeMillis());
                }
            }
        }

        if (!commonDamageCheckupReverse(event)) {
            Player victim = (Player) event.getEntity();
            SkilledPlayer victimInfo = checkup(victim);
            if (victimInfo != null && !DanteRoyalGuard.isGuarding(victim)) {
                double loss = getScaling(victimInfo, "loss");
                if (loss <= 0) loss = 10.0;
                addStyle(victim, -loss);
            }
        }
    }
}
