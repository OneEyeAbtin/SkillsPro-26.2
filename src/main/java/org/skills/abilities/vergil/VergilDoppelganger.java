package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.services.manager.ServiceHandler;
import org.skills.utils.EntityUtil;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VergilDoppelganger extends InstantActiveAbility {
    private static final String OWNER_META = "VERGIL_DOPPELGANGER_OWNER";
    private static final String DAMAGE_META = "VERGIL_DOPPELGANGER_DAMAGE";
    private static final Map<UUID, LivingEntity> ACTIVE_CLONES = new ConcurrentHashMap<>();

    public VergilDoppelganger() {
        super("Vergil", "doppelganger");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        despawnClone(player.getUniqueId());

        int durationSec = (int) Math.max(8, Math.min(context.getScaling("duration"), 30));
        double baseDamage = context.getScaling("damage");
        if (baseDamage <= 0) baseDamage = 6.0;
        double finalDamage = baseDamage * VergilPassive.getMotivationDamageMultiplier(player);
        double health = context.getScaling("health");
        if (health <= 0) health = 40.0;

        Location spawnLoc = player.getLocation().clone().add(player.getLocation().getDirection().setY(0).normalize().multiply(1.5));
        WitherSkeleton clone = (WitherSkeleton) player.getWorld().spawnEntity(spawnLoc, EntityType.WITHER_SKELETON);
        clone.setCustomName("§3§l" + player.getName() + "'s Doppelganger");
        clone.setCustomNameVisible(true);
        clone.setGlowing(true);
        clone.setCanPickupItems(false);
        clone.setRemoveWhenFarAway(false);
        clone.setMaxHealth(health);
        clone.setHealth(health);
        clone.setMetadata(OWNER_META, new FixedMetadataValue(SkillsPro.get(), player.getUniqueId().toString()));
        clone.setMetadata(DAMAGE_META, new FixedMetadataValue(SkillsPro.get(), finalDamage));

        if (XPotion.SPEED.isSupported()) {
            PotionEffect spd = XPotion.SPEED.buildPotionEffect(durationSec * 20, 2);
            if (spd != null) clone.addPotionEffect(spd);
        }
        if (XPotion.FIRE_RESISTANCE.isSupported()) {
            PotionEffect fr = XPotion.FIRE_RESISTANCE.buildPotionEffect(durationSec * 20, 0);
            if (fr != null) clone.addPotionEffect(fr);
        }

        EntityEquipment eq = clone.getEquipment();
        if (eq != null) {
            ItemStack yamato = XMaterial.DIAMOND_SWORD.parseItem();
            eq.setItemInMainHand(yamato);
            eq.setHelmet(dyedLeather(Material.LEATHER_HELMET, Color.fromRGB(20, 45, 95)));
            eq.setChestplate(dyedLeather(Material.LEATHER_CHESTPLATE, Color.fromRGB(15, 35, 85)));
            eq.setLeggings(dyedLeather(Material.LEATHER_LEGGINGS, Color.fromRGB(10, 20, 50)));
            eq.setBoots(dyedLeather(Material.LEATHER_BOOTS, Color.fromRGB(10, 20, 40)));
            eq.setItemInMainHandDropChance(0f);
            eq.setHelmetDropChance(0f);
            eq.setChestplateDropChance(0f);
            eq.setLeggingsDropChance(0f);
            eq.setBootsDropChance(0f);
        }

        ACTIVE_CLONES.put(player.getUniqueId(), clone);

        ParticleDisplay burst = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withCount(35).offset(0.7, 1.0, 0.7).withExtra(0.05);
        burst.spawn(spawnLoc.clone().add(0, 1, 0));
        XSound.ENTITY_ILLUSIONER_MIRROR_MOVE.record().withPitch(1.2f).soundPlayer().atLocation(spawnLoc).play();

        ParticleDisplay trail = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withCount(2).offset(0.3, 0.6, 0.3).withExtra(0.01);
        int maxTicks = durationSec * 20;

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!player.isOnline() || !clone.isValid() || clone.isDead() || ticks >= maxTicks) {
                    despawnClone(player.getUniqueId());
                    cancel();
                    return;
                }

                trail.spawn(clone.getLocation().add(0, 1, 0));

                // Keep clone near Vergil and aggressively targeting his foes
                if (!clone.getWorld().equals(player.getWorld()) || clone.getLocation().distanceSquared(player.getLocation()) > 400) {
                    clone.teleport(player.getLocation().add(1, 0, 1));
                }

                LivingEntity currentTarget = clone.getTarget();
                if (currentTarget == null || currentTarget.isDead() || !currentTarget.isValid()
                        || currentTarget.getUniqueId().equals(player.getUniqueId())
                        || ServiceHandler.areFriendly(player, currentTarget)) {
                    LivingEntity best = findNearestEnemy(player, clone.getLocation(), 16.0);
                    clone.setTarget(best);
                }

                ticks += 10;
            }
        }.runTaskTimer(SkillsPro.get(), 10L, 10L);
    }

    private static LivingEntity findNearestEnemy(Player owner, Location center, double radius) {
        // Prioritize whoever Vergil last hit
        EntityDamageByEntityEvent lastHit = DamageManager.getLastHitEntity(owner);
        if (lastHit != null && lastHit.getEntity() instanceof LivingEntity) {
            LivingEntity e = (LivingEntity) lastHit.getEntity();
            if (e.isValid() && !e.isDead() && !e.hasMetadata(OWNER_META) && !EntityUtil.filterEntity(owner, e)
                    && e.getWorld().equals(center.getWorld()) && e.getLocation().distanceSquared(center) <= radius * radius) {
                return e;
            }
        }

        LivingEntity closest = null;
        double bestDistSq = radius * radius;
        for (Entity entity : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (!(entity instanceof LivingEntity)) continue;
            if (entity.hasMetadata(OWNER_META)) continue;
            if (EntityUtil.filterEntity(owner, entity)) continue;
            double d = entity.getLocation().distanceSquared(center);
            if (d < bestDistSq) {
                bestDistSq = d;
                closest = (LivingEntity) entity;
            }
        }
        return closest;
    }

    private static ItemStack dyedLeather(Material mat, Color color) {
        ItemStack item = new ItemStack(mat);
        LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
        if (meta != null) {
            meta.setColor(color);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static void despawnClone(UUID ownerId) {
        LivingEntity clone = ACTIVE_CLONES.remove(ownerId);
        if (clone != null && clone.isValid()) {
            ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withCount(25).offset(0.5, 0.8, 0.5).spawn(clone.getLocation().add(0, 1, 0));
            XSound.ENTITY_ENDERMAN_TELEPORT.record().withVolume(0.6f).withPitch(0.7f).soundPlayer().atLocation(clone.getLocation()).play();
            clone.remove();
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCloneTarget(EntityTargetLivingEntityEvent event) {
        if (!event.getEntity().hasMetadata(OWNER_META) || event.getTarget() == null) return;
        UUID ownerId = UUID.fromString(event.getEntity().getMetadata(OWNER_META).get(0).asString());
        Player owner = Bukkit.getPlayer(ownerId);
        if (event.getTarget().getUniqueId().equals(ownerId)
                || event.getTarget().hasMetadata(OWNER_META)
                || (owner != null && ServiceHandler.areFriendly(owner, event.getTarget()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCloneDamage(EntityDamageByEntityEvent event) {
        if (!event.getDamager().hasMetadata(OWNER_META)) return;
        UUID ownerId = UUID.fromString(event.getDamager().getMetadata(OWNER_META).get(0).asString());
        Player owner = Bukkit.getPlayer(ownerId);
        if (event.getEntity().getUniqueId().equals(ownerId)
                || (owner != null && ServiceHandler.areFriendly(owner, event.getEntity()))) {
            event.setCancelled(true);
            return;
        }
        if (event.getDamager().hasMetadata(DAMAGE_META)) {
            double dmg = event.getDamager().getMetadata(DAMAGE_META).get(0).asDouble();
            event.setDamage(dmg);
        }
        ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(2).offset(0.3).spawn(event.getEntity().getLocation().add(0, 1, 0));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        despawnClone(event.getPlayer().getUniqueId());
    }
}
