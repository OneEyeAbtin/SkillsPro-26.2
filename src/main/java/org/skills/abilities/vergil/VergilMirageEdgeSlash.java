package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.util.concurrent.AtomicDouble;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;
import org.skills.utils.ParticleUtil;

import java.awt.*;
import java.util.concurrent.TimeUnit;

public class VergilMirageEdgeSlash extends InstantActiveAbility {
    public VergilMirageEdgeSlash() {
        super("Vergil", "mirage_edge_slash");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        Vector direction = player.getEyeLocation().getDirection().normalize();
        Vector perpendV = ParticleUtil.getPerpendicularVector(direction).normalize();

        Cache<Integer, Boolean> hitCooldown = CacheBuilder.newBuilder().expireAfterWrite(150, TimeUnit.MILLISECONDS).build();
        double rawDist = context.getScaling("distance");
        final double beamDistance = rawDist > 0 ? rawDist : 16.0;
        double rawSize = context.getScaling("size");
        final double beamSize = rawSize > 0 ? rawSize : 2.0;
        double rawDmg = context.getScaling("damage");
        final double finalDamage = (rawDmg > 0 ? rawDmg : 8.0) * VergilPassive.getMotivationDamageMultiplier(player);
        double rawKb = context.getScaling("knockback");
        final double knockback = rawKb > 0 ? rawKb : 1.0;
        double rawRange = context.getScaling("range");
        final double range = rawRange > 0 ? rawRange : 2.0;

        ParticleDisplay display = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME)
                .withLocation(player.getEyeLocation())
                .face(player)
                .withExtra(0.05)
                .rotate(ParticleDisplay.Rotation.of(-(Math.PI / 2), perpendV))
                .postCalculation(ctx -> {
                    Location finalLoc = ctx.getLocation();
                    Bukkit.getScheduler().runTask(SkillsPro.get(), () -> {
                        if (finalLoc.getWorld() == null) return;
                        for (Entity entity : finalLoc.getWorld().getNearbyEntities(finalLoc, range, range, range)) {
                            if (EntityUtil.filterEntity(player, entity)) continue;
                            if (hitCooldown.getIfPresent(entity.getEntityId()) == null) {
                                LivingEntity living = (LivingEntity) entity;
                                DamageManager.damage(living, player, finalDamage);
                                EntityUtil.knockBack(living, direction, knockback);
                                XSound.ENTITY_WARDEN_ATTACK_IMPACT.record().withVolume(0.7f).withPitch(1.2f)
                                        .soundPlayer().atLocation(living.getEyeLocation()).play();
                                VergilPassive.addMotivation(player, 4);
                                hitCooldown.put(entity.getEntityId(), Boolean.TRUE);
                            }
                        }
                    });
                });

        AtomicDouble size = new AtomicDouble(beamSize);
        Particles.slash(SkillsPro.get(), beamDistance, true, () -> Math.max(0.5, size.getAndAdd(-0.01)), () -> 0.3, display);

        // Overdrive follow-up wave at Level 3+
        if (context.hasAbilityLevel(3)) {
            Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                if (!player.isOnline()) return;
                AtomicDouble overdriveSize = new AtomicDouble(beamSize * 1.15);
                Particles.slash(SkillsPro.get(), beamDistance, true, () -> Math.max(0.6, overdriveSize.getAndAdd(-0.01)), () -> 0.3,
                        display.copy().withParticle(XParticle.DUST).withColor(new Color(80, 220, 255), 1.3f));
            }, 6L);
        }

        XSound.ENTITY_WARDEN_SONIC_BOOM.record().withVolume(0.6f).withPitch(1.5f)
                .soundPlayer().atLocation(player.getEyeLocation()).play();
    }
}
