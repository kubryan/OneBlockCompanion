package com.oneblockcompanion.utils;

import com.oneblockcompanion.integration.IJAMinecraftAdapter;
import com.oneblockcompanion.integration.OneBlockStatus;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.*;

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

    public void start() {
        // 初始延遲 1 tick，之後每 X ticks 執行 (預設 2 ticks = 0.1秒)
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (hiddenPlayers.contains(player.getUniqueId())) continue;
                updateSidebar(player);
            }
        }, 1L, refreshIntervalTicks);
    }

    public boolean toggle(Player player) {
        UUID uuid = player.getUniqueId();
        if (hiddenPlayers.contains(uuid)) {
            hiddenPlayers.remove(uuid);
            updateSidebar(player);
            return true;
        } else {
            hiddenPlayers.add(uuid);
            player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
            return false;
        }
    }

    public void onPlayerQuit(Player player) {
        hiddenPlayers.remove(player.getUniqueId());
    }

    private void updateSidebar(Player player) {
        OneBlockStatus status = adapter.getStatus(player);

        Scoreboard board = player.getScoreboard();
        Objective objective = board.getObjective("obc_sidebar");

        // 第一次建立計分板與 Team (防止每 tick 重建導致閃爍)
        if (objective == null) {
            board = Bukkit.getScoreboardManager().getNewScoreboard();
            objective = board.registerNewObjective("obc_sidebar", Criteria.DUMMY,
                    MessageUtil.color("&b&lOneBlock 狀態"));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);

            // 建立 11 行隱形 Entry，並綁定 Team
            for (int i = 0; i <= 10; i++) {
                String entry = "§" + Integer.toHexString(i);
                objective.getScore(entry).setScore(15 - i);
                Team team = board.registerNewTeam("obc_line" + i);
                team.addEntry(entry);
            }
            player.setScoreboard(board);
        }

        if (!status.isMarkerFound()) {
            setLine(board, 0, "&c整合錯誤");
            setLine(board, 1, "&7找不到核心 Marker");
            for (int i = 2; i <= 10; i++) setLine(board, i, "");
            return;
        }

        String phaseStr = formatPhase(status.getPhase());
        String upgradeStr = status.isUpgrading() ? "&e是 &7(" + status.getUpgradeSecondsLeft() + "s)" : "&a否";
        String coords = String.format("%.0f, %.0f, %.0f", status.getX(), status.getY(), status.getZ());

        setLine(board, 0, "&7==================");
        setLine(board, 1, "&f目前階段: &b" + phaseStr);
        setLine(board, 2, "&f計數器: &e" + (status.getCounter() >= 0 ? status.getCounter() : "?"));
        setLine(board, 3, "&f全服挖掘: &e" + (status.getAllMined() >= 0 ? status.getAllMined() : "?"));
        setLine(board, 4, "&f個人挖掘: &e" + (status.getPlayerMined() >= 0 ? status.getPlayerMined() : "?"));
        setLine(board, 5, "&f升級中: " + upgradeStr);
        setLine(board, 6, "&7座標: " + coords);
        setLine(board, 7, "&7==================");
        setLine(board, 8, "&8/obc toggle 隱藏");
        for (int i = 9; i <= 10; i++) setLine(board, i, ""); // 清空多餘行
    }

    private void setLine(Scoreboard board, int lineIndex, String rawText) {
        Team team = board.getTeam("obc_line" + lineIndex);
        if (team != null) {
            String colored = MessageUtil.color(rawText);
            team.prefix(LegacyComponentSerializer.legacySection().deserialize(colored));
        }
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