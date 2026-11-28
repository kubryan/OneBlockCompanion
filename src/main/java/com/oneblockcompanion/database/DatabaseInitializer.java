package com.oneblockcompanion.database;

import java.sql.SQLException;

public class DatabaseInitializer {

    private final DatabaseManager dbManager;

    public DatabaseInitializer(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public void initialize() {
        String sql = """
            CREATE TABLE IF NOT EXISTS player_data (
                uuid TEXT PRIMARY KEY,
                first_join INTEGER NOT NULL,
                last_login INTEGER NOT NULL,
                total_mined INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            );
        """;

        // 初始化在建置階段通常是同步的（或也可以非同步）
        try (var conn = dbManager.getConnection();
             var stmt = conn.prepareStatement(sql)) {
            stmt.execute();
        } catch (SQLException e) {
            throw new RuntimeException("無法建立玩家資料表", e);
        }
    }
}