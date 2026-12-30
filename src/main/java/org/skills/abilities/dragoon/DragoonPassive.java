package org.skills.abilities.dragoon;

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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class DragoonPassive extends Ability {
    public static final Map<UUID, BossBar> MOMENTUM_BARS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_ACTIVE = new ConcurrentHashMap<>();
    private static final Cache<UUID, Long> HIT_COOLDOWN = CacheBuilder.newBuilder()
            .expireAfterWrite(450, TimeUnit.MILLISECONDS).build();

    public DragoonPassive() {
        super("Dragoon", "passive");
    }

    public static boolean isSpear(Player player) {
        return player != null && player.getInventory().getItemInMainHand().getType().name().endsWith("_SPEAR");
    }

    public static int getMomentumStacks(Player player) {
        BossBar bar = MOMENTUM_BARS.get(player.getUniqueId());
        if (bar == null) return 0;
        return (int) Math.min(5, Math.floor(bar.getProgress() * 5.0 + 0.001));
    }

    public static double getMomentumDamageMultiplier(Player player) {
        int stacks = getMomentumStacks(player);
        return 1.0 + (stacks * 0.05); // Up to +25% at 5 stacks!
    }

    public static void addMomentum(Player player, double percentDelta) {
        if (player == null || !player.isOnline()) return;
        BossBar bar = MOMENTUM_BARS.computeIfAbsent(player.getUniqueId(), id -> {
            BossBar created = Bukkit.createBossBar(
                    MessageHandler.colorize("&6Momentum&8: &e0&7/5"),
                    BarColor.YELLOW,
                    BarStyle.SEGMENTED_10);
            created.setProgress(0.0);
            created.addPlayer(player);
            return created;
        });

        if (percentDelta != Integer.MAX_VALUE) {
            double next = Math.min(1.0, Math.max(0.0, bar.getProgress() + (percentDelta / 100.0)));
            bar.setProgress(next);
            if (percentDelta > 0) LAST_ACTIVE.put(player.getUniqueId(), System.currentTimeMillis());
        }

        int stacks = (int) Math.min(5, Math.floor(bar.getProgress() * 5.0 + 0.001));
        bar.setColor(stacks >= 5 ? BarColor.BLUE : (stacks >= 3 ? BarColor.GREEN : BarColor.YELLOW));
        String extra = stacks >= 5 ? " &8(&e+25% DMG • Lightning Shock!&8)" : (stacks >= 2 ? " &8(&e+" + (stacks * 5) + "% DMG • Speed&8)" : "");
        bar.setTitle(MessageHandler.colorize("&6&lDragonslayer Momentum&8: &e" + stacks + "&7/5" + extra));
    }

    public static void removeBar(UUID id) {
        BossBar bar = MOMENTUM_BARS.remove(id);
        LAST_ACTIVE.remove(id);
        if (bar != null) bar.removeAll();
    }

    static {
        Bukkit.getScheduler().runTaskTimer(SkillsPro.get(), () -> {
            long now = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                BossBar bar = MOMENTUM_BARS.get(player.getUniqueId());
                if (bar == null) continue;

                // Sprinting with a spear builds gentle momentum
                if (player.isSprinting() && isSpear(player)) {
                    addMomentum(player, 6.0);
                }

                int stacks = getMomentumStacks(player);
                if (stacks >= 2 && XPotion.SPEED.isSupported()) {
                    PotionEffect speed = XPotion.SPEED.buildPotionEffect(60, stacks >= 5 ? 1 : 0);
                    if (speed != null) player.addPotionEffect(speed);
                }

                Long last = LAST_ACTIVE.get(player.getUniqueId());
                if (bar.getProgress() > 0 && (last == null || now - last > 6000L)) {
                    addMomentum(player, -8.0);
                }
            }
        }, 30L, 30L);

        ParticleDisplay trail = ParticleDisplay.of(XParticle.CRIT).withCount(2).offset(0.3, 0.2, 0.3).withExtra(0.02);
        Bukkit.getScheduler().runTaskTimerAsynchronously(SkillsPro.get(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (getMomentumStacks(player) >= 4 && isSpear(player)) {
                    Location loc = player.getLocation().add(0, 0.8, 0);
                    trail.spawn(loc);
                }
            }
        }, 20L, 5L);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onSkillChange(ClassChangeEvent event) {
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (event.getInfo().getSkill().hasAbility(this)) {
                Player player = event.getInfo().getPlayer();
                if (player != null && player.isOnline()) addMomentum(player, Integer.MAX_VALUE);
            } else {
                removeBar(event.getInfo().getId());
            }
        }, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(event.getPlayer());
        if (info.getSkill().hasAbility(this)) {
            addMomentum(event.getPlayer(), Integer.MAX_VALUE);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeBar(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onSpearHit(EntityDamageByEntityEvent event) {
        if (commonDamageCheckup(event)) return;
        Player player = (Player) event.getDamager();
        SkilledPlayer info = checkup(player);
        if (info == null || !isSpear(player)) return;

        double mult = getMomentumDamageMultiplier(player);
        if (mult > 1.0) {
            event.setDamage(event.getDamage() * mult);
        }

        if (HIT_COOLDOWN.getIfPresent(player.getUniqueId()) == null) {
            double rawGain = getScaling(info, "gain");
            double gain = rawGain > 0 ? rawGain : 12.0;
            addMomentum(player, gain);
            // Practical 5/5 Max Momentum bonus: Golden Lightning Shock (+5 AoE dmg) + +3 Energy refund!
            if (getMomentumStacks(player) >= 5 && event.getEntity() instanceof org.bukkit.entity.LivingEntity) {
                org.bukkit.entity.LivingEntity target = (org.bukkit.entity.LivingEntity) event.getEntity();
                info.chargeEnergy(3.0);
                Location tLoc = target.getLocation().add(0, 1.0, 0);
                tLoc.getWorld().spawnParticle(org.bukkit.Particle.ELECTRIC_SPARK, tLoc, 14, 0.35, 0.4, 0.35, 0.08);
                event.setDamage(event.getDamage() + 5.0);
            }
            HIT_COOLDOWN.put(player.getUniqueId(), System.currentTimeMillis());
        }
    }
}
