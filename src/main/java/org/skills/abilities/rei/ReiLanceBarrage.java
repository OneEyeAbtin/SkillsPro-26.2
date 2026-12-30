package org.skills.abilities.rei;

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
import java.util.concurrent.ThreadLocalRandom;

/**
 * Twin-Prong Lance Barrage (LLR): Rapid volley of 4-7 crimson-white Longinus energy lances!
 */
public class ReiLanceBarrage extends InstantActiveAbility {
    public ReiLanceBarrage() {
        super("Rei", "lance_barrage");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 3.2;
        int lances = (int) Math.max(4, Math.min(context.getScaling("lances"), 11));
        double range = context.getScaling("range");
        if (range <= 0) range = 26.0;

        final double dmgPerLance = baseDmg * ReiPassive.getSyncDamageMultiplier(player);
        final double finalRange = range;

        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(230, 18, 40), 1.05f);
        ParticleDisplay white = ParticleDisplay.of(XParticle.END_ROD).withCount(1);

        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || i >= lances) {
                    cancel();
                    return;
                }
                Location eye = player.getEyeLocation();
                Vector dir = eye.getDirection().normalize();
                ThreadLocalRandom r = ThreadLocalRandom.current();
                Location start = eye.clone().add(r.nextDouble(-0.7, 0.7), r.nextDouble(-0.2, 0.5), r.nextDouble(-0.7, 0.7));

                RayTraceResult blockHit = player.getWorld().rayTraceBlocks(eye, dir, finalRange, FluidCollisionMode.NEVER, true);
                double maxDist = blockHit != null ? blockHit.getHitPosition().distance(eye.toVector()) : finalRange;

                RayTraceResult entHit = player.getWorld().rayTraceEntities(
                        eye, dir, maxDist, 0.9,
                        e -> e != player && e instanceof LivingEntity && !EntityUtil.filterEntity(player, e));

                Location end;
                if (entHit != null && entHit.getHitEntity() instanceof LivingEntity) {
                    LivingEntity target = (LivingEntity) entHit.getHitEntity();
                    end = entHit.getHitPosition().toLocation(player.getWorld());
                    target.setNoDamageTicks(0);
                    DamageManager.damage(target, player, dmgPerLance);
                    ReiPassive.addSync(player, 2.5);
                } else {
                    end = eye.clone().add(dir.clone().multiply(maxDist));
                }

                Particles.line(start, end, 0.55, crimson);
                white.spawn(end);
                XSound.ITEM_TRIDENT_THROW.record().withVolume(0.6f).withPitch(1.3f + (i * 0.08f)).soundPlayer().atLocation(start).play();
                i++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 2L);
    }
}
