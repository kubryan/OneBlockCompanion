package com.oneblockcompanion.database;

import com.oneblockcompanion.database.model.PlayerData;

import java.sql.ResultSet;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PlayerDataRepository {

    private final DatabaseManager dbManager;

    public PlayerDataRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public CompletableFuture<Optional<PlayerData>> getPlayerData(UUID uuid) {
        return dbManager.submitTask(() -> {
            String sql = "SELECT * FROM player_data WHERE uuid = ?";
            try (var conn = dbManager.getConnection();
                 var stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, uuid.toString());
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(new PlayerData(
                                UUID.fromString(rs.getString("uuid")),
                                rs.getLong("first_join"),
                                rs.getLong("last_login"),
                                rs.getInt("total_mined"),
                                rs.getLong("created_at"),
                                rs.getLong("updated_at")
                        ));
                    }
                    return Optional.empty();
                }
            } catch (java.sql.SQLException e) {
                throw new RuntimeException("讀取玩家資料失敗: " + uuid, e);
            }
        });
    }

    /**
     * 改為回傳 CompletableFuture<Void>。
     */
    public CompletableFuture<Void> savePlayerData(PlayerData data) {
        String sql = """
            INSERT INTO player_data (uuid, first_join, last_login, total_mined, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(uuid) DO UPDATE SET
                last_login = excluded.last_login,
                total_mined = excluded.total_mined,
                updated_at = excluded.updated_at;
        """;

        return dbManager.submitTask(() -> {
            try (var conn = dbManager.getConnection();
                 var stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, data.uuid().toString());
                stmt.setLong(2, data.firstJoin());
                stmt.setLong(3, data.lastLogin());
                stmt.setInt(4, data.totalMined());
                stmt.setLong(5, data.createdAt());
                stmt.setLong(6, data.updatedAt());
                stmt.executeUpdate();
                return null;
            } catch (java.sql.SQLException e) {
                throw new RuntimeException("儲存玩家資料失敗: " + data.uuid(), e);
            }
        });
    }
}