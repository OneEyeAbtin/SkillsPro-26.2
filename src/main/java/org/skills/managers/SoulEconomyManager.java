package org.skills.managers;

import com.cryptomorin.xseries.XSound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsConfig;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * RPG Soul Economy Manager:
 * - Normal Overworld/Nether/End hostile mobs: +0.1 Soul per kill (every 10 kills guarantees +1 Soul).
 * - Vanilla Bosses (Wither, Ender Dragon, Warden, Elder Guardian): handled via config.yml (50 Souls).
 * - InstancedDungeons non-MythicMobs monsters: +1 Soul per kill.
 * - MythicMobs dungeon mobs & bosses award exact Souls via their MythicMobs death skills (1 / 100+ Souls).
 */
public final class SoulEconomyManager implements Listener {
    private static final Map<UUID, Integer> TENTH_SOULS = new ConcurrentHashMap<>();
    private static final Set<EntityType> VANILLA_BOSSES = EnumSet.of(
            EntityType.WITHER,
            EntityType.ENDER_DRAGON,
            EntityType.WARDEN,
            EntityType.ELDER_GUARDIAN
    );

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMobKill(EntityDeathEvent event) {
        LivingEntity victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || !killer.isOnline()) return;
        if (SkillsConfig.isInDisabledWorld(killer.getLocation())) return;

        // Skip players (handled by config.yml) & vanilla bosses (50 Souls in config.yml)
        if (victim instanceof Player) return;
        if (VANILLA_BOSSES.contains(victim.getType())) return;

        // Skip MythicMobs (dungeon mobs/bosses drop exact Souls directly from MythicMobs skills)
        if (victim.hasMetadata("MythicMob") || victim.getScoreboardTags().contains("mm_soul_handled")) return;

        // Only hostile mobs / slimes / ghasts / phantoms / shulkers / hoglins grant Souls
        boolean isHostile = (victim instanceof Monster)
                || (victim instanceof Slime)
                || victim.getType() == EntityType.GHAST
                || victim.getType() == EntityType.PHANTOM
                || victim.getType() == EntityType.SHULKER
                || victim.getType() == EntityType.HOGLIN;
        if (!isHostile) return;

        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(killer);
        if (info == null) return;

        String worldName = victim.getWorld().getName().toLowerCase(Locale.ENGLISH);
        boolean inDungeon = worldName.contains("dungeon") || worldName.contains("instanced") || worldName.startsWith("dg_");

        if (inDungeon) {
            info.addSouls(1);
            killer.sendActionBar("§b§l✦ +1 Soul §8(§7Dungeon Kill§8)");
            return;
        }

        // Normal mob = 0.1 Soul (10 kills -> +1 Soul)
        int tenths = TENTH_SOULS.merge(killer.getUniqueId(), 1, Integer::sum);
        if (tenths >= 10) {
            TENTH_SOULS.put(killer.getUniqueId(), tenths - 10);
            info.addSouls(1);
            XSound.ENTITY_EXPERIENCE_ORB_PICKUP.record().withVolume(0.55f).withPitch(1.45f).soundPlayer().forPlayers(killer).play();
            killer.sendActionBar("§b§l✦ +1 Soul §8(§710/10 Normal Kills§8)");
        } else {
            killer.sendActionBar("§3+0.1 Soul §8(§b" + tenths + "§7/10§8)");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        TENTH_SOULS.remove(event.getPlayer().getUniqueId());
    }
}
