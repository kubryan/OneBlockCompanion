package com.oneblockcompanion;

import com.oneblockcompanion.commands.OneBlockCommand;
import com.oneblockcompanion.database.DatabaseInitializer;
import com.oneblockcompanion.database.DatabaseManager;
import com.oneblockcompanion.database.PlayerDataRepository;
import com.oneblockcompanion.database.model.PlayerData;
import com.oneblockcompanion.integration.IJAMinecraftAdapter;
import com.oneblockcompanion.utils.StatusDisplayManager;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

public final class OneBlockCompanion extends JavaPlugin implements Listener {

    private IJAMinecraftAdapter adapter;
    private StatusDisplayManager displayManager;
    private DatabaseManager dbManager;
    private PlayerDataRepository playerRepo;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();

        // 1. 實例化 Manager
        this.dbManager = new DatabaseManager(this);
        this.playerRepo = new PlayerDataRepository(dbManager);
        DatabaseInitializer initializer = new DatabaseInitializer(dbManager);

        // 2. 發起非同步初始化
        initializer.initializeAsync().thenAccept(v -> {
            // 初始化成功，切回主執行緒啟動其他功能
            Bukkit.getScheduler().runTask(this, () -> {
                setupFeatures();
                getLogger().info("SQLite 資料庫已載入。");
                getLogger().info("OneBlockCompanion (Phase 1) 已啟用。");
            });
        }).exceptionally(ex -> {
            // 初始化失敗，切回主執行緒卸載插件
            Bukkit.getScheduler().runTask(this, () -> {
                getLogger().severe("無法初始化資料庫: " + ex.getMessage());
                getServer().getPluginManager().disablePlugin(this);
            });
            return null;
        });
    }

    private void setupFeatures() {
        // 初始化原版整合與 UI
        this.adapter = new IJAMinecraftAdapter(getLogger(), getConfig());
        long refreshTicks = getConfig().getLong("sidebar.refresh-interval-ticks", 2L);
        this.displayManager = new StatusDisplayManager(this, adapter, refreshTicks);
        if (getConfig().getBoolean("sidebar.enabled", true)) {
            displayManager.start();
        }

        // 註冊指令
        var command = getCommand("obc");
        if (command != null) {
            command.setExecutor(new OneBlockCommand(adapter, displayManager));
        }

        // 註冊事件
        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onJoin(PlayerJoinEvent event) {
                UUID uuid = event.getPlayer().getUniqueId();
                long now = System.currentTimeMillis();

                playerRepo.getPlayerData(uuid).thenCompose(opt -> {
                    if (opt.isPresent()) {
                        return playerRepo.savePlayerData(opt.get().withLastLogin(now));
                    } else {
                        return playerRepo.savePlayerData(new PlayerData(uuid, now, now, 0, now, now));
                    }
                }).exceptionally(ex -> {
                    getLogger().severe("更新玩家 " + uuid + " 登入資料失敗: " + ex.getMessage());
                    return null;
                });
            }

            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                if (displayManager != null) displayManager.onPlayerQuit(event.getPlayer());
            }
        }, this);
    }

    @Override
    public void onDisable() {
        if (displayManager != null) {
            displayManager.cleanupAll();
        }
        if (dbManager != null) {
            dbManager.shutdown();
        }
        getLogger().info("OneBlockCompanion 已停用。");
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (displayManager != null) {
            displayManager.onPlayerQuit(event.getPlayer());
        }
    }
}