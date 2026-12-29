package org.skills.abilities.titan;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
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

public class TitanCataclysm extends InstantActiveAbility {
    private static final Set<UUID> IN_CATACLYSM = ConcurrentHashMap.newKeySet();

    public TitanCataclysm() {
        super("Titan", "cataclysm");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        if (!IN_CATACLYSM.add(player.getUniqueId())) return;

        double rawDmg = context.getScaling("damage");
        final double slamDamage = rawDmg > 0 ? rawDmg : 20.0;
        double rawRadius = context.getScaling("radius");
        final double radius = rawRadius > 0 ? rawRadius : 11.0;

        final World world = player.getWorld();
        final Location epicenter = player.getLocation().clone();

        // Phase 1: Cyclone ascension — launch Titan skyward & pull nearby foes toward epicenter
        player.setVelocity(new Vector(0, 1.95, 0));
        player.setFallDistance(0f);
        ParticleDisplay.of(XParticle.GUST_EMITTER_LARGE).withCount(2).offset(0.8, 0.3, 0.8).spawn(epicenter);
        XSound.ENTITY_BREEZE_WHIRL.record().withVolume(1.1f).withPitch(0.75f).soundPlayer().atLocation(epicenter).play();
        XSound.ENTITY_BREEZE_WIND_BURST.record().withVolume(1.0f).withPitch(0.8f).soundPlayer().atLocation(epicenter).play();

        // Pull enemies inward during ascent
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || ticks >= 16) {
                    cancel();
                    return;
                }
                if (ticks % 4 == 0) {
                    ParticleDisplay warning = ParticleDisplay.of(XParticle.DUST)
                            .withColor(new Color(255, 160, 40), 1.6f).withLocation(epicenter.clone().add(0, 0.25, 0));
                    Particles.circle(radius * 0.7, 36, warning);

                    for (Entity entity : world.getNearbyEntities(epicenter, radius, 6.0, radius)) {
                        if (EntityUtil.filterEntity(player, entity)) continue;
                        LivingEntity target = (LivingEntity) entity;
                        Vector pull = epicenter.toVector().subtract(target.getLocation().toVector());
                        if (pull.lengthSquared() > 1.0) {
                            target.setVelocity(pull.normalize().multiply(0.55).setY(0.2));
                        }
                    }
                }
                ParticleDisplay.of(XParticle.GUST).withCount(3).offset(0.6).spawn(player.getLocation());
                ticks++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);

        // Phase 2: Meteor descent after 0.85s (17 ticks)
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (!player.isOnline() || player.isDead()) {
                IN_CATACLYSM.remove(player.getUniqueId());
                return;
            }

            Vector aim = player.getEyeLocation().getDirection().setY(0);
            if (aim.lengthSquared() > 0.01) aim.normalize().multiply(0.5);
            player.setVelocity(aim.setY(-2.45));
            XSound.ITEM_MACE_SMASH_AIR.record().withVolume(1.1f).withPitch(0.75f).soundPlayer().atLocation(player.getLocation()).play();

            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    if (!player.isOnline() || player.isDead()) {
                        IN_CATACLYSM.remove(player.getUniqueId());
                        cancel();
                        return;
                    }

                    ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withCount(6).offset(0.35).spawn(player.getLocation());
                    boolean landed = player.isOnGround() || ticks >= 26;
                    if (!landed) {
                        ticks++;
                        return;
                    }

                    cancel();
                    player.setFallDistance(0f);
                    final Location impact = player.getLocation().clone();

                    // Phase 3: Cataclysmic triple shockwave eruption!
                    ParticleDisplay.of(XParticle.EXPLOSION_EMITTER).withCount(2).offset(1.5, 0.4, 1.5).spawn(impact);
                    ParticleDisplay.of(XParticle.GUST_EMITTER_LARGE).withCount(3).offset(2.2, 0.4, 2.2).spawn(impact);
                    XSound.ITEM_MACE_SMASH_GROUND_HEAVY.record().withVolume(1.4f).withPitch(0.7f).soundPlayer().atLocation(impact).play();
                    XSound.ENTITY_GENERIC_EXPLODE.record().withVolume(1.0f).withPitch(0.8f).soundPlayer().atLocation(impact).play();
                    XSound.ENTITY_LIGHTNING_BOLT_THUNDER.record().withVolume(0.75f).withPitch(1.0f).soundPlayer().atLocation(impact).play();

                    for (Entity entity : world.getNearbyEntities(impact, radius, radius * 0.65, radius)) {
                        if (EntityUtil.filterEntity(player, entity)) continue;
                        LivingEntity target = (LivingEntity) entity;

                        if (target instanceof Player) {
                            Player victim = (Player) target;
                            if (victim.isBlocking()) victim.setCooldown(Material.SHIELD, 100);
                        }

                        double dist = target.getLocation().distance(impact);
                        double falloff = Math.max(0.55, 1.0 - (dist / (radius * 1.8)));
                        DamageManager.damage(target, player, slamDamage * falloff);

                        Vector launch = target.getLocation().toVector().subtract(impact.toVector());
                        if (launch.lengthSquared() < 0.01) launch = new Vector(1, 0, 0);
                        target.setVelocity(launch.normalize().multiply(1.15).setY(1.05));

                        if (XPotion.SLOWNESS.isSupported()) {
                            PotionEffect slow = XPotion.SLOWNESS.buildPotionEffect(60, 2);
                            if (slow != null) target.addPotionEffect(slow);
                        }
                    }

                    // 3 expanding seismic shockwave rings
                    new BukkitRunnable() {
                        int wave = 1;

                        @Override
                        public void run() {
                            if (wave > 3) {
                                cancel();
                                return;
                            }
                            double r = (radius / 3.0) * wave;
                            ParticleDisplay goldRing = ParticleDisplay.of(XParticle.DUST)
                                    .withColor(new Color(255, 185, 50), 1.8f).withLocation(impact.clone().add(0, 0.35, 0));
                            Particles.circle(r, 44, goldRing);
                            Particles.circle(r * 0.9, 28, ParticleDisplay.of(XParticle.GUST).withLocation(impact.clone().add(0, 0.5, 0)));
                            wave++;
                        }
                    }.runTaskTimer(SkillsPro.get(), 0L, 4L);

                    Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> IN_CATACLYSM.remove(player.getUniqueId()), 15L);
                }
            }.runTaskTimer(SkillsPro.get(), 1L, 1L);
        }, 17L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player)) return;
        if (IN_CATACLYSM.contains(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        IN_CATACLYSM.remove(event.getPlayer().getUniqueId());
    }
}
