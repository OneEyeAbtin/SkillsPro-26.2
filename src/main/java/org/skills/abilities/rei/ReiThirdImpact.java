package org.skills.abilities.rei;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;

/**
 * Spear of Longinus — Third Impact (LLLR Ultimate):
 * Opens a colossal golden A.T. Field circle across the arena, summons a towering Crimson Cross of Light
 * & plunges the orbital Spear of Longinus from the heavens in a catastrophic crimson-gold explosion!
 */
public class ReiThirdImpact extends InstantActiveAbility {
    public ReiThirdImpact() {
        super("Rei", "third_impact");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 24.0;
        double radius = context.getScaling("radius");
        if (radius <= 0) radius = 12.0;

        final double finalDmg = baseDmg * ReiPassive.getSyncDamageMultiplier(player);
        final double arenaRadius = radius;
        final Location center = player.getLocation().clone();
        final World world = center.getWorld();
        if (world == null) return;

        if (XPotion.RESISTANCE.isSupported()) {
            PotionEffect res = XPotion.RESISTANCE.buildPotionEffect(70, 3);
            if (res != null) player.addPotionEffect(res);
        }

        XSound.ENTITY_WARDEN_ROAR.record().withVolume(0.95f).withPitch(0.75f).soundPlayer().atLocation(center).play();
        XSound.BLOCK_BEACON_ACTIVATE.record().withVolume(1.0f).withPitch(0.6f).soundPlayer().atLocation(center).play();
        player.sendActionBar("§c§l✝ SPEAR OF LONGINUS — THIRD IMPACT ✝");

        ParticleDisplay gold = ParticleDisplay.of(XParticle.DUST).withColor(new Color(255, 175, 30), 1.6f);
        ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(230, 15, 38), 1.8f);
        ParticleDisplay flash = ParticleDisplay.of(XParticle.END_ROD).withCount(4).offset(0.4);

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!player.isOnline() || step > 24) {
                    cancel();
                    return;
                }

                // Steps 0..16: Expanding golden A.T. Field rings + descending orbital Spear of Longinus
                if (step < 18) {
                    if (step % 3 == 0) {
                        double r = arenaRadius * (0.35 + (step / 24.0) * 0.65);
                        Particles.circle(r, 32, gold.withLocation(center.clone().add(0, 0.25, 0)));
                    }
                    double spearY = 22.0 - (step * 1.15);
                    Location tip = center.clone().add(0, Math.max(0.5, spearY), 0);
                    Location shaft = tip.clone().add(0, 4.5, 0);
                    Particles.line(tip, shaft, 0.35, crimson);
                    flash.spawn(tip);
                }

                // Step 18: IMPACT! Towering Crimson Cross of Light + catastrophic damage + lightning!
                if (step == 18) {
                    XSound.ENTITY_GENERIC_EXPLODE.record().withVolume(1.3f).withPitch(0.65f).soundPlayer().atLocation(center).play();
                    XSound.ENTITY_WARDEN_SONIC_BOOM.record().withVolume(1.0f).withPitch(0.9f).soundPlayer().atLocation(center).play();

                    // Giant Evangelion Cross of Light rising from center
                    Particles.line(center.clone().add(0, 0.5, 0), center.clone().add(0, 18.0, 0), 0.45, crimson);
                    Particles.line(center.clone().add(-5.5, 11.5, 0), center.clone().add(5.5, 11.5, 0), 0.45, crimson);
                    Particles.line(center.clone().add(0, 11.5, -5.5), center.clone().add(0, 11.5, 5.5), 0.45, gold);
                    Particles.circle(arenaRadius, 48, crimson.withLocation(center.clone().add(0, 0.5, 0)));

                    for (Entity e : world.getNearbyEntities(center, arenaRadius, arenaRadius * 0.85, arenaRadius)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        LivingEntity target = (LivingEntity) e;
                        target.setNoDamageTicks(0);
                        DamageManager.damage(target, player, finalDmg);
                        world.strikeLightningEffect(target.getLocation());

                        Vector kb = target.getLocation().toVector().subtract(center.toVector());
                        if (kb.lengthSquared() < 0.01) kb = new Vector(0, 0.6, 0);
                        target.setVelocity(kb.normalize().multiply(1.8).setY(0.8));
                    }
                    ReiPassive.addSync(player, 25);
                }

                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 2L);
    }
}
