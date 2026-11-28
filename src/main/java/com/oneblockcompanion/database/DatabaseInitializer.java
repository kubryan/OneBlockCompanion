package com.oneblockcompanion.database;

import java.util.concurrent.CompletableFuture;

public class DatabaseInitializer {

    private final DatabaseManager dbManager;

    public DatabaseInitializer(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * 非同步初始化資料庫結構。
     */
    public CompletableFuture<Void> initializeAsync() {
        return dbManager.submitTask(() -> {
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
            try (var conn = dbManager.getConnection();
                 var stmt = conn.prepareStatement(sql)) {
                stmt.execute();
                dbManager.setRunning(); // 初始化成功，標記為 RUNNING
                return null;
            } catch (java.sql.SQLException e) {
                throw new RuntimeException("初始化資料表失敗", e);
            }
        });
    }
}