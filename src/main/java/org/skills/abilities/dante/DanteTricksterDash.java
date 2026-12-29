package org.skills.abilities.dante;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;

import java.awt.Color;

/**
 * Trickster Dash / Sky Star (Q): High-speed crimson flash-dash forward or midair Sky Star jump with brief i-frames.
 */
public class DanteTricksterDash extends InstantActiveAbility {
    public DanteTricksterDash() {
        super("Dante", "trickster_dash");
        setPvPBased(false);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double power = context.getScaling("power");
        if (power <= 0) power = 1.65;
        double height = context.getScaling("height");
        if (height <= 0) height = 0.72;

        Vector dir = player.getLocation().getDirection().normalize();
        if (player.isSneaking() || !player.isOnGround()) {
            // Sky Star aerial dash
            player.setVelocity(dir.multiply(power * 0.95).setY(Math.max(height, dir.getY() * 0.9 + 0.45)));
        } else {
            // Ground Trickster Dash
            player.setVelocity(dir.setY(0).normalize().multiply(power).setY(0.28));
        }

        player.setFallDistance(0f);
        if (XPotion.RESISTANCE.isSupported()) {
            PotionEffect inv = XPotion.RESISTANCE.buildPotionEffect(14, 3);
            if (inv != null) player.addPotionEffect(inv);
        }
        if (XPotion.SPEED.isSupported()) {
            PotionEffect spd = XPotion.SPEED.buildPotionEffect(40, 1);
            if (spd != null) player.addPotionEffect(spd);
        }

        XSound.ENTITY_BLAZE_SHOOT.record().withVolume(0.75f).withPitch(1.7f).soundPlayer().atLocation(player.getLocation()).play();
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(235, 25, 45), 1.2f).withCount(8).offset(0.35, 0.5, 0.35);
        ParticleDisplay smoke = ParticleDisplay.of(XParticle.SMOKE).withCount(6).offset(0.3, 0.4, 0.3).withExtra(0.03);

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || ticks >= 8) {
                    cancel();
                    return;
                }
                Location loc = player.getLocation().add(0, 0.9, 0);
                crimson.spawn(loc);
                smoke.spawn(loc);
                player.setFallDistance(0f);
                ticks++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);
    }
}
