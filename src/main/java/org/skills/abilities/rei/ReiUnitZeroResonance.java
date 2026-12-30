package org.skills.abilities.rei;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;

/**
 * Eva-00 Resonance — Orbital Longinus Lances (FS):
 * Summons 3 crimson-gold orbiting mini-Longinus spears that automatically strike nearby foes!
 */
public class ReiUnitZeroResonance extends InstantActiveAbility {
    public ReiUnitZeroResonance() {
        super("Rei", "unit_zero_resonance");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 5.5;
        double durationSec = context.getScaling("duration");
        if (durationSec <= 0) durationSec = 12.0;
        double range = context.getScaling("range");
        if (range <= 0) range = 12.0;

        final int totalSteps = (int) (durationSec * 4);
        final double dmg = baseDmg * ReiPassive.getSyncDamageMultiplier(player);
        final double finalRange = range;

        XSound.BLOCK_BEACON_POWER_SELECT.record().withVolume(0.85f).withPitch(1.2f).soundPlayer().atLocation(player.getLocation()).play();
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(230, 20, 42), 1.2f);
        ParticleDisplay gold = ParticleDisplay.of(XParticle.DUST).withColor(new Color(255, 175, 35), 1.0f);

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || step >= totalSteps) {
                    cancel();
                    return;
                }
                Location base = player.getLocation().add(0, 1.4, 0);
                for (int b = 0; b < 3; b++) {
                    double ang = (step * 0.42) + (b * Math.PI * 2.0 / 3.0);
                    Location orb = base.clone().add(Math.cos(ang) * 1.35, Math.sin(ang * 2) * 0.25, Math.sin(ang) * 1.35);
                    crimson.spawn(orb);
                    gold.spawn(orb.clone().add(0, 0.22, 0));
                }

                if (step % 3 == 0) {
                    LivingEntity closest = null;
                    double bestSq = finalRange * finalRange;
                    for (Entity e : player.getNearbyEntities(finalRange, finalRange, finalRange)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        LivingEntity living = (LivingEntity) e;
                        double dSq = living.getLocation().distanceSquared(base);
                        if (dSq < bestSq) {
                            bestSq = dSq;
                            closest = living;
                        }
                    }

                    if (closest != null) {
                        Location high = closest.getLocation().add(0, 5.5, 0);
                        Location hitLoc = closest.getEyeLocation();
                        Particles.line(high, hitLoc, 0.4, crimson);
                        gold.spawn(hitLoc);
                        closest.setNoDamageTicks(0);
                        DamageManager.damage(closest, player, dmg);
                        XSound.ITEM_TRIDENT_HIT.record().withVolume(0.7f).withPitch(1.3f).soundPlayer().atLocation(hitLoc).play();
                        ReiPassive.addSync(player, 3.5);
                    }
                }
                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 5L);
    }
}
