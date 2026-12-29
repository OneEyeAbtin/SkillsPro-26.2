package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Bukkit;
import java.awt.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;
import org.skills.utils.LocationUtils;
import org.skills.utils.Pair;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class VergilJudgementCutEnd extends InstantActiveAbility {
    private static final Map<UUID, ActiveUltimate> PERFORMING = new ConcurrentHashMap<>();

    private static final class ActiveUltimate {
        final Location startLocation;
        final double radius;
        final List<Pair<LivingEntity, Runnable>> frozenTargets;

        ActiveUltimate(Location startLocation, double radius, List<Pair<LivingEntity, Runnable>> frozenTargets) {
            this.startLocation = startLocation;
            this.radius = radius;
            this.frozenTargets = frozenTargets;
        }

        void restoreAll() {
            for (Pair<LivingEntity, Runnable> entry : frozenTargets) {
                try {
                    entry.getValue().run();
                } catch (Throwable ignored) {
                }
            }
            frozenTargets.clear();
        }
    }

    public VergilJudgementCutEnd() {
        super("Vergil", "judgement_cut_end");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        if (PERFORMING.containsKey(player.getUniqueId())) return;

        double radius = context.getScaling("radius");
        if (radius <= 0) radius = 12.0;
        double baseDamage = context.getScaling("damage");
        if (baseDamage <= 0) baseDamage = 24.0;
        final double finalDamage = baseDamage * VergilPassive.getMotivationDamageMultiplier(player);

        Location startLocation = player.getLocation().clone();
        World world = startLocation.getWorld();
        if (world == null) return;

        List<Pair<LivingEntity, Runnable>> targetedEntities = new ArrayList<>();
        for (Entity nearby : player.getNearbyEntities(radius, radius, radius)) {
            if (EntityUtil.filterEntity(player, nearby)) continue;
            LivingEntity living = (LivingEntity) nearby;

            if (nearby instanceof Player) {
                Player nearbyPlayer = (Player) nearby;
                // Safely immobilize using Slowness + Jump reduction (never invalid WalkSpeed -100!)
                if (XPotion.SLOWNESS.isSupported()) {
                    PotionEffect slow = XPotion.SLOWNESS.buildPotionEffect(75, 10);
                    if (slow != null) nearbyPlayer.addPotionEffect(slow);
                }
                if (XPotion.JUMP_BOOST.isSupported()) {
                    PotionEffect noJump = XPotion.JUMP_BOOST.buildPotionEffect(75, 200);
                    if (noJump != null) nearbyPlayer.addPotionEffect(noJump);
                }
                targetedEntities.add(Pair.of(nearbyPlayer, () -> {
                    if (XPotion.SLOWNESS.isSupported()) nearbyPlayer.removePotionEffect(XPotion.SLOWNESS.getPotionEffectType());
                    if (XPotion.JUMP_BOOST.isSupported()) nearbyPlayer.removePotionEffect(XPotion.JUMP_BOOST.getPotionEffectType());
                }));
            } else {
                boolean prevAI = living.hasAI();
                boolean prevGravity = living.hasGravity();
                living.setAI(false);
                living.setGravity(false);
                targetedEntities.add(Pair.of(living, () -> {
                    if (living.isValid()) {
                        living.setAI(prevAI);
                        living.setGravity(prevGravity);
                    }
                }));
            }
        }

        if (targetedEntities.isEmpty()) {
            player.sendMessage("§3No enemies within Judgement Cut End range.");
            return;
        }

        ActiveUltimate ultimate = new ActiveUltimate(startLocation, radius, targetedEntities);
        PERFORMING.put(player.getUniqueId(), ultimate);
        player.setInvulnerable(true);

        // Phase 1: Reality dome & dimensional distortion
        XSound.ENTITY_WARDEN_ROAR.record().withVolume(0.8f).withPitch(1.4f).soundPlayer().atLocation(startLocation).play();
        ParticleDisplay dome = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withLocation(startLocation.clone().add(0, 1, 0));
        ParticleDisplay dustSlash = ParticleDisplay.of(XParticle.DUST).withColor(new Color(90, 230, 255), 1.4f);
        ParticleDisplay whiteSlash = ParticleDisplay.of(XParticle.END_ROD).withCount(1);

        final double domRadius = radius;
        new BukkitRunnable() {
            int pulse = 0;

            @Override
            public void run() {
                if (!player.isOnline() || !PERFORMING.containsKey(player.getUniqueId()) || pulse >= 5) {
                    cancel();
                    return;
                }
                Particles.sphere(domRadius, 22, dome);
                pulse++;
            }
        }.runTaskTimerAsynchronously(SkillsPro.get(), 0L, 12L);

        // Phase 2: Blink rapidly across targets leaving glowing spatial cuts
        new BukkitRunnable() {
            int step = 0;
            final int totalSteps = Math.max(8, Math.min(targetedEntities.size() * 2 + 4, 16));

            @Override
            public void run() {
                if (!player.isOnline() || !PERFORMING.containsKey(player.getUniqueId())) {
                    cleanupPlayer(player);
                    cancel();
                    return;
                }

                if (step >= totalSteps) {
                    cancel();
                    // Phase 3: Return to origin, Yamato sheathe click, then shatter all frozen targets!
                    player.teleport(startLocation);
                    XSound.BLOCK_ANVIL_LAND.record().withVolume(0.6f).withPitch(2.0f).soundPlayer().atLocation(startLocation).play();

                    Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                        ActiveUltimate active = PERFORMING.remove(player.getUniqueId());
                        player.setInvulnerable(false);
                        if (active == null) return;

                        ParticleDisplay sweep = ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(12).offset(1.5);
                        XSound.ENTITY_GENERIC_EXPLODE.record().withPitch(1.5f).soundPlayer().atLocation(startLocation).play();
                        XSound.ENTITY_WARDEN_SONIC_BOOM.record().withVolume(0.7f).withPitch(1.4f).soundPlayer().atLocation(startLocation).play();

                        List<Pair<LivingEntity, Runnable>> targetsCopy = new ArrayList<>(active.frozenTargets);
                        active.restoreAll();

                        for (Pair<LivingEntity, Runnable> entry : targetsCopy) {
                            LivingEntity target = entry.getKey();
                            if (!target.isValid() || target.isDead()) continue;
                            DamageManager.damage(target, player, finalDamage);
                            sweep.spawn(target.getLocation().add(0, 1, 0));
                            XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withPitch(1.5f).soundPlayer().atLocation(target.getLocation()).play();

                            Vector kb = target.getLocation().toVector().subtract(startLocation.toVector());
                            if (kb.lengthSquared() < 0.01) kb = new Vector(0, 0.5, 0);
                            target.setVelocity(kb.normalize().multiply(1.4).setY(0.5));
                        }
                        VergilPassive.addMotivation(player, 20);
                    }, 15L);
                    return;
                }

                // Blink to next target & draw crisscross reality slashes
                LivingEntity t = targetedEntities.get(step % targetedEntities.size()).getKey();
                if (t.isValid() && !t.isDead()) {
                    Location blinkLoc = t.getLocation().clone();
                    ThreadLocalRandom rand = ThreadLocalRandom.current();
                    blinkLoc.add(rand.nextDouble(-1.8, 1.8), 0.3, rand.nextDouble(-1.8, 1.8));
                    blinkLoc.setYaw(rand.nextFloat() * 360f);
                    player.teleport(blinkLoc);
                    XSound.ENTITY_ENDERMAN_TELEPORT.record().withVolume(0.5f).withPitch(1.7f).soundPlayer().atLocation(blinkLoc).play();
                }

                ThreadLocalRandom rand = ThreadLocalRandom.current();
                for (int i = 0; i < 4; i++) {
                    Location a = startLocation.clone().add(
                            rand.nextDouble(-domRadius, domRadius),
                            rand.nextDouble(0.2, domRadius * 0.7),
                            rand.nextDouble(-domRadius, domRadius));
                    Location b = startLocation.clone().add(
                            rand.nextDouble(-domRadius, domRadius),
                            rand.nextDouble(0.2, domRadius * 0.7),
                            rand.nextDouble(-domRadius, domRadius));
                    Particles.line(a, b, 0.45, (i % 2 == 0) ? dustSlash : whiteSlash);
                }

                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 16L, 3L);
    }

    private void cleanupPlayer(Player player) {
        ActiveUltimate active = PERFORMING.remove(player.getUniqueId());
        player.setInvulnerable(false);
        if (active != null) active.restoreAll();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cleanupPlayer(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        cleanupPlayer(event.getEntity());
    }

    @EventHandler(ignoreCancelled = true)
    public void onOutOfBounds(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        ActiveUltimate active = PERFORMING.get(player.getUniqueId());
        if (active != null && event.getTo() != null) {
            double maxDistSq = (active.radius + 3.0) * (active.radius + 3.0);
            if (LocationUtils.distanceSquared(active.startLocation, event.getTo()) > maxDistSq) {
                event.setTo(active.startLocation);
            }
        }
    }
}
