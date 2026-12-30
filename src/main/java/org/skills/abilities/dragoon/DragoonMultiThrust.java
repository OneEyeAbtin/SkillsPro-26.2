package org.skills.abilities.dragoon;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Bukkit;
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

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class DragoonMultiThrust extends InstantActiveAbility {

    public DragoonMultiThrust() {
        super("Dragoon", "multi_thrust");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawDmg = context.getScaling("damage");
        final double dmgPerHit = (rawDmg > 0 ? rawDmg : 3.5) * DragoonPassive.getMomentumDamageMultiplier(player);
        double rawHits = context.getScaling("hits");
        final int totalHits = (int) Math.max(4, Math.min(rawHits > 0 ? rawHits : 5, 11));
        double rawReach = context.getScaling("reach");
        final double reach = rawReach > 0 ? rawReach : 4.8;

        final Set<LivingEntity> damaged = new HashSet<>();
        ParticleDisplay thrustLine = ParticleDisplay.of(XParticle.CRIT).withCount(1).withExtra(0.02);

        new BukkitRunnable() {
            int strike = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || strike >= totalHits) {
                    cancel();
                    Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                        for (LivingEntity e : damaged) {
                            if (e.isValid()) DamageManager.restoreDamageTicks(e);
                        }
                    }, 5L);
                    return;
                }

                Location eye = player.getEyeLocation();
                Vector dir = eye.getDirection().normalize();
                ThreadLocalRandom rand = ThreadLocalRandom.current();
                Location start = eye.clone().add(rand.nextDouble(-0.4, 0.4), rand.nextDouble(-0.3, 0.3), rand.nextDouble(-0.4, 0.4));
                Location end = eye.clone().add(dir.clone().multiply(reach))
                        .add(rand.nextDouble(-0.6, 0.6), rand.nextDouble(-0.4, 0.4), rand.nextDouble(-0.6, 0.6));
                Particles.line(start, end, 0.35, thrustLine);
                XSound.ITEM_TRIDENT_THROW.record().withVolume(0.55f).withPitch(1.45f + (strike * 0.08f))
                        .soundPlayer().atLocation(eye).play();

                Location hitCenter = eye.clone().add(dir.clone().multiply(reach * 0.55));
                for (Entity entity : player.getWorld().getNearbyEntities(hitCenter, 2.2, 2.0, 2.2)) {
                    if (EntityUtil.filterEntity(player, entity)) continue;
                    LivingEntity living = (LivingEntity) entity;
                    if (damaged.add(living)) {
                        DamageManager.storeDamageTicks(living);
                    }
                    living.setNoDamageTicks(0);
                    DamageManager.damage(living, player, dmgPerHit);
                    ParticleDisplay.of(XParticle.END_ROD).withCount(4).offset(0.3).spawn(living.getLocation().add(0, 1, 0));
                    DragoonPassive.addMomentum(player, 4.0);
                }
                strike++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 4L);
    }
}
