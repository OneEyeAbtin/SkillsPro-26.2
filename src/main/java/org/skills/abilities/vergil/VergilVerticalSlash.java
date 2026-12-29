package org.skills.abilities.vergil;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.skills.abilities.ActiveAbility;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class VergilVerticalSlash extends ActiveAbility {
    private static final Cache<UUID, Double> HELM_BREAKER_WINDOW = CacheBuilder.newBuilder()
            .expireAfterWrite(3, TimeUnit.SECONDS).build();

    public VergilVerticalSlash() {
        super("Vergil", "vertical_slash");
        setPvPBased(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onHit(EntityDamageByEntityEvent event) {
        if (commonDamageCheckup(event)) return;

        Player player = (Player) event.getDamager();
        LivingEntity mainVictim = (LivingEntity) event.getEntity();

        ParticleDisplay arcDisplay = ParticleDisplay.of(XParticle.SOUL_FIRE_FLAME)
                .rotate(ParticleDisplay.Rotation.of(-(Math.PI / 2), ParticleDisplay.Axis.Z))
                .face(player)
                .withLocation(player.getEyeLocation());

        // Follow-up Helm Breaker slam if in window after Upper Slash
        Double pendingBonusDamage = HELM_BREAKER_WINDOW.getIfPresent(player.getUniqueId());
        if (pendingBonusDamage != null && !player.isOnGround()) {
            HELM_BREAKER_WINDOW.invalidate(player.getUniqueId());
            Particles.ellipse(0, Math.PI, Math.PI / 24, 2.5, 3.5, arcDisplay);
            ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(8).offset(1.0).spawn(mainVictim.getLocation().add(0, 1, 0));
            XSound.ENTITY_IRON_GOLEM_ATTACK.record().withPitch(1.3f).soundPlayer().atLocation(mainVictim.getLocation()).play();

            final double slamDmg = pendingBonusDamage * 1.25;
            Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                double range = 3.0;
                for (Entity nearby : player.getWorld().getNearbyEntities(mainVictim.getLocation(), range, range, range)) {
                    if (EntityUtil.filterEntity(player, nearby)) continue;
                    LivingEntity target = (LivingEntity) nearby;
                    target.setVelocity(new Vector(0, -1.8, 0));
                    DamageManager.damage(target, player, slamDmg);
                }
                player.setVelocity(new Vector(0, -1.2, 0));
                VergilPassive.addMotivation(player, 6);
            }, 1L);
            return;
        }

        SkilledPlayer info = checkup(player);
        if (info == null) return;

        double bonusDamage = getScaling(info, "damage");
        if (bonusDamage <= 0) bonusDamage = 5.0;
        final double scaledDamage = bonusDamage * VergilPassive.getMotivationDamageMultiplier(player);
        double range = getScaling(info, "range");
        if (range <= 0) range = 2.8;
        double rawIntensity = getScaling(info, "intensity");
        final double intensity = rawIntensity > 0 ? rawIntensity : 1.1;

        Particles.ellipse(0, Math.PI, Math.PI / 24, 2.5, 3.5, arcDisplay);
        ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(5).offset(0.8).spawn(mainVictim.getLocation().add(0, 1, 0));

        RayTraceResult groundCheck = player.getWorld().rayTraceBlocks(
                player.getLocation(), new Vector(0, -1, 0), 3.0, FluidCollisionMode.SOURCE_ONLY, true);
        boolean isOnOrNearGround = player.isOnGround() || (groundCheck != null && groundCheck.getHitBlock() != null);

        Vector launch = new Vector(0, isOnOrNearGround ? intensity : -intensity * 1.4, 0);
        XSound.ENTITY_PLAYER_ATTACK_SWEEP.record().withPitch(isOnOrNearGround ? 1.5f : 0.8f)
                .soundPlayer().atLocation(mainVictim.getLocation()).play();

        final double finalRange = range;
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            for (Entity nearby : player.getWorld().getNearbyEntities(mainVictim.getLocation(), finalRange, finalRange, finalRange)) {
                if (EntityUtil.filterEntity(player, nearby)) continue;
                LivingEntity target = (LivingEntity) nearby;
                target.setVelocity(launch);
                DamageManager.damage(target, player, scaledDamage);
            }
            if (isOnOrNearGround && player.isSneaking()) {
                player.setVelocity(new Vector(0, intensity * 0.95, 0));
                HELM_BREAKER_WINDOW.put(player.getUniqueId(), scaledDamage);
            }
            VergilPassive.addMotivation(player, 5);
        }, 1L);
    }
}
