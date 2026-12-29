package org.skills.abilities.dante;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Drive / Overdrive (FL): Unleashes 2-3 piercing crimson shockwave crescents slicing forward through enemies.
 */
public class DanteDrive extends InstantActiveAbility {
    public DanteDrive() {
        super("Dante", "drive");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 7.0;
        double distance = context.getScaling("distance");
        if (distance <= 0) distance = 18.0;
        int waves = (int) Math.max(2, Math.min(context.getScaling("waves"), 3));

        final double finalDmg = baseDmg * DantePassive.getStyleDamageMultiplier(player);
        final double maxDist = distance;

        for (int w = 0; w < waves; w++) {
            final int waveIndex = w;
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (!player.isOnline() || player.isDead()) return;
                    launchWave(player, finalDmg, maxDist, waveIndex);
                }
            }.runTaskLater(SkillsPro.get(), w * 5L);
        }
    }

    private void launchWave(Player player, double damage, double maxDist, int waveIndex) {
        Location start = player.getEyeLocation().add(0, -0.35, 0);
        Vector dir = start.getDirection().normalize();
        Vector rightVec = dir.clone().crossProduct(new Vector(0, 1, 0));
        if (rightVec.lengthSquared() < 0.001) rightVec = new Vector(1, 0, 0);
        final Vector right = rightVec.normalize();

        XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withVolume(0.9f).withPitch(0.75f + waveIndex * 0.15f).soundPlayer().atLocation(start).play();
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(240, 25, 45), 1.45f).withCount(2);
        ParticleDisplay fire = ParticleDisplay.of(XParticle.FLAME).withCount(1).withExtra(0.01);

        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            double traveled = 1.0;

            @Override
            public void run() {
                if (traveled >= maxDist || start.getWorld() == null) {
                    cancel();
                    return;
                }

                Location center = start.clone().add(dir.clone().multiply(traveled));
                if (center.getBlock().getType().isSolid()) {
                    cancel();
                    return;
                }

                // Draw vertical/diagonal crimson crescent wave
                for (double h = -1.2; h <= 1.2; h += 0.35) {
                    Location pt = center.clone().add(0, h, 0).add(right.clone().multiply(h * (waveIndex % 2 == 0 ? 0.35 : -0.35)));
                    crimson.spawn(pt);
                    if (Math.abs(h) < 0.4) fire.spawn(pt);
                }

                for (Entity e : start.getWorld().getNearbyEntities(center, 1.8, 2.0, 1.8)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    LivingEntity target = (LivingEntity) e;
                    if (!hit.add(target.getUniqueId())) continue;

                    target.setNoDamageTicks(0);
                    DamageManager.damage(target, player, damage);
                    target.setVelocity(dir.clone().multiply(0.8).setY(0.28));
                    DantePassive.addStyle(player, 5);
                }

                traveled += 1.4;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);
    }
}
