package org.skills.abilities.rei;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A.T. Field Pulse (FL): Unleashes dual expanding golden-orange octagonal A.T. Field rings
 * that repel enemies, deal Sync-scaled damage, and vaporize incoming enemy projectiles!
 */
public class ReiATFieldPulse extends InstantActiveAbility {
    public ReiATFieldPulse() {
        super("Rei", "at_field_pulse");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 6.5;
        double radius = context.getScaling("radius");
        if (radius <= 0) radius = 5.5;

        final double finalDmg = baseDmg * ReiPassive.getSyncDamageMultiplier(player);
        final double maxR = radius;
        final Location center = player.getLocation().add(0, 1.0, 0);
        final Set<UUID> hit = new HashSet<>();

        ParticleDisplay atGold = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(255, 165, 30), 1.35f).withCount(1);
        ParticleDisplay atAmber = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(255, 95, 20), 1.15f).withCount(1);
        ParticleDisplay pop = ParticleDisplay.of(XParticle.FIREWORK).withCount(4).offset(0.15);

        XSound.BLOCK_BEACON_DEACTIVATE.record().withVolume(0.95f).withPitch(1.55f).soundPlayer().atLocation(center).play();
        XSound.ENTITY_GENERIC_EXPLODE.record().withVolume(0.45f).withPitch(1.8f).soundPlayer().atLocation(center).play();

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!player.isOnline() || step >= 6) {
                    cancel();
                    return;
                }
                double r = 1.2 + ((maxR - 1.2) * (step / 5.0));
                // Draw horizontal 8-sided A.T. Field octagon (outer + inner ring)
                for (int i = 0; i < 8; i++) {
                    double a1 = (i * Math.PI * 2.0) / 8.0;
                    double a2 = ((i + 1) * Math.PI * 2.0) / 8.0;
                    for (int s = 0; s <= 3; s++) {
                        double t = s / 3.0;
                        double x = (Math.cos(a1) * (1 - t) + Math.cos(a2) * t) * r;
                        double z = (Math.sin(a1) * (1 - t) + Math.sin(a2) * t) * r;
                        atGold.spawn(center.clone().add(x, 0.0, z));
                        if (s == 0) {
                            atAmber.spawn(center.clone().add(x * 0.72, 0.35, z * 0.72));
                        }
                    }
                }

                for (Entity entity : center.getWorld().getNearbyEntities(center, r, 2.6, r)) {
                    if (entity == player) continue;
                    if (entity instanceof Projectile) {
                        Projectile proj = (Projectile) entity;
                        if (proj.getShooter() != player) {
                            pop.spawn(proj.getLocation());
                            proj.remove();
                        }
                        continue;
                    }
                    if (!(entity instanceof LivingEntity) || isInvalidTarget(entity)) continue;
                    if (hit.add(entity.getUniqueId())) {
                        LivingEntity target = (LivingEntity) entity;
                        DamageManager.damage(target, player, finalDmg);
                        Vector push = target.getLocation().toVector().subtract(center.toVector());
                        if (push.lengthSquared() < 0.01) push = new Vector(0, 0.4, 0);
                        target.setVelocity(push.normalize().multiply(1.15).setY(0.45));
                    }
                }
                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 2L);

        ReiPassive.addSync(player, 8);
    }
}
