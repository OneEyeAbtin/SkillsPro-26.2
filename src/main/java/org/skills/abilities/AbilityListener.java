package org.skills.abilities;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.XTag;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.skills.api.events.CustomHudChangeEvent;
import org.skills.data.managers.PlayerAbilityData;
import org.skills.data.managers.SkilledPlayer;
import org.skills.main.SLogger;
import org.skills.main.SkillsConfig;
import org.skills.main.SkillsPro;
import org.skills.main.locale.MessageHandler;
import org.skills.managers.MythicArmorSetManager;
import org.skills.managers.MythicWeaponAuraManager;
import org.skills.managers.resurrect.LastBreath;
import org.skills.services.manager.ServiceHandler;
import org.skills.types.SkillScaling;
import org.skills.utils.LocationUtils;
import org.skills.utils.SkillsItemTag;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class AbilityListener implements Listener {
    protected static final Cache<UUID, List<KeyBinding>> ACTIVATIONS = CacheBuilder.newBuilder()
            .expireAfterAccess(1600, TimeUnit.MILLISECONDS).build();

    private static final Map<UUID, Long> LAST_COMBO_STEP = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_LEFT_CLICK = new ConcurrentHashMap<>();
    private static boolean spearPacketRegistered = false;
    private static volatile Method cachedActionGetter = null;

    public AbilityListener() {
        Bukkit.getScheduler().runTask(SkillsPro.get(), AbilityListener::registerSpearStabHook);
    }

    /**
     * Minecraft 26.2 Spears (PIERCING_WEAPON) send ServerboundPlayerActionPacket(Action.STAB) on left-click
     * and return early in Purpur without firing PlayerInteractEvent(LEFT_CLICK_AIR).
     * Hook PacketType.Play.Client.BLOCK_DIG via ProtocolLib to route Spear left-clicks into SkillsPro combos!
     */
    private static void registerSpearStabHook() {
        if (spearPacketRegistered) return;
        if (!Bukkit.getPluginManager().isPluginEnabled("ProtocolLib")) return;
        spearPacketRegistered = true;
        try {
            ProtocolLibrary.getProtocolManager().addPacketListener(
                    new PacketAdapter(SkillsPro.get(), ListenerPriority.NORMAL, PacketType.Play.Client.BLOCK_DIG) {
                        @Override
                        public void onPacketReceiving(PacketEvent event) {
                            Object handle = event.getPacket().getHandle();
                            if (handle == null) return;
                            try {
                                Method getter = cachedActionGetter;
                                if (getter == null) {
                                    for (Method m : handle.getClass().getMethods()) {
                                        if (m.getParameterCount() == 0 && m.getReturnType().isEnum()
                                                && m.getReturnType().getSimpleName().equals("Action")) {
                                            getter = m;
                                            cachedActionGetter = m;
                                            break;
                                        }
                                    }
                                }
                                if (getter == null) return;
                                Object actionObj = getter.invoke(handle);
                                if (actionObj instanceof Enum && "STAB".equals(((Enum<?>) actionObj).name())) {
                                    Player player = event.getPlayer();
                                    Bukkit.getScheduler().runTask(SkillsPro.get(), () -> {
                                        if (!player.isOnline()) return;
                                        ItemStack main = player.getInventory().getItemInMainHand();
                                        if (main == null || !main.getType().name().endsWith("_SPEAR")) return;
                                        long now = System.currentTimeMillis();
                                        Long prev = LAST_LEFT_CLICK.put(player.getUniqueId(), now);
                                        if (prev != null && (now - prev) < 55L) return;
                                        if (player.isSneaking() && org.skills.abilities.dragoon.DragoonLightningLunge.tryShiftLeftClick(player, main)) {
                                            ACTIVATIONS.invalidate(player.getUniqueId());
                                            return;
                                        }
                                        activate(player, KeyBinding.LEFT_CLICK, main);
                                    });
                                }
                            } catch (Throwable ignored) {
                            }
                        }
                    }
            );
            MessageHandler.sendConsolePluginMessage("&2Hooked Minecraft 26.2 Spear STAB packet via ProtocolLib.");
        } catch (Throwable ex) {
            MessageHandler.sendConsolePluginMessage("&cFailed to hook Spear STAB packet: " + ex.getMessage());
        }
    }

    private static boolean keyBindingMatches(KeyBinding[] original, List<KeyBinding> current) {
        if (original.length < current.size()) return false;
        for (int i = 0; i < current.size(); i++) {
            if (original[i] != current.get(i)) return false;
        }
        return true;
    }

    private static boolean activate(Player player, KeyBinding action) {
        return activate(player, action, player.getInventory().getItemInMainHand());
    }

    private static boolean activate(Player player, KeyBinding action, ItemStack activeItem) {
        if (player.getGameMode() == GameMode.CREATIVE && !player.hasPermission("skills.use-creative")) return false;
        if (SkillsConfig.isInDisabledWorld(player.getLocation())) return false;
        if (SkillsConfig.LAST_BREATH_ENABLED.getBoolean() && LastBreath.isLastBreaths(player)) return false;

        SLogger debugging = new SLogger();
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        if (!info.hasSkill()) {
            debugging.add("Player has no skill").show();
            return false;
        }
        if (info.isActiveReady()) {
            debugging.add("Player has no active ready abilities.").show();
            return false;
        }

        ItemStack item = (activeItem != null) ? activeItem : player.getInventory().getItemInMainHand();
        boolean isSpear = item != null && item.getType().name().endsWith("_SPEAR");
        long comboWindowMs = isSpear ? 1500L : Math.max(650L, SkillsConfig.SKILL_ACTIVATION_TIME.getInt());
        long nowMs = System.currentTimeMillis();
        Long lastStep = LAST_COMBO_STEP.get(player.getUniqueId());
        // Q (DROP) is always a standalone instant trigger — clear any leftover L/R prefix so mid-combat Q never gets eaten!
        if (action == KeyBinding.DROP || (lastStep != null && (nowMs - lastStep) > comboWindowMs)) {
            ACTIVATIONS.invalidate(player.getUniqueId());
        }

        ActiveAbility ability = null;
        List<KeyBinding> keys = ACTIVATIONS.getIfPresent(player.getUniqueId());
        if (keys == null) {
            // Sneaking at the beginning doesn't work for abilities that need it internally.
            if (action == KeyBinding.SNEAK) return false;
            ACTIVATIONS.put(player.getUniqueId(), keys = new ArrayList<>(4));
        }

        keys.add(action);
        LAST_COMBO_STEP.put(player.getUniqueId(), nowMs);
        debugging.add("Current key combinations: " + keys);

        for (Ability abs : info.getSkill().getAbilities()) {
            if (abs.isPassive()) continue;

            ActiveAbility activeAb = (ActiveAbility) abs;
            PlayerAbilityData data = info.getAbilityData(activeAb);

            if (data.isDisabled()) continue;
            if (data.getLevel() <= 0) continue;
            if (!activeAb.isWeaponAllowed(info, item)) continue;
            KeyBinding[] activation = data.getKeyBinding() != null ?
                    data.getKeyBinding() : activeAb.getActivationKey(info);

            if (!keyBindingMatches(activation, keys)) continue;

            // That's the ability we're looking for.
            if (keys.size() == activation.length) {
                ability = activeAb;
                break;
            }

            debugging.add("No skill was found with the given key binding combinations.").show();
            return true;
        }

        ACTIVATIONS.invalidate(player.getUniqueId());
        LAST_COMBO_STEP.remove(player.getUniqueId());
        if (ability == null) {
            debugging.add("No skill was found with the given key binding combinations.").show();
            return false;
        }

        debugging.add("Ability: " + ability.name);
        if (ability.isPvPBased() && SkillsConfig.DISABLE_ABILITIES_IN_REGIONS.getBoolean() && ServiceHandler.isPvPOff(player)) {
            debugging.add("Ability cannot be used in disabled worldguard regions.").show();
            return false;
        }

        // Cooldown
        if (info.isInCooldown()) {
            debugging.add("Ability is in cooldown.").show();
            XSound.BLOCK_NOTE_BLOCK_BASS.record().soundPlayer().forPlayers(player).play();
            return true;
        }

        // Energy
        double energy = ability.getEnergy(info);
        if (info.getEnergy() < energy) {
            debugging.add("Not enough energy for ability: " + info.getEnergy() + " < " + energy).show();
            XSound.play(info.getSkill().getEnergy().getSoundNotEnough(), x -> x.forPlayers(player));
            return true;
        }

        String ready = ability.getAbilityReady(info);
        if (info.showReadyMessage() && ready != null) ability.sendMessage(player, ready);
        if (!info.setActiveReady(ability, true)) {
            debugging.add("Ability is not actively ready.").show();
            return true;
        }
        CustomHudChangeEvent.call(player);
        info.setLastAbilityUsed(ability);

        // Activate instantly if that's what the active requires
        if (ability instanceof InstantActiveAbility) {
            if (ability.checkup(player) != null) {
                InstantActiveAbility instantActiveAbility = (InstantActiveAbility) ability;
                AbilityContext context = new AbilityContext(player, info, instantActiveAbility);
                instantActiveAbility.useSkill(context);
            }
            debugging.add("Ability has been instantly activated.").show();
            return true;
        }

        ParticleDisplay display = ParticleDisplay
                .of(XParticle.of(SkillsConfig.READY_PARTICLE_PARTICLE.getString()).orElse(XParticle.DUST))
                .withLocation(player.getLocation());
        display.count = (int) SkillsConfig.READY_PARTICLE_COUNT.eval(info, ability);
        double offset = SkillsConfig.READY_PARTICLE_OFFSET.eval(info, ability);
        display.offset(offset, offset, offset);
        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                display.spawn(LocationUtils.getHandLocation(player, true));
                if (!info.isActiveReady()) cancel();
            }
        }.runTaskTimerAsynchronously(SkillsPro.get(), 0L, 1L);

        // Un-ready the active if the player doesn't do anything with it
        XSound.ITEM_ARMOR_EQUIP_DIAMOND.play(player);
        ActiveAbility finalAb = ability;
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            task.cancel();
            if (!player.isOnline()) return;
            if (info.setActiveReady(finalAb, false)) {
                String idle = finalAb.getAbilityIdle(info);
                if (info.showReadyMessage() && idle != null) player.sendMessage(idle);
                XSound.ITEM_ARMOR_EQUIP_CHAIN.play(player);
            }
        }, ability.getIdle(info) * 20L);
        debugging.add("Ability requires activation by hitting a target.").show();
        return true;
    }

    @EventHandler
    public void onSneakActivate(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (player.isSneaking()) activate(player, KeyBinding.SNEAK);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwordMove(InventoryPickupItemEvent event) {
        if (Ability.isSkillEntity(event.getItem())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQ(PlayerDropItemEvent event) {
        ItemStack dropped = event.getItemDrop().getItemStack();
        boolean isProtected = MythicWeaponAuraManager.resolveWeapon(dropped) != null
                || MythicArmorSetManager.resolveArmor(dropped) != null;

        MythicWeaponAuraManager.setPendingItem(dropped);
        try {
            if (activate(event.getPlayer(), KeyBinding.DROP, dropped)) {
                event.setCancelled(true);
            }
        } finally {
            MythicWeaponAuraManager.clearPendingItem();
        }

        // Special Mythic Class Weapons & Elite Armor pieces can NEVER be dropped on the ground!
        if (isProtected) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMythicInventoryDrop(InventoryClickEvent event) {
        ClickType click = event.getClick();
        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            ItemStack cur = event.getCurrentItem();
            if (MythicWeaponAuraManager.resolveWeapon(cur) != null
                    || MythicArmorSetManager.resolveArmor(cur) != null) {
                event.setCancelled(true);
            }
            return;
        }
        if (event.getSlotType() == InventoryType.SlotType.OUTSIDE || event.getRawSlot() == -999) {
            ItemStack cursor = event.getCursor();
            if (MythicWeaponAuraManager.resolveWeapon(cursor) != null
                    || MythicArmorSetManager.resolveArmor(cursor) != null) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onF(PlayerSwapHandItemsEvent event) {
        ItemStack swappedFromMain = event.getOffHandItem();
        if (swappedFromMain == null || swappedFromMain.getType().isAir()) {
            swappedFromMain = event.getPlayer().getInventory().getItemInMainHand();
        }
        MythicWeaponAuraManager.setPendingItem(swappedFromMain);
        try {
            if (activate(event.getPlayer(), KeyBinding.SWITCH, swappedFromMain)) event.setCancelled(true);
        } finally {
            MythicWeaponAuraManager.clearPendingItem();
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onDisposablePlayerHandler(PlayerQuitEvent event) {
        int id = event.getPlayer().getEntityId();
        LAST_LEFT_CLICK.remove(event.getPlayer().getUniqueId());
        LAST_COMBO_STEP.remove(event.getPlayer().getUniqueId());

        disposeTasks(event.getPlayer());
        for (Set<Integer> set : Ability.DISPOSABLE_ENTITIES_SET) set.remove(id);
        for (Map<Integer, ?> map : Ability.DISPOSABLE_ENTITIES_MAP) map.remove(id);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        disposeTasks(event.getEntity());
    }

    static void disposeTasks(Player player) {
        List<BukkitTask> disposableTasks = Ability.DISPOSABLE_TASKS.remove(player.getEntityId());
        if (disposableTasks != null) disposableTasks.forEach(BukkitTask::cancel);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onSkillDamageCap(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        Player player = (Player) event.getDamager();
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        double cap = info.getScaling(SkillScaling.DAMAGE_CAP);
        if (cap == 0) return;

        if (event.getFinalDamage() > cap) event.setDamage(cap);
    }

    @EventHandler
    public void onSkillActivate(PlayerInteractEvent event) {
        if (event.getHand() == EquipmentSlot.OFF_HAND) return;
        Action action = event.getAction();
        if (action == Action.PHYSICAL) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item != null) {
            try {
                SkillsItemTag.get(item);
            } catch (Exception ex) {
                MessageHandler.sendConsolePluginMessage("&cA NBT error has occurred! Please report this to the developer.");
                throw new RuntimeException(ex);
            }

            Material type = item.getType();
            boolean isRightClick = (action == Action.RIGHT_CLICK_BLOCK || action == Action.RIGHT_CLICK_AIR);

            // Don't activate abilities if the player is trying to eat.
            if (isRightClick && type.isEdible()) return;

            // Check if your item in hand is blacklisted
            try {
                XMaterial mat = XMaterial.matchXMaterial(item);
                if (XTag.anyMatchString(mat, SkillsConfig.PREVENT_ACTIVATION_ITEMS.getStringList())) return;
            } catch (IllegalArgumentException ignored) {
            }

            // If you're trying to place/break blocks, ignore.
            if (action == Action.RIGHT_CLICK_BLOCK) {
                Block clicked = event.getClickedBlock();
                if (item.getType().isBlock()) return;
                try {
                    if (clicked != null && XTag.anyMatchString(XMaterial.matchXMaterial(clicked.getType()), SkillsConfig.PREVENT_ACTIVATION_BLOCKS.getStringList()))
                        return;
                } catch (IllegalArgumentException ignored) {
                }
            }

            boolean isLeftClick = (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK);
            if (isLeftClick) {
                long now = System.currentTimeMillis();
                Long prev = LAST_LEFT_CLICK.put(player.getUniqueId(), now);
                if (prev != null && (now - prev) < 55L) return;
                if (player.isSneaking() && type.name().endsWith("_SPEAR")
                        && org.skills.abilities.dragoon.DragoonLightningLunge.tryShiftLeftClick(player, item)) {
                    ACTIVATIONS.invalidate(player.getUniqueId());
                    return;
                }
            }

            KeyBinding activationAction = isLeftClick ? KeyBinding.LEFT_CLICK : KeyBinding.RIGHT_CLICK;
            boolean activated = activate(player, activationAction, item);

            // Prevent vanilla Trident charge/throw animation for Rei & Spear of Longinus
            if (isRightClick && type == Material.TRIDENT) {
                SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
                boolean isRei = info.hasSkill() && "Rei".equalsIgnoreCase(info.getSkillName());
                boolean isLonginus = "WEAPON_REI".equals(MythicWeaponAuraManager.resolveWeapon(item));
                if (isRei || isLonginus) {
                    event.setUseItemInHand(Event.Result.DENY);
                    event.setCancelled(true);
                }
            }

            // Prevent vanilla Spear right-click charge animation when Dragoon fires a Spear ability
            if (isRightClick && activated && type.name().endsWith("_SPEAR")) {
                event.setUseItemInHand(Event.Result.DENY);
                event.setCancelled(true);
            }
        }
    }
}
