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

    public static boolean isDragoonClass(Player player) {
        if (player == null) return false;
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        return info != null && "Dragoon".equalsIgnoreCase(info.getSkillName());
    }

    public static int getMomentumStacks(Player player) {
        if (!isDragoonClass(player)) return 0;
        BossBar bar = MOMENTUM_BARS.get(player.getUniqueId());
        if (bar == null) return 0;
        return (int) Math.min(5, Math.floor(bar.getProgress() * 5.0 + 0.001));
    }

    private static double getLevelFactor(Player player) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        return info == null ? 0.0 : Math.min(100.0, Math.max(0.0, info.getLevel())) / 100.0;
    }

    public static double getMomentumDamageMultiplier(Player player) {
        int stacks = getMomentumStacks(player);
        double perStack = 0.025 + (0.015 * getLevelFactor(player)); // 5 stacks: +12.5% (Lv.1) -> +20% (Lv.100) + unlocks Lightning Cross-Nova 2nd-Hit!
        return 1.0 + (stacks * perStack);
    }

    public static void addMomentum(Player player, double percentDelta) {
        if (player == null || !player.isOnline()) return;
        if (!isDragoonClass(player)) {
            removeBar(player.getUniqueId());
            return;
        }
        BossBar bar = MOMENTUM_BARS.computeIfAbsent(player.getUniqueId(), id -> {
            BossBar created = Bukkit.createBossBar(
                    MessageHandler.colorize("&6Momentum&8: &e0&7/5"),
                    BarColor.YELLOW,
                    BarStyle.SEGMENTED_10);
            created.setProgress(0.0);
            created.addPlayer(player);
            return created;
        });

        int prevStacks = (int) Math.min(5, Math.floor(bar.getProgress() * 5.0 + 0.001));
        if (percentDelta != Integer.MAX_VALUE) {
            double next = Math.min(1.0, Math.max(0.0, bar.getProgress() + (percentDelta / 100.0)));
            bar.setProgress(next);
            if (percentDelta > 0) LAST_ACTIVE.put(player.getUniqueId(), System.currentTimeMillis());
        }

        int stacks = (int) Math.min(5, Math.floor(bar.getProgress() * 5.0 + 0.001));
        if (stacks >= 5 && prevStacks < 5 && percentDelta != Integer.MAX_VALUE) {
            com.cryptomorin.xseries.XSound.ENTITY_LIGHTNING_BOLT_IMPACT.record().withVolume(0.55f).withPitch(1.75f).soundPlayer().forPlayers(player).play();
            player.sendActionBar("§6§l⚡ MAX MOMENTUM (5/5) §8— §eLightning Cross-Nova 2nd-Hit UNLOCKED!");
        }
        bar.setColor(stacks >= 5 ? BarColor.BLUE : (stacks >= 3 ? BarColor.GREEN : BarColor.YELLOW));
        String extra = stacks >= 5 ? " &8(&e+20% DMG • Nova 2nd-Hit!&8)" : (stacks >= 2 ? " &8(&e+" + (stacks * 3) + "% DMG • Speed&8)" : "");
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
                if (!isDragoonClass(player)) {
                    removeBar(player.getUniqueId());
                    continue;
                }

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

        ParticleDisplay trail = ParticleDisplay.of(XParticle.ELECTRIC_SPARK).withCount(4).offset(0.45, 0.2, 0.45).withExtra(0.05);
        Bukkit.getScheduler().runTaskTimerAsynchronously(SkillsPro.get(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (getMomentumStacks(player) >= 3 && isSpear(player)) {
                    Location loc = player.getLocation().add(0, 0.25, 0);
                    trail.spawn(loc);
                }
            }
        }, 20L, 4L);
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
        if (org.skills.managers.DamageManager.isSkillDamage() || commonDamageCheckup(event)) return;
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
            // At 5/5 Max Momentum: Energy refund + unlocks Dragonslayer Spear's Lightning Cross-Nova 2nd-Hit!
            if (getMomentumStacks(player) >= 5) {
                double lf = getLevelFactor(player);
                info.chargeEnergy(2.0 + (1.5 * lf));
            }
            HIT_COOLDOWN.put(player.getUniqueId(), System.currentTimeMillis());
        }
    }
}
