package org.skills.abilities.dante;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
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

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Million Stab (LLR): Blinding flurry of 5-9 crimson Rebellion thrusts shredding enemies ahead.
 */
public class DanteMillionStab extends InstantActiveAbility {
    public DanteMillionStab() {
        super("Dante", "million_stab");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 3.0;
        int hits = (int) Math.max(5, Math.min(context.getScaling("hits"), 11));
        double reach = context.getScaling("reach");
        if (reach <= 0) reach = 4.0;

        final double dmgPerHit = baseDmg * DantePassive.getStyleDamageMultiplier(player);
        final double finalReach = reach;

        Set<LivingEntity> tracked = new HashSet<>();
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(240, 20, 45), 1.15f).withCount(4).offset(0.35);
        ParticleDisplay sweep = ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(2).offset(0.6);

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || step >= hits) {
                    cancel();
                    Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                        for (LivingEntity e : tracked) {
                            if (e.isValid()) DamageManager.restoreDamageTicks(e);
                        }
                    }, 5L);
                    return;
                }

                Vector dir = player.getLocation().getDirection().normalize();
                ThreadLocalRandom rand = ThreadLocalRandom.current();
                Location strikeCenter = player.getEyeLocation()
                        .add(dir.clone().multiply(finalReach * 0.55))
                        .add(rand.nextDouble(-0.5, 0.5), rand.nextDouble(-0.3, 0.3), rand.nextDouble(-0.5, 0.5));

                crimson.spawn(strikeCenter);
                if (step % 2 == 0) sweep.spawn(strikeCenter);
                XSound.ENTITY_PLAYER_ATTACK_SWEEP.record()
                        .withVolume(0.75f)
                        .withPitch(1.25f + (step * 0.08f))
                        .soundPlayer().atLocation(strikeCenter).play();

                boolean isFinisher = (step == hits - 1);
                for (Entity e : player.getWorld().getNearbyEntities(strikeCenter, finalReach * 0.65, 2.2, finalReach * 0.65)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    LivingEntity target = (LivingEntity) e;
                    if (tracked.add(target)) DamageManager.storeDamageTicks(target);

                    target.setNoDamageTicks(0);
                    DamageManager.damage(target, player, isFinisher ? dmgPerHit * 1.8 : dmgPerHit);
                    if (isFinisher) {
                        target.setVelocity(dir.clone().multiply(1.3).setY(0.45));
                    } else {
                        target.setVelocity(new Vector(0, 0.12, 0));
                    }
                    DantePassive.addStyle(player, 2.0);
                }

                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 2L);
    }
}
