package com.oneblockcompanion.integration;

import org.bukkit.Bukkit;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

/**
 * 安全读取计分板分数的工具。
 * 所有方法在 objective / entry 不存在时返回 -1，避免抛出异常。
 */
public final class ScoreboardReader {

    private ScoreboardReader() {}

    public static Scoreboard getMainScoreboard() {
        return Bukkit.getScoreboardManager().getMainScoreboard();
    }

    public static int getScore(String objectiveName, String entry) {
        if (objectiveName == null || entry == null) return -1;

        Scoreboard board = getMainScoreboard();
        if (board == null) return -1;

        Objective objective = board.getObjective(objectiveName);
        if (objective == null) return -1;

        // 修正：检查条目是否存在，需要使用 Scoreboard 的 getEntries() 方法
        if (!board.getEntries().contains(entry)) {
            return -1;
        }

        return objective.getScore(entry).getScore();
    }

    public static int getSingleScore(String objectiveName) {
        if (objectiveName == null) return -1;

        Scoreboard board = getMainScoreboard();
        if (board == null) return -1;

        Objective objective = board.getObjective(objectiveName);
        if (objective == null) return -1;

        // 如果 objective 只应有单一得分项，但无法直接获取，则返回 -1 表示不可用
        // 此处保持原逻辑，不遍历计分板，以避免误读其他目标的数据
        return -1;
    }

    public static boolean hasObjective(String objectiveName) {
        if (objectiveName == null) return false;
        Scoreboard board = getMainScoreboard();
        return board != null && board.getObjective(objectiveName) != null;
    }
}