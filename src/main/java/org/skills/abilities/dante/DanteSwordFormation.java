package org.skills.abilities.dante;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;

/**
 * Devil Sword Dante — Sword Formation (FS): Summons orbiting crimson spectral swords around Dante
 * that automatically fire piercing lances at nearby enemies for the duration!
 */
public class DanteSwordFormation extends InstantActiveAbility {
    public DanteSwordFormation() {
        super("Dante", "sword_formation");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 5.0;
        double durationSec = context.getScaling("duration");
        if (durationSec <= 0) durationSec = 12.0;
        double range = context.getScaling("range");
        if (range <= 0) range = 11.0;

        final int totalSteps = (int) (durationSec * 4); // every 5 ticks
        final double dmg = baseDmg * DantePassive.getStyleDamageMultiplier(player);
        final double finalRange = range;

        XSound.BLOCK_BEACON_ACTIVATE.record().withVolume(0.8f).withPitch(1.4f).soundPlayer().atLocation(player.getLocation()).play();
        ParticleDisplay blade = ParticleDisplay.of(XParticle.DUST).withColor(new Color(245, 35, 55), 1.15f).withCount(2);
        ParticleDisplay beam = ParticleDisplay.of(XParticle.FLAME).withCount(1);

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || step >= totalSteps) {
                    cancel();
                    return;
                }

                Location base = player.getLocation().add(0, 1.15, 0);
                // Render 4 orbiting crimson Devil Swords
                for (int b = 0; b < 4; b++) {
                    double angle = (step * 0.45) + (b * Math.PI / 2.0);
                    Location orb = base.clone().add(Math.cos(angle) * 1.25, Math.sin(angle * 2) * 0.25, Math.sin(angle) * 1.25);
                    blade.spawn(orb);
                }

                // Every 15 ticks (3 steps), fire a homing crimson sword lance at the closest enemy
                if (step % 3 == 0) {
                    LivingEntity closest = null;
                    double bestDistSq = finalRange * finalRange;
                    for (Entity e : player.getNearbyEntities(finalRange, finalRange, finalRange)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        LivingEntity living = (LivingEntity) e;
                        double dSq = living.getLocation().distanceSquared(base);
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            closest = living;
                        }
                    }

                    if (closest != null) {
                        Location targetLoc = closest.getEyeLocation();
                        Particles.line(base, targetLoc, 0.45, blade);
                        Particles.line(base, targetLoc, 0.9, beam);
                        closest.setNoDamageTicks(0);
                        DamageManager.damage(closest, player, dmg);
                        XSound.ENTITY_ARROW_SHOOT.record().withVolume(0.6f).withPitch(1.7f).soundPlayer().atLocation(base).play();
                        DantePassive.addStyle(player, 3);
                    }
                }

                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 5L);
    }
}
