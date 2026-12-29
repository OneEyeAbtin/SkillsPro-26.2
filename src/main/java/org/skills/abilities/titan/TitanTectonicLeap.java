package org.skills.abilities.titan;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TitanTectonicLeap extends InstantActiveAbility {
    private static final Set<UUID> LEAPING = ConcurrentHashMap.newKeySet();

    public TitanTectonicLeap() {
        super("Titan", "tectonic_leap");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        if (!LEAPING.add(player.getUniqueId())) return;

        double rawDmg = context.getScaling("damage");
        final double baseDamage = rawDmg > 0 ? rawDmg : 11.0;
        double rawRadius = context.getScaling("radius");
        final double radius = rawRadius > 0 ? rawRadius : 6.0;
        double rawPower = context.getScaling("power");
        double power = rawPower > 0 ? rawPower : 1.45;
        double rawHeight = context.getScaling("height");
        double height = rawHeight > 0 ? rawHeight : 1.15;

        Location startLoc = player.getLocation();
        Vector flatDir = startLoc.getDirection().setY(0);
        if (flatDir.lengthSquared() < 0.01) flatDir = new Vector(1, 0, 0);
        player.setVelocity(flatDir.normalize().multiply(power).setY(height));
        player.setFallDistance(0f);

        ParticleDisplay.of(XParticle.GUST_EMITTER_SMALL).withCount(1).spawn(startLoc);
        XSound.ENTITY_BREEZE_WIND_BURST.record().withVolume(0.95f).withPitch(0.9f).soundPlayer().atLocation(startLoc).play();

        final double peakStartY = startLoc.getY();

        new BukkitRunnable() {
            int ticks = 0;
            double maxY = peakStartY;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    LEAPING.remove(player.getUniqueId());
                    cancel();
                    return;
                }

                Location cur = player.getLocation();
                if (cur.getY() > maxY) maxY = cur.getY();

                if (ticks >= 4) {
                    ParticleDisplay.of(XParticle.SMALL_GUST).withCount(2).offset(0.25).spawn(cur);
                }

                // Wait at least 7 ticks before checking ground touch so takeoff doesn't trigger immediately
                boolean landed = ticks >= 7 && (player.isOnGround() || ticks >= 55);
                if (!landed) {
                    ticks++;
                    return;
                }

                cancel();
                player.setFallDistance(0f);

                double dropHeight = Math.max(0.0, maxY - cur.getY());
                double finalDamage = baseDamage + Math.min(dropHeight, 12.0) * 0.75;
                World world = cur.getWorld();

                ParticleDisplay.of(XParticle.GUST_EMITTER_LARGE).withCount(1).spawn(cur);
                ParticleDisplay.of(XParticle.EXPLOSION).withCount(4).offset(radius * 0.45, 0.3, radius * 0.45).spawn(cur);
                ParticleDisplay ring = ParticleDisplay.of(XParticle.DUST)
                        .withColor(new Color(240, 175, 55), 1.6f).withLocation(cur.clone().add(0, 0.25, 0));
                Particles.circle(radius, 36, ring);
                XSound.ITEM_MACE_SMASH_GROUND_HEAVY.record().withVolume(1.1f).withPitch(0.9f).soundPlayer().atLocation(cur).play();

                if (world != null) {
                    for (Entity entity : world.getNearbyEntities(cur, radius, 3.5, radius)) {
                        if (EntityUtil.filterEntity(player, entity)) continue;
                        LivingEntity target = (LivingEntity) entity;
                        DamageManager.damage(target, player, finalDamage);
                        Vector kb = target.getLocation().toVector().subtract(cur.toVector());
                        if (kb.lengthSquared() < 0.01) kb = new Vector(1, 0, 0);
                        target.setVelocity(kb.normalize().multiply(0.85).setY(0.62));
                    }
                }

                Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> LEAPING.remove(player.getUniqueId()), 10L);
            }
        }.runTaskTimer(SkillsPro.get(), 1L, 1L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player)) return;
        if (LEAPING.contains(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        LEAPING.remove(event.getPlayer().getUniqueId());
    }
}
