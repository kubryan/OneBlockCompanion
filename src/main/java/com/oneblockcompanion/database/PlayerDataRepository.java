package com.oneblockcompanion.database;

import com.oneblockcompanion.database.model.PlayerData;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PlayerDataRepository {

    private final DatabaseManager dbManager;

    public PlayerDataRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * 非同步取得玩家資料。
     */
    public CompletableFuture<Optional<PlayerData>> getPlayerData(UUID uuid) {
        CompletableFuture<Optional<PlayerData>> future = new CompletableFuture<>();
        dbManager.executeAsync(() -> {
            String sql = "SELECT * FROM player_data WHERE uuid = ?";
            try (var conn = dbManager.getConnection();
                 var stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, uuid.toString());
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        future.complete(Optional.of(new PlayerData(
                                UUID.fromString(rs.getString("uuid")),
                                rs.getLong("first_join"),
                                rs.getLong("last_login"),
                                rs.getInt("total_mined"),
                                rs.getLong("created_at"),
                                rs.getLong("updated_at")
                        )));
                    } else {
                        future.complete(Optional.empty());
                    }
                }
            } catch (SQLException e) {
                future.completeExceptionally(e);
            }
        });
        return future;
    }

    /**
     * 非同步 UPSERT 玩家資料。若不存在則新增，若存在則更新 last_login 與 updated_at。
     */
    public void savePlayerData(PlayerData data) {
        String sql = """
            INSERT INTO player_data (uuid, first_join, last_login, total_mined, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(uuid) DO UPDATE SET
                last_login = excluded.last_login,
                total_mined = excluded.total_mined,
                updated_at = excluded.updated_at;
        """;

        dbManager.executeAsync(() -> {
            try (var conn = dbManager.getConnection();
                 var stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, data.uuid().toString());
                stmt.setLong(2, data.firstJoin());
                stmt.setLong(3, data.lastLogin());
                stmt.setInt(4, data.totalMined());
                stmt.setLong(5, data.createdAt());
                stmt.setLong(6, data.updatedAt());
                stmt.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException("無法儲存玩家資料: " + data.uuid(), e);
            }
        });
    }
}