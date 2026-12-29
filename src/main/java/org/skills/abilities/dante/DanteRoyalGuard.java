package org.skills.abilities.dante;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.awt.Color;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Royal Guard & Royal Release (FR): Brief crimson-gold perfect guard stance.
 * Absorbing a hit negates 80-95% damage, surges Style Rank, and unleashes an explosive Royal Release counter!
 */
public class DanteRoyalGuard extends InstantActiveAbility {
    private static final Map<UUID, Long> GUARD_UNTIL = new ConcurrentHashMap<>();

    public static boolean isGuarding(Player player) {
        Long until = GUARD_UNTIL.get(player.getUniqueId());
        return until != null && System.currentTimeMillis() < until;
    }

    public DanteRoyalGuard() {
        super("Dante", "royal_guard");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double durationSec = context.getScaling("duration");
        if (durationSec <= 0) durationSec = 2.0;

        long expireAt = System.currentTimeMillis() + (long) (durationSec * 1000L);
        GUARD_UNTIL.put(player.getUniqueId(), expireAt);

        Location center = player.getLocation().add(0, 1.0, 0);
        ParticleDisplay shield = ParticleDisplay.of(XParticle.DUST).withColor(new Color(255, 195, 45), 1.2f);
        Particles.circle(1.2, 16, shield.withLocation(center));
        XSound.ITEM_SHIELD_BLOCK.record().withVolume(0.9f).withPitch(1.3f).soundPlayer().atLocation(center).play();
        player.sendActionBar("§6§l⚔ ROYAL GUARD READY §8— §eBlock to trigger Royal Release!");

        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            Long current = GUARD_UNTIL.get(player.getUniqueId());
            if (current != null && current == expireAt) {
                GUARD_UNTIL.remove(player.getUniqueId());
            }
        }, (long) (durationSec * 20L));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onGuardHit(EntityDamageByEntityEvent event) {
        if (commonDamageCheckupReverse(event)) return;
        Player player = (Player) event.getEntity();
        if (!isGuarding(player)) return;

        SkilledPlayer info = checkup(player);
        if (info == null) return;

        GUARD_UNTIL.remove(player.getUniqueId());

        double reduction = Math.min(95.0, Math.max(70.0, getScaling(info, "reduction")));
        double releaseDmg = getScaling(info, "damage");
        if (releaseDmg <= 0) releaseDmg = 10.0;
        double incoming = event.getDamage();
        event.setDamage(incoming * (1.0 - (reduction / 100.0)));

        // Royal Release shockwave!
        double totalRelease = (releaseDmg + incoming * 0.65) * DantePassive.getStyleDamageMultiplier(player);
        Location loc = player.getLocation().add(0, 1.0, 0);
        ParticleDisplay gold = ParticleDisplay.of(XParticle.DUST).withColor(new Color(255, 210, 50), 1.6f).withCount(25).offset(1.4);
        ParticleDisplay burst = ParticleDisplay.of(XParticle.FLAME).withCount(30).offset(1.5).withExtra(0.18);
        gold.spawn(loc);
        burst.spawn(loc);
        XSound.BLOCK_ANVIL_LAND.record().withVolume(1.0f).withPitch(1.8f).soundPlayer().atLocation(loc).play();
        XSound.ENTITY_GENERIC_EXPLODE.record().withVolume(0.75f).withPitch(1.4f).soundPlayer().atLocation(loc).play();
        player.sendActionBar("§c§l✦ ROYAL RELEASE! §6Perfect Counter!");

        for (Entity e : player.getNearbyEntities(5.0, 4.0, 5.0)) {
            if (EntityUtil.filterEntity(player, e)) continue;
            LivingEntity target = (LivingEntity) e;
            DamageManager.damage(target, player, totalRelease);
            Vector kb = target.getLocation().toVector().subtract(player.getLocation().toVector());
            if (kb.lengthSquared() < 0.01) kb = new Vector(0, 0.5, 0);
            target.setVelocity(kb.normalize().multiply(1.5).setY(0.55));
        }

        DantePassive.addStyle(player, 22);
    }
}
