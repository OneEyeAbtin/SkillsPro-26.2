package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.ConfigurationSection;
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
import org.skills.services.manager.ServiceHandler;
import org.skills.utils.StringUtils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class VergilPassive extends Ability {
    // Concentration meter | progress 0.0 - 1.0 -> Level 0 - 3
    public static final Map<UUID, BossBar> MOTIVATION_LEVELS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_COMBAT = new ConcurrentHashMap<>();

    private static final int SWORD_ATTACK_SPEED_MILLIS = 550;
    private static final Cache<UUID, Long> LAST_ATTACK = CacheBuilder.newBuilder()
            .expireAfterWrite(SWORD_ATTACK_SPEED_MILLIS, TimeUnit.MILLISECONDS).build();

    public static int getMotivationLevelFromProgress(double progress) {
        if (progress >= 0.90) return 3;
        if (progress >= 0.60) return 2;
        if (progress >= 0.30) return 1;
        return 0;
    }

    public static int getMotivationLevel(Player player) {
        BossBar bossBar = MOTIVATION_LEVELS.get(player.getUniqueId());
        return bossBar == null ? -1 : getMotivationLevelFromProgress(bossBar.getProgress());
    }

    public static double getMotivationDamageMultiplier(Player player) {
        int lvl = getMotivationLevel(player);
        switch (lvl) {
            case 3:
                return 1.25;
            case 2:
                return 1.12;
            case 1:
                return 1.05;
            default:
                return 1.0;
        }
    }

    public VergilPassive() {
        super("Vergil", "passive");
    }

    static {
        // Concentration buffs + out-of-combat decay (every 2 seconds)
        Bukkit.getScheduler().runTaskTimer(SkillsPro.get(), () -> {
            long now = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                BossBar bar = MOTIVATION_LEVELS.get(player.getUniqueId());
                if (bar == null) continue;

                int motivation = getMotivationLevelFromProgress(bar.getProgress());
                if (motivation >= 3) {
                    applyEffect(player, XPotion.SPEED, 60, 1);
                    applyEffect(player, XPotion.HASTE, 60, 0);
                } else if (motivation >= 1) {
                    applyEffect(player, XPotion.SPEED, 60, 0);
                }

                // Gentle decay after 8 seconds out of combat
                Long lastCombat = LAST_COMBAT.get(player.getUniqueId());
                if (bar.getProgress() > 0 && (lastCombat == null || now - lastCombat > 8000L)) {
                    double next = Math.max(0.0, bar.getProgress() - 0.02);
                    bar.setProgress(next);
                    updateBossBarVisual(player, bar);
                }
            }
        }, 40L, 40L);

        // Sleek cyan/blue Motivation aura at Level 2+ (every 4 ticks for low overhead)
        ParticleDisplay aura = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME)
                .withCount(2).offset(0.35, 0.2, 0.35).withExtra(0.01);
        ParticleDisplay maxSpark = ParticleDisplay.of(XParticle.END_ROD)
                .withCount(1).offset(0.4, 0.6, 0.4).withExtra(0.02);

        Bukkit.getScheduler().runTaskTimerAsynchronously(SkillsPro.get(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                int motivation = getMotivationLevel(player);
                if (motivation >= 2) {
                    Location loc = player.getLocation().add(0, 0.9, 0);
                    aura.spawn(loc);
                    if (motivation >= 3) {
                        maxSpark.spawn(loc);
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

    private static void updateBossBarVisual(Player player, BossBar bossBar) {
        BarColor color;
        switch (getMotivationLevelFromProgress(bossBar.getProgress())) {
            case 3:
                color = BarColor.BLUE;
                break;
            case 2:
                color = BarColor.GREEN;
                break;
            case 1:
                color = BarColor.YELLOW;
                break;
            default:
                color = BarColor.RED;
        }
        bossBar.setColor(color);

        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        ConfigurationSection bossConfig = info.getSkill().getAdapter().getConfig()
                .getConfigurationSection("concentration-bossbar");
        if (bossConfig != null) {
            String title = bossConfig.getString("title", "&3Concentration&8: &b%skills_skill_vergil_concentration_level%");
            bossBar.setTitle(MessageHandler.colorize(ServiceHandler.translatePlaceholders(player, title)));
        }
    }

    public static void addMotivation(Player player, double amount) {
        if (amount == 0) return;

        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        ConfigurationSection bossConfig = info.getSkill().getAdapter().getConfig()
                .getConfigurationSection("concentration-bossbar");
        if (bossConfig == null || !bossConfig.getBoolean("enabled", true)) return;

        BossBar bossBar = MOTIVATION_LEVELS.get(player.getUniqueId());
        if (bossBar == null) {
            bossBar = StringUtils.parseBossBarFromConfig(null, bossConfig);
            bossBar.setProgress(0.0);
            bossBar.addPlayer(player);
            MOTIVATION_LEVELS.put(player.getUniqueId(), bossBar);
        }

        if (amount != Integer.MAX_VALUE) {
            double delta = amount / 100.0;
            bossBar.setProgress(Math.min(1.0, Math.max(0.0, bossBar.getProgress() + delta)));
            if (amount > 0) LAST_COMBAT.put(player.getUniqueId(), System.currentTimeMillis());
        }

        updateBossBarVisual(player, bossBar);
    }

    public void motivate(Player player, double amount) {
        addMotivation(player, amount);
    }

    public static void removeMotivationMeter(UUID id) {
        BossBar bar = MOTIVATION_LEVELS.remove(id);
        LAST_COMBAT.remove(id);
        if (bar != null) bar.removeAll();
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onSkillChange(ClassChangeEvent event) {
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (event.getInfo().getSkill().hasAbility(this)) {
                Player player = event.getInfo().getPlayer();
                if (player != null && player.isOnline()) {
                    motivate(player, Integer.MAX_VALUE);
                }
            } else {
                removeMotivationMeter(event.getInfo().getId());
            }
        }, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(event.getPlayer());
        if (info.getSkill().hasAbility(this)) {
            motivate(event.getPlayer(), Integer.MAX_VALUE);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeMotivationMeter(event.getPlayer().getUniqueId());
    }

    public static boolean isCriticalHit(Player damager) {
        return damager.getFallDistance() > 0.0F &&
                !damager.isOnGround() &&
                !damager.isSprinting() &&
                !damager.hasPotionEffect(XPotion.BLINDNESS.getPotionEffectType()) &&
                damager.getVehicle() == null;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onConcentration(EntityDamageByEntityEvent event) {
        // Vergil deals sword damage -> build Concentration + apply Motivation bonus
        if (!commonDamageCheckup(event)) {
            Player player = (Player) event.getDamager();
            SkilledPlayer info = checkup(player);
            if (info != null && player.getInventory().getItemInMainHand().getType().name().endsWith("_SWORD")) {
                double mult = getMotivationDamageMultiplier(player);
                if (mult > 1.0) {
                    event.setDamage(event.getDamage() * mult);
                }

                if (LAST_ATTACK.getIfPresent(player.getUniqueId()) == null) {
                    double gain = getScaling(info, "gain");
                    if (gain <= 0) gain = 5.0;
                    boolean crit = isCriticalHit(player);
                    motivate(player, crit ? gain * 1.6 : gain);
                    LAST_ATTACK.put(player.getUniqueId(), System.currentTimeMillis());
                }
            }
        }

        // Vergil takes damage -> lose Concentration
        if (!commonDamageCheckupReverse(event)) {
            Player victim = (Player) event.getEntity();
            SkilledPlayer victimInfo = checkup(victim);
            if (victimInfo != null) {
                double loss = getScaling(victimInfo, "loss");
                if (loss <= 0) loss = 5.0;
                motivate(victim, -loss);
            }
        }
    }
}
