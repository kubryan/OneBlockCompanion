package com.oneblockcompanion.integration;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.logging.Logger;

/**
 * IJAMinecraft 原版資料包整合適配器。
 * 只讀取原版資料，不修改 Marker、計分板或任何原版狀態。
 */
public final class IJAMinecraftAdapter {

    private final Logger logger;
    private final FileConfiguration config;

    private OneBlockStatus cachedStatus;
    private long cacheTimestamp;
    private final long cacheTtlMs;

    public IJAMinecraftAdapter(Logger logger, FileConfiguration config) {
        this.logger = logger;
        this.config = config;
        this.cacheTtlMs = config.getLong("cache-ttl-ms", 2000L);
    }

    public OneBlockStatus getStatus(Player player) {
        long now = System.currentTimeMillis();
        if (cachedStatus != null && (now - cacheTimestamp) < cacheTtlMs) {
            return cachedStatus;
        }

        OneBlockStatus status = readStatus(player);
        cachedStatus = status;
        cacheTimestamp = now;
        return status;
    }

    public OneBlockStatus refresh(Player player) {
        OneBlockStatus status = readStatus(player);
        cachedStatus = status;
        cacheTimestamp = System.currentTimeMillis();
        return status;
    }

    private OneBlockStatus readStatus(Player player) {
        try {
            return doReadStatus(player);
        } catch (Exception e) {
            logger.warning("[OneBlockCompanion] 讀取 OneBlock 狀態時發生例外: " + e.getMessage());
            return OneBlockStatus.markerNotFound("讀取狀態時發生例外，請檢查伺服器日誌。");
        }
    }

    private OneBlockStatus doReadStatus(Player player) {
        String markerTag = config.getString("marker.tag", "ija-a4-block");

        Marker marker = findMarker(markerTag);
        if (marker == null) {
            return OneBlockStatus.markerNotFound(
                    "找不到 OneBlock 核心 Marker（標籤: " + markerTag + "）。"
                            + "請確認 IJAMinecraft OneBlock 資料包已載入，且核心區塊已載入。"
            );
        }

        String counterObj = config.getString("scoreboard.counter-objective", "ija-a4-counter");
        String allMinedObj = config.getString("scoreboard.all-mined-objective", "ija-a4-allmined");
        String upgradeSecObj = config.getString("scoreboard.upgrade-seconds-objective", "ija-a4-upgrade-seconds-left");
        String userMinedObj = config.getString("scoreboard.user-mined-objective", "ija-a4-usermined");

        String allMinedEntry = config.getString("scoreboard.all-mined-entry", "all");
        String upgradeSecEntry = config.getString("scoreboard.upgrade-seconds-entry", "seconds");

        int counter = ScoreboardReader.getSingleScore(counterObj);
        if (counter < 0) {
            counter = ScoreboardReader.getScore(counterObj, "counter");
        }

        int allMined = ScoreboardReader.getScore(allMinedObj, allMinedEntry);
        if (allMined < 0) {
            allMined = ScoreboardReader.getSingleScore(allMinedObj);
        }

        int upgradeSecondsLeft = ScoreboardReader.getScore(upgradeSecObj, upgradeSecEntry);
        if (upgradeSecondsLeft < 0) {
            upgradeSecondsLeft = ScoreboardReader.getSingleScore(upgradeSecObj);
        }

        int playerMined = -1;
        if (player != null) {
            playerMined = ScoreboardReader.getScore(userMinedObj, player.getName());
        }

        int safeCounter = Math.max(counter, -1);
        int safeUpgradeSec = Math.max(upgradeSecondsLeft, 0);
        OneBlockStatus.Phase phase = PhaseReader.resolve(safeCounter, safeUpgradeSec);
        boolean upgrading = phase == OneBlockStatus.Phase.UPGRADING;

        var loc = marker.getLocation();
        return OneBlockStatus.builder()
                .markerFound(true)
                .worldName(loc.getWorld() != null ? loc.getWorld().getName() : "?")
                .x(loc.getX())
                .y(loc.getY())
                .z(loc.getZ())
                .counter(counter)
                .allMined(allMined)
                .playerMined(playerMined)
                .phase(phase)
                .upgrading(upgrading)
                .upgradeSecondsLeft(safeUpgradeSec)
                .error(null)
                .build();
    }

    private Marker findMarker(String tag) {
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!(entity instanceof Marker marker)) continue;
                Set<String> tags = marker.getScoreboardTags();
                if (tags.contains(tag)) {
                    return marker;
                }
            }
        }
        return null;
    }
}