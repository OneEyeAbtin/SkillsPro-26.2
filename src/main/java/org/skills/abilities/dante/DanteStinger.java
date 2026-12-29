package org.skills.abilities.dante;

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
 * Stinger (LR): Dante's iconic Rebellion lunging drill thrust piercing enemies with crimson spiral shockwaves.
 */
public class DanteStinger extends InstantActiveAbility {
    public DanteStinger() {
        super("Dante", "stinger");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 8.0;
        double dashPower = context.getScaling("dash-power");
        if (dashPower <= 0) dashPower = 1.9;
        double range = context.getScaling("range");
        if (range <= 0) range = 2.6;

        final double finalDmg = baseDmg * DantePassive.getStyleDamageMultiplier(player);
        final double hitRange = range;
        Vector dir = player.getLocation().getDirection().setY(0.06).normalize();
        player.setVelocity(dir.clone().multiply(dashPower));
        player.setFallDistance(0f);

        XSound.ENTITY_WITHER_SHOOT.record().withVolume(0.75f).withPitch(1.6f).soundPlayer().atLocation(player.getLocation()).play();
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(230, 20, 40), 1.3f).withCount(10).offset(0.5);
        ParticleDisplay flame = ParticleDisplay.of(XParticle.FLAME).withCount(8).offset(0.4).withExtra(0.05);
        ParticleDisplay crit = ParticleDisplay.of(XParticle.CRIT).withCount(12).offset(0.5).withExtra(0.15);

        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || tick >= 10) {
                    cancel();
                    return;
                }
                Location center = player.getEyeLocation().add(dir.clone().multiply(1.3));
                crimson.spawn(center);
                flame.spawn(center);

                for (Entity e : player.getWorld().getNearbyEntities(center, hitRange, hitRange, hitRange)) {
                    if (EntityUtil.filterEntity(player, e)) continue;
                    LivingEntity target = (LivingEntity) e;
                    if (!hit.add(target.getUniqueId())) continue;

                    DamageManager.damage(target, player, finalDmg);
                    target.setVelocity(dir.clone().multiply(1.45).setY(0.42));
                    crit.spawn(target.getLocation().add(0, 1, 0));
                    XSound.ENTITY_PLAYER_ATTACK_CRIT.record().withPitch(1.2f).soundPlayer().atLocation(target.getLocation()).play();
                    DantePassive.addStyle(player, 8);
                }
                tick++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);
    }
}
