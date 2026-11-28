package com.oneblockcompanion.commands;

import com.oneblockcompanion.integration.IJAMinecraftAdapter;
import com.oneblockcompanion.integration.OneBlockStatus;
import com.oneblockcompanion.utils.MessageUtil;
import com.oneblockcompanion.utils.StatusDisplayManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class OneBlockCommand implements CommandExecutor {

    private final IJAMinecraftAdapter adapter;
    private final StatusDisplayManager displayManager;

    public OneBlockCommand(IJAMinecraftAdapter adapter, StatusDisplayManager displayManager) {
        this.adapter = adapter;
        this.displayManager = displayManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.error("此指令僅供玩家使用。"));
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(MessageUtil.info("用法: /obc <status|toggle>"));
            return true;
        }

        if (args[0].equalsIgnoreCase("status")) {
            if (!player.hasPermission("obc.status")) {
                player.sendMessage(MessageUtil.error("你沒有權限使用此指令。"));
                return true;
            }
            showStatus(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("toggle")) {
            boolean nowVisible = displayManager.toggle(player);
            if (nowVisible) {
                player.sendMessage(MessageUtil.info("已開啟側邊欄狀態顯示。"));
            } else {
                player.sendMessage(MessageUtil.info("已關閉側邊欄狀態顯示。"));
            }
            return true;
        }

        player.sendMessage(MessageUtil.error("未知的子指令。用法: /obc <status|toggle>"));
        return true;
    }

    private void showStatus(Player player) {
        // 保持原來的聊天欄詳細輸出邏輯不變
        OneBlockStatus status = adapter.getStatus(player);

        if (!status.isMarkerFound()) {
            player.sendMessage(MessageUtil.error("=== OneBlock 整合錯誤 ==="));
            player.sendMessage(MessageUtil.error(status.getError()));
            player.sendMessage(MessageUtil.error("請聯繫管理員確認原版資料包是否正常運作。"));
            return;
        }

        player.sendMessage(MessageUtil.prefix("=== OneBlock 狀態 ==="));
        player.sendMessage(MessageUtil.value("核心 Marker", "已找到"));
        player.sendMessage(MessageUtil.value("世界", status.getWorldName()));
        player.sendMessage(MessageUtil.value("座標",
                String.format("%.1f, %.1f, %.1f", status.getX(), status.getY(), status.getZ())));
        player.sendMessage(MessageUtil.value("目前 Counter", status.getCounter() >= 0 ? status.getCounter() : "讀取失敗"));
        player.sendMessage(MessageUtil.value("全服挖掘數", status.getAllMined() >= 0 ? status.getAllMined() : "讀取失敗"));
        player.sendMessage(MessageUtil.value("個人挖掘數", status.getPlayerMined() >= 0 ? status.getPlayerMined() : "讀取失敗"));
        player.sendMessage(MessageUtil.value("目前階段", formatPhase(status.getPhase())));
        player.sendMessage(MessageUtil.value("是否正在升級", status.isUpgrading() ? "是" : "否"));

        if (status.isUpgrading()) {
            player.sendMessage(MessageUtil.value("升級剩餘秒數",
                    status.getUpgradeSecondsLeft() > 0 ? status.getUpgradeSecondsLeft() + " 秒" : "計分板未提供"));
        } else {
            player.sendMessage(MessageUtil.value("升級剩餘秒數", "—"));
        }
    }

    private String formatPhase(OneBlockStatus.Phase phase) {
        return switch (phase) {
            case PHASE_00 -> "Phase 00";
            case PHASE_01 -> "Phase 01";
            case PHASE_02 -> "Phase 02";
            case PHASE_03 -> "Phase 03";
            case PHASE_04 -> "Phase 04";
            case PHASE_05 -> "Phase 05";
            case PHASE_06 -> "Phase 06";
            case PHASE_07 -> "Phase 07";
            case PHASE_08 -> "Phase 08";
            case PHASE_09 -> "Phase 09";
            case PHASE_10 -> "Phase 10";
            case UPGRADING -> "升級中 (UPGRADING)";
            case AFTER_PHASES -> "After Phases";
            case UNKNOWN -> "未知 (UNKNOWN)";
        };
    }
}