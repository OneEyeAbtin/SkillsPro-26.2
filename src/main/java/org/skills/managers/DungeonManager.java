package org.skills.managers;

import com.cryptomorin.xseries.XSound;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.scheduler.BukkitRunnable;
import org.skills.main.SkillsPro;
import org.skills.main.locale.MessageHandler;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * 5-Tier Ready-to-Play One Eye RPG Dungeon Arena Manager + Live BossBars + Mini-Bosses + /overworld!
 * - /dungeons -> List all 5 dungeons, mini-bosses, bosses, & Soul rewards
 * - /crypt    -> Tier 1: Crypt of Fallen Souls  (Mini: Death Knight [25] | Boss: Lich King [100])
 * - /citadel  -> Tier 2: Mordor Demon Citadel   (Mini: Nazgul Captain [40] | Boss: Balrog [150])
 * - /sanctum  -> Tier 3: Anor Londo Sanctum     (Mini: Silver Knight [55] | Boss: Seraph [250])
 * - /abyss    -> Tier 4: Abyssal Void Rift      (Mini: Void Stalker [75] | Boss: Void Leviathan [325])
 * - /inferno  -> Tier 5: Crimson Demon Throne   (Mini: Shadow Fiend [90] | Boss: Emperor Mundus [400])
 * - /overworld (/ow /leave) -> Instant safe return to Overworld spawn!
 */
public final class DungeonManager implements Listener {
    public static final String DUNGEON_WORLD = "oneeye_dungeons";

    private enum Tier {
        CRYPT("crypt", "&3&l☠ Crypt of Fallen Souls", 0, 64, 0, BarColor.BLUE,
                new String[]{"CryptSkeleton", "CryptZombie"},
                "CryptDeathKnight", "&3☠ Crypt Death Knight &8[&7Mini-Boss&8]",
                "CryptLichKing", "&3&l☠ Crypt Lich King &8[&bTier 1 Boss&8]",
                "1 Soul/mob • 25 Mini-Boss • 100 Boss"),
        CITADEL("citadel", "&4&l🔥 Mordor Demon Citadel", 500, 64, 0, BarColor.RED,
                new String[]{"MordorUruk", "CitadelPyromancer"},
                "NazgulCaptain", "&c🔥 Nazgûl Wraith Captain &8[&7Mini-Boss&8]",
                "BalrogOverlord", "&4&l🔥 Balrog of Mordor &8[&bTier 2 Boss&8]",
                "1 Soul/mob • 40 Mini-Boss • 150 Boss"),
        SANCTUM("sanctum", "&6&l✦ Anor Londo Sanctum", 1000, 64, 0, BarColor.YELLOW,
                new String[]{"SanctumKnight"},
                "SilverKnightExecutioner", "&6⚡ Silver Knight Executioner &8[&7Mini-Boss&8]",
                "FallenArchangel", "&6&l✦ Seraph of the Abyss &8[&bTier 3 Boss&8]",
                "2 Souls/mob • 55 Mini-Boss • 250 Boss"),
        ABYSS("abyss", "&5&l👁 Abyssal Void Rift", 1500, 64, 0, BarColor.PURPLE,
                new String[]{"VoidReaper", "AbyssalAcolyte"},
                "VoidStalkerSovereign", "&5👁 Void Stalker Sovereign &8[&7Mini-Boss&8]",
                "VoidLeviathan", "&5&l👁 Leviathan of the Void &8[&bTier 4 Boss&8]",
                "3 Souls/mob • 75 Mini-Boss • 325 Boss"),
        INFERNO("inferno", "&4&l👑 Crimson Demon Throne", 2000, 64, 0, BarColor.RED,
                new String[]{"HellbladeKnight", "InfernalWarlock"},
                "SpardaShadowFiend", "&c⚔ Sparda's Shadow Fiend &8[&7Mini-Boss&8]",
                "EmperorMundus", "&4&l👑 Demon Emperor Mundus &8[&bTier 5 Boss&8]",
                "4 Souls/mob • 90 Mini-Boss • 400 Boss");

        final String id, title, miniBossMob, miniBossTitle, bossMob, bossTitle, rewardLabel;
        final int cx, cy, cz;
        final BarColor barColor;
        final String[] waveMobs;

        Tier(String id, String title, int cx, int cy, int cz, BarColor barColor,
             String[] waveMobs, String miniBossMob, String miniBossTitle,
             String bossMob, String bossTitle, String rewardLabel) {
            this.id = id;
            this.title = title;
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.barColor = barColor;
            this.waveMobs = waveMobs;
            this.miniBossMob = miniBossMob;
            this.miniBossTitle = miniBossTitle;
            this.bossMob = bossMob;
            this.bossTitle = bossTitle;
            this.rewardLabel = rewardLabel;
        }
    }

    private static final class ActiveRun {
        final Tier tier;
        final Set<UUID> players = new HashSet<>();
        int wave = 0; // 1 = vanguard, 2 = mini-boss + guards, 3 = final boss
        int remainingMobs = 0;
        boolean finishing = false;
        BossBar bossBar = null;
        String currentBossLabel = null;

        ActiveRun(Tier tier) {
            this.tier = tier;
        }

        void clearBossBar() {
            if (bossBar != null) {
                bossBar.removeAll();
                bossBar = null;
            }
            currentBossLabel = null;
        }
    }

    private final Map<Tier, ActiveRun> activeRuns = new HashMap<>();
    private final Map<UUID, Tier> playerRun = new HashMap<>();
    private final Set<Tier> builtArenas = new HashSet<>();
    private World dungeonWorld = null;

    public DungeonManager() {
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), this::ensureDungeonWorld, 40L);
        // Live BossBar HP tracker every 5 ticks for every active Mini-Boss & Final Boss!
        Bukkit.getScheduler().runTaskTimer(SkillsPro.get(), this::tickBossBars, 40L, 5L);
    }

    private void tickBossBars() {
        World w = dungeonWorld;
        if (w == null || activeRuns.isEmpty()) return;

        for (ActiveRun run : activeRuns.values()) {
            if (run.wave < 2 || run.finishing || run.players.isEmpty()) {
                run.clearBossBar();
                continue;
            }

            // Locate highest max-HP living monster in this arena (the Mini-Boss or Final Boss!)
            Location center = new Location(w, run.tier.cx, run.tier.cy, run.tier.cz);
            LivingEntity boss = null;
            double bestMaxHp = 0;
            for (Entity e : w.getNearbyEntities(center, 26, 18, 26)) {
                if (!(e instanceof LivingEntity) || e instanceof Player) continue;
                LivingEntity le = (LivingEntity) e;
                if (le.isDead()) continue;
                AttributeInstance attr = le.getAttribute(Attribute.MAX_HEALTH);
                double maxHp = attr != null ? attr.getValue() : 20.0;
                if (maxHp >= 200.0 && maxHp > bestMaxHp) {
                    bestMaxHp = maxHp;
                    boss = le;
                }
            }

            if (boss == null) {
                run.clearBossBar();
                continue;
            }

            double curHp = Math.max(0.0, boss.getHealth());
            double prog = Math.min(1.0, Math.max(0.0, curHp / bestMaxHp));
            String label = run.currentBossLabel != null ? run.currentBossLabel : run.tier.bossTitle;
            String barTitle = MessageHandler.colorize(label + " &8| &c" + (int) Math.ceil(curHp) + "&7/&c" + (int) bestMaxHp + " HP");

            if (run.bossBar == null) {
                run.bossBar = Bukkit.createBossBar(barTitle, run.tier.barColor, BarStyle.SEGMENTED_10);
            } else {
                run.bossBar.setTitle(barTitle);
            }
            run.bossBar.setProgress(prog);

            for (UUID uid : run.players) {
                Player p = Bukkit.getPlayer(uid);
                if (p != null && p.isOnline() && !run.bossBar.getPlayers().contains(p)) {
                    run.bossBar.addPlayer(p);
                }
            }
        }
    }

    private World ensureDungeonWorld() {
        if (dungeonWorld != null && Bukkit.getWorld(DUNGEON_WORLD) != null) return dungeonWorld;
        World existing = Bukkit.getWorld(DUNGEON_WORLD);
        if (existing != null) {
            dungeonWorld = existing;
        } else {
            WorldCreator wc = new WorldCreator(DUNGEON_WORLD);
            wc.type(WorldType.FLAT);
            wc.generateStructures(false);
            wc.generator(new ChunkGenerator() {});
            dungeonWorld = wc.createWorld();
        }
        if (dungeonWorld != null) {
            dungeonWorld.setGameRule(GameRule.DO_MOB_SPAWNING, false);
            dungeonWorld.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
            dungeonWorld.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
            dungeonWorld.setGameRule(GameRule.KEEP_INVENTORY, true);
            dungeonWorld.setGameRule(GameRule.MOB_GRIEFING, false);
            dungeonWorld.setGameRule(GameRule.DO_FIRE_TICK, false);
            dungeonWorld.setTime(18000L);
        }
        return dungeonWorld;
    }

    private void ensureArenaBuilt(Tier tier) {
        if (builtArenas.contains(tier)) return;
        World w = ensureDungeonWorld();
        if (w == null) return;
        builtArenas.add(tier);

        if (w.getBlockAt(tier.cx, tier.cy - 1, tier.cz).getType() != Material.AIR) return;

        Material floorMain, floorAccent, wallMain, wallAccent, lightBlock, pillarBlock;
        switch (tier) {
            case CRYPT:
                floorMain = Material.DEEPSLATE_BRICKS;
                floorAccent = Material.CRACKED_DEEPSLATE_TILES;
                wallMain = Material.DEEPSLATE_TILES;
                wallAccent = Material.CHISELED_DEEPSLATE;
                lightBlock = Material.SOUL_LANTERN;
                pillarBlock = Material.POLISHED_DEEPSLATE;
                break;
            case CITADEL:
                floorMain = Material.POLISHED_BLACKSTONE_BRICKS;
                floorAccent = Material.MAGMA_BLOCK;
                wallMain = Material.BLACKSTONE;
                wallAccent = Material.GILDED_BLACKSTONE;
                lightBlock = Material.SHROOMLIGHT;
                pillarBlock = Material.POLISHED_BASALT;
                break;
            case SANCTUM:
                floorMain = Material.QUARTZ_BRICKS;
                floorAccent = Material.GOLD_BLOCK;
                wallMain = Material.SMOOTH_QUARTZ;
                wallAccent = Material.CHISELED_QUARTZ_BLOCK;
                lightBlock = Material.SEA_LANTERN;
                pillarBlock = Material.QUARTZ_PILLAR;
                break;
            case ABYSS:
                floorMain = Material.OBSIDIAN;
                floorAccent = Material.PURPUR_BLOCK;
                wallMain = Material.END_STONE_BRICKS;
                wallAccent = Material.CRYING_OBSIDIAN;
                lightBlock = Material.SEA_LANTERN;
                pillarBlock = Material.PURPUR_PILLAR;
                break;
            default: // INFERNO
                floorMain = Material.RED_NETHER_BRICKS;
                floorAccent = Material.CRYING_OBSIDIAN;
                wallMain = Material.NETHER_BRICKS;
                wallAccent = Material.GILDED_BLACKSTONE;
                lightBlock = Material.SHROOMLIGHT;
                pillarBlock = Material.CRIMSON_HYPHAE;
                break;
        }

        int r = 19;
        int wallH = 10;
        int cx = tier.cx, cy = tier.cy, cz = tier.cz;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > r + 0.5) continue;

                w.getBlockAt(cx + dx, cy - 2, cz + dz).setType(Material.BEDROCK, false);
                boolean ringAccent = (Math.abs(dist - 8.0) < 0.7 || Math.abs(dist - 14.5) < 0.7);
                Material floor = ringAccent ? floorAccent : floorMain;
                if (floor == Material.MAGMA_BLOCK && (Math.abs(dx) < 3 && Math.abs(dz) < 3)) floor = floorMain;
                w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(floor, false);

                for (int dy = 0; dy <= wallH; dy++) {
                    w.getBlockAt(cx + dx, cy + dy, cz + dz).setType(Material.AIR, false);
                }

                if (dist >= r - 0.8) {
                    for (int dy = 0; dy <= wallH; dy++) {
                        Material mat = (dy == 0 || dy == wallH || dy == 5) ? wallAccent : wallMain;
                        w.getBlockAt(cx + dx, cy + dy, cz + dz).setType(mat, false);
                    }
                    if ((dx + dz) % 5 == 0) {
                        w.getBlockAt(cx + dx, cy + 5, cz + dz).setType(lightBlock, false);
                    }
                }
            }
        }

        for (int i = 0; i < 8; i++) {
            double ang = (i * Math.PI * 2.0) / 8.0;
            int px = cx + (int) Math.round(Math.cos(ang) * 11.5);
            int pz = cz + (int) Math.round(Math.sin(ang) * 11.5);
            for (int dy = 0; dy <= wallH - 1; dy++) {
                w.getBlockAt(px, cy + dy, pz).setType(pillarBlock, false);
            }
            w.getBlockAt(px, cy + wallH, pz).setType(lightBlock, false);
        }

        w.getBlockAt(cx, cy - 1, cz).setType(lightBlock, false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String raw = event.getMessage().trim();
        if (!raw.startsWith("/")) return;
        String[] parts = raw.substring(1).split("\\s+");
        if (parts.length == 0) return;
        String cmd = parts[0].toLowerCase(Locale.ENGLISH);
        Player player = event.getPlayer();

        if (cmd.equals("overworld") || cmd.equals("ow") || cmd.equals("leave")) {
            event.setCancelled(true);
            teleportToOverworld(player);
            return;
        }
        if (cmd.equals("dungeons") || cmd.equals("dglist")) {
            event.setCancelled(true);
            sendDungeonMenu(player);
            return;
        }
        if (cmd.equals("crypt") || cmd.equals("playcrypt")) {
            event.setCancelled(true);
            joinDungeon(player, Tier.CRYPT);
            return;
        }
        if (cmd.equals("citadel") || cmd.equals("playcitadel")) {
            event.setCancelled(true);
            joinDungeon(player, Tier.CITADEL);
            return;
        }
        if (cmd.equals("sanctum") || cmd.equals("playsanctum")) {
            event.setCancelled(true);
            joinDungeon(player, Tier.SANCTUM);
            return;
        }
        if (cmd.equals("abyss") || cmd.equals("playabyss")) {
            event.setCancelled(true);
            joinDungeon(player, Tier.ABYSS);
            return;
        }
        if (cmd.equals("inferno") || cmd.equals("playinferno")) {
            event.setCancelled(true);
            joinDungeon(player, Tier.INFERNO);
        }
    }

    private void sendDungeonMenu(Player player) {
        player.sendMessage(MessageHandler.colorize("&8&m──────────&r &6&l✦ ONE EYE DUNGEONS ✦ &8&m──────────"));
        player.sendMessage(MessageHandler.colorize(" &3/crypt   &8— &fTier 1: Crypt of Fallen Souls &8(&b1/25/100 Souls&8)"));
        player.sendMessage(MessageHandler.colorize(" &c/citadel &8— &fTier 2: Mordor Demon Citadel &8(&b1/40/150 Souls&8)"));
        player.sendMessage(MessageHandler.colorize(" &6/sanctum &8— &fTier 3: Anor Londo Sanctum   &8(&b2/55/250 Souls&8)"));
        player.sendMessage(MessageHandler.colorize(" &5/abyss   &8— &fTier 4: Abyssal Void Rift    &8(&b3/75/325 Souls&8)"));
        player.sendMessage(MessageHandler.colorize(" &4/inferno &8— &fTier 5: Crimson Demon Throne &8(&b4/90/400 Souls&8)"));
        player.sendMessage(MessageHandler.colorize(" &a/overworld &8— &7Return instantly to Overworld spawn"));
        player.sendMessage(MessageHandler.colorize("&8&m──────────────────────────────────────────"));
    }

    public void teleportToOverworld(Player player) {
        removePlayerFromRun(player);

        World overworld = Bukkit.getWorld("world");
        if (overworld == null && !Bukkit.getWorlds().isEmpty()) {
            overworld = Bukkit.getWorlds().get(0);
        }
        if (overworld == null) {
            MessageHandler.sendPlayerMessage(player, "&cCould not find Overworld!");
            return;
        }

        Location spawn = overworld.getSpawnLocation().clone().add(0.5, 0.5, 0.5);
        player.teleport(spawn);
        player.setFallDistance(0f);
        XSound.ENTITY_ENDERMAN_TELEPORT.record().withVolume(0.7f).withPitch(1.2f).soundPlayer().forPlayers(player).play();
        MessageHandler.sendPlayerMessage(player, "&a✦ Returned safely to the &fOverworld&a!");
    }

    private void joinDungeon(Player player, Tier tier) {
        World w = ensureDungeonWorld();
        if (w == null) {
            MessageHandler.sendPlayerMessage(player, "&cDungeon world is still initializing — try again in 2 seconds!");
            return;
        }
        ensureArenaBuilt(tier);
        removePlayerFromRun(player);

        ActiveRun run = activeRuns.get(tier);
        boolean startNew = (run == null || run.finishing);
        if (startNew) {
            if (run != null) run.clearBossBar();
            clearArenaMobs(tier);
            run = new ActiveRun(tier);
            activeRuns.put(tier, run);
        }

        run.players.add(player.getUniqueId());
        playerRun.put(player.getUniqueId(), tier);

        Location entry = new Location(w, tier.cx + 0.5, tier.cy + 0.5, tier.cz + 14.0, 180f, 0f);
        player.teleport(entry);
        player.setFallDistance(0f);
        AttributeInstance maxHp = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHp != null) player.setHealth(maxHp.getValue());
        player.setFoodLevel(20);

        player.sendTitle(MessageHandler.colorize(tier.title), MessageHandler.colorize("&7" + tier.rewardLabel), 10, 45, 15);
        XSound.ENTITY_WITHER_SPAWN.record().withVolume(0.6f).withPitch(1.25f).soundPlayer().forPlayers(player).play();
        MessageHandler.sendPlayerMessage(player, "&6✦ Entered " + tier.title + "&6! Use &e/overworld &6anytime to leave.");

        if (startNew) {
            final ActiveRun startedRun = run;
            Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> spawnWave(startedRun, 1), 60L);
        }
    }

    private void spawnWave(ActiveRun run, int waveNum) {
        if (activeRuns.get(run.tier) != run || run.players.isEmpty()) {
            run.clearBossBar();
            activeRuns.remove(run.tier);
            return;
        }
        World w = ensureDungeonWorld();
        if (w == null) return;

        run.wave = waveNum;
        run.clearBossBar();
        Random rnd = new Random();
        int cx = run.tier.cx, cy = run.tier.cy, cz = run.tier.cz;

        if (waveNum == 1) {
            int count = 6;
            run.remainingMobs = count;
            broadcastToRun(run, "&e&l⚔ WAVE 1/3 — VANGUARD &8— &fDefeat all &c" + count + " &felite enemies!");
            for (int i = 0; i < count; i++) {
                double ang = (i * Math.PI * 2.0) / count;
                int sx = cx + (int) Math.round(Math.cos(ang) * (5 + rnd.nextInt(5)));
                int sz = cz + (int) Math.round(Math.sin(ang) * (5 + rnd.nextInt(5)));
                String mob = run.tier.waveMobs[i % run.tier.waveMobs.length];
                spawnMythicMob(mob, DUNGEON_WORLD, sx, cy + 1, sz);
            }
        } else if (waveNum == 2) {
            // Wave 2: MINI-BOSS + 4 Elite Guards!
            int guards = 4;
            run.remainingMobs = guards + 1;
            run.currentBossLabel = run.tier.miniBossTitle;
            broadcastToRun(run, "&6&l☠ WAVE 2/3 — MINI-BOSS &8— " + run.tier.miniBossTitle + " &f+ " + guards + " Guards!");
            for (UUID uid : run.players) {
                Player p = Bukkit.getPlayer(uid);
                if (p != null && p.isOnline()) {
                    p.sendTitle(MessageHandler.colorize("&6&l⚔ MINI-BOSS ⚔"), MessageHandler.colorize(run.tier.miniBossTitle), 10, 40, 15);
                    XSound.ENTITY_RAVAGER_ROAR.record().withVolume(0.8f).withPitch(0.95f).soundPlayer().forPlayers(p).play();
                }
            }
            spawnMythicMob(run.tier.miniBossMob, DUNGEON_WORLD, cx, cy + 1, cz - 4);
            for (int i = 0; i < guards; i++) {
                double ang = (i * Math.PI * 2.0) / guards;
                int sx = cx + (int) Math.round(Math.cos(ang) * 7.0);
                int sz = cz + (int) Math.round(Math.sin(ang) * 7.0);
                String mob = run.tier.waveMobs[i % run.tier.waveMobs.length];
                spawnMythicMob(mob, DUNGEON_WORLD, sx, cy + 1, sz);
            }
        } else {
            // Wave 3: FINAL BOSS!
            run.remainingMobs = 1;
            run.currentBossLabel = run.tier.bossTitle;
            broadcastToRun(run, "&4&l☠ FINAL BOSS &8— " + run.tier.bossTitle + " &chas awakened!");
            for (UUID uid : run.players) {
                Player p = Bukkit.getPlayer(uid);
                if (p != null && p.isOnline()) {
                    p.sendTitle(MessageHandler.colorize("&4&l☠ FINAL BOSS ☠"), MessageHandler.colorize(run.tier.bossTitle), 10, 50, 15);
                    XSound.ENTITY_ENDER_DRAGON_GROWL.record().withVolume(0.9f).withPitch(0.8f).soundPlayer().forPlayers(p).play();
                }
            }
            spawnMythicMob(run.tier.bossMob, DUNGEON_WORLD, cx, cy + 1, cz - 5);
        }
    }

    private void spawnMythicMob(String mobId, String worldName, int x, int y, int z) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                "mm mobs spawn " + mobId + " 1 " + worldName + "," + x + "," + y + "," + z);
    }

    private void clearArenaMobs(Tier tier) {
        World w = ensureDungeonWorld();
        if (w == null) return;
        Location c = new Location(w, tier.cx, tier.cy, tier.cz);
        for (Entity e : w.getNearbyEntities(c, 28, 20, 28)) {
            if (e instanceof LivingEntity && !(e instanceof Player)) {
                e.remove();
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDungeonMobDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead instanceof Player) return;
        if (!DUNGEON_WORLD.equals(dead.getWorld().getName())) return;

        Location loc = dead.getLocation();
        Tier matched = null;
        for (Tier t : Tier.values()) {
            if (Math.abs(loc.getX() - t.cx) <= 28 && Math.abs(loc.getZ() - t.cz) <= 28) {
                matched = t;
                break;
            }
        }
        if (matched == null) return;

        ActiveRun run = activeRuns.get(matched);
        if (run == null || run.finishing) return;

        // Ignore extra summoned minions (e.g. boss summons) when counting wave completion by checking remaining alive mobs in arena!
        Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> {
            if (activeRuns.get(run.tier) != run || run.finishing) return;
            World w = ensureDungeonWorld();
            if (w == null) return;
            Location c = new Location(w, run.tier.cx, run.tier.cy, run.tier.cz);
            int alive = 0;
            for (Entity e : w.getNearbyEntities(c, 26, 18, 26)) {
                if (e instanceof LivingEntity && !(e instanceof Player) && !e.isDead()) {
                    alive++;
                }
            }
            run.remainingMobs = alive;
            if (alive > 0) {
                for (UUID uid : run.players) {
                    Player p = Bukkit.getPlayer(uid);
                    if (p != null && p.isOnline()) {
                        p.sendActionBar(MessageHandler.colorize("&6Wave " + run.wave + "/3 &8| &c" + alive + " &7enemies remaining"));
                    }
                }
                return;
            }

            run.clearBossBar();
            if (run.wave == 1) {
                broadcastToRun(run, "&a✦ Wave 1 cleared! &6Mini-Boss spawns in 4 seconds...");
                Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> spawnWave(run, 2), 80L);
            } else if (run.wave == 2) {
                broadcastToRun(run, "&a✦ Mini-Boss defeated! &4Final Boss awakens in 4 seconds...");
                Bukkit.getScheduler().runTaskLater(SkillsPro.get(), () -> spawnWave(run, 3), 80L);
            } else if (run.wave == 3) {
                run.finishing = true;
                broadcastToRun(run, "&6&l✦ DUNGEON CLEARED! &aRun &e/" + run.tier.id + " &ato run again, or &e/overworld &ato return!");
                for (UUID uid : run.players) {
                    Player p = Bukkit.getPlayer(uid);
                    if (p != null && p.isOnline()) {
                        p.sendTitle(MessageHandler.colorize("&6&l✦ VICTORY ✦"), MessageHandler.colorize("&aDungeon Cleared! Returning in 15s..."), 10, 60, 15);
                        XSound.UI_TOAST_CHALLENGE_COMPLETE.record().withVolume(0.9f).withPitch(1.0f).soundPlayer().forPlayers(p).play();
                    }
                }
                final Tier doneTier = run.tier;
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        ActiveRun cur = activeRuns.get(doneTier);
                        if (cur != run) return;
                        for (UUID uid : new HashSet<>(run.players)) {
                            Player p = Bukkit.getPlayer(uid);
                            if (p != null && p.isOnline() && DUNGEON_WORLD.equals(p.getWorld().getName())) {
                                teleportToOverworld(p);
                            }
                        }
                        run.clearBossBar();
                        activeRuns.remove(doneTier);
                    }
                }.runTaskLater(SkillsPro.get(), 300L);
            }
        }, 2L);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDungeonDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (DUNGEON_WORLD.equals(player.getWorld().getName())) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            event.setKeepLevel(true);
            event.setDroppedExp(0);
            removePlayerFromRun(player);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (DUNGEON_WORLD.equals(event.getBlock().getWorld().getName()) && !event.getPlayer().isOp()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (DUNGEON_WORLD.equals(event.getBlock().getWorld().getName()) && !event.getPlayer().isOp()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removePlayerFromRun(event.getPlayer());
    }

    private void removePlayerFromRun(Player player) {
        Tier t = playerRun.remove(player.getUniqueId());
        if (t == null) return;
        ActiveRun run = activeRuns.get(t);
        if (run != null) {
            run.players.remove(player.getUniqueId());
            if (run.bossBar != null) run.bossBar.removePlayer(player);
            if (run.players.isEmpty()) {
                run.clearBossBar();
                activeRuns.remove(t);
                clearArenaMobs(t);
            }
        }
    }

    private void broadcastToRun(ActiveRun run, String msg) {
        String colored = MessageHandler.colorize(msg);
        for (UUID uid : run.players) {
            Player p = Bukkit.getPlayer(uid);
            if (p != null && p.isOnline()) p.sendMessage(colored);
        }
    }
}
