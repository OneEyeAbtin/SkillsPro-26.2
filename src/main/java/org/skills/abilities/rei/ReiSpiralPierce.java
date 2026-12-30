package org.skills.abilities.rei;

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
 * Longinus Spiral Pierce (LR): Rockets forward in a blazing crimson twin-helix trident drill!
 */
public class ReiSpiralPierce extends InstantActiveAbility {
    public ReiSpiralPierce() {
        super("Rei", "spiral_pierce");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 8.0;
        double dashPower = context.getScaling("dash-power");
        if (dashPower <= 0) dashPower = 1.85;
        double range = context.getScaling("range");
        if (range <= 0) range = 2.6;

        final double finalDmg = baseDmg * ReiPassive.getSyncDamageMultiplier(player);
        final double hitRange = range;
        Vector dir = player.getLocation().getDirection().normalize();
        player.setVelocity(dir.clone().multiply(dashPower).setY(Math.max(0.15, dir.getY() * dashPower * 0.6)));
        player.setFallDistance(0f);

        XSound.ITEM_TRIDENT_RIPTIDE_3.record().withVolume(0.85f).withPitch(1.2f).soundPlayer().atLocation(player.getLocation()).play();
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(230, 20, 40), 1.3f).withCount(4).offset(0.35);
        ParticleDisplay gold = ParticleDisplay.of(XParticle.DUST).withColor(new Color(255, 175, 40), 1.1f).withCount(2).offset(0.35);

        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || tick >= 10) {
                    cancel();
                    return;
                }
                Location center = player.getEyeLocation().add(dir.clone().multiply(1.2));
                crimson.spawn(center);
                if (tick % 2 == 0) gold.spawn(center);

                for (Entity e : player.getWorld().getNearbyEntities(center, hitRange, hitRange, hitRange)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    LivingEntity target = (LivingEntity) e;
                    if (!hit.add(target.getUniqueId())) continue;

                    DamageManager.damage(target, player, finalDmg);
                    target.setVelocity(dir.clone().multiply(1.5).setY(0.45));
                    XSound.ITEM_TRIDENT_HIT.record().withPitch(0.8f).soundPlayer().atLocation(target.getLocation()).play();
                    ReiPassive.addSync(player, 8);
                }
                tick++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);
    }
}
