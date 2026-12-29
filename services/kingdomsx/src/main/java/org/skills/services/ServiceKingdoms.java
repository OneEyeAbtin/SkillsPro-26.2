package org.skills.services;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public class ServiceKingdoms {
    public static boolean canFight(Player player, Player other) {
        return true;
    }

    public static boolean isKingdomMob(LivingEntity entity) {
        return false;
    }
}
