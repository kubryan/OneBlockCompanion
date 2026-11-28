package com.oneblockcompanion.utils;

import com.oneblockcompanion.integration.IJAMinecraftAdapter;
import com.oneblockcompanion.integration.OneBlockStatus;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class StatusDisplayManager {

    private final JavaPlugin plugin;
    private final IJAMinecraftAdapter adapter;
    private final Set<UUID> hiddenPlayers = new HashSet<>();
    private final long refreshIntervalTicks;

    public StatusDisplayManager(JavaPlugin plugin, IJAMinecraftAdapter adapter, long refreshIntervalTicks) {
        this.plugin = plugin;
        this.adapter = adapter;
        this.refreshIntervalTicks = refreshIntervalTicks;
    }

    /**
     * 啟動定時任務，定期更新所有玩家的側邊欄。
     */
    public void start() {
        // 使用 runTaskTimer 每隔指定的 ticks 執行一次（例如 20 ticks = 1 秒）
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (hiddenPlayers.contains(player.getUniqueId())) {
                    continue;
                }
                updateSidebar(player);
            }
        }, 20L, refreshIntervalTicks); // 延遲 1 秒後開始，之後每 X ticks 執行
    }

    /**
     * 切換玩家的側邊欄顯示狀態。
     * @return true 表示現在顯示，false 表示現在隱藏
     */
    public boolean toggle(Player player) {
        UUID uuid = player.getUniqueId();
        if (hiddenPlayers.contains(uuid)) {
            hiddenPlayers.remove(uuid);
            updateSidebar(player);
            return true;
        } else {
            hiddenPlayers.add(uuid);
            // 清除玩家的側邊欄
            player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
            return false;
        }
    }

    /**
     * 玩家退出時清理狀態，避免記憶體洩漏。
     */
    public void onPlayerQuit(Player player) {
        hiddenPlayers.remove(player.getUniqueId());
    }

    private void updateSidebar(Player player) {
        OneBlockStatus status = adapter.getStatus(player);

        // 為玩家建立專屬的計分板，避免污染主計分板
        Scoreboard board = player.getScoreboard();
        Objective objective = board.getObjective("obc_sidebar");

        // 如果玩家當前計分板沒有我們的 objective，則創建一個新的獨立計分板
        if (objective == null) {
            board = Bukkit.getScoreboardManager().getNewScoreboard();
            objective = board.registerNewObjective("obc_sidebar", Criteria.DUMMY,
                    MessageUtil.color("&b&lOneBlock 狀態"));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            player.setScoreboard(board);
        }

        // 清除舊的計分項（為了簡單起見，每次更新重建）
        for (String entry : board.getEntries()) {
            board.resetScores(entry);
        }

        if (!status.isMarkerFound()) {
            objective.getScore(MessageUtil.color("&c整合錯誤")).setScore(1);
            objective.getScore(MessageUtil.color("&7找不到核心 Marker")).setScore(0);
            return;
        }

        // 準備顯示的文本（利用 ChatColor 讓不同行能獨立顯示）
        String phaseStr = formatPhase(status.getPhase());
        String upgradeStr = status.isUpgrading() ? "&e是 &7(" + status.getUpgradeSecondsLeft() + "s)" : "&a否";

        // 注意：分數越高，在側邊欄越上面。我們從下往上設定。
        objective.getScore(MessageUtil.color("&7==================")).setScore(9);
        objective.getScore(MessageUtil.color("&f目前階段: &b" + phaseStr)).setScore(8);
        objective.getScore(MessageUtil.color("&f計數器: &e" + (status.getCounter() >= 0 ? status.getCounter() : "?"))).setScore(7);
        objective.getScore(MessageUtil.color("&f全服挖掘: &e" + (status.getAllMined() >= 0 ? status.getAllMined() : "?"))).setScore(6);
        objective.getScore(MessageUtil.color("&f個人挖掘: &e" + (status.getPlayerMined() >= 0 ? status.getPlayerMined() : "?"))).setScore(5);
        objective.getScore(MessageUtil.color("&f升級中: " + upgradeStr)).setScore(4);

        String coords = String.format("%.0f, %.0f, %.0f", status.getX(), status.getY(), status.getZ());
        objective.getScore(MessageUtil.color("&7座標: " + coords)).setScore(3);
        objective.getScore(MessageUtil.color("&7==================")).setScore(2);
        objective.getScore(MessageUtil.color("&8/obc toggle 隱藏")).setScore(1);
    }

    private String formatPhase(OneBlockStatus.Phase phase) {
        return switch (phase) {
            case PHASE_00, PHASE_01, PHASE_02, PHASE_03, PHASE_04, PHASE_05,
                 PHASE_06, PHASE_07, PHASE_08, PHASE_09, PHASE_10 -> phase.name().replace("PHASE_", "Phase ");
            case UPGRADING -> "升級中";
            case AFTER_PHASES -> "After Phases";
            case UNKNOWN -> "未知";
        };
    }
}