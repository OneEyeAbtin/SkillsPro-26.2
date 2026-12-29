package org.skills.abilities.titan;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class TitanArmorShatter extends InstantActiveAbility {
    private static final Cache<UUID, ShatterState> SHATTERED = CacheBuilder.newBuilder()
            .expireAfterWrite(10, TimeUnit.SECONDS).build();

    private static final class ShatterState {
        final double multiplier;
        final long expiresAt;

        ShatterState(double multiplier, long expiresAt) {
            this.multiplier = multiplier;
            this.expiresAt = expiresAt;
        }
    }

    public TitanArmorShatter() {
        super("Titan", "armor_shatter");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawDmg = context.getScaling("damage");
        double damage = rawDmg > 0 ? rawDmg : 9.0;
        double rawBonus = context.getScaling("bonus-percent");
        double bonusPct = Math.min(45.0, Math.max(15.0, rawBonus > 0 ? rawBonus : 25.0));
        double rawDur = context.getScaling("duration");
        long durationMs = (long) (Math.max(3.0, rawDur > 0 ? rawDur : 5.5) * 1000L);
        double rawRange = context.getScaling("range");
        double range = rawRange > 0 ? rawRange : 4.5;

        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Location impact = eye.clone().add(dir.clone().multiply(2.4));

        ParticleDisplay.of(XParticle.CRIT).withCount(18).offset(1.2, 0.7, 1.2).withExtra(0.15).spawn(impact);
        ParticleDisplay.of(XParticle.EXPLOSION).withCount(2).offset(0.5).spawn(impact);
        ParticleDisplay crackRing = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(255, 110, 40), 1.5f).withLocation(impact.clone().add(0, -0.6, 0));
        Particles.circle(range * 0.65, 28, crackRing);
        XSound.ITEM_MACE_SMASH_GROUND_HEAVY.record().withVolume(1.05f).withPitch(0.95f).soundPlayer().atLocation(impact).play();

        long expiresAt = System.currentTimeMillis() + durationMs;
        double multiplier = 1.0 + (bonusPct / 100.0);

        for (Entity entity : player.getWorld().getNearbyEntities(impact, range * 0.75, 2.8, range * 0.75)) {
            if (EntityUtil.filterEntity(player, entity)) continue;
            LivingEntity target = (LivingEntity) entity;

            // Break raised shields cleanly on players
            if (target instanceof Player) {
                Player victim = (Player) target;
                if (victim.isBlocking()) {
                    victim.setCooldown(Material.SHIELD, 65);
                    XSound.ITEM_SHIELD_BLOCK.record().withPitch(0.6f).soundPlayer().atLocation(victim.getLocation()).play();
                }
            }

            DamageManager.damage(target, player, damage);
            SHATTERED.put(target.getUniqueId(), new ShatterState(multiplier, expiresAt));

            if (XPotion.SLOWNESS.isSupported()) {
                PotionEffect slow = XPotion.SLOWNESS.buildPotionEffect(50, 1);
                if (slow != null) target.addPotionEffect(slow);
            }

            ParticleDisplay.of(XParticle.DUST)
                    .withColor(new Color(255, 70, 30), 1.3f)
                    .withCount(10).offset(0.4, 0.7, 0.4)
                    .spawn(target.getLocation().add(0, 1.0, 0));
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onDamagedWhileShattered(EntityDamageByEntityEvent event) {
        ShatterState state = SHATTERED.getIfPresent(event.getEntity().getUniqueId());
        if (state == null) return;
        if (System.currentTimeMillis() > state.expiresAt) {
            SHATTERED.invalidate(event.getEntity().getUniqueId());
            return;
        }
        event.setDamage(event.getDamage() * state.multiplier);
    }
}
