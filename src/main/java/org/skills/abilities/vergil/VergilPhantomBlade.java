package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class VergilPhantomBlade extends InstantActiveAbility {
    private static final Cache<UUID, Boolean> LAST_SHOULDER = CacheBuilder.newBuilder()
            .expireAfterAccess(15, TimeUnit.SECONDS).build();
    private static final Map<UUID, List<ItemDisplay>> ACTIVE_SPIRALS = new ConcurrentHashMap<>();

    public VergilPhantomBlade() {
        super("Vergil", "phantom_blade");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDamage = context.getScaling("damage");
        if (baseDamage <= 0) baseDamage = 5.0;
        double finalDamage = baseDamage * VergilPassive.getMotivationDamageMultiplier(player);
        double range = context.getScaling("range");
        if (range <= 0) range = 28.0;

        // Sneak + R (Lv 2+): Summon orbiting Spiral Swords!
        if (player.isSneaking() && context.hasAbilityLevel(2)) {
            int blades = (int) Math.max(4, Math.min(context.getScaling("blades"), 6));
            int durationSec = (int) Math.max(4, Math.min(context.getScaling("duration"), 12));
            spawnSpiralSwords(player, blades, durationSec, finalDamage * 0.75);
            return;
        }

        // Normal R: Launch flying Mirage Blade from alternating shoulders
        Boolean lastRight = LAST_SHOULDER.getIfPresent(player.getUniqueId());
        boolean rightSide = (lastRight == null || !lastRight);
        LAST_SHOULDER.put(player.getUniqueId(), rightSide);

        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Vector side = dir.clone().crossProduct(new Vector(0, 1, 0));
        if (side.lengthSquared() < 0.001) side = new Vector(1, 0, 0);
        side.normalize().multiply(rightSide ? 0.85 : -0.85);

        Location spawnLoc = eye.clone().add(side).add(0, 0.25, 0);
        spawnLoc.setDirection(dir);

        ItemDisplay blade = createBladeDisplay(spawnLoc, 0.85f);
        XSound.ENTITY_ARROW_SHOOT.record().withPitch(1.8f).soundPlayer().atLocation(spawnLoc).play();
        XSound.BLOCK_AMETHYST_BLOCK_CHIME.record().withPitch(1.6f).soundPlayer().atLocation(spawnLoc).play();

        ParticleDisplay trail = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withCount(1).withExtra(0.01);
        double stepSize = 1.35;
        int maxSteps = (int) Math.ceil(range / stepSize);

        new BukkitRunnable() {
            int step = 0;
            final Location current = spawnLoc.clone();

            @Override
            public void run() {
                if (!blade.isValid() || blade.isDead() || step >= maxSteps) {
                    if (blade.isValid()) blade.remove();
                    cancel();
                    return;
                }

                current.add(dir.clone().multiply(stepSize));
                if (current.getBlock().getType().isSolid()) {
                    ParticleDisplay.of(XParticle.END_ROD).withCount(6).offset(0.15).spawn(current);
                    XSound.BLOCK_GLASS_BREAK.record().withVolume(0.4f).withPitch(1.8f).soundPlayer().atLocation(current).play();
                    blade.remove();
                    cancel();
                    return;
                }

                blade.teleport(current);
                trail.spawn(current);

                World world = current.getWorld();
                if (world != null) {
                    for (Entity entity : world.getNearbyEntities(current, 1.0, 1.0, 1.0)) {
                        if (EntityUtil.filterEntity(player, entity)) continue;
                        LivingEntity living = (LivingEntity) entity;
                        DamageManager.damage(living, player, finalDamage);
                        ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(2).offset(0.3).spawn(current);
                        XSound.ENTITY_PLAYER_ATTACK_CRIT.record().withPitch(1.5f).soundPlayer().atLocation(current).play();
                        VergilPassive.addMotivation(player, 3);
                        blade.remove();
                        cancel();
                        return;
                    }
                }

                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 1L, 1L);
    }

    private void spawnSpiralSwords(Player player, int count, int durationSec, double damagePerHit) {
        clearSpirals(player.getUniqueId());
        List<ItemDisplay> swords = new ArrayList<>();
        double orbitRadius = 2.0;

        for (int i = 0; i < count; i++) {
            double angle = (2.0 * Math.PI * i) / count;
            Location loc = player.getLocation().add(Math.cos(angle) * orbitRadius, 1.1, Math.sin(angle) * orbitRadius);
            swords.add(createBladeDisplay(loc, 0.75f));
        }
        ACTIVE_SPIRALS.put(player.getUniqueId(), swords);
        XSound.BLOCK_BEACON_ACTIVATE.record().withVolume(0.7f).withPitch(1.8f).soundPlayer().atLocation(player.getLocation()).play();

        ParticleDisplay spark = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withCount(1).withExtra(0.01);
        Cache<Integer, Boolean> hitThrottle = CacheBuilder.newBuilder().expireAfterWrite(500, TimeUnit.MILLISECONDS).build();
        int maxTicks = durationSec * 20;

        new BukkitRunnable() {
            int tick = 0;
            double baseAngle = 0.0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || tick >= maxTicks || !ACTIVE_SPIRALS.containsKey(player.getUniqueId())) {
                    clearSpirals(player.getUniqueId());
                    cancel();
                    return;
                }

                Location center = player.getLocation().add(0, 1.1, 0);
                for (int i = 0; i < swords.size(); i++) {
                    ItemDisplay sword = swords.get(i);
                    if (!sword.isValid()) continue;
                    double angle = baseAngle + ((2.0 * Math.PI * i) / swords.size());
                    double x = Math.cos(angle) * orbitRadius;
                    double z = Math.sin(angle) * orbitRadius;
                    Location pos = center.clone().add(x, 0, z);
                    pos.setDirection(new Vector(-Math.sin(angle), 0, Math.cos(angle)));
                    sword.teleport(pos);
                    if (tick % 3 == 0) spark.spawn(pos);
                }

                if (tick % 4 == 0) {
                    for (Entity entity : player.getWorld().getNearbyEntities(center, orbitRadius + 0.7, 1.4, orbitRadius + 0.7)) {
                        if (EntityUtil.filterEntity(player, entity)) continue;
                        if (hitThrottle.getIfPresent(entity.getEntityId()) != null) continue;
                        LivingEntity living = (LivingEntity) entity;
                        DamageManager.damage(living, player, damagePerHit);
                        Vector kb = living.getLocation().toVector().subtract(center.toVector());
                        if (kb.lengthSquared() > 0.001) {
                            living.setVelocity(kb.normalize().multiply(0.45).setY(0.2));
                        }
                        XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withVolume(0.5f).withPitch(1.7f)
                                .soundPlayer().atLocation(living.getLocation()).play();
                        hitThrottle.put(entity.getEntityId(), Boolean.TRUE);
                    }
                }

                baseAngle += 0.25;
                tick++;
            }
        }.runTaskTimer(SkillsPro.get(), 1L, 1L);
    }

    private static ItemDisplay createBladeDisplay(Location loc, float scale) {
        ItemDisplay display = (ItemDisplay) loc.getWorld().spawnEntity(loc, EntityType.ITEM_DISPLAY);
        ItemStack sword = XMaterial.DIAMOND_SWORD.parseItem();
        if (sword != null) display.setItemStack(sword);
        display.setGlowing(true);
        display.setGlowColorOverride(Color.AQUA);
        display.setBrightness(new Display.Brightness(15, 15));
        display.setTeleportDuration(1);
        Transformation t = new Transformation(
                new Vector3f(0f, 0f, 0f),
                new AxisAngle4f((float) (Math.PI / 4.0), 1f, 0f, 0f),
                new Vector3f(scale, scale, scale),
                new AxisAngle4f(0f, 0f, 1f, 0f)
        );
        display.setTransformation(t);
        return display;
    }

    private static void clearSpirals(UUID id) {
        List<ItemDisplay> list = ACTIVE_SPIRALS.remove(id);
        if (list != null) {
            for (ItemDisplay d : list) {
                if (d != null && d.isValid()) d.remove();
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clearSpirals(event.getPlayer().getUniqueId());
    }
}
