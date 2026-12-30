package org.skills.abilities.rei;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Spear of Longinus — Crimson Lance (R):
 * Hurls a piercing twin-helix crimson Longinus beam that skewers multiple enemies & erupts in a cross flash!
 */
public class ReiLonginusThrow extends InstantActiveAbility {
    public ReiLonginusThrow() {
        super("Rei", "longinus_throw");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 6.5;
        double range = context.getScaling("range");
        if (range <= 0) range = 30.0;
        int maxPierce = (int) Math.max(2, Math.min(context.getScaling("pierce"), 7));

        final double finalDmg = baseDmg * ReiPassive.getSyncDamageMultiplier(player);
        Location eye = player.getEyeLocation();
        World world = eye.getWorld();
        if (world == null) return;

        Vector dir = eye.getDirection().normalize();
        Vector right = dir.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() < 0.001) right = new Vector(1, 0, 0);
        right.normalize();
        Vector up = right.clone().crossProduct(dir).normalize();

        XSound.ITEM_TRIDENT_THROW.record().withVolume(1.0f).withPitch(0.75f).soundPlayer().atLocation(eye).play();
        XSound.ENTITY_WITHER_SHOOT.record().withVolume(0.45f).withPitch(1.6f).soundPlayer().atLocation(eye).play();

        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(225, 18, 38), 1.3f);
        ParticleDisplay core = ParticleDisplay.of(XParticle.DUST).withColor(new Color(255, 110, 90), 0.95f);
        ParticleDisplay cross = ParticleDisplay.of(XParticle.END_ROD).withCount(1);

        Set<UUID> hit = new HashSet<>();
        for (double d = 1.0; d <= range; d += 0.65) {
            Location pt = eye.clone().add(dir.clone().multiply(d));
            if (pt.getBlock().getType().isSolid()) break;

            // Twin-prong Longinus double helix!
            double theta = d * 1.15;
            double r = 0.28;
            Vector off1 = right.clone().multiply(Math.cos(theta) * r).add(up.clone().multiply(Math.sin(theta) * r));
            crimson.spawn(pt.clone().add(off1));
            crimson.spawn(pt.clone().subtract(off1));
            if (((int) d) % 2 == 0) core.spawn(pt);

            for (Entity e : world.getNearbyEntities(pt, 1.25, 1.25, 1.25)) {
                if (EntityUtil.filterEntity(player, e)) continue;
                LivingEntity target = (LivingEntity) e;
                if (!hit.add(target.getUniqueId())) continue;

                target.setNoDamageTicks(0);
                DamageManager.damage(target, player, finalDmg);
                if (XPotion.SLOWNESS.isSupported()) {
                    PotionEffect slow = XPotion.SLOWNESS.buildPotionEffect(35, 1);
                    if (slow != null) target.addPotionEffect(slow);
                }

                // Miniature crimson Evangelion cross burst on impact
                Location hitLoc = target.getLocation().add(0, 1.1, 0);
                for (double k = -0.8; k <= 0.8; k += 0.4) {
                    cross.spawn(hitLoc.clone().add(0, k, 0));
                    crimson.spawn(hitLoc.clone().add(right.clone().multiply(k)));
                }
                XSound.ITEM_TRIDENT_HIT.record().withPitch(0.85f).soundPlayer().atLocation(hitLoc).play();
                ReiPassive.addSync(player, 5);
                if (hit.size() >= maxPierce) return;
            }
        }
    }
}
