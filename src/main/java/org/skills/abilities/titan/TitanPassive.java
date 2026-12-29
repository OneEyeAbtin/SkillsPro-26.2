package org.skills.abilities.titan;

import com.cryptomorin.xseries.XMaterial;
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
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;
import org.skills.abilities.Ability;
import org.skills.data.managers.SkilledPlayer;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class TitanPassive extends Ability {
    private static final Cache<UUID, Long> SHOCKWAVE_COOLDOWN = CacheBuilder.newBuilder()
            .expireAfterWrite(900, TimeUnit.MILLISECONDS).build();

    public TitanPassive() {
        super("Titan", "passive");
    }

    public static boolean isHoldingMace(Player player) {
        if (player == null) return false;
        return XMaterial.matchXMaterial(player.getInventory().getItemInMainHand()) == XMaterial.MACE;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onMaceFallStrike(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;

        Player player = (Player) event.getDamager();
        if (!isHoldingMace(player)) return;

        SkilledPlayer info = checkup(player);
        if (info == null) return;

        float fallDist = player.getFallDistance();
        if (fallDist < 2.5f) return;
        if (SHOCKWAVE_COOLDOWN.getIfPresent(player.getUniqueId()) != null) return;
        SHOCKWAVE_COOLDOWN.put(player.getUniqueId(), System.currentTimeMillis());

        double rawRadius = getScaling(info, "radius");
        double radius = rawRadius > 0 ? rawRadius : 3.5;
        double rawScale = getScaling(info, "shockwave-damage");
        double baseScale = rawScale > 0 ? rawScale : 3.0;
        double cappedFall = Math.min(fallDist, 14.0);
        double shockDamage = baseScale + (cappedFall * 0.65);

        Location center = event.getEntity().getLocation().clone();
        ParticleDisplay.of(XParticle.GUST_EMITTER_SMALL).withCount(1).spawn(center.clone().add(0, 0.3, 0));
        ParticleDisplay ring = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(235, 190, 80), 1.3f).withLocation(center.clone().add(0, 0.25, 0));
        Particles.circle(radius, 28, ring);
        XSound.ITEM_MACE_SMASH_GROUND.record().withVolume(0.95f).withPitch(0.95f).soundPlayer().atLocation(center).play();

        for (Entity nearby : center.getWorld().getNearbyEntities(center, radius, 2.5, radius)) {
            if (nearby.equals(event.getEntity())) continue;
            if (EntityUtil.filterEntity(player, nearby)) continue;
            LivingEntity target = (LivingEntity) nearby;
            DamageManager.damage(target, player, shockDamage);
            Vector push = target.getLocation().toVector().subtract(center.toVector());
            if (push.lengthSquared() < 0.01) push = new Vector(1, 0, 0);
            target.setVelocity(push.normalize().multiply(0.65).setY(0.35));
        }

        // Reward aggressive aerial Mace hits with bonus energy
        info.chargeEnergy(Math.min(5.0, 1.5 + cappedFall * 0.2));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onFallOrHit(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        SkilledPlayer info = checkup(player);
        if (info == null) return;

        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && isHoldingMace(player)) {
            double rawRed = getScaling(info, "fall-reduction");
            double reduction = Math.min(0.92, Math.max(0.55, (rawRed > 0 ? rawRed : 75.0) / 100.0));
            event.setDamage(event.getDamage() * (1.0 - reduction));
            return;
        }

        // Taking combat damage fuels Titan's momentum/energy
        if (event instanceof EntityDamageByEntityEvent && event.getFinalDamage() >= 1.0) {
            double rawGain = getScaling(info, "energy-on-hit");
            double gain = rawGain > 0 ? rawGain : 2.0;
            info.chargeEnergy(gain);
        }
    }
}
