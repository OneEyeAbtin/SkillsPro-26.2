package org.skills.abilities.dragoon;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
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
import java.util.ArrayList;
import java.util.List;

public class DragoonWhirlwindSweep extends InstantActiveAbility {

    public DragoonWhirlwindSweep() {
        super("Dragoon", "whirlwind_sweep");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawDmg = context.getScaling("damage");
        final double damage = (rawDmg > 0 ? rawDmg : 6.0) * DragoonPassive.getMomentumDamageMultiplier(player);
        double rawBleed = context.getScaling("bleed-damage");
        final double bleedDmg = rawBleed > 0 ? rawBleed : 1.5;
        double rawRadius = context.getScaling("radius");
        final double radius = rawRadius > 0 ? rawRadius : 4.5;

        Location center = player.getLocation().add(0, 1.0, 0);
        ParticleDisplay ring = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(255, 200, 70), 1.3f).withLocation(center);
        Particles.circle(radius, 36, ring);
        ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(10).offset(radius * 0.6, 0.4, radius * 0.6).spawn(center);
        XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withPitch(0.95f).soundPlayer().atLocation(center).play();
        XSound.ITEM_TRIDENT_RIPTIDE_1.record().withVolume(0.7f).withPitch(1.4f).soundPlayer().atLocation(center).play();

        final List<LivingEntity> bleeding = new ArrayList<>();
        for (Entity entity : player.getWorld().getNearbyEntities(center, radius, 2.5, radius)) {
            if (EntityUtil.filterEntity(player, entity)) continue;
            LivingEntity living = (LivingEntity) entity;
            DamageManager.damage(living, player, damage);
            Vector kb = living.getLocation().toVector().subtract(center.toVector());
            if (kb.lengthSquared() < 0.01) kb = new Vector(1, 0, 0);
            living.setVelocity(kb.normalize().multiply(0.95).setY(0.35));
            bleeding.add(living);
        }

        if (!bleeding.isEmpty()) {
            DragoonPassive.addMomentum(player, 14.0);
            ParticleDisplay blood = ParticleDisplay.of(XParticle.DUST).withColor(new Color(190, 20, 20), 1.0f).withCount(6).offset(0.35);
            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    if (!player.isOnline() || ticks >= 4) {
                        cancel();
                        return;
                    }
                    for (LivingEntity target : bleeding) {
                        if (!target.isValid() || target.isDead()) continue;
                        DamageManager.damage(target, player, bleedDmg);
                        blood.spawn(target.getLocation().add(0, 1.0, 0));
                    }
                    ticks++;
                }
            }.runTaskTimer(SkillsPro.get(), 20L, 20L);
        }
    }
}
