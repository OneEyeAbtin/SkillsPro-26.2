package org.skills.abilities.rei;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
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
 * Rei Ayanami Passive — Eva-00 Sync Ratio & A.T. Field.
 * Tracks Sync Ratio (0% -> 100%) on a live BossBar, amplifies Spear of Longinus (Trident)
 * damage up to +30%, grants aquatic mastery, and passively mitigates damage with A.T. Field!
 */
public class ReiPassive extends Ability {
    public static final Map<UUID, BossBar> SYNC_BARS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_COMBAT = new ConcurrentHashMap<>();
    private static final Cache<UUID, Long> LAST_HIT = CacheBuilder.newBuilder()
            .expireAfterWrite(450, TimeUnit.MILLISECONDS).build();

    public static double getSyncProgress(Player player) {
        BossBar bar = SYNC_BARS.get(player.getUniqueId());
        return bar == null ? 0.0 : bar.getProgress();
    }

    private static double getLevelFactor(Player player) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        return info == null ? 0.0 : Math.min(100.0, Math.max(0.0, info.getLevel())) / 100.0;
    }

    public static double getSyncDamageMultiplier(Player player) {
        double p = getSyncProgress(player);
        double lf = getLevelFactor(player);
        if (p >= 0.90) return 1.15 + (0.15 * lf); // 90-100% Berserk Sync: +15% -> +30% (balanced!)
        if (p >= 0.60) return 1.09 + (0.09 * lf); // +9% -> +18%
        if (p >= 0.30) return 1.04 + (0.05 * lf); // +4% -> +9%
        return 1.0;
    }

    public ReiPassive() {
        super("Rei", "passive");
    }

    static {
        // Sync Ratio buffs + gentle decay (every 2 seconds)
        Bukkit.getScheduler().runTaskTimer(SkillsPro.get(), () -> {
            long now = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                BossBar bar = SYNC_BARS.get(player.getUniqueId());
                if (bar == null) continue;

                double p = bar.getProgress();
                if (player.isInWater()) {
                    applyEffect(player, XPotion.WATER_BREATHING, 80, 0);
                    applyEffect(player, XPotion.DOLPHINS_GRACE, 80, 0);
                }
                if (p >= 0.90) {
                    applyEffect(player, XPotion.SPEED, 60, 1);
                } else if (p >= 0.60) {
                    applyEffect(player, XPotion.SPEED, 60, 0);
                }

                Long last = LAST_COMBAT.get(player.getUniqueId());
                if (p > 0 && (last == null || now - last > 8500L)) {
                    bar.setProgress(Math.max(0.0, p - 0.025));
                    updateVisual(bar);
                }
            }
        }, 40L, 40L);

        // Visible golden-orange A.T. Field shimmer + crimson Longinus sparks at >= 60% Sync
        ParticleDisplay atGold = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(255, 165, 30), 1.2f).withCount(4).offset(0.6, 0.2, 0.6);
        ParticleDisplay longinusRed = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(235, 20, 40), 1.25f).withCount(3).offset(0.5, 0.25, 0.5);

        Bukkit.getScheduler().runTaskTimerAsynchronously(SkillsPro.get(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                double p = getSyncProgress(player);
                if (p >= 0.60) {
                    Location loc = player.getLocation().add(0, 0.22, 0);
                    atGold.spawn(loc);
                    if (p >= 0.90) longinusRed.spawn(loc);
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
        int pct = (int) Math.round(p * 100.0);
        if (p >= 0.90) {
            bar.setColor(BarColor.RED);
            bar.setTitle(MessageHandler.colorize("&c&lSYNC RATIO&8: &4&l" + pct + "% &8(&6A.T. FIELD MAX&8)"));
        } else if (p >= 0.50) {
            bar.setColor(BarColor.BLUE);
            bar.setTitle(MessageHandler.colorize("&b&lSync Ratio&8: &f" + pct + "% &8(&eA.T. Field Active&8)"));
        } else {
            bar.setColor(BarColor.WHITE);
            bar.setTitle(MessageHandler.colorize("&fSync Ratio&8: &b" + pct + "%"));
        }
    }

    public static void addSync(Player player, double amount) {
        if (amount == 0) return;
        BossBar bar = SYNC_BARS.get(player.getUniqueId());
        if (bar == null) {
            bar = Bukkit.createBossBar(MessageHandler.colorize("&fSync Ratio&8: &b0%"), BarColor.WHITE, BarStyle.SEGMENTED_10);
            bar.setProgress(0.0);
            bar.addPlayer(player);
            SYNC_BARS.put(player.getUniqueId(), bar);
        }
        if (amount != Integer.MAX_VALUE) {
            bar.setProgress(Math.min(1.0, Math.max(0.0, bar.getProgress() + (amount / 100.0))));
            if (amount > 0) LAST_COMBAT.put(player.getUniqueId(), System.currentTimeMillis());
        }
        updateVisual(bar);
    }

    public static void removeSyncMeter(UUID id) {
        BossBar bar = SYNC_BARS.remove(id);
        LAST_COMBAT.remove(id);
        if (bar != null) bar.removeAll();
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onSkillChange(ClassChangeEvent event) {
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (event.getInfo().getSkill().hasAbility(this)) {
                Player player = event.getInfo().getPlayer();
                if (player != null && player.isOnline()) addSync(player, Integer.MAX_VALUE);
            } else {
                removeSyncMeter(event.getInfo().getId());
            }
        }, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(event.getPlayer());
        if (info.getSkill().hasAbility(this)) addSync(event.getPlayer(), Integer.MAX_VALUE);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeSyncMeter(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onCombat(EntityDamageByEntityEvent event) {
        if (!commonDamageCheckup(event)) {
            Player player = (Player) event.getDamager();
            SkilledPlayer info = checkup(player);
            if (info != null && player.getInventory().getItemInMainHand().getType() == Material.TRIDENT) {
                double sync = getSyncProgress(player);
                double mult = getSyncDamageMultiplier(player);
                if (mult > 1.0) event.setDamage(event.getDamage() * mult);
                // Practical >=90% Berserk Sync bonus: visible A.T. Field piercing burst (balanced 2 -> 5 dmg)!
                if (sync >= 0.90) {
                    double bonus = 2.0 + (3.0 * getLevelFactor(player));
                    event.setDamage(event.getDamage() + bonus);
                    Location tLoc = event.getEntity().getLocation().add(0, 1.1, 0);
                    tLoc.getWorld().spawnParticle(org.bukkit.Particle.DUST, tLoc, 8, 0.35, 0.4, 0.35, 0,
                            new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(255, 165, 25), 1.35f));
                    player.sendActionBar("§6§l⬡ BERSERK SYNC PIERCE §8— §c+" + String.format(java.util.Locale.US, "%.1f", bonus) + " Dmg!");
                }
                if (LAST_HIT.getIfPresent(player.getUniqueId()) == null) {
                    double gain = getScaling(info, "gain");
                    if (gain <= 0) gain = 6.0;
                    addSync(player, gain);
                    LAST_HIT.put(player.getUniqueId(), System.currentTimeMillis());
                }
            }
        }

        // Passive A.T. Field mitigation when Sync >= 30% (with visible golden octagonal barrier flash!)
        if (!commonDamageCheckupReverse(event)) {
            Player victim = (Player) event.getEntity();
            SkilledPlayer victimInfo = checkup(victim);
            if (victimInfo != null && getSyncProgress(victim) >= 0.30) {
                double mitigation = Math.min(28.0, Math.max(10.0, getScaling(victimInfo, "at-reduction")));
                event.setDamage(event.getDamage() * (1.0 - (mitigation / 100.0)));
                Location c = victim.getLocation().add(0, 1.1, 0);
                for (int i = 0; i < 8; i++) {
                    double ang = (i * Math.PI * 2.0) / 8.0;
                    c.getWorld().spawnParticle(org.bukkit.Particle.DUST, c.getX() + Math.cos(ang) * 1.1, c.getY(), c.getZ() + Math.sin(ang) * 1.1,
                            1, 0.02, 0.02, 0.02, 0, new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(255, 170, 28), 1.25f));
                }
                addSync(victim, -2.5);
            }
        }
    }
}
