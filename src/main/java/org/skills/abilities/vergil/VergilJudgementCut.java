package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import java.awt.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.RayTraceResult;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;
import org.skills.utils.LocationUtils;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public class VergilJudgementCut extends InstantActiveAbility {
    private static final Cache<UUID, ChainState> PERFECT_CHAINS = CacheBuilder.newBuilder()
            .expireAfterWrite(900, TimeUnit.MILLISECONDS).build();

    private static final class ChainState {
        final int chainCount;
        final double baseDamage;
        final double radius;
        final double range;
        final long readyAtMillis;

        ChainState(int chainCount, double baseDamage, double radius, double range, long readyAtMillis) {
            this.chainCount = chainCount;
            this.baseDamage = baseDamage;
            this.radius = radius;
            this.range = range;
            this.readyAtMillis = readyAtMillis;
        }
    }

    public VergilJudgementCut() {
        super("Vergil", "judgement_cut");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double damage = context.getScaling("damage");
        if (damage <= 0) damage = 8.0;
        double range = context.getScaling("range");
        if (range <= 0) range = 20.0;
        double radius = context.getScaling("radius");
        if (radius <= 0) radius = 3.8;

        Location targetLoc = resolveTargetLocation(player, range);
        if (targetLoc == null) return;

        executeJudgementCut(player, targetLoc, damage, radius, range, 1);
    }

    private Location resolveTargetLocation(Player player, double range) {
        World world = player.getWorld();
        RayTraceResult trace = world.rayTrace(
                player.getEyeLocation(),
                player.getEyeLocation().getDirection(),
                range,
                FluidCollisionMode.NEVER,
                true,
                1.5,
                e -> e != player && e instanceof LivingEntity && !EntityUtil.filterEntity(player, e));

        if (trace != null) {
            if (trace.getHitEntity() != null) {
                return trace.getHitEntity().getLocation().add(0, 1.0, 0);
            }
            if (trace.getHitPosition() != null) {
                return trace.getHitPosition().toLocation(world).add(0, 0.5, 0);
            }
        }

        // Fallback to last hit or last attacker if within range
        EntityDamageByEntityEvent lastHit = DamageManager.getLastHitEntity(player);
        if (lastHit != null && lastHit.getEntity().getWorld().equals(world)
                && lastHit.getEntity().getLocation().distanceSquared(player.getLocation()) <= range * range) {
            return lastHit.getEntity().getLocation().add(0, 1.0, 0);
        }
        EntityDamageByEntityEvent lastDamager = DamageManager.getLastDamager(player, true);
        if (lastDamager != null && lastDamager.getDamager().getWorld().equals(world)
                && lastDamager.getDamager().getLocation().distanceSquared(player.getLocation()) <= range * range) {
            return lastDamager.getDamager().getLocation().add(0, 1.0, 0);
        }

        return player.getEyeLocation().add(player.getEyeLocation().getDirection().normalize().multiply(Math.min(range, 10.0)));
    }

    private void executeJudgementCut(Player player, Location loc, double baseDamage, double radius, double range, int chainLevel) {
        World world = loc.getWorld();
        if (world == null) return;

        // Initial Yamato spatial distortion ring
        XSound.ENTITY_WARDEN_SONIC_CHARGE.record().withPitch(1.8f).soundPlayer().atLocation(loc).play();
        ParticleDisplay sphereDisplay = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME)
                .withLocation(loc.clone()).withCount(1);
        Particles.sphere(radius * 0.75, 14, sphereDisplay);

        double finalDamage = baseDamage * (1.0 + (chainLevel - 1) * 0.25) * VergilPassive.getMotivationDamageMultiplier(player);

        // Snap spatial slashes after crisp 0.4s (8 ticks)
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (!player.isOnline()) return;

            ParticleDisplay cyanLine = ParticleDisplay.of(XParticle.DUST)
                    .withColor(new Color(70, 220, 255), 1.2f).withCount(1);
            ParticleDisplay whiteLine = ParticleDisplay.of(XParticle.END_ROD).withCount(1);

            ThreadLocalRandom rand = ThreadLocalRandom.current();
            int lines = 8 + chainLevel * 3;
            for (int i = 0; i < lines; i++) {
                Location start = loc.clone().add(
                        rand.nextDouble(-radius, radius),
                        rand.nextDouble(-radius * 0.7, radius * 0.7),
                        rand.nextDouble(-radius, radius));
                Location end = loc.clone().add(
                        rand.nextDouble(-radius, radius),
                        rand.nextDouble(-radius * 0.7, radius * 0.7),
                        rand.nextDouble(-radius, radius));
                Particles.line(start, end, 0.35, (i % 3 == 0) ? whiteLine : cyanLine);
            }

            ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(4 + chainLevel * 2).offset(radius * 0.5).spawn(loc);
            XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withPitch(1.4f + chainLevel * 0.15f).soundPlayer().atLocation(loc).play();
            XSound.BLOCK_GLASS_BREAK.record().withPitch(1.6f).soundPlayer().atLocation(loc).play();

            int hits = 0;
            for (Entity entity : world.getNearbyEntities(loc, radius, radius, radius)) {
                if (EntityUtil.filterEntity(player, entity)) continue;
                LivingEntity living = (LivingEntity) entity;
                DamageManager.damage(living, player, finalDamage);
                hits++;
            }

            if (hits > 0) {
                VergilPassive.addMotivation(player, 4 + chainLevel * 2);
            }
        }, 8L);

        // Hand flash timing window for Perfect Judgement Cut chain (up to 3x!)
        if (chainLevel < 3) {
            long readyAt = System.currentTimeMillis() + 300L;
            PERFECT_CHAINS.put(player.getUniqueId(), new ChainState(chainLevel, baseDamage, radius, range, readyAt));

            Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                if (!player.isOnline()) return;
                ParticleDisplay.of(XParticle.END_ROD).withCount(18).offset(0.15).withExtra(0.05)
                        .spawn(LocationUtils.getHandLocation(player, false));
                XSound.ENTITY_EXPERIENCE_ORB_PICKUP.record().withPitch(1.9f).soundPlayer().forPlayers(player).play();
            }, 6L);
        } else {
            PERFECT_CHAINS.invalidate(player.getUniqueId());
            XSound.ENTITY_WARDEN_SONIC_BOOM.record().withVolume(0.6f).withPitch(1.6f).soundPlayer().atLocation(loc).play();
        }
    }

    @EventHandler
    public void onPerfectChain(PlayerInteractEvent event) {
        if (event.getAction() != Action.LEFT_CLICK_AIR && event.getAction() != Action.LEFT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        ChainState state = PERFECT_CHAINS.getIfPresent(player.getUniqueId());
        if (state == null) return;
        if (System.currentTimeMillis() < state.readyAtMillis) return;
        if (!player.getInventory().getItemInMainHand().getType().name().endsWith("_SWORD")) return;

        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        if (!info.getSkill().hasAbility(this)) return;

        PERFECT_CHAINS.invalidate(player.getUniqueId());
        Location targetLoc = resolveTargetLocation(player, state.range);
        if (targetLoc != null) {
            executeJudgementCut(player, targetLoc, state.baseDamage, state.radius, state.range, state.chainCount + 1);
        }
    }
}
