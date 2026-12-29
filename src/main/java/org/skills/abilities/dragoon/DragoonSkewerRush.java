package org.skills.abilities.dragoon;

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

import java.util.HashSet;
import java.util.Set;

public class DragoonSkewerRush extends InstantActiveAbility {

    public DragoonSkewerRush() {
        super("Dragoon", "skewer_rush");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawDmg = context.getScaling("damage");
        final double damage = (rawDmg > 0 ? rawDmg : 8.0) * DragoonPassive.getMomentumDamageMultiplier(player);
        double rawPower = context.getScaling("dash-power");
        final double dashPower = rawPower > 0 ? rawPower : 1.75;
        double rawRange = context.getScaling("range");
        final double range = rawRange > 0 ? rawRange : 2.6;

        final Vector dir = player.getLocation().getDirection().setY(0.06).normalize();
        player.setVelocity(dir.clone().multiply(dashPower));
        XSound.ITEM_TRIDENT_RIPTIDE_3.record().withVolume(0.8f).withPitch(1.25f).soundPlayer().atLocation(player.getLocation()).play();

        final Set<LivingEntity> skewered = new HashSet<>();
        ParticleDisplay thrust = ParticleDisplay.of(XParticle.CRIT).withCount(8).offset(0.6).withExtra(0.1);
        ParticleDisplay ring = ParticleDisplay.of(XParticle.CLOUD).withCount(6).offset(0.5).withExtra(0.04);

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || tick >= 10) {
                    cancel();
                    // Piercing finale burst on all skewered foes
                    Location finish = player.getEyeLocation().add(dir.clone().multiply(1.6));
                    ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(5).offset(0.8).spawn(finish);
                    XSound.ITEM_TRIDENT_HIT.record().withPitch(1.1f).soundPlayer().atLocation(finish).play();
                    for (LivingEntity target : skewered) {
                        if (!target.isValid() || target.isDead()) continue;
                        DamageManager.damage(target, player, damage);
                        target.setVelocity(dir.clone().multiply(0.9).setY(0.35));
                    }
                    if (!skewered.isEmpty()) DragoonPassive.addMomentum(player, 16.0);
                    return;
                }

                Location front = player.getEyeLocation().add(dir.clone().multiply(1.3));
                thrust.spawn(front);
                if (tick % 2 == 0) ring.spawn(player.getLocation().add(0, 0.8, 0));

                for (Entity entity : player.getWorld().getNearbyEntities(front, range, range, range)) {
                    if (EntityUtil.filterEntity(player, entity)) continue;
                    LivingEntity living = (LivingEntity) entity;
                    skewered.add(living);
                    // Drag skewered enemies along in front of the spear
                    Vector pull = front.toVector().subtract(living.getLocation().toVector());
                    if (pull.lengthSquared() > 0.01) {
                        living.setVelocity(dir.clone().multiply(dashPower * 0.65).add(pull.normalize().multiply(0.25)));
                    }
                }
                tick++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);
    }
}
