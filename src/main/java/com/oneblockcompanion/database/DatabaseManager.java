package com.oneblockcompanion.database;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class DatabaseManager {

    private final JavaPlugin plugin;
    private final String jdbcUrl;
    private final ExecutorService executor;
    private Connection connection;
    private volatile boolean isShuttingDown = false;

    public DatabaseManager(JavaPlugin plugin) {
        this.plugin = plugin;
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        File dbFile = new File(dataFolder, "data.db");

        // 使用 WAL 模式與 5000ms 的 busy_timeout 避免鎖定
        this.jdbcUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath() + "?busy_timeout=5000";

        // 單一執行緒池，保證 SQL 嚴格按照 FIFO 順序執行，避免競態
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "OBC-Database-Worker");
            t.setDaemon(true);
            return t;
        });
    }

    public void connect() throws SQLException {
        if (connection != null && !connection.isClosed()) return;
        connection = DriverManager.getConnection(jdbcUrl);

        // 啟用 WAL 模式
        try (var stmt = connection.createStatement()) {
            stmt.execute("PRAGMA journal_mode=WAL;");
            stmt.execute("PRAGMA synchronous=NORMAL;");
        }
    }

    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connect();
        }
        return connection;
    }

    public void executeAsync(Runnable task) {
        if (isShuttingDown) return;
        executor.execute(() -> {
            try {
                task.run();
            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "資料庫非同步任務執行失敗", e);
            }
        });
    }

    public void shutdown() {
        isShuttingDown = true;
        plugin.getLogger().info("正在關閉資料庫執行緒池...");

        executor.shutdown();
        try {
            // 等待背景任務完成，最多等 10 秒
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("資料庫任務超時未完成，強制關閉。");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 安全關閉連線
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("資料庫連線已安全關閉。");
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "關閉資料庫連線時發生錯誤", e);
        }
    }
}