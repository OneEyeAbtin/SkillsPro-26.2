package org.skills.abilities.titan;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class TitanWindBurst extends InstantActiveAbility {
    private static final Cache<UUID, Boolean> FALL_PROTECT = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.SECONDS).build();

    public TitanWindBurst() {
        super("Titan", "wind_burst");
        setPvPBased(false);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();

        // Shift + Right-Click triggers Elytra Mace Dive (if unlocked)!
        if (player.isSneaking() && TitanElytraDive.tryShiftRightClick(player, context.getInfo(), getEnergy(context.getInfo()))) {
            return;
        }

        // Normal Right-Click: ALWAYS simulates wind-charging the ground beneath your feet
        // to launch you straight upward — no need to look down!
        double rawDmg = context.getScaling("damage");
        double damage = rawDmg > 0 ? rawDmg : 4.5;
        double rawLaunch = context.getScaling("launch-power");
        double launchPower = rawLaunch > 0 ? rawLaunch : 1.38;
        double rawRadius = context.getScaling("radius");
        double blastRadius = rawRadius > 0 ? rawRadius : 3.5;

        Location feet = player.getLocation().clone();
        Vector forward = feet.getDirection().setY(0);
        if (forward.lengthSquared() > 0.01) forward.normalize().multiply(0.28);

        player.setVelocity(forward.setY(launchPower));
        player.setFallDistance(0f);
        FALL_PROTECT.put(player.getUniqueId(), Boolean.TRUE);

        // Ground wind-charge detonation visuals & audio right beneath the player
        ParticleDisplay.of(XParticle.GUST_EMITTER_LARGE).withCount(1).spawn(feet.clone().add(0, 0.2, 0));
        ParticleDisplay.of(XParticle.CLOUD).withCount(18).offset(0.75, 0.15, 0.75).withExtra(0.08).spawn(feet);
        ParticleDisplay ring = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(220, 245, 255), 1.3f).withLocation(feet.clone().add(0, 0.15, 0));
        Particles.circle(blastRadius * 0.75, 24, ring);

        XSound.ENTITY_WIND_CHARGE_THROW.record().withVolume(0.8f).withPitch(1.05f).soundPlayer().atLocation(feet).play();
        XSound.ENTITY_BREEZE_WIND_BURST.record().withVolume(1.05f).withPitch(1.0f).soundPlayer().atLocation(feet).play();

        for (Entity entity : player.getWorld().getNearbyEntities(feet, blastRadius, 2.6, blastRadius)) {
            if (EntityUtil.filterEntity(player, entity)) continue;
            LivingEntity target = (LivingEntity) entity;
            DamageManager.damage(target, player, damage);
            Vector kb = target.getLocation().toVector().subtract(feet.toVector());
            if (kb.lengthSquared() < 0.01) kb = new Vector(1, 0, 0);
            target.setVelocity(kb.normalize().multiply(0.95).setY(0.55));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFallAfterLaunch(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        if (FALL_PROTECT.getIfPresent(player.getUniqueId()) != null) {
            event.setCancelled(true);
            FALL_PROTECT.invalidate(player.getUniqueId());
        }
    }
}
