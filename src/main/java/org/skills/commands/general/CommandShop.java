package org.skills.commands.general;

import com.cryptomorin.xseries.XSound;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.skills.commands.SkillsCommand;
import org.skills.commands.TabCompleteManager;
import org.skills.data.managers.SkilledPlayer;
import org.skills.gui.GUIParser;
import org.skills.gui.InteractiveGUI;
import org.skills.main.locale.MessageHandler;
import org.skills.main.locale.SkillsLang;
import org.skills.managers.MythicArmorSetManager;
import org.skills.services.manager.ServiceHandler;
import org.skills.utils.MathUtils;
import org.skills.utils.SkillsItemTag;

import java.util.List;

public class CommandShop extends SkillsCommand {
    public CommandShop() {
        super("shop", SkillsLang.COMMAND_SHOP_DESCRIPTION, "magic", "magicshop");
    }

    @Override
    public void runCommand(@NonNull CommandSender sender, @NonNull String[] args) {
        if (!(sender instanceof Player)) {
            SkillsLang.PLAYERS_ONLY.sendMessage(sender);
            return;
        }
        Player player = (Player) sender;

        if (args.length > 0 && args[0].equalsIgnoreCase("give")) {
            if (!player.hasPermission("skills.command.shop.give")) {
                SkillsLang.COMMAND_SHOP_GIVE_PERMISSION.sendMessage(player);
                return;
            }

            if (args.length < 2) {
                SkillsLang.COMMAND_SHOP_GIVE_USAGE.sendMessage(player);
                return;
            }

            Player target = null;
            int amount = 1;
            if (args.length > 2) {
                try {
                    amount = Integer.parseInt(args[2]);
                } catch (NumberFormatException ex) {
                    target = Bukkit.getPlayer(args[2]);
                    if (target == null) {
                        SkillsLang.COMMAND_SHOP_GIVE_USAGE.sendMessage(player);
                        return;
                    }
                }
            }

            if (target == null && args.length > 3) {
                target = Bukkit.getPlayer(args[3]);
                if (target == null) {
                    SkillsLang.PLAYER_NOT_FOUND.sendMessage(player);
                    return;
                }
            }
            if (target == null) target = player;

            String type = args[1];
            ConfigurationSection section = plugin.getConfig().getConfigurationSection("skills-items." + type);
            if (section == null) {
                SkillsLang.COMMAND_SHOP_GIVE_INVALID_TYPE.sendMessage(player, "%type%", args[1]);
                return;
            }

            List<String> commands = section.getStringList("commands");
            boolean hasCommands = commands != null && !commands.isEmpty();
            if (hasCommands) {
                for (int i = 0; i < amount; i++) {
                    for (String cmd : commands) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", target.getName()));
                    }
                }
                if (!section.getBoolean("give-item", false)) return;
            }

            ItemStack item = GUIParser.deserializeItem("Failed to parse skill item: " + type, section);
            item.setAmount(amount);
            item = buildShopItem(item, section);

            if (target.getInventory().firstEmpty() > -1) target.getInventory().addItem(item);
            else target.getWorld().dropItemNaturally(target.getLocation(), item);
            return;
        }

        if (args.length > 0 && (args[0].equalsIgnoreCase("armor") || args[0].equalsIgnoreCase("elite") || args[0].equalsIgnoreCase("2"))) {
            openShopPage(player, "shop_armor");
            return;
        }

        openShopPage(player, "shop");
    }

    private void openShopPage(Player player, String guiName) {
        SkilledPlayer info = SkilledPlayer.getSkilledPlayer(player);
        InteractiveGUI gui = GUIParser.parseOption(player, guiName);
        if (gui == null) {
            MessageHandler.sendPlayerMessage(player, "&cShop page '&e" + guiName + "&c' could not be loaded.");
            return;
        }

        for (String holder : gui.getHolders()) {
            if (holder.equals("page-armor")) {
                gui.push(holder, () -> {
                    XSound.ITEM_BOOK_PAGE_TURN.record().soundPlayer().forPlayers(player).play();
                    openShopPage(player, "shop_armor");
                });
                continue;
            }
            if (holder.equals("page-weapons")) {
                gui.push(holder, () -> {
                    XSound.ITEM_BOOK_PAGE_TURN.record().soundPlayer().forPlayers(player).play();
                    openShopPage(player, "shop");
                });
                continue;
            }
            if (holder.startsWith("slot-armor")) {
                gui.push(holder, () -> {
                    XSound.BLOCK_NOTE_BLOCK_PLING.record().withPitch(0.75f).soundPlayer().forPlayers(player).play();
                    MessageHandler.sendPlayerMessage(player, "&d✦ &7This custom Mythic Armor piece is currently being forged!");
                });
                continue;
            }
            if (!holder.startsWith("sell")) continue;

            gui.push(holder, () -> {
                ConfigurationSection guiSection = gui.getOptionsSection().getConfigurationSection(holder);
                String type = guiSection.getString("skills-item");
                ConfigurationSection section = plugin.getConfig().getConfigurationSection("skills-items." + type);
                if (section == null) {
                    MessageHandler.sendConsolePluginMessage("&4Unable to find skills item specified in &e" + holder + " &4option with type&8: &e" + type);
                    return;
                }

                String costScaling = section.getString("cost");
                int cost = (int) MathUtils.evaluateEquation(ServiceHandler.translatePlaceholders(player, costScaling));

                if (info.getSouls() < cost) {
                    SkillsLang.SKILLS_ITEM_COST.sendMessage(player, "%cost%", cost);
                    XSound.BLOCK_NOTE_BLOCK_BASS.record().soundPlayer().forPlayers(player).play();
                    return;
                }

                Inventory inv = player.getInventory();
                int free = inv.firstEmpty();
                if (free < 0) {
                    MessageHandler.sendPlayerMessage(player, "&cYour inventory is full! Free up a slot first.");
                    XSound.BLOCK_NOTE_BLOCK_BASS.record().soundPlayer().forPlayers(player).play();
                    return;
                }

                info.addSouls(-cost);

                // Support ItemsAdder / custom console commands (e.g. "iagive %player% pack:armor 1")
                List<String> commands = section.getStringList("commands");
                boolean hasCommands = commands != null && !commands.isEmpty();
                if (hasCommands) {
                    for (String cmd : commands) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", player.getName()));
                    }
                    XSound.ENTITY_PLAYER_LEVELUP.record().withPitch(1.3f).soundPlayer().forPlayers(player).play();
                    if (!section.getBoolean("give-item", false)) return;
                }

                ItemStack item = GUIParser.deserializeItem("Failed to parse skill item: " + holder, section);
                item = buildShopItem(item, section);
                inv.addItem(item);
            });
        }

        gui.setRest();
        gui.openInventory(player);
    }

    private static ItemStack buildShopItem(ItemStack item, ConfigurationSection section) {
        ItemStack tagged = SkillsItemTag.set(item, section.getString("skills-item-type"));
        MythicArmorSetManager.applyTrimIfMissing(tagged);
        return tagged;
    }

    @Override
    public String[] tabComplete(@NonNull CommandSender sender, @NonNull String[] args) {
        if (args.length == 1) {
            if (sender.hasPermission("skills.command.shop.give")) return new String[]{"give", "elite", "armor"};
            return new String[]{"elite", "armor"};
        }
        if (sender.hasPermission("skills.command.shop.give") && args[0].equalsIgnoreCase("give")) {
            if (args.length == 2) return TabCompleteManager.getSuggestions(
                    plugin.getConfig().getConfigurationSection("skills-items").getKeys(false).toArray(new String[0]), args[1]);
            if (args.length == 3) return null;
            if (args.length == 4) return new String[]{"<amount>"};
        }
        return new String[0];
    }
}
