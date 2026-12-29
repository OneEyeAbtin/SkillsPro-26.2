package org.skills.abilities.dragoon;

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
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.skills.abilities.ActiveAbility;
import org.skills.data.managers.SkilledPlayer;
import org.skills.managers.DamageManager;

import java.awt.Color;

public class DragoonPhalanxGuard extends ActiveAbility {

    public DragoonPhalanxGuard() {
        super("Dragoon", "phalanx_guard");
        setPvPBased(false);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onIncomingHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player defender = (Player) event.getEntity();
        SkilledPlayer info = checkup(defender);
        if (info == null) return;

        double rawRed = getScaling(info, "reduction");
        double reduction = Math.min(0.85, Math.max(0.4, (rawRed > 0 ? rawRed : 65.0) / 100.0));
        double rawCounter = getScaling(info, "damage");
        double counterDmg = (rawCounter > 0 ? rawCounter : 7.0) * DragoonPassive.getMomentumDamageMultiplier(defender);

        event.setDamage(event.getDamage() * (1.0 - reduction));

        Location shieldLoc = defender.getEyeLocation().add(defender.getLocation().getDirection().normalize().multiply(1.2));
        ParticleDisplay goldArc = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(255, 215, 60), 1.4f).withLocation(shieldLoc).face(defender);
        Particles.circle(1.4, 24, goldArc);
        XSound.ITEM_SHIELD_BLOCK.record().withPitch(1.3f).soundPlayer().atLocation(defender.getLocation()).play();
        DragoonPassive.addMomentum(defender, 20.0);

        LivingEntity attacker = null;
        Entity damager = event.getDamager();
        if (damager instanceof LivingEntity) {
            attacker = (LivingEntity) damager;
        } else if (damager instanceof Projectile && ((Projectile) damager).getShooter() instanceof LivingEntity) {
            attacker = (LivingEntity) ((Projectile) damager).getShooter();
        }

        if (attacker != null && !attacker.equals(defender) && attacker.getWorld().equals(defender.getWorld())
                && attacker.getLocation().distanceSquared(defender.getLocation()) <= 49.0) {
            DamageManager.damage(attacker, defender, counterDmg);
            Vector push = attacker.getLocation().toVector().subtract(defender.getLocation().toVector());
            if (push.lengthSquared() > 0.01) attacker.setVelocity(push.normalize().multiply(0.9).setY(0.3));
            if (XPotion.SLOWNESS.isSupported()) {
                PotionEffect stun = XPotion.SLOWNESS.buildPotionEffect(35, 3);
                if (stun != null) attacker.addPotionEffect(stun);
            }
            ParticleDisplay.of(XParticle.CRIT).withCount(14).offset(0.5).spawn(attacker.getLocation().add(0, 1, 0));
            XSound.ITEM_TRIDENT_HIT.record().withPitch(1.5f).soundPlayer().atLocation(attacker.getLocation()).play();
        }
    }
}
