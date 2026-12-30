package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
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
import org.skills.managers.DamageManager;
import org.skills.managers.MythicArmorSetManager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * Revamped DMC5 Concentration Meter for Vergil:
 * - Tiers: Lv.0 (0-29%) -> Lv.1 Focused (+12% DMG) -> Lv.2 Awakened (+22% DMG, Speed I)
 *   -> Lv.3 MAX MOTIVATION (+35% DMG, Speed II, Haste II, & 15% bonus mini-Judgement Cut procs!)
 * - Builds rapidly on sword hits (+7% / +12% crit) AND calmly walking near hostile mobs (+3%/s)!
 * - Dark Slayer 4-piece Armor reduces Concentration loss on hit by 60%!
 */
public class VergilPassive extends Ability {
    public static final Map<UUID, BossBar> MOTIVATION_LEVELS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_COMBAT = new ConcurrentHashMap<>();

    private static final int SWORD_ATTACK_SPEED_MILLIS = 280;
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

    private static double getLevelFactor(Player player) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        return info == null ? 0.0 : Math.min(100.0, Math.max(0.0, info.getLevel())) / 100.0;
    }

    public static double getMotivationDamageMultiplier(Player player) {
        int lvl = getMotivationLevel(player);
        double lf = getLevelFactor(player);
        switch (lvl) {
            case 3:
                return 1.18 + (0.14 * lf); // +18% (Lv.1) -> +32% (Lv.100) balanced!
            case 2:
                return 1.10 + (0.10 * lf); // +10% -> +20%
            case 1:
                return 1.05 + (0.05 * lf); // +5% -> +10%
            default:
                return 1.0;
        }
    }

    public VergilPassive() {
        super("Vergil", "passive");
    }

    static {
        // Concentration buffs + DMC5 calm combat focus + gentle out-of-combat decay (every 1s = 20 ticks)
        Bukkit.getScheduler().runTaskTimer(SkillsPro.get(), () -> {
            long now = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                BossBar bar = MOTIVATION_LEVELS.get(player.getUniqueId());
                if (bar == null) continue;

                int motivation = getMotivationLevelFromProgress(bar.getProgress());
                if (motivation >= 3) {
                    applyEffect(player, XPotion.SPEED, 60, 1);
                    applyEffect(player, XPotion.HASTE, 60, 1);
                } else if (motivation >= 2) {
                    applyEffect(player, XPotion.SPEED, 60, 0);
                    applyEffect(player, XPotion.HASTE, 60, 0);
                }

                // DMC5 Calm Focus: holding a sword near hostile enemies smoothly charges Concentration!
                if (player.getInventory().getItemInMainHand().getType().name().endsWith("_SWORD")) {
                    boolean enemyNear = false;
                    for (Entity e : player.getNearbyEntities(10, 5, 10)) {
                        if (e instanceof Monster) {
                            enemyNear = true;
                            break;
                        }
                    }
                    if (enemyNear && bar.getProgress() < 1.0) {
                        bar.setProgress(Math.min(1.0, bar.getProgress() + 0.03));
                        LAST_COMBAT.put(player.getUniqueId(), now);
                        updateBossBarVisual(bar);
                        continue;
                    }
                }

                // Gentle decay only after 10 seconds out of combat
                Long lastCombat = LAST_COMBAT.get(player.getUniqueId());
                if (bar.getProgress() > 0 && (lastCombat == null || now - lastCombat > 10_000L)) {
                    double next = Math.max(0.0, bar.getProgress() - 0.015);
                    bar.setProgress(next);
                    updateBossBarVisual(bar);
                }
            }
        }, 20L, 20L);

        // Crisp rising cyan Yamato energy around boots at Level 2+ (clear & eye-pleasing!)
        ParticleDisplay aura = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME)
                .withCount(3).offset(0.55, 0.15, 0.55).withExtra(0.02);
        ParticleDisplay maxSpark = ParticleDisplay.of(XParticle.END_ROD)
                .withCount(2).offset(0.45, 0.25, 0.45).withExtra(0.02);

        Bukkit.getScheduler().runTaskTimerAsynchronously(SkillsPro.get(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                int motivation = getMotivationLevel(player);
                if (motivation >= 2) {
                    Location loc = player.getLocation().add(0, 0.18, 0);
                    aura.spawn(loc);
                    if (motivation >= 3) maxSpark.spawn(loc);
                }
            }
        }, 20L, 4L);
    }

    private static void applyEffect(Player player, XPotion xpotion, int durationTicks, int amplifier) {
        if (!xpotion.isSupported()) return;
        PotionEffect effect = xpotion.buildPotionEffect(durationTicks, amplifier);
        if (effect != null) player.addPotionEffect(effect);
    }

    private static void updateBossBarVisual(BossBar bar) {
        double p = bar.getProgress();
        int pct = (int) Math.round(p * 100.0);
        int lvl = getMotivationLevelFromProgress(p);
        switch (lvl) {
            case 3:
                bar.setColor(BarColor.PURPLE);
                bar.setTitle(MessageHandler.colorize("&b&l⚡ MAX MOTIVATION &8| &d&lLV.3 &8(&f+35% DMG • " + pct + "%&8)"));
                break;
            case 2:
                bar.setColor(BarColor.BLUE);
                bar.setTitle(MessageHandler.colorize("&b&lConcentration &8| &bLv.2 Awakened &8(&f+22% DMG • " + pct + "%&8)"));
                break;
            case 1:
                bar.setColor(BarColor.YELLOW);
                bar.setTitle(MessageHandler.colorize("&3Concentration &8| &eLv.1 Focused &8(&f+12% DMG • " + pct + "%&8)"));
                break;
            default:
                bar.setColor(BarColor.WHITE);
                bar.setTitle(MessageHandler.colorize("&7Concentration &8| &fLv.0 &8(&b" + pct + "%&8)"));
                break;
        }
    }

    public static void addMotivation(Player player, double amount) {
        if (amount == 0) return;

        BossBar bossBar = MOTIVATION_LEVELS.get(player.getUniqueId());
        if (bossBar == null) {
            bossBar = Bukkit.createBossBar(MessageHandler.colorize("&7Concentration &8| &fLv.0 &8(&b0%&8)"),
                    BarColor.WHITE, BarStyle.SEGMENTED_10);
            bossBar.setProgress(0.0);
            bossBar.addPlayer(player);
            MOTIVATION_LEVELS.put(player.getUniqueId(), bossBar);
        }

        if (amount != Integer.MAX_VALUE) {
            int prevLvl = getMotivationLevelFromProgress(bossBar.getProgress());
            double delta = amount / 100.0;
            bossBar.setProgress(Math.min(1.0, Math.max(0.0, bossBar.getProgress() + delta)));
            if (amount > 0) LAST_COMBAT.put(player.getUniqueId(), System.currentTimeMillis());
            int newLvl = getMotivationLevelFromProgress(bossBar.getProgress());
            if (newLvl == 3 && prevLvl < 3) {
                XSound.ENTITY_PLAYER_LEVELUP.record().withVolume(0.75f).withPitch(1.65f).soundPlayer().forPlayers(player).play();
                player.sendActionBar("§b§l⚡ MAX MOTIVATION REACHED §8— §d+35% DMG & Mini-Judgement Procs!");
            }
        }

        updateBossBarVisual(bossBar);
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
        // Vergil deals sword damage -> rapidly build Concentration + apply Motivation multiplier + Lv.3 mini-JC proc!
        if (!commonDamageCheckup(event)) {
            Player player = (Player) event.getDamager();
            SkilledPlayer info = checkup(player);
            if (info != null && player.getInventory().getItemInMainHand().getType().name().endsWith("_SWORD")) {
                double mult = getMotivationDamageMultiplier(player);
                if (mult > 1.0) {
                    event.setDamage(event.getDamage() * mult);
                }

                // Lv.3 MAX MOTIVATION: clear visual cyan X-slash + ActionBar cue (balanced 4 -> 7 dmg)!
                double lf = getLevelFactor(player);
                double jcChance = 0.18 + (0.12 * lf);
                final double jcDmg = 4.0 + (3.0 * lf);
                if (getMotivationLevel(player) >= 3 && event.getEntity() instanceof LivingEntity
                        && ThreadLocalRandom.current().nextDouble() < jcChance) {
                    LivingEntity target = (LivingEntity) event.getEntity();
                    Location tLoc = target.getLocation().add(0, 1.1, 0);
                    for (int i = -5; i <= 5; i++) {
                        tLoc.getWorld().spawnParticle(Particle.DUST, tLoc.getX() + i * 0.28, tLoc.getY() + i * 0.18, tLoc.getZ(),
                                1, 0.02, 0.02, 0.02, 0, new Particle.DustOptions(Color.fromRGB(0, 235, 255), 1.45f));
                        tLoc.getWorld().spawnParticle(Particle.DUST, tLoc.getX() - i * 0.28, tLoc.getY() + i * 0.18, tLoc.getZ(),
                                1, 0.02, 0.02, 0.02, 0, new Particle.DustOptions(Color.fromRGB(130, 245, 255), 1.35f));
                    }
                    XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withVolume(0.85f).withPitch(1.85f).soundPlayer().atLocation(tLoc).play();
                    player.sendActionBar("§b§l⚡ MOTIVATION CUT §8— §f+" + String.format(java.util.Locale.US, "%.1f", jcDmg) + " Spatial Dmg!");
                    Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                        if (target.isValid() && !target.isDead()) {
                            target.setNoDamageTicks(0);
                            DamageManager.damage(target, player, jcDmg);
                        }
                    }, 2L);
                }

                if (LAST_ATTACK.getIfPresent(player.getUniqueId()) == null) {
                    double gain = getScaling(info, "gain");
                    if (gain <= 0) gain = 7.0;
                    boolean crit = isCriticalHit(player);
                    motivate(player, crit ? gain * 1.7 : gain);
                    LAST_ATTACK.put(player.getUniqueId(), System.currentTimeMillis());
                }
            }
        }

        // Vergil takes damage -> lose Concentration (60% less loss with Dark Slayer 4-pc set!)
        if (!commonDamageCheckupReverse(event)) {
            Player victim = (Player) event.getEntity();
            SkilledPlayer victimInfo = checkup(victim);
            if (victimInfo != null) {
                double loss = getScaling(victimInfo, "loss");
                if (loss <= 0) loss = 4.5;
                if ("ARMOR_VERGIL".equals(MythicArmorSetManager.getEquippedFullSet(victim))) {
                    loss *= 0.40;
                }
                motivate(victim, -loss);
            }
        }
    }
}
