package org.skills.abilities.titan;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;

import java.awt.Color;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TitanJuggernautAegis extends InstantActiveAbility {
    private static final Map<UUID, AegisState> ACTIVE_AEGIS = new ConcurrentHashMap<>();

    private static final class AegisState {
        final double reflectDamage;
        final long expiresAt;

        AegisState(double reflectDamage, long expiresAt) {
            this.reflectDamage = reflectDamage;
            this.expiresAt = expiresAt;
        }
    }

    public TitanJuggernautAegis() {
        super("Titan", "juggernaut_aegis");
        setPvPBased(false);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawDur = context.getScaling("duration");
        final int durationSec = (int) Math.max(3, Math.min(rawDur > 0 ? rawDur : 5.0, 10));
        double rawReflect = context.getScaling("reflect-damage");
        final double reflectDmg = rawReflect > 0 ? rawReflect : 4.5;

        long expiresAt = System.currentTimeMillis() + (durationSec * 1000L);
        ACTIVE_AEGIS.put(player.getUniqueId(), new AegisState(reflectDmg, expiresAt));

        if (XPotion.RESISTANCE.isSupported()) {
            PotionEffect res = XPotion.RESISTANCE.buildPotionEffect(durationSec * 20, 1);
            if (res != null) player.addPotionEffect(res);
        }

        Location startLoc = player.getLocation().add(0, 1.0, 0);
        XSound.ITEM_SHIELD_BLOCK.record().withVolume(1.0f).withPitch(0.8f).soundPlayer().atLocation(startLoc).play();
        XSound.ENTITY_BREEZE_CHARGE.record().withVolume(0.75f).withPitch(1.1f).soundPlayer().atLocation(startLoc).play();

        final int totalPulses = durationSec * 2;
        new BukkitRunnable() {
            int pulse = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || pulse >= totalPulses) {
                    ACTIVE_AEGIS.remove(player.getUniqueId());
                    cancel();
                    return;
                }
                Location center = player.getLocation().add(0, 1.0, 0);
                ParticleDisplay aura = ParticleDisplay.of(XParticle.DUST)
                        .withColor(new Color(245, 195, 70), 1.25f).withLocation(center);
                Particles.circle(1.4, 20, aura);
                pulse++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 10L);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onStruckDuringAegis(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player titan = (Player) event.getEntity();
        AegisState state = ACTIVE_AEGIS.get(titan.getUniqueId());
        if (state == null) return;

        if (System.currentTimeMillis() > state.expiresAt) {
            ACTIVE_AEGIS.remove(titan.getUniqueId());
            return;
        }

        // Reduce damage further and blast melee attackers away with a Wind Recoil
        event.setDamage(event.getDamage() * 0.72);
        ParticleDisplay.of(XParticle.GUST).withCount(2).offset(0.3).spawn(titan.getLocation().add(0, 1.0, 0));
        XSound.ITEM_SHIELD_BLOCK.record().withVolume(0.8f).withPitch(1.1f).soundPlayer().atLocation(titan.getLocation()).play();

        LivingEntity attacker = null;
        Entity damager = event.getDamager();
        if (damager instanceof LivingEntity) {
            attacker = (LivingEntity) damager;
        } else if (damager instanceof Projectile && ((Projectile) damager).getShooter() instanceof LivingEntity) {
            attacker = (LivingEntity) ((Projectile) damager).getShooter();
        }

        if (attacker != null && !attacker.equals(titan) && attacker.getWorld().equals(titan.getWorld())
                && attacker.getLocation().distanceSquared(titan.getLocation()) <= 36.0) {
            DamageManager.damage(attacker, titan, state.reflectDamage);
            Vector knock = attacker.getLocation().toVector().subtract(titan.getLocation().toVector());
            if (knock.lengthSquared() < 0.01) knock = new Vector(1, 0, 0);
            attacker.setVelocity(knock.normalize().multiply(0.95).setY(0.4));
            XSound.ENTITY_BREEZE_WIND_BURST.record().withVolume(0.75f).withPitch(1.25f)
                    .soundPlayer().atLocation(attacker.getLocation()).play();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        ACTIVE_AEGIS.remove(event.getPlayer().getUniqueId());
    }
}
