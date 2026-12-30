package org.skills.abilities.dragoon;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.AbilityManager;
import org.skills.abilities.InstantActiveAbility;
import org.skills.data.managers.PlayerAbilityData;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Ornstein (Dragoon) — Lightning Lunge (Shift + Left-Click with any Spear):
 * Propels you forward in a blazing Dragonslayer lunge like Lunge enchantment, dealing BOTH:
 *  1) Your held Spear's full melee damage (Attack Damage + Sharpness + Fire Aspect)
 *  2) Bonus Lightning Lunge ability damage (2 ticks later bypassing i-frames)!
 */
public class DragoonLightningLunge extends InstantActiveAbility {
    private static final Cache<UUID, Boolean> FALL_PROTECT = CacheBuilder.newBuilder()
            .expireAfterWrite(3500, TimeUnit.MILLISECONDS).build();

    public DragoonLightningLunge() {
        super("Dragoon", "lightning_lunge");
        setPvPBased(true);
    }

    public static boolean tryShiftLeftClick(Player player, ItemStack spear) {
        if (player == null || !player.isSneaking()) return false;
        if (spear == null || !spear.getType().name().endsWith("_SPEAR")) return false;

        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        if (info == null || !info.hasSkill()) return false;

        DragoonLightningLunge ability = (DragoonLightningLunge) AbilityManager.getAbility("lightning_lunge");
        if (ability == null || !info.getSkill().hasAbility(ability)) return false;

        PlayerAbilityData data = info.getAbilityData(ability);
        if (data == null || data.isDisabled()) return false;

        // Auto-unlock Lv.1 for Ornstein players Lv.1+ so Shift+Left-Click works immediately out of the box!
        if (data.getLevel() <= 0) {
            if (info.getLevel() >= 1) {
                data.setLevel(1);
            } else {
                return false;
            }
        }

        if (info.isInCooldown()) {
            XSound.BLOCK_NOTE_BLOCK_BASS.record().soundPlayer().forPlayers(player).play();
            return true;
        }

        double energy = ability.getEnergy(info);
        if (info.getEnergy() < energy) {
            XSound.play(info.getSkill().getEnergy().getSoundNotEnough(), x -> x.forPlayers(player));
            return true;
        }

        if (info.setActiveReady(ability, true) && ability.checkup(player) != null) {
            ability.executeLunge(new AbilityContext(player, info, ability), spear);
        } else {
            info.deactivateReady();
        }
        return true;
    }

    @Override
    public void useSkill(AbilityContext context) {
        executeLunge(context, context.getPlayer().getInventory().getItemInMainHand());
    }

    private static double computeSpearWeaponDamage(ItemStack spear) {
        if (spear == null || spear.getType().isAir()) return 6.0;
        double base;
        switch (spear.getType().name()) {
            case "NETHERITE_SPEAR": base = 8.0; break;
            case "DIAMOND_SPEAR":   base = 7.0; break;
            case "IRON_SPEAR":      base = 6.0; break;
            case "COPPER_SPEAR":    base = 5.5; break;
            case "STONE_SPEAR":     base = 5.0; break;
            case "GOLDEN_SPEAR":    base = 5.0; break;
            default:                base = 4.5; break;
        }
        ItemMeta meta = spear.getItemMeta();
        if (meta != null) {
            if (meta.hasAttributeModifiers()) {
                Collection<AttributeModifier> mods = meta.getAttributeModifiers(Attribute.ATTACK_DAMAGE);
                if (mods != null && !mods.isEmpty()) {
                    double customSum = 1.0; // player base fist damage
                    for (AttributeModifier m : mods) {
                        if (m.getOperation() == AttributeModifier.Operation.ADD_NUMBER) {
                            customSum += m.getAmount();
                        }
                    }
                    if (customSum > 1.0) base = customSum;
                }
            }
            Enchantment sharp = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("sharpness"));
            if (sharp != null && meta.hasEnchant(sharp)) {
                int lvl = meta.getEnchantLevel(sharp);
                if (lvl > 0) base += 0.5 * lvl + 0.5;
            }
        }
        return base;
    }

    private static int getFireAspectTicks(ItemStack spear) {
        if (spear == null || !spear.hasItemMeta()) return 0;
        Enchantment fire = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("fire_aspect"));
        if (fire == null) return 0;
        int lvl = spear.getItemMeta().getEnchantLevel(fire);
        return lvl > 0 ? lvl * 80 : 0;
    }

    private void executeLunge(AbilityContext context, ItemStack spear) {
        Player player = context.getPlayer();
        double rawAbilityDmg = context.getScaling("damage");
        double rawPower = context.getScaling("lunge-power");
        double momMult = DragoonPassive.getMomentumDamageMultiplier(player);

        final double spearDmg = computeSpearWeaponDamage(spear) * momMult;
        final double lungeDmg = (rawAbilityDmg > 0 ? rawAbilityDmg : 6.0) * momMult;
        final double power = rawPower > 0 ? rawPower : 1.55;
        final int fireTicks = getFireAspectTicks(spear);

        FALL_PROTECT.put(player.getUniqueId(), Boolean.TRUE);
        player.setFallDistance(0f);

        Vector dir = player.getEyeLocation().getDirection().normalize();
        Vector vel = dir.clone().multiply(power);
        vel.setY(Math.max(0.22, Math.min(0.65, dir.getY() * power + 0.20)));
        player.setVelocity(vel);

        Location start = player.getLocation();
        XSound.ITEM_TRIDENT_RIPTIDE_2.record().withVolume(0.95f).withPitch(1.35f).soundPlayer().atLocation(start).play();
        XSound.ENTITY_LIGHTNING_BOLT_IMPACT.record().withVolume(0.45f).withPitch(1.8f).soundPlayer().atLocation(start).play();
        ParticleDisplay.of(XParticle.GUST_EMITTER_SMALL).withCount(1).spawn(start.clone().add(0, 0.8, 0));
        DragoonPassive.addMomentum(player, 12.0);

        final Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || tick >= 8) {
                    cancel();
                    return;
                }
                Location loc = player.getLocation().add(0, 0.9, 0);
                World w = loc.getWorld();
                if (w == null) {
                    cancel();
                    return;
                }

                // Golden-white Dragonslayer lightning lunge trail
                w.spawnParticle(Particle.DUST, loc, 4, 0.25, 0.25, 0.25, 0,
                        new Particle.DustOptions(Color.fromRGB(255, 205, 35), 1.3f));
                w.spawnParticle(Particle.ELECTRIC_SPARK, loc, 5, 0.3, 0.3, 0.3, 0.06);

                Location front = loc.clone().add(player.getEyeLocation().getDirection().normalize().multiply(1.1));
                for (Entity entity : w.getNearbyEntities(front, 2.3, 2.0, 2.3)) {
                    if (EntityUtil.filterEntity(player, entity)) continue;
                    if (!hit.add(entity.getUniqueId())) continue;

                    LivingEntity target = (LivingEntity) entity;
                    // 1) Full Spear Weapon Strike!
                    DamageManager.damage(target, player, spearDmg);
                    if (fireTicks > 0) target.setFireTicks(Math.max(target.getFireTicks(), fireTicks));

                    Location tLoc = target.getLocation().add(0, 1.0, 0);
                    w.spawnParticle(Particle.CRIT, tLoc, 12, 0.35, 0.4, 0.35, 0.15);
                    XSound.ENTITY_PLAYER_ATTACK_CRIT.record().withVolume(0.9f).withPitch(1.2f).soundPlayer().atLocation(tLoc).play();

                    // 2) Bonus Lightning Lunge Ability Strike 2 ticks later (bypasses i-frames so BOTH hits land!)
                    Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
                        if (target.isValid() && !target.isDead()) {
                            target.setNoDamageTicks(0);
                            DamageManager.damage(target, player, lungeDmg);
                            Location hitLoc = target.getLocation().add(0, 1.0, 0);
                            hitLoc.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, hitLoc, 18, 0.4, 0.5, 0.4, 0.1);
                            hitLoc.getWorld().spawnParticle(Particle.DUST, hitLoc, 8, 0.35, 0.4, 0.35, 0,
                                    new Particle.DustOptions(Color.fromRGB(255, 225, 65), 1.45f));
                            XSound.ENTITY_LIGHTNING_BOLT_IMPACT.record().withVolume(0.55f).withPitch(1.75f).soundPlayer().atLocation(hitLoc).play();
                        }
                    }, 2L);
                }
                tick++;
            }
        }.runTaskTimer(SkillsPro.get(), 0L, 1L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && event.getEntity() instanceof Player) {
            if (FALL_PROTECT.getIfPresent(event.getEntity().getUniqueId()) != null) {
                event.setCancelled(true);
                FALL_PROTECT.invalidate(event.getEntity().getUniqueId());
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        FALL_PROTECT.invalidate(event.getPlayer().getUniqueId());
    }
}
