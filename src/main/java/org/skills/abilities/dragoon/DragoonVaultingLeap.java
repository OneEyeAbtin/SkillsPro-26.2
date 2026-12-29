package org.skills.abilities.dragoon;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class DragoonVaultingLeap extends InstantActiveAbility {
    private static final Cache<UUID, Boolean> FALL_IMMUNE = CacheBuilder.newBuilder()
            .expireAfterWrite(4, TimeUnit.SECONDS).build();

    public DragoonVaultingLeap() {
        super("Dragoon", "vaulting_leap");
        setPvPBased(false);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawPower = context.getScaling("power");
        double power = rawPower > 0 ? rawPower : 1.35;
        double rawHeight = context.getScaling("height");
        double height = rawHeight > 0 ? rawHeight : 0.95;

        Location loc = player.getLocation();
        Vector flatDir = loc.getDirection().setY(0);
        if (flatDir.lengthSquared() < 0.001) flatDir = new Vector(1, 0, 0);
        flatDir.normalize();

        // Sneak + Q vaults backward to disengage; normal Q vaults forward-upward!
        Vector launch = player.isSneaking()
                ? flatDir.multiply(-power * 0.95).setY(height * 0.75)
                : flatDir.multiply(power).setY(height);

        player.setVelocity(launch);
        player.setFallDistance(0f);
        FALL_IMMUNE.put(player.getUniqueId(), Boolean.TRUE);
        DragoonPassive.addMomentum(player, 15.0);

        ParticleDisplay.of(XParticle.GUST).withCount(4).offset(0.4, 0.2, 0.4).spawn(loc);
        ParticleDisplay.of(XParticle.CLOUD).withCount(18).offset(0.5, 0.2, 0.5).withExtra(0.08).spawn(loc);
        XSound.ITEM_TRIDENT_RIPTIDE_2.record().withVolume(0.7f).withPitch(1.35f).soundPlayer().atLocation(loc).play();
    }

    @EventHandler(ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        if (FALL_IMMUNE.getIfPresent(player.getUniqueId()) != null) {
            event.setCancelled(true);
            FALL_IMMUNE.invalidate(player.getUniqueId());
        }
    }
}
