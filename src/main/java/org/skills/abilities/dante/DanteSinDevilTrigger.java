package org.skills.abilities.dante;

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
 * Sin Devil Trigger — Judgment (LLLR Ultimate):
 * Dante erupts with blazing crimson-obsidian demonic wings, gaining Speed & Resistance,
 * and unleashes a 5-wave demonic Judgement storm of crimson slashes & fiery explosions!
 */
public class DanteSinDevilTrigger extends InstantActiveAbility {
    public DanteSinDevilTrigger() {
        super("Dante", "sin_devil_trigger");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double baseDmg = context.getScaling("damage");
        if (baseDmg <= 0) baseDmg = 22.0;
        double radius = context.getScaling("radius");
        if (radius <= 0) radius = 12.0;

        final double waveDamage = (baseDmg / 3.5) * DantePassive.getStyleDamageMultiplier(player);
        final double finalHitDamage = baseDmg * 0.75 * DantePassive.getStyleDamageMultiplier(player);
        final double arenaRadius = radius;

        // Empower Dante in Sin Devil Trigger form
        if (XPotion.SPEED.isSupported()) {
            PotionEffect spd = XPotion.SPEED.buildPotionEffect(140, 2);
            if (spd != null) player.addPotionEffect(spd);
        }
        if (XPotion.RESISTANCE.isSupported()) {
            PotionEffect res = XPotion.RESISTANCE.buildPotionEffect(140, 2);
            if (res != null) player.addPotionEffect(res);
        }

        Location origin = player.getLocation();
        XSound.ENTITY_ENDER_DRAGON_GROWL.record().withVolume(1.0f).withPitch(0.7f).soundPlayer().atLocation(origin).play();
        XSound.ENTITY_WITHER_SPAWN.record().withVolume(0.6f).withPitch(1.3f).soundPlayer().atLocation(origin).play();
        player.sendActionBar("§4§l🔥 SIN DEVIL TRIGGER — JUDGMENT! 🔥");

        ParticleDisplay wingCrimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(230, 15, 35), 1.5f);
        ParticleDisplay wingDark = ParticleDisplay.of(XParticle.DUST).withColor(new Color(30, 10, 20), 1.5f);
        ParticleDisplay fire = ParticleDisplay.of(XParticle.FLAME).withCount(4).offset(0.5).withExtra(0.08);
        ParticleDisplay sweep = ParticleDisplay.of(XParticle.SWEEP_ATTACK).withCount(6).offset(1.2);

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || tick >= 100) {
                    cancel();
                    return;
                }

                Location loc = player.getLocation();
                World world = loc.getWorld();
                if (world == null) {
                    cancel();
                    return;
                }

                // Render blazing demonic wings behind Dante every 4 ticks
                if (tick % 4 == 0) {
                    drawDemonWings(loc, wingCrimson, wingDark);
                }

                // 5 demonic Judgment waves at ticks 10, 28, 46, 64, 85
                if (tick == 10 || tick == 28 || tick == 46 || tick == 64 || tick == 85) {
                    boolean finale = (tick == 85);
                    double dmg = finale ? finalHitDamage : waveDamage;
                    double ringR = finale ? arenaRadius : arenaRadius * 0.85;

                    Particles.circle(ringR * 0.6, 28, wingCrimson.withLocation(loc.clone().add(0, 0.8, 0)));
                    Particles.circle(ringR, 36, wingDark.withLocation(loc.clone().add(0, 0.4, 0)));
                    XSound.ENTITY_GENERIC_EXPLODE.record()
                            .withVolume(finale ? 1.1f : 0.7f)
                            .withPitch(finale ? 0.8f : 1.25f)
                            .soundPlayer().atLocation(loc).play();

                    for (Entity e : player.getNearbyEntities(ringR, ringR * 0.7, ringR)) {
                        if (EntityUtil.filterEntity(player, e)) continue;
                        LivingEntity target = (LivingEntity) e;
                        target.setNoDamageTicks(0);
                        DamageManager.damage(target, player, dmg);
                        target.setFireTicks(Math.max(target.getFireTicks(), 80));
                        fire.spawn(target.getLocation().add(0, 1, 0));
                        sweep.spawn(target.getLocation().add(0, 1, 0));

                        if (finale) {
                            world.strikeLightningEffect(target.getLocation());
                            Vector kb = target.getLocation().toVector().subtract(loc.toVector());
                            if (kb.lengthSquared() < 0.01) kb = new Vector(0, 0.6, 0);
                            target.setVelocity(kb.normalize().multiply(1.7).setY(0.7));
                        }
                    }
                    DantePassive.addStyle(player, 15);
                }

                tick++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);
    }

    private static void drawDemonWings(Location loc, ParticleDisplay crimson, ParticleDisplay dark) {
        Vector forward = loc.getDirection().setY(0).normalize();
        Vector right = forward.clone().crossProduct(new Vector(0, 1, 0)).normalize();
        Vector back = forward.clone().multiply(-0.45);
        Location base = loc.clone().add(0, 1.25, 0).add(back);

        for (int side = -1; side <= 1; side += 2) {
            for (double t = 0.25; t <= 2.2; t += 0.35) {
                double lift = Math.sin(t * 1.1) * 1.15;
                Location outer = base.clone()
                        .add(right.clone().multiply(side * t))
                        .add(0, lift, 0)
                        .add(back.clone().multiply(t * 0.25));
                crimson.spawn(outer);
                dark.spawn(outer.clone().add(0, -0.35, 0));
            }
        }
    }
}
