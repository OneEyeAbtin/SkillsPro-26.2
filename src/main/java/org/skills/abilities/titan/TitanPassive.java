package org.skills.abilities.titan;

import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.skills.abilities.Ability;
import org.skills.api.events.ClassChangeEvent;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsPro;
import org.skills.main.locale.MessageHandler;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Sauron (Mace / Titan) Passive — 👁 WRATH OF MORDOR Meter (0% -> 100%)!
 * - Builds on Mace hits (+10%), aerial fall-smashes (+22%), and taking combat damage (+7%).
 * - Practical Tiers:
 *     >=30% Smoldering:     +12% Mace DMG & -15% incoming damage
 *     >=60% Mordor's Fury:  +22% Mace DMG, Resistance I, & Mace hits ignite foes
 *     >=90% Eye of Sauron:  +35% Mace DMG, Resistance I + Strength I, 1.5x aerial shockwave radius + Wither II!
 */
public class TitanPassive extends Ability {
    public static final Map<UUID, BossBar> WRATH_BARS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_COMBAT = new ConcurrentHashMap<>();

    private static final Cache<UUID, Long> SHOCKWAVE_COOLDOWN = CacheBuilder.newBuilder()
            .expireAfterWrite(900, TimeUnit.MILLISECONDS).build();
    private static final Cache<UUID, Long> HIT_GAIN_CD = CacheBuilder.newBuilder()
            .expireAfterWrite(350, TimeUnit.MILLISECONDS).build();

    public TitanPassive() {
        super("Titan", "passive");
    }

    public static boolean isHoldingMace(Player player) {
        if (player == null) return false;
        return XMaterial.matchXMaterial(player.getInventory().getItemInMainHand()) == XMaterial.MACE;
    }

    public static boolean isTitanClass(Player player) {
        if (player == null) return false;
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        return info != null && "Titan".equalsIgnoreCase(info.getSkillName());
    }

    public static double getWrathProgress(Player player) {
        if (!isTitanClass(player)) return 0.0;
        BossBar bar = WRATH_BARS.get(player.getUniqueId());
        return bar == null ? 0.0 : bar.getProgress();
    }

    private static double getLevelFactor(Player player) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        return info == null ? 0.0 : Math.min(100.0, Math.max(0.0, info.getLevel())) / 100.0;
    }

    public static double getWrathDamageMultiplier(Player player) {
        double p = getWrathProgress(player);
        double lf = getLevelFactor(player);
        if (p >= 0.90) return 1.14 + (0.08 * lf); // Eye of Sauron: +14% -> +22% + unlocks Grond Volcanic Quake 2nd-Hit!
        if (p >= 0.60) return 1.08 + (0.06 * lf); // Mordor's Fury: +8%  -> +14%
        if (p >= 0.30) return 1.04 + (0.04 * lf); // Smoldering:    +4%  -> +8%
        return 1.0;
    }

    public static void addWrath(Player player, double amount) {
        if (player == null || !player.isOnline() || amount == 0) return;
        if (!isTitanClass(player)) {
            removeBar(player.getUniqueId());
            return;
        }
        BossBar bar = WRATH_BARS.computeIfAbsent(player.getUniqueId(), id -> {
            BossBar created = Bukkit.createBossBar(
                    MessageHandler.colorize("&4👁 Wrath of Mordor &8| &70%"),
                    BarColor.WHITE, BarStyle.SEGMENTED_10);
            created.setProgress(0.0);
            created.addPlayer(player);
            return created;
        });

        if (amount != Integer.MAX_VALUE) {
            double prev = bar.getProgress();
            double next = Math.min(1.0, Math.max(0.0, prev + (amount / 100.0)));
            bar.setProgress(next);
            if (amount > 0) LAST_COMBAT.put(player.getUniqueId(), System.currentTimeMillis());
            if (next >= 0.90 && prev < 0.90) {
                XSound.ENTITY_WITHER_SPAWN.record().withVolume(0.55f).withPitch(0.75f).soundPlayer().forPlayers(player).play();
                player.sendActionBar("§4§l👁 EYE OF SAURON AWAKENED §8— §cGrond Volcanic Quake 2nd-Hit UNLOCKED!");
            }
        }
        updateVisual(bar);
    }

    private static void updateVisual(BossBar bar) {
        double p = bar.getProgress();
        int pct = (int) Math.round(p * 100.0);
        if (p >= 0.90) {
            bar.setColor(BarColor.RED);
            bar.setTitle(MessageHandler.colorize("&4&l👁 EYE OF SAURON &8| &c&l" + pct + "% &8(&6+22% DMG • Quake 2nd-Hit&8)"));
        } else if (p >= 0.60) {
            bar.setColor(BarColor.YELLOW);
            bar.setTitle(MessageHandler.colorize("&c&lMordor's Fury &8| &6" + pct + "% &8(&e+14% DMG • Res I&8)"));
        } else if (p >= 0.30) {
            bar.setColor(BarColor.PURPLE);
            bar.setTitle(MessageHandler.colorize("&6Smoldering Wrath &8| &f" + pct + "% &8(&7+8% DMG • -15% Taken&8)"));
        } else {
            bar.setColor(BarColor.WHITE);
            bar.setTitle(MessageHandler.colorize("&7Wrath of Mordor &8| &f" + pct + "%"));
        }
    }

    public static void removeBar(UUID id) {
        BossBar bar = WRATH_BARS.remove(id);
        LAST_COMBAT.remove(id);
        if (bar != null) bar.removeAll();
    }

    private static void applyEffect(LivingEntity entity, XPotion xpotion, int durationTicks, int amplifier) {
        if (!xpotion.isSupported()) return;
        PotionEffect eff = xpotion.buildPotionEffect(durationTicks, amplifier);
        if (eff != null) entity.addPotionEffect(eff);
    }

    static {
        Bukkit.getScheduler().runTaskTimer(SkillsPro.get(), () -> {
            long now = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                BossBar bar = WRATH_BARS.get(player.getUniqueId());
                if (bar == null) continue;
                if (!isTitanClass(player)) {
                    removeBar(player.getUniqueId());
                    continue;
                }

                double p = bar.getProgress();
                if (p >= 0.90) {
                    applyEffect(player, XPotion.RESISTANCE, 60, 0);
                    applyEffect(player, XPotion.STRENGTH, 60, 0);
                } else if (p >= 0.60) {
                    applyEffect(player, XPotion.RESISTANCE, 60, 0);
                }

                Long last = LAST_COMBAT.get(player.getUniqueId());
                if (p > 0 && (last == null || now - last > 9000L)) {
                    bar.setProgress(Math.max(0.0, p - 0.02));
                    updateVisual(bar);
                }
            }
        }, 40L, 40L);

        // Live swirling volcanic Mordor Wrath aura around Sauron's boots at >=60% Wrath!
        ParticleDisplay magma = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(255, 72, 10), 1.25f).withCount(4).offset(0.55, 0.15, 0.55);
        ParticleDisplay ember = ParticleDisplay.of(XParticle.FLAME)
                .withCount(3).offset(0.5, 0.25, 0.5).withExtra(0.025);

        Bukkit.getScheduler().runTaskTimerAsynchronously(SkillsPro.get(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                double p = getWrathProgress(player);
                if (p >= 0.60) {
                    Location loc = player.getLocation().add(0, 0.18, 0);
                    magma.spawn(loc);
                    if (p >= 0.90) ember.spawn(loc);
                }
            }
        }, 20L, 4L);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onSkillChange(ClassChangeEvent event) {
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (event.getInfo().getSkill().hasAbility(this)) {
                Player player = event.getInfo().getPlayer();
                if (player != null && player.isOnline()) addWrath(player, Integer.MAX_VALUE);
            } else {
                removeBar(event.getInfo().getId());
            }
        }, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(event.getPlayer());
        if (info.getSkill().hasAbility(this)) addWrath(event.getPlayer(), Integer.MAX_VALUE);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeBar(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onMaceStrike(EntityDamageByEntityEvent event) {
        if (DamageManager.isSkillDamage()) return;
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;

        Player player = (Player) event.getDamager();
        if (!isHoldingMace(player)) return;

        SkilledPlayer info = checkup(player);
        if (info == null) return;

        LivingEntity victim = (LivingEntity) event.getEntity();
        double wrath = getWrathProgress(player);

        // Apply Wrath damage scaling + Mordor's Fury ignite!
        double mult = getWrathDamageMultiplier(player);
        if (mult > 1.0) event.setDamage(event.getDamage() * mult);
        if (wrath >= 0.60) victim.setFireTicks(Math.max(victim.getFireTicks(), 60));

        float fallDist = player.getFallDistance();
        if (fallDist < 2.5f) {
            if (HIT_GAIN_CD.getIfPresent(player.getUniqueId()) == null) {
                addWrath(player, 10.0);
                HIT_GAIN_CD.put(player.getUniqueId(), System.currentTimeMillis());
            }
            return;
        }

        if (SHOCKWAVE_COOLDOWN.getIfPresent(player.getUniqueId()) != null) return;
        SHOCKWAVE_COOLDOWN.put(player.getUniqueId(), System.currentTimeMillis());

        addWrath(player, 22.0);

        double rawRadius = getScaling(info, "radius");
        double radius = (rawRadius > 0 ? rawRadius : 3.5) * (wrath >= 0.90 ? 1.5 : 1.0);
        double rawScale = getScaling(info, "shockwave-damage");
        double baseScale = rawScale > 0 ? rawScale : 3.0;
        double cappedFall = Math.min(fallDist, 14.0);
        double shockDamage = (baseScale + (cappedFall * 0.65)) * mult;

        Location center = victim.getLocation().clone();
        ParticleDisplay.of(XParticle.GUST_EMITTER_SMALL).withCount(1).spawn(center.clone().add(0, 0.3, 0));
        ParticleDisplay ring = ParticleDisplay.of(XParticle.DUST)
                .withColor(wrath >= 0.90 ? new Color(255, 75, 12) : new Color(235, 190, 80), 1.4f)
                .withLocation(center.clone().add(0, 0.25, 0));
        Particles.circle(radius, 32, ring);
        if (wrath >= 0.90) {
            player.sendActionBar("§4§l👁 EYE OF SAURON SLAM §8— §c1.5× Shockwave + Wither II!");
        }
        XSound.ITEM_MACE_SMASH_GROUND.record().withVolume(0.95f).withPitch(0.9f).soundPlayer().atLocation(center).play();

        for (Entity nearby : center.getWorld().getNearbyEntities(center, radius, 2.8, radius)) {
            if (nearby.equals(victim)) continue;
            if (EntityUtil.filterEntity(player, nearby)) continue;
            LivingEntity target = (LivingEntity) nearby;
            DamageManager.damage(target, player, shockDamage);
            if (wrath >= 0.90) {
                applyEffect(target, XPotion.WITHER, 60, 1);
                target.setFireTicks(60);
            }
            Vector push = target.getLocation().toVector().subtract(center.toVector());
            if (push.lengthSquared() < 0.01) push = new Vector(1, 0, 0);
            target.setVelocity(push.normalize().multiply(0.65).setY(0.35));
        }

        // Reward aerial Mace hits with bonus energy (+5 extra at Max Wrath!)
        info.chargeEnergy(Math.min(8.0, 2.0 + cappedFall * 0.2 + (wrath >= 0.90 ? 3.0 : 0.0)));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onFallOrHit(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        SkilledPlayer info = checkup(player);
        if (info == null) return;

        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && isHoldingMace(player)) {
            double rawRed = getScaling(info, "fall-reduction");
            double reduction = Math.min(0.92, Math.max(0.55, (rawRed > 0 ? rawRed : 75.0) / 100.0));
            event.setDamage(event.getDamage() * (1.0 - reduction));
            return;
        }

        if (event instanceof EntityDamageByEntityEvent && event.getFinalDamage() >= 1.0) {
            if (getWrathProgress(player) >= 0.30) {
                double red = 0.10 + (0.12 * getLevelFactor(player)); // -10% (Lv.1) -> -22% (Lv.100) damage taken!
                event.setDamage(event.getDamage() * (1.0 - red));
            }
            addWrath(player, 7.0);
            double rawGain = getScaling(info, "energy-on-hit");
            double gain = rawGain > 0 ? rawGain : 2.0;
            info.chargeEnergy(gain);
        }
    }
}
