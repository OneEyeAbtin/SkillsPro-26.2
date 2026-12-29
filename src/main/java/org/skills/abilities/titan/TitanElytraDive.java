package org.skills.abilities.titan;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.Particles;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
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

import java.awt.Color;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class TitanElytraDive extends InstantActiveAbility {
    private static final Map<UUID, DiveState> ACTIVE_DIVES = new ConcurrentHashMap<>();
    private static final Cache<UUID, Boolean> FALL_PROTECT = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.SECONDS).build();

    private static final class DiveState {
        final double baseDamage;
        final double radius;
        double diveBlocks;
        boolean smashed;

        DiveState(double baseDamage, double radius) {
            this.baseDamage = baseDamage;
            this.radius = radius;
        }
    }

    public TitanElytraDive() {
        super("Titan", "elytra_dive");
        setPvPBased(true);
    }

    public static boolean tryShiftRightClick(Player player, SkilledPlayer info, double alreadyDeductedEnergy) {
        if (player == null || info == null) return false;
        TitanElytraDive ability = (TitanElytraDive) AbilityManager.getAbility("elytra_dive");
        if (ability == null || !info.getSkill().hasAbility(ability)) return false;

        PlayerAbilityData data = info.getAbilityData(ability);
        if (data == null || data.isDisabled() || data.getLevel() <= 0) return false;

        double extraCost = Math.max(0.0, ability.getEnergy(info) - alreadyDeductedEnergy);
        if (info.getEnergy() < extraCost) {
            // Refund WindBurst cost & cancel cooldown if player couldn't afford Elytra Dive
            info.setEnergy(info.getEnergy() + alreadyDeductedEnergy);
            XSound.play(info.getSkill().getEnergy().getSoundNotEnough(), x -> x.forPlayers(player));
            return true;
        }

        if (extraCost > 0) info.setEnergy(info.getEnergy() - extraCost);
        if (!AbilityManager.getCooldownExcempts().contains(player.getUniqueId())) {
            info.setCooldown((long) (ability.getCooldown(info) * 1000L));
        }
        ability.launchDive(new AbilityContext(player, info, ability));
        return true;
    }

    @Override
    public void useSkill(AbilityContext context) {
        launchDive(context);
    }

    public void launchDive(AbilityContext context) {
        Player player = context.getPlayer();
        if (ACTIVE_DIVES.containsKey(player.getUniqueId())) return;

        double rawDmg = context.getScaling("damage");
        final double baseDamage = rawDmg > 0 ? rawDmg : 12.0;
        double rawRadius = context.getScaling("radius");
        final double radius = rawRadius > 0 ? rawRadius : 4.2;
        double rawSpeed = context.getScaling("speed");
        final double diveSpeed = rawSpeed > 0 ? rawSpeed : 1.65;

        final DiveState state = new DiveState(baseDamage, radius);
        ACTIVE_DIVES.put(player.getUniqueId(), state);
        FALL_PROTECT.put(player.getUniqueId(), Boolean.TRUE);

        Location launchLoc = player.getLocation();
        Vector flatDir = launchLoc.getDirection().setY(0);
        if (flatDir.lengthSquared() < 0.01) flatDir = new Vector(1, 0, 0);
        flatDir.normalize();

        // Phase 1: Instant aerial Elytra boost upward & forward
        player.setVelocity(flatDir.clone().multiply(1.05).setY(1.38));
        player.setFallDistance(0f);
        player.setGliding(true);

        ParticleDisplay.of(XParticle.GUST_EMITTER_LARGE).withCount(1).spawn(launchLoc);
        ParticleDisplay.of(XParticle.CLOUD).withCount(18).offset(0.7, 0.25, 0.7).withExtra(0.08).spawn(launchLoc);
        XSound.ENTITY_BREEZE_WIND_BURST.record().withVolume(1.05f).withPitch(1.1f).soundPlayer().atLocation(launchLoc).play();
        XSound.ENTITY_BREEZE_WHIRL.record().withVolume(0.85f).withPitch(1.3f).soundPlayer().atLocation(launchLoc).play();

        final ParticleDisplay wingTrail = ParticleDisplay.of(XParticle.END_ROD).withCount(1).withExtra(0.01);
        final ParticleDisplay gustTrail = ParticleDisplay.of(XParticle.SMALL_GUST).withCount(1).offset(0.15);

        // Phase 2: Guided Elytra swoop & dive (steerable by camera!)
        new BukkitRunnable() {
            int tick = 0;
            double lastY = launchLoc.getY();

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || state.smashed) {
                    cleanupGlide(player);
                    cancel();
                    return;
                }

                Location cur = player.getLocation();
                double drop = lastY - cur.getY();
                if (drop > 0) state.diveBlocks += drop;
                lastY = cur.getY();

                // Keep Elytra glide pose active
                if (!player.isGliding()) player.setGliding(true);

                // Wingtip particle trails
                Vector look = player.getEyeLocation().getDirection().normalize();
                Vector right = look.clone().crossProduct(new Vector(0, 1, 0));
                if (right.lengthSquared() > 0.01) {
                    right.normalize().multiply(0.85);
                    Location torso = cur.clone().add(0, 0.9, 0);
                    wingTrail.spawn(torso.clone().add(right));
                    wingTrail.spawn(torso.clone().subtract(right));
                }
                if (tick % 2 == 0) gustTrail.spawn(cur.clone().add(0, 0.6, 0));

                // After initial 7-tick upward boost, smoothly steer into high-speed Elytra swoop
                if (tick >= 7) {
                    Vector steer = look.clone().multiply(diveSpeed);
                    // Encourage swoop momentum even if aiming slightly level
                    if (steer.getY() > 0.35) steer.setY(0.35);
                    player.setVelocity(steer);
                    player.setFallDistance((float) Math.max(player.getFallDistance(), 4.0 + state.diveBlocks));

                    // Direct mid-air Elytra Mace intercept check!
                    World world = cur.getWorld();
                    if (world != null) {
                        Location front = player.getEyeLocation().add(look.clone().multiply(1.4));
                        for (Entity entity : world.getNearbyEntities(front, 1.9, 2.0, 1.9)) {
                            if (EntityUtil.filterEntity(player, entity)) continue;
                            executeElytraSmash(player, state, entity.getLocation().clone(), (LivingEntity) entity);
                            cancel();
                            return;
                        }
                    }

                    // Ground crash-slam check
                    if (player.isOnGround() || tick >= 44) {
                        executeElytraSmash(player, state, cur.clone(), null);
                        cancel();
                        return;
                    }
                }
                tick++;
            }
        }.runTaskTimer(SkillsPro.get(), 1L, 1L);
    }

    private void executeElytraSmash(Player player, DiveState state, Location impact, LivingEntity directTarget) {
        if (state.smashed) return;
        state.smashed = true;
        cleanupGlide(player);
        FALL_PROTECT.put(player.getUniqueId(), Boolean.TRUE);
        player.setFallDistance(0f);

        double bonusFromDive = Math.min(state.diveBlocks, 18.0) * 0.85;
        double directDamage = state.baseDamage + bonusFromDive;
        double splashDamage = directDamage * 0.72;

        // Epic Elytra Mace impact visuals & audio
        ParticleDisplay.of(XParticle.SONIC_BOOM).withCount(1).spawn(impact.clone().add(0, 0.8, 0));
        ParticleDisplay.of(XParticle.GUST_EMITTER_LARGE).withCount(1).spawn(impact.clone().add(0, 0.3, 0));
        ParticleDisplay.of(XParticle.CRIT).withCount(24).offset(1.2, 0.6, 1.2).withExtra(0.2).spawn(impact.clone().add(0, 0.8, 0));
        ParticleDisplay ring = ParticleDisplay.of(XParticle.DUST)
                .withColor(new Color(120, 235, 255), 1.6f).withLocation(impact.clone().add(0, 0.25, 0));
        Particles.circle(state.radius, 34, ring);

        XSound.ITEM_MACE_SMASH_GROUND_HEAVY.record().withVolume(1.25f).withPitch(0.88f).soundPlayer().atLocation(impact).play();
        XSound.ENTITY_BREEZE_WIND_BURST.record().withVolume(1.0f).withPitch(1.2f).soundPlayer().atLocation(impact).play();

        if (directTarget != null && directTarget.isValid() && !directTarget.isDead()) {
            if (directTarget instanceof Player) {
                Player victim = (Player) directTarget;
                if (victim.isBlocking()) victim.setCooldown(Material.SHIELD, 80);
            }
            DamageManager.damage(directTarget, player, directDamage);
            directTarget.setVelocity(new Vector(0, 0.85, 0));
        }

        World world = impact.getWorld();
        if (world != null) {
            for (Entity entity : world.getNearbyEntities(impact, state.radius, 3.2, state.radius)) {
                if (entity.equals(directTarget)) continue;
                if (EntityUtil.filterEntity(player, entity)) continue;
                LivingEntity target = (LivingEntity) entity;
                DamageManager.damage(target, player, splashDamage);
                Vector kb = target.getLocation().toVector().subtract(impact.toVector());
                if (kb.lengthSquared() < 0.01) kb = new Vector(1, 0, 0);
                target.setVelocity(kb.normalize().multiply(0.9).setY(0.65));
            }
        }

        // Authentic Wind-Burst Mace rebound bounce!
        Vector rebound = player.getLocation().getDirection().setY(0);
        if (rebound.lengthSquared() > 0.01) rebound.normalize().multiply(0.35);
        player.setVelocity(rebound.setY(0.88));
    }

    private void cleanupGlide(Player player) {
        ACTIVE_DIVES.remove(player.getUniqueId());
        if (player != null && player.isOnline()) {
            player.setGliding(false);
        }
    }

    // Keep gliding active during the dive even without a physical Elytra equipped
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onToggleGlide(EntityToggleGlideEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (!event.isGliding() && ACTIVE_DIVES.containsKey(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    // Left-clicking a target mid-dive immediately lands the Elytra Mace Smash!
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onMidAirStrike(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;
        Player player = (Player) event.getDamager();
        DiveState state = ACTIVE_DIVES.get(player.getUniqueId());
        if (state == null || state.smashed) return;
        executeElytraSmash(player, state, event.getEntity().getLocation().clone(), (LivingEntity) event.getEntity());
    }

    // Fallback Shift + Right-Click listener in case Wind Burst (R) isn't unlocked yet
    @EventHandler(priority = EventPriority.NORMAL)
    public void onShiftRightClickFallback(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (!player.isSneaking() || !TitanPassive.isHoldingMace(player)) return;

        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        if (!info.hasSkill() || !info.getSkill().hasAbility(this)) return;

        // If Wind Burst is unlocked, TitanWindBurst handles Shift+R cleanly via AbilityListener
        PlayerAbilityData windData = info.getAbilityData(AbilityManager.getAbility("wind_burst"));
        if (windData != null && !windData.isDisabled() && windData.getLevel() > 0) return;

        if (info.isInCooldown()) return;
        PlayerAbilityData myData = info.getAbilityData(this);
        if (myData == null || myData.isDisabled() || myData.getLevel() <= 0) return;

        double energy = getEnergy(info);
        if (info.getEnergy() < energy) {
            XSound.play(info.getSkill().getEnergy().getSoundNotEnough(), x -> x.forPlayers(player));
            return;
        }

        if (checkup(player) != null) {
            launchDive(new AbilityContext(player, info, this));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player)) return;
        UUID id = event.getEntity().getUniqueId();
        if (ACTIVE_DIVES.containsKey(id) || FALL_PROTECT.getIfPresent(id) != null) {
            event.setCancelled(true);
            if (!ACTIVE_DIVES.containsKey(id)) FALL_PROTECT.invalidate(id);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        ACTIVE_DIVES.remove(event.getPlayer().getUniqueId());
        FALL_PROTECT.invalidate(event.getPlayer().getUniqueId());
    }
}
