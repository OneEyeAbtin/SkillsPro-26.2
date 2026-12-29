package org.skills.abilities.dragoon;

import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DragoonDragonfall extends InstantActiveAbility {
    private static final Set<UUID> IN_DRAGONFALL = ConcurrentHashMap.newKeySet();

    public DragoonDragonfall() {
        super("Dragoon", "dragonfall");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        if (!IN_DRAGONFALL.add(player.getUniqueId())) return;

        double rawDmg = context.getScaling("damage");
        final double slamDamage = (rawDmg > 0 ? rawDmg : 18.0) * DragoonPassive.getMomentumDamageMultiplier(player);
        double rawRadius = context.getScaling("radius");
        final double radius = rawRadius > 0 ? rawRadius : 9.5;

        World world = player.getWorld();
        Location launchLoc = player.getLocation().clone();

        // Phase 1: Leap skyward
        player.setVelocity(new Vector(0, 1.85, 0));
        ParticleDisplay.of(XParticle.GUST_EMITTER_LARGE).withCount(1).spawn(launchLoc);
        XSound.ITEM_TRIDENT_RIPTIDE_3.record().withVolume(1.0f).withPitch(0.85f).soundPlayer().atLocation(launchLoc).play();

        // Phase 2: Lock target location below & plunge like a meteor after 0.9s (18 ticks)
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (!player.isOnline() || player.isDead()) {
                IN_DRAGONFALL.remove(player.getUniqueId());
                return;
            }

            RayTraceResult trace = world.rayTraceBlocks(
                    player.getEyeLocation(), player.getEyeLocation().getDirection(),
                    28.0, FluidCollisionMode.NEVER, true);
            final Location targetLoc = (trace != null && trace.getHitPosition() != null)
                    ? trace.getHitPosition().toLocation(world).add(0, 0.4, 0)
                    : player.getLocation().clone().add(0, -Math.min(12, player.getLocation().getY()), 0);

            ParticleDisplay lockRing = ParticleDisplay.of(XParticle.DUST)
                    .withColor(new java.awt.Color(60, 220, 255), 1.6f).withLocation(targetLoc.clone().add(0, 0.2, 0));
            Particles.circle(radius * 0.8, 40, lockRing);

            Vector plunge = targetLoc.toVector().subtract(player.getLocation().toVector()).normalize().multiply(2.4);
            player.setVelocity(plunge);
            XSound.ENTITY_BREEZE_WIND_BURST.record().withPitch(0.75f).soundPlayer().atLocation(player.getLocation()).play();

            // Wait for impact (or max 22 ticks)
            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    if (!player.isOnline() || player.isDead()) {
                        IN_DRAGONFALL.remove(player.getUniqueId());
                        cancel();
                        return;
                    }

                    ParticleDisplay.of(XParticle.END_ROD).withCount(4).offset(0.3).spawn(player.getLocation());
                    boolean landed = player.isOnGround() || player.getLocation().distanceSquared(targetLoc) < 4.5 || ticks >= 22;
                    if (!landed) {
                        ticks++;
                        return;
                    }

                    cancel();
                    Location impact = player.getLocation().clone();
                    player.setFallDistance(0f);

                    // Impact shockwave!
                    ParticleDisplay.of(XParticle.EXPLOSION_EMITTER).withCount(1).spawn(impact);
                    ParticleDisplay.of(XParticle.GUST_EMITTER_LARGE).withCount(2).offset(2.0, 0.4, 2.0).spawn(impact);
                    Particles.circle(radius, 48, ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withLocation(impact.clone().add(0, 0.4, 0)));
                    XSound.ITEM_MACE_SMASH_GROUND_HEAVY.record().withVolume(1.2f).withPitch(0.85f).soundPlayer().atLocation(impact).play();
                    XSound.ENTITY_LIGHTNING_BOLT_THUNDER.record().withVolume(0.7f).withPitch(1.3f).soundPlayer().atLocation(impact).play();

                    for (Entity entity : world.getNearbyEntities(impact, radius, radius * 0.6, radius)) {
                        if (EntityUtil.filterEntity(player, entity)) continue;
                        LivingEntity living = (LivingEntity) entity;
                        DamageManager.damage(living, player, slamDamage);
                        Vector kb = living.getLocation().toVector().subtract(impact.toVector());
                        if (kb.lengthSquared() < 0.01) kb = new Vector(0, 1, 0);
                        living.setVelocity(kb.normalize().multiply(0.85).setY(0.85));
                    }

                    // Phase 3: Impale ground with 8 glowing spectral spears that erupt 1s later!
                    final List<ItemDisplay> spears = new ArrayList<>();
                    double ringRadius = radius * 0.55;
                    ItemStack spearItem = XMaterial.NETHERITE_SPEAR.parseItem();
                    for (int i = 0; i < 8; i++) {
                        double angle = (2.0 * Math.PI * i) / 8.0;
                        Location sLoc = impact.clone().add(Math.cos(angle) * ringRadius, 0.6, Math.sin(angle) * ringRadius);
                        ItemDisplay disp = (ItemDisplay) world.spawnEntity(sLoc, EntityType.ITEM_DISPLAY);
                        if (spearItem != null) disp.setItemStack(spearItem);
                        disp.setGlowing(true);
                        disp.setGlowColorOverride(Color.AQUA);
                        disp.setBrightness(new Display.Brightness(15, 15));
                        disp.setTransformation(new Transformation(
                                new Vector3f(0f, 0f, 0f),
                                new AxisAngle4f((float) (Math.PI * 0.75), 0f, 0f, 1f),
                                new Vector3f(1.3f, 1.3f, 1.3f),
                                new AxisAngle4f((float) angle, 0f, 1f, 0f)
                        ));
                        spears.add(disp);
                    }

                    Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                        for (ItemDisplay disp : spears) {
                            if (disp.isValid()) {
                                Location loc = disp.getLocation();
                                ParticleDisplay.of(XParticle.SONIC_BOOM).withCount(1).spawn(loc);
                                disp.remove();
                            }
                        }
                        XSound.ENTITY_GENERIC_EXPLODE.record().withVolume(0.8f).withPitch(1.3f).soundPlayer().atLocation(impact).play();
                        for (Entity entity : world.getNearbyEntities(impact, radius, radius * 0.6, radius)) {
                            if (EntityUtil.filterEntity(player, entity)) continue;
                            DamageManager.damage((LivingEntity) entity, player, slamDamage * 0.45);
                        }
                        DragoonPassive.addMomentum(player, 35.0);
                        IN_DRAGONFALL.remove(player.getUniqueId());
                    }, 22L);
                }
            }.runTaskTimer(SkillsPro.get(), 1L, 1L);
        }, 18L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && event.getEntity() instanceof Player) {
            if (IN_DRAGONFALL.contains(event.getEntity().getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        IN_DRAGONFALL.remove(event.getPlayer().getUniqueId());
    }
}
