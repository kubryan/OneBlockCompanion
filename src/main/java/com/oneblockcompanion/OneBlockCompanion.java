package com.oneblockcompanion;

import com.oneblockcompanion.commands.OneBlockCommand;
import com.oneblockcompanion.integration.IJAMinecraftAdapter;
import com.oneblockcompanion.utils.StatusDisplayManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class OneBlockCompanion extends JavaPlugin implements Listener {

    private IJAMinecraftAdapter adapter;
    private StatusDisplayManager displayManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();

        this.adapter = new IJAMinecraftAdapter(getLogger(), getConfig());

        // 從 config 讀取刷新頻率（預設 20 ticks = 1 秒）
        long refreshTicks = getConfig().getLong("sidebar.refresh-interval-ticks", 20L);
        this.displayManager = new StatusDisplayManager(this, adapter, refreshTicks);

        // 啟動側邊欄定時更新（如果 config 有啟用）
        if (getConfig().getBoolean("sidebar.enabled", true)) {
            displayManager.start();
        }

        var command = getCommand("obc");
        if (command != null) {
            command.setExecutor(new OneBlockCommand(adapter, displayManager));
        } else {
            getLogger().severe("無法註冊 /obc 指令，請檢查 plugin.yml。");
        }

        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("OneBlockCompanion (Phase 1) 已啟用。");
    }

    @Override
    public void onDisable() {
        // 插件卸載時，還原所有線上玩家的計分板
        if (displayManager != null) {
            displayManager.cleanupAll();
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