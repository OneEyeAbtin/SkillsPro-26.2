package org.skills.abilities.dante;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;

/**
 * Ebony & Ivory (R): Rapid alternating dark/ivory twin pistol burst that juggles enemies & sustains Style.
 */
public class DanteEbonyIvory extends InstantActiveAbility {
    public DanteEbonyIvory() {
        super("Dante", "ebony_ivory");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 3.0;
        double range = context.getScaling("range");
        if (range <= 0) range = 28.0;
        int shots = (int) Math.max(2, Math.min(context.getScaling("shots"), 6));

        final double dmgPerShot = baseDmg * DantePassive.getStyleDamageMultiplier(player);
        final double finalRange = range;

        ParticleDisplay ebony = ParticleDisplay.of(XParticle.DUST).withColor(new Color(35, 35, 45), 0.9f);
        ParticleDisplay ivory = ParticleDisplay.of(XParticle.DUST).withColor(new Color(245, 240, 225), 0.9f);
        ParticleDisplay spark = ParticleDisplay.of(XParticle.CRIT).withCount(5).offset(0.25);

        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || i >= shots) {
                    cancel();
                    return;
                }

                Location eye = player.getEyeLocation();
                Vector dir = eye.getDirection().normalize();
                Vector right = dir.clone().crossProduct(new Vector(0, 1, 0));
                if (right.lengthSquared() < 0.001) right = new Vector(1, 0, 0);
                right.normalize().multiply((i % 2 == 0) ? 0.35 : -0.35);

                Location muzzle = eye.clone().add(right).add(0, -0.2, 0);
                RayTraceResult blockHit = player.getWorld().rayTraceBlocks(eye, dir, finalRange, FluidCollisionMode.NEVER, true);
                double maxDist = blockHit != null ? blockHit.getHitPosition().distance(eye.toVector()) : finalRange;

                RayTraceResult entityHit = player.getWorld().rayTraceEntities(
                        eye, dir, maxDist, 0.75,
                        e -> e != player && e instanceof LivingEntity && !EntityUtil.filterEntity(player, e));

                Location end;
                if (entityHit != null && entityHit.getHitEntity() instanceof LivingEntity) {
                    LivingEntity target = (LivingEntity) entityHit.getHitEntity();
                    end = entityHit.getHitPosition().toLocation(player.getWorld());
                    target.setNoDamageTicks(0);
                    DamageManager.damage(target, player, dmgPerShot);
                    // Classic DMC pistol juggle
                    Vector vel = target.getVelocity();
                    target.setVelocity(new Vector(vel.getX() * 0.4, Math.max(0.22, vel.getY()), vel.getZ() * 0.4));
                    spark.spawn(end);
                    DantePassive.addStyle(player, 2.5);
                } else {
                    end = eye.clone().add(dir.clone().multiply(maxDist));
                }

                Particles.line(muzzle, end, 0.5, (i % 2 == 0) ? ebony : ivory);
                XSound.ENTITY_FIREWORK_ROCKET_BLAST.record()
                        .withVolume(0.55f)
                        .withPitch((i % 2 == 0) ? 1.5f : 1.9f)
                        .soundPlayer().atLocation(muzzle).play();
                i++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 2L);
    }
}
