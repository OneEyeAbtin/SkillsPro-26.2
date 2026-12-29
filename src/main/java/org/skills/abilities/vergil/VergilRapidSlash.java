package org.skills.abilities.vergil;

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

import java.util.HashSet;
import java.util.Set;

public class VergilRapidSlash extends InstantActiveAbility {

    public VergilRapidSlash() {
        super("Vergil", "rapid_slash");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDamage = context.getScaling("damage");
        if (baseDamage <= 0) baseDamage = 4.0;
        double dashPower = context.getScaling("dash-power");
        if (dashPower <= 0) dashPower = 1.7;
        double rawRange = context.getScaling("range");
        final double range = rawRange > 0 ? rawRange : 3.2;
        int totalTicks = (int) Math.max(4, Math.min(context.getScaling("hits"), 10));

        final double damagePerHit = baseDamage * VergilPassive.getMotivationDamageMultiplier(player);
        Vector dashDir = player.getLocation().getDirection().setY(0.08).normalize().multiply(dashPower);
        player.setVelocity(dashDir);
        XSound.ENTITY_ENDER_DRAGON_FLAP.record().withVolume(0.7f).withPitch(1.8f).soundPlayer().atLocation(player.getLocation()).play();

        Set<LivingEntity> hitTargets = new HashSet<>();
        ParticleDisplay sweep = ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(6).offset(1.2);
        ParticleDisplay soul = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withCount(10).offset(0.9).withExtra(0.04);

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || step >= totalTicks) {
                    cancel();
                    Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                        for (LivingEntity e : hitTargets) {
                            if (e.isValid()) DamageManager.restoreDamageTicks(e);
                        }
                    }, 5L);
                    return;
                }

                Location slashCenter = player.getEyeLocation().add(player.getLocation().getDirection().normalize().multiply(1.4));
                sweep.spawn(slashCenter);
                soul.spawn(slashCenter);
                XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withPitch(1.3f + (step * 0.08f)).soundPlayer().atLocation(slashCenter).play();

                for (Entity nearby : player.getWorld().getNearbyEntities(slashCenter, range, range, range)) {
                    if (EntityUtil.filterEntity(player, nearby)) continue;
                    LivingEntity living = (LivingEntity) nearby;
                    if (hitTargets.add(living)) {
                        DamageManager.storeDamageTicks(living);
                    }
                    living.setNoDamageTicks(0);
                    DamageManager.damage(living, player, damagePerHit);
                    living.setVelocity(new Vector(0, 0.25, 0));
                    VergilPassive.addMotivation(player, 2);
                }

                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 2L);
    }
}
