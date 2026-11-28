package com.oneblockcompanion;

import com.oneblockcompanion.commands.OneBlockCommand;
import com.oneblockcompanion.database.DatabaseInitializer;
import com.oneblockcompanion.database.DatabaseManager;
import com.oneblockcompanion.database.PlayerDataRepository;
import com.oneblockcompanion.database.model.PlayerData;
import com.oneblockcompanion.integration.IJAMinecraftAdapter;
import com.oneblockcompanion.utils.StatusDisplayManager;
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

        // 1. 初始化資料庫
        this.dbManager = new DatabaseManager(this);
        try {
            dbManager.connect();
            new DatabaseInitializer(dbManager).initialize();
            this.playerRepo = new PlayerDataRepository(dbManager);
            getLogger().info("SQLite 資料庫已載入。");
        } catch (Exception e) {
            getLogger().severe("無法初始化資料庫: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // 2. 初始化原版整合與 UI
        this.adapter = new IJAMinecraftAdapter(getLogger(), getConfig());
        long refreshTicks = getConfig().getLong("sidebar.refresh-interval-ticks", 2L);
        this.displayManager = new StatusDisplayManager(this, adapter, refreshTicks);
        if (getConfig().getBoolean("sidebar.enabled", true)) {
            displayManager.start();
        }

        // 3. 註冊指令與事件
        var command = getCommand("obc");
        if (command != null) {
            command.setExecutor(new OneBlockCommand(adapter, displayManager));
        }

        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onJoin(PlayerJoinEvent event) {
                // 玩家加入時，非同步建立或更新資料
                UUID uuid = event.getPlayer().getUniqueId();
                long now = System.currentTimeMillis();

                playerRepo.getPlayerData(uuid).thenAccept(opt -> {
                    if (opt.isPresent()) {
                        // 存在，更新 lastLogin
                        playerRepo.savePlayerData(opt.get().withLastLogin(now));
                    } else {
                        // 不存在，建立新資料
                        playerRepo.savePlayerData(new PlayerData(uuid, now, now, 0, now, now));
                    }
                });
            }

            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                if (displayManager != null) displayManager.onPlayerQuit(event.getPlayer());
                // 玩家登出時可在此處加上最後一次儲存
            }
        }, this);

        getLogger().info("OneBlockCompanion (Phase 1) 已啟用。");
    }

    @Override
    public void onDisable() {
        if (displayManager != null) {
            displayManager.cleanupAll();
        }
        if (dbManager != null) {
            // 這裡會阻塞主執行緒最多 10 秒，確保所有未完成的 SQL 任務（如玩家登出存檔）全部落地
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