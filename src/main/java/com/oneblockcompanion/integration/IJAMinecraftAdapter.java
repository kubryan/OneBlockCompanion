package com.oneblockcompanion.integration;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Score;

import java.util.Set;
import java.util.logging.Logger;

public final class IJAMinecraftAdapter {

    private final Logger logger;
    private final FileConfiguration config;

    // 快取僅儲存全域模板（playerMined = -1）
    private OneBlockStatus cachedTemplate;
    private long cacheTimestamp;
    private final long cacheTtlMs;

    public IJAMinecraftAdapter(Logger logger, FileConfiguration config) {
        this.logger = logger;
        this.config = config;
        this.cacheTtlMs = config.getLong("cache-ttl-ms", 2000L);
    }

    public OneBlockStatus getStatus(Player player) {
        long now = System.currentTimeMillis();

        if (cachedTemplate != null && (now - cacheTimestamp) < cacheTtlMs) {
            // 快取命中：基於模板即時注入當前玩家的個人挖掘數
            return withPlayerData(cachedTemplate, player);
        }

        // 快取未命中：重新讀取全域資料，並建立不含個人資料的模板
        OneBlockStatus full = readStatus(player);
        OneBlockStatus template = copyWithoutPlayerData(full);

        cachedTemplate = template;
        cacheTimestamp = now;

        return full;
    }

    public OneBlockStatus refresh(Player player) {
        OneBlockStatus full = readStatus(player);
        cachedTemplate = copyWithoutPlayerData(full);
        cacheTimestamp = System.currentTimeMillis();
        return full;
    }

    /**
     * 基於快取模板，即時補上指定玩家的個人挖掘數。
     */
    private OneBlockStatus withPlayerData(OneBlockStatus template, Player player) {
        if (template == null || !template.isMarkerFound() || player == null) {
            return template;
        }

        String userMinedObj = config.getString("scoreboard.user-mined-objective", "ija-a4-usermined");
        Integer mined = ScoreboardReader.getEntityScore(player, userMinedObj);
        if (mined == null) {
            mined = ScoreboardReader.getScore(userMinedObj, player.getName());
            if (mined < 0) mined = null;
        }

        return OneBlockStatus.builder()
                .markerFound(true)
                .worldName(template.getWorldName())
                .x(template.getX())
                .y(template.getY())
                .z(template.getZ())
                .counter(template.getCounter())
                .allMined(template.getAllMined())
                .playerMined(mined != null ? mined : -1)
                .phase(template.getPhase())
                .upgrading(template.isUpgrading())
                .upgradeSecondsLeft(template.getUpgradeSecondsLeft())
                .error(template.getError())
                .build();
    }

    /**
     * 複製狀態但將個人挖掘數設為 -1（用於快取模板）。
     */
    private OneBlockStatus copyWithoutPlayerData(OneBlockStatus status) {
        if (status == null || !status.isMarkerFound()) return status;

        return OneBlockStatus.builder()
                .markerFound(true)
                .worldName(status.getWorldName())
                .x(status.getX())
                .y(status.getY())
                .z(status.getZ())
                .counter(status.getCounter())
                .allMined(status.getAllMined())
                .playerMined(-1)
                .phase(status.getPhase())
                .upgrading(status.isUpgrading())
                .upgradeSecondsLeft(status.getUpgradeSecondsLeft())
                .error(status.getError())
                .build();
    }

    private OneBlockStatus readStatus(Player player) {
        try {
            return doReadStatus(player);
        } catch (Exception e) {
            logger.warning("[OneBlockCompanion] 讀取狀態時發生例外: " + e.getMessage());
            return OneBlockStatus.markerNotFound("讀取狀態時發生例外，請檢查伺服器日誌。");
        }
    }

    private OneBlockStatus doReadStatus(Player player) {
        String markerTag = config.getString("marker.tag", "ija-a4-block");
        Marker marker = findMarker(markerTag);

        if (marker == null) {
            return OneBlockStatus.markerNotFound(
                    "找不到 OneBlock 核心 Marker（標籤: " + markerTag + "）。"
            );
        }

        // 透過 Entity 物件直接讀取 Marker 的分數（不猜測字串條目）
        String counterObj = config.getString("scoreboard.counter-objective", "ija-a4-counter");
        String allMinedObj = config.getString("scoreboard.all-mined-objective", "ija-a4-allmined");
        String upgradeSecObj = config.getString("scoreboard.upgrade-seconds-objective", "ija-a4-upgrade-seconds-left");
        String userMinedObj = config.getString("scoreboard.user-mined-objective", "ija-a4-usermined");

        Integer counter = ScoreboardReader.getEntityScore(marker, counterObj);
        Integer allMined = ScoreboardReader.getEntityScore(marker, allMinedObj);
        Integer upgradeSec = ScoreboardReader.getEntityScore(marker, upgradeSecObj);

        // 診斷：若任一讀取失敗，輸出 Marker 的所有分數與標籤到日誌
        if (counter == null || allMined == null || upgradeSec == null) {
            logDiagnostics(marker, counterObj, allMinedObj, upgradeSecObj);
        }

        int safeCounter = counter != null ? counter : -1;
        int safeAllMined = allMined != null ? allMined : -1;
        int safeUpgradeSec = upgradeSec != null ? upgradeSec : 0;

        OneBlockStatus.Phase phase = PhaseReader.resolve(safeCounter, safeUpgradeSec);
        boolean upgrading = phase == OneBlockStatus.Phase.UPGRADING;

        int playerMined = -1;
        if (player != null) {
            Integer mined = ScoreboardReader.getEntityScore(player, userMinedObj);
            if (mined == null) {
                int stringScore = ScoreboardReader.getScore(userMinedObj, player.getName());
                if (stringScore >= 0) mined = stringScore;
            }
            if (mined != null) playerMined = mined;
        }

        var loc = marker.getLocation();
        String errorMsg = null;
        if (counter == null || allMined == null || upgradeSec == null) {
            errorMsg = "部分計分板數據讀取失敗（詳見伺服器日誌的診斷資訊）。";
        }

        return OneBlockStatus.builder()
                .markerFound(true)
                .worldName(loc.getWorld() != null ? loc.getWorld().getName() : "?")
                .x(loc.getX()).y(loc.getY()).z(loc.getZ())
                .counter(counter != null ? counter : -1)
                .allMined(allMined != null ? allMined : -1)
                .playerMined(playerMined)
                .phase(phase)
                .upgrading(upgrading)
                .upgradeSecondsLeft(safeUpgradeSec)
                .error(errorMsg)
                .build();
    }

    /**
     * 輸出 Marker 的 UUID、標籤、以及它在計分板上的所有分數，協助確認實際對應關係。
     */
    private void logDiagnostics(Marker marker, String... objectiveNames) {
        logger.warning("=== OneBlock Marker 計分板診斷 ===");
        logger.warning("Marker UUID: " + marker.getUniqueId());
        logger.warning("Marker 標籤: " + marker.getScoreboardTags());

        Set<Score> scores = ScoreboardReader.getAllScoresForEntity(marker);
        if (scores.isEmpty()) {
            logger.warning("此 Marker 在計分板上沒有任何分數紀錄。");
        } else {
            for (Score s : scores) {
                logger.warning(String.format("  Objective: %s -> 分數: %d",
                        s.getObjective().getName(), s.getScore()));
            }
        }

        for (String objName : objectiveNames) {
            if (ScoreboardReader.hasObjective(objName)) {
                logger.warning("目標 objective 存在: " + objName);
            } else {
                logger.warning("目標 objective 不存在: " + objName);
            }
        }
        logger.warning("=== 診斷結束 ===");
    }

    private Marker findMarker(String tag) {
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!(entity instanceof Marker marker)) continue;
                if (marker.getScoreboardTags().contains(tag)) {
                    return marker;
                }
            }
        }
        return null;
    }
}