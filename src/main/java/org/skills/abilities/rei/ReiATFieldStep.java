package org.skills.abilities.rei;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;

import java.awt.Color;

/**
 * A.T. Field Step (Q): Manifests a golden octagonal A.T. Field barrier and blinks Rei forward or skyward.
 */
public class ReiATFieldStep extends InstantActiveAbility {
    public ReiATFieldStep() {
        super("Rei", "at_field_step");
        setPvPBased(false);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double dist = context.getScaling("distance");
        if (dist <= 0) dist = 14.0;
        double upHeight = context.getScaling("up-height");
        if (upHeight <= 0) upHeight = 7.0;

        Location origin = player.getEyeLocation().clone();
        Vector dir = origin.getDirection().normalize();

        drawOctagonField(origin.clone().add(dir.clone().multiply(1.0)), dir, 1.35);

        Location dest;
        if (player.isSneaking() || !player.isOnGround()) {
            dest = findSafe(player.getLocation().clone().add(0, upHeight, 0));
            if (dest != null && XPotion.SLOW_FALLING.isSupported()) {
                PotionEffect sf = XPotion.SLOW_FALLING.buildPotionEffect(60, 0);
                if (sf != null) player.addPotionEffect(sf);
            }
        } else {
            RayTraceResult hit = player.getWorld().rayTraceBlocks(origin, dir, dist, FluidCollisionMode.NEVER, true);
            Location candidate = (hit != null && hit.getHitPosition() != null)
                    ? hit.getHitPosition().toLocation(player.getWorld()).subtract(dir.clone().multiply(1.0))
                    : origin.clone().add(dir.clone().multiply(dist));
            dest = findSafe(candidate);
        }

        if (dest == null) return;
        dest.setYaw(origin.getYaw());
        dest.setPitch(origin.getPitch());

        player.teleport(dest);
        player.setFallDistance(0f);
        drawOctagonField(dest.clone().add(0, 1.0, 0), dir, 1.15);
        XSound.BLOCK_BEACON_POWER_SELECT.record().withVolume(0.75f).withPitch(1.7f).soundPlayer().atLocation(dest).play();
        ReiPassive.addSync(player, 4);
    }

    public static void drawOctagonField(Location center, Vector normal, double radius) {
        Vector right = normal.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() < 0.001) right = new Vector(1, 0, 0);
        right.normalize();
        Vector up = right.clone().crossProduct(normal).normalize();

        ParticleDisplay gold = ParticleDisplay.of(XParticle.DUST).withColor(new Color(255, 170, 30), 1.1f);
        for (int i = 0; i < 8; i++) {
            double a = (i * Math.PI * 2.0) / 8.0;
            Location pt = center.clone()
                    .add(right.clone().multiply(Math.cos(a) * radius))
                    .add(up.clone().multiply(Math.sin(a) * radius));
            gold.spawn(pt);
        }
    }

    private static Location findSafe(Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        for (int dy = 0; dy <= 3; dy++) {
            Location test = loc.clone().add(0, dy, 0);
            Block feet = test.getBlock();
            Block head = test.clone().add(0, 1, 0).getBlock();
            if (!feet.getType().isSolid() && !head.getType().isSolid()) return test;
        }
        return null;
    }
}
