package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.data.managers.SkilledPlayer;
import org.skills.managers.DamageManager;
import org.skills.utils.Cooldown;
import org.skills.utils.EntityUtil;

import java.util.concurrent.TimeUnit;

public class VergilTrickAction extends InstantActiveAbility {
    private static final String TRICK_BEHIND = "TRICK_BEHIND";

    public VergilTrickAction() {
        super("Vergil", "trick_action");
        setPvPBased(false);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onTrickBehind(EntityDamageByEntityEvent event) {
        if (commonDamageCheckupReverse(event)) return;
        Player player = (Player) event.getEntity();

        SkilledPlayer info = basicCheckup(player);
        if (info == null) return;
        new Cooldown(player.getUniqueId(), TRICK_BEHIND, 1500, TimeUnit.MILLISECONDS);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double range = context.getScaling("range");
        if (range <= 0) range = 20.0;
        double dashDist = context.getScaling("distance");
        if (dashDist <= 0) dashDist = 12.0;
        double upHeight = context.getScaling("up-height");
        if (upHeight <= 0) upHeight = 6.0;

        Location origin = player.getEyeLocation().clone();
        ParticleDisplay burst = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME).withCount(25).offset(0.5).withExtra(0.05);
        ParticleDisplay cloud = ParticleDisplay.of(XParticle.CLOUD).withCount(15).offset(0.4).withExtra(0.03);
        burst.spawn(origin);
        cloud.spawn(origin);

        Location teleportTo = null;
        boolean preserveLook = true;

        // 1. Trick Behind (Sneak + Q right after taking a hit)
        if (player.isSneaking() && Cooldown.isInCooldown(player.getUniqueId(), TRICK_BEHIND)) {
            LivingEntity attacker = DamageManager.getLastSourceDamager(player, true);
            if (attacker != null && attacker.isValid() && attacker.getWorld().equals(player.getWorld())) {
                Vector behind = attacker.getLocation().getDirection().setY(0).normalize().multiply(-2.0);
                Location candidate = findSafeLocation(attacker.getLocation().clone().add(behind));
                if (candidate != null) {
                    Vector lookAtAttacker = attacker.getLocation().toVector().subtract(candidate.toVector());
                    if (lookAtAttacker.lengthSquared() > 0.001) candidate.setDirection(lookAtAttacker);
                    teleportTo = candidate;
                    preserveLook = false;
                }
            }
        }

        // 2. Air Trick directly to aimed enemy
        if (teleportTo == null) {
            RayTraceResult entityTrace = player.getWorld().rayTraceEntities(
                    origin, origin.getDirection(), range, 1.5,
                    e -> e != player && e instanceof LivingEntity && !EntityUtil.filterEntity(player, e));
            if (entityTrace != null && entityTrace.getHitEntity() instanceof LivingEntity) {
                LivingEntity target = (LivingEntity) entityTrace.getHitEntity();
                Vector behind = origin.getDirection().setY(0).normalize().multiply(1.6);
                Location candidate = findSafeLocation(target.getLocation().clone().add(behind));
                if (candidate == null) candidate = target.getLocation().clone();
                Vector lookBack = target.getLocation().toVector().subtract(candidate.toVector());
                if (lookBack.lengthSquared() > 0.001) candidate.setDirection(lookBack);
                teleportTo = candidate;
                preserveLook = false;
            }
        }

        // 3. Trick Up when airborne
        if (teleportTo == null && !player.isOnGround()) {
            Location upCandidate = findSafeLocation(player.getLocation().clone().add(0, upHeight, 0));
            if (upCandidate != null) {
                teleportTo = upCandidate;
                if (XPotion.SLOW_FALLING.isSupported()) {
                    PotionEffect sf = XPotion.SLOW_FALLING.buildPotionEffect(20 * 3, 0);
                    if (sf != null) player.addPotionEffect(sf);
                }
            }
        }

        // 4. Safe forward blink (stops cleanly before solid walls)
        if (teleportTo == null) {
            Vector dir = origin.getDirection().normalize();
            RayTraceResult blockTrace = player.getWorld().rayTraceBlocks(origin, dir, dashDist, FluidCollisionMode.NEVER, true);
            Location candidate;
            if (blockTrace != null && blockTrace.getHitPosition() != null) {
                candidate = blockTrace.getHitPosition().toLocation(player.getWorld()).subtract(dir.clone().multiply(1.0));
            } else {
                candidate = origin.clone().add(dir.clone().multiply(dashDist));
            }
            teleportTo = findSafeLocation(candidate);
        }

        if (teleportTo == null) return;

        if (preserveLook) {
            teleportTo.setYaw(origin.getYaw());
            teleportTo.setPitch(origin.getPitch());
        }

        player.teleport(teleportTo);
        player.setFallDistance(0f);
        burst.spawn(teleportTo.clone().add(0, 1, 0));
        cloud.spawn(teleportTo.clone().add(0, 1, 0));
        XSound.ENTITY_ENDERMAN_TELEPORT.record().withPitch(1.6f).soundPlayer().atLocation(teleportTo).play();
    }

    private static Location findSafeLocation(Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        for (int dy = 0; dy <= 3; dy++) {
            Location test = loc.clone().add(0, dy, 0);
            Block feet = test.getBlock();
            Block head = test.clone().add(0, 1, 0).getBlock();
            if (!feet.getType().isSolid() && !head.getType().isSolid()) {
                return test;
            }
        }
        return null;
    }
}
