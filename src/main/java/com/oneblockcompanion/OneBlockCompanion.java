package com.oneblockcompanion;

import com.oneblockcompanion.commands.OneBlockCommand;
import com.oneblockcompanion.integration.IJAMinecraftAdapter;
import org.bukkit.plugin.java.JavaPlugin;

public final class OneBlockCompanion extends JavaPlugin {

    private IJAMinecraftAdapter adapter;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();

        this.adapter = new IJAMinecraftAdapter(getLogger(), getConfig());

        var command = getCommand("obc");
        if (command != null) {
            command.setExecutor(new OneBlockCommand(adapter));
        } else {
            getLogger().severe("無法註冊 /obc 指令，請檢查 plugin.yml。");
        }

        getLogger().info("OneBlockCompanion (Phase 1) 已啟用。");
    }

    @Override
    public void onDisable() {
        getLogger().info("OneBlockCompanion 已停用。");
    }

    public IJAMinecraftAdapter getAdapter() {
        return adapter;
    }
}