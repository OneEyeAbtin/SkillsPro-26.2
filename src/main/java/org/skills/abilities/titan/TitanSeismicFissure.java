package org.skills.abilities.titan;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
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

public class TitanSeismicFissure extends InstantActiveAbility {

    public TitanSeismicFissure() {
        super("Titan", "seismic_fissure");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawDmg = context.getScaling("damage");
        final double damage = rawDmg > 0 ? rawDmg : 8.5;
        double rawRange = context.getScaling("range");
        final int steps = (int) Math.max(8, Math.min(rawRange > 0 ? rawRange : 12.0, 18));
        double rawPop = context.getScaling("knockup");
        final double popY = rawPop > 0 ? rawPop : 0.72;

        Location origin = player.getLocation().clone();
        Vector flatDir = origin.getDirection().setY(0);
        if (flatDir.lengthSquared() < 0.01) flatDir = new Vector(1, 0, 0);
        final Vector dir = flatDir.normalize();
        final World world = origin.getWorld();
        if (world == null) return;

        XSound.ITEM_MACE_SMASH_GROUND.record().withVolume(1.0f).withPitch(0.8f).soundPlayer().atLocation(origin).play();
        final ParticleDisplay dust = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(185, 130, 65), 1.6f).withCount(10).offset(0.45, 0.35, 0.45);
        final ParticleDisplay puff = ParticleDisplay.of(XParticle.GUST).withCount(2).offset(0.3, 0.2, 0.3);
        final Set<Integer> hitIds = new HashSet<>();

        new BukkitRunnable() {
            int step = 1;
            double lastY = origin.getY();

            @Override
            public void run() {
                if (!player.isOnline() || step > steps) {
                    cancel();
                    return;
                }

                Location point = origin.clone().add(dir.clone().multiply(step * 1.05));
                point.setY(lastY);

                // Hug terrain up/down by up to 2 blocks
                Block probe = point.getBlock();
                if (probe.getType().isSolid()) {
                    if (!probe.getRelative(0, 1, 0).getType().isSolid()) {
                        point.add(0, 1, 0);
                    } else if (!probe.getRelative(0, 2, 0).getType().isSolid()) {
                        point.add(0, 2, 0);
                    } else {
                        cancel();
                        return;
                    }
                } else {
                    for (int drop = 0; drop < 3; drop++) {
                        if (point.clone().add(0, -1, 0).getBlock().getType().isSolid()) break;
                        point.add(0, -1, 0);
                    }
                }
                lastY = point.getY();

                Location fx = point.clone().add(0, 0.35, 0);
                dust.spawn(fx);
                puff.spawn(fx);
                if (step % 3 == 0) {
                    XSound.ITEM_MACE_SMASH_GROUND.record().withVolume(0.55f).withPitch(0.75f + (step * 0.03f))
                            .soundPlayer().atLocation(fx).play();
                }

                for (Entity entity : world.getNearbyEntities(fx, 1.85, 2.2, 1.85)) {
                    if (EntityUtil.filterEntity(player, entity)) continue;
                    if (!hitIds.add(entity.getEntityId())) continue;
                    LivingEntity target = (LivingEntity) entity;
                    DamageManager.damage(target, player, damage);
                    target.setVelocity(dir.clone().multiply(0.45).setY(popY));
                    ParticleDisplay.of(XParticle.EXPLOSION).withCount(1).spawn(target.getLocation().add(0, 0.8, 0));
                }
                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);
    }
}
