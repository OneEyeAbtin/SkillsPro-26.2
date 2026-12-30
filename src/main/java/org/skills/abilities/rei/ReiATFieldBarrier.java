package org.skills.abilities.rei;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;

import java.awt.Color;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Absolute Terror Field (FR): Projects a glowing octagonal golden-orange A.T. Field dome granting
 * heavy damage resistance and reflecting crimson retaliation spikes at attackers!
 */
public class ReiATFieldBarrier extends InstantActiveAbility {
    private static final Map<UUID, Long> ACTIVE_UNTIL = new ConcurrentHashMap<>();

    public ReiATFieldBarrier() {
        super("Rei", "at_field_barrier");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double durSec = context.getScaling("duration");
        if (durSec <= 0) durSec = 4.0;

        long expireAt = System.currentTimeMillis() + (long) (durSec * 1000L);
        ACTIVE_UNTIL.put(player.getUniqueId(), expireAt);

        if (XPotion.RESISTANCE.isSupported()) {
            PotionEffect res = XPotion.RESISTANCE.buildPotionEffect((int) (durSec * 20), 2);
            if (res != null) player.addPotionEffect(res);
        }

        XSound.BLOCK_BEACON_ACTIVATE.record().withVolume(0.85f).withPitch(1.35f).soundPlayer().atLocation(player.getLocation()).play();
        player.sendActionBar("§6§l⬡ A.T. FIELD DEPLOYED §8— §eAbsolute Terror Barrier Active");

        final int totalPulses = (int) (durSec * 4);
        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || step >= totalPulses) {
                    Long cur = ACTIVE_UNTIL.get(player.getUniqueId());
                    if (cur != null && cur == expireAt) ACTIVE_UNTIL.remove(player.getUniqueId());
                    cancel();
                    return;
                }
                Vector fwd = player.getLocation().getDirection().setY(0).normalize();
                Location shieldCenter = player.getLocation().add(0, 1.15, 0).add(fwd.clone().multiply(0.95));
                ReiATFieldStep.drawOctagonField(shieldCenter, fwd, 1.2);
                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 5L);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onReflect(EntityDamageByEntityEvent event) {
        if (commonDamageCheckupReverse(event)) return;
        Player victim = (Player) event.getEntity();
        Long until = ACTIVE_UNTIL.get(victim.getUniqueId());
        if (until == null || System.currentTimeMillis() >= until) return;

        SkilledPlayer info = checkup(victim);
        if (info == null) return;

        double reflect = getScaling(info, "reflect-damage");
        if (reflect <= 0) reflect = 5.0;

        if (event.getDamager() instanceof LivingEntity) {
            LivingEntity attacker = (LivingEntity) event.getDamager();
            DamageManager.damage(attacker, victim, reflect * ReiPassive.getSyncDamageMultiplier(victim));
            Vector push = attacker.getLocation().toVector().subtract(victim.getLocation().toVector());
            if (push.lengthSquared() < 0.01) push = new Vector(0, 0.4, 0);
            attacker.setVelocity(push.normalize().multiply(0.9).setY(0.35));

            ParticleDisplay crimson = ParticleDisplay.of(XParticle.DUST).withColor(new Color(235, 25, 45), 1.3f).withCount(10).offset(0.4);
            crimson.spawn(attacker.getLocation().add(0, 1.0, 0));
            XSound.ITEM_SHIELD_BLOCK.record().withPitch(1.6f).soundPlayer().atLocation(victim.getLocation()).play();
            ReiPassive.addSync(victim, 7);
        }
    }
}
