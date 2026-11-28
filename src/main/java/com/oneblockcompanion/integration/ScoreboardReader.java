package com.oneblockcompanion.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.Collections;
import java.util.Set;

/**
 * 安全讀取計分板分數的工具。
 * 實體分數透過 Entity 物件直接讀取，不依賴猜測字串條目名稱。
 */
public final class ScoreboardReader {

    private ScoreboardReader() {}

    public static Scoreboard getMainScoreboard() {
        return Bukkit.getScoreboardManager().getMainScoreboard();
    }

    /**
     * 讀取指定 Entity 在特定 objective 下的分數。
     *
     * @param entity        目標實體（如 Marker）
     * @param objectiveName objective 名稱
     * @return 分數；若 objective 不存在、或該實體在此 objective 下沒有分數，回傳 null
     */
    public static Integer getEntityScore(Entity entity, String objectiveName) {
        if (entity == null || objectiveName == null) return null;

        Scoreboard board = getMainScoreboard();
        if (board == null) return null;

        Objective objective = board.getObjective(objectiveName);
        if (objective == null) return null;

        // 使用 getScoresFor(Entity) 精確取得該實體的所有分數
        for (Score score : board.getScoresFor(entity)) {
            if (score.getObjective().getName().equals(objectiveName)) {
                return score.getScore();
            }
        }
        return null; // 實體在此 objective 下確實沒有分數
    }

    /**
     * 取得指定 Entity 在整個計分板上的所有分數，供診斷使用。
     */
    public static Set<Score> getAllScoresForEntity(Entity entity) {
        if (entity == null) return Collections.emptySet();
        Scoreboard board = getMainScoreboard();
        if (board == null) return Collections.emptySet();
        return board.getScoresFor(entity);
    }

    /**
     * 讀取指定 objective 下特定字串條目的分數（僅供玩家名稱等已知字串使用）。
     */
    public static int getScore(String objectiveName, String entry) {
        if (objectiveName == null || entry == null) return -1;

        Scoreboard board = getMainScoreboard();
        if (board == null) return -1;

        Objective objective = board.getObjective(objectiveName);
        if (objective == null) return -1;

        if (!board.getEntries().contains(entry)) {
            return -1;
        }

        return objective.getScore(entry).getScore();
    }

    public static boolean hasObjective(String objectiveName) {
        if (objectiveName == null) return false;
        Scoreboard board = getMainScoreboard();
        return board != null && board.getObjective(objectiveName) != null;
    }
}