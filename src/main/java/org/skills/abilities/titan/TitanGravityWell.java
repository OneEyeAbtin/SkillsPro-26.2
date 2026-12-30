package org.skills.abilities.titan;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;

public class TitanGravityWell extends InstantActiveAbility {

    public TitanGravityWell() {
        super("Titan", "gravity_well");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawRadius = context.getScaling("radius");
        final double radius = rawRadius > 0 ? rawRadius : 8.5;
        double rawDmg = context.getScaling("damage");
        final double pulseDamage = rawDmg > 0 ? rawDmg : 2.5;
        double rawPull = context.getScaling("pull-power");
        final double pullPower = rawPull > 0 ? rawPull : 0.72;

        Vector forward = player.getLocation().getDirection().setY(0);
        if (forward.lengthSquared() < 0.01) forward = new Vector(1, 0, 0);
        final Location wellCenter = player.getLocation().clone().add(forward.normalize().multiply(2.8)).add(0, 0.3, 0);
        final World world = wellCenter.getWorld();
        if (world == null) return;

        XSound.ITEM_MACE_SMASH_GROUND.record().withVolume(0.95f).withPitch(0.75f).soundPlayer().atLocation(wellCenter).play();
        XSound.ENTITY_BREEZE_CHARGE.record().withVolume(0.9f).withPitch(0.8f).soundPlayer().atLocation(wellCenter).play();
        player.sendActionBar("§4§l👁 MORDOR GRAVITY WELL §8— §cPulling Enemies Inward!");
        TitanPassive.addWrath(player, 15.0);

        final ParticleDisplay outerRing = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(255, 80, 15), 1.5f).withLocation(wellCenter);
        final ParticleDisplay vortex = ParticleDisplay.of(XParticle.PORTAL).withCount(24).offset(radius * 0.45, 0.45, radius * 0.45).withExtra(0.2);

        new BukkitRunnable() {
            int pulse = 0;

            @Override
            public void run() {
                if (!player.isOnline() || pulse >= 6) {
                    // Final inward snap
                    ParticleDisplay.of(XParticle.GUST_EMITTER_SMALL).withCount(1).spawn(wellCenter);
                    cancel();
                    return;
                }

                double ringR = Math.max(1.8, radius * (1.0 - (pulse * 0.12)));
                Particles.circle(ringR, 32, outerRing);
                vortex.spawn(wellCenter);
                if (pulse % 2 == 0) {
                    XSound.ENTITY_BREEZE_WHIRL.record().withVolume(0.65f).withPitch(0.85f + pulse * 0.08f)
                            .soundPlayer().atLocation(wellCenter).play();
                }

                for (Entity entity : world.getNearbyEntities(wellCenter, radius, 4.5, radius)) {
                    if (EntityUtil.filterEntity(player, entity)) continue;
                    LivingEntity target = (LivingEntity) entity;

                    Vector toCenter = wellCenter.toVector().subtract(target.getLocation().toVector());
                    double dist = toCenter.length();
                    if (dist > 0.7) {
                        Vector pull = toCenter.normalize().multiply(Math.min(pullPower, dist * 0.35)).setY(0.18);
                        target.setVelocity(pull);
                    }
                    if (pulse == 0 || pulse == 5) {
                        DamageManager.damage(target, player, pulseDamage);
                    }
                    if (XPotion.SLOWNESS.isSupported()) {
                        PotionEffect slow = XPotion.SLOWNESS.buildPotionEffect(35, 1);
                        if (slow != null) target.addPotionEffect(slow);
                    }
                }
                pulse++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 6L);
    }
}
