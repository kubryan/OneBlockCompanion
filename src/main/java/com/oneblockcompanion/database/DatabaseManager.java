package com.oneblockcompanion.database;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.*;
import java.util.function.Supplier;
import java.util.logging.Level;

public class DatabaseManager {

    public enum State { STARTING, RUNNING, SHUTTING_DOWN, CLOSED }

    private final JavaPlugin plugin;
    private final String jdbcUrl;
    private final ExecutorService executor;
    private final Object stateLock = new Object();

    private volatile State state = State.STARTING;
    private Connection connection;

    public DatabaseManager(JavaPlugin plugin) {
        this.plugin = plugin;
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) dataFolder.mkdirs();
        File dbFile = new File(dataFolder, "data.db");
        this.jdbcUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath() + "?busy_timeout=5000";

        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "OBC-Database-Worker");
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * 初始化完成後呼叫，將狀態轉為 RUNNING。
     */
    public void setRunning() {
        synchronized (stateLock) {
            if (state == State.STARTING) {
                state = State.RUNNING;
            }
        }
    }

    /**
     * 非同步執行 SQL 任務，回傳 CompletableFuture 供呼叫端追蹤。
     */
    public <T> CompletableFuture<T> submitTask(Supplier<T> task) {
        CompletableFuture<T> future = new CompletableFuture<>();
        synchronized (stateLock) {
            if (state != State.STARTING && state != State.RUNNING) {
                future.completeExceptionally(new IllegalStateException("資料庫目前狀態不允許寫入: " + state));
                return future;
            }
            try {
                executor.execute(() -> {
                    try {
                        T result = task.get();
                        future.complete(result);
                    } catch (Throwable t) {
                        plugin.getLogger().log(Level.SEVERE, "資料庫任務執行失敗", t);
                        future.completeExceptionally(t);
                    }
                });
            } catch (RejectedExecutionException e) {
                future.completeExceptionally(e);
            }
        }
        return future;
    }

    /**
     * 取得連線（只應在工作執行緒中呼叫）。
     */
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(jdbcUrl);
            try (var stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL;");
                stmt.execute("PRAGMA synchronous=NORMAL;");
            }
        }
        return connection;
    }

    /**
     * 安全關閉流程。
     */
    public void shutdown() {
        synchronized (stateLock) {
            if (state == State.SHUTTING_DOWN || state == State.CLOSED) return;
            state = State.SHUTTING_DOWN;
            executor.shutdown(); // 拒絕新任務，已排隊的繼續執行
        }

        plugin.getLogger().info("正在等待資料庫任務完成...");
        boolean terminated = false;
        try {
            terminated = executor.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            plugin.getLogger().warning("等待資料庫關閉時被中斷，為了防止資料損壞，不關閉資料庫連線。");
            Thread.currentThread().interrupt();
        }

        if (!terminated) {
            plugin.getLogger().severe("資料庫任務超時未完成！為了防止資料損壞，不強制關閉資料庫連線。");
            synchronized (stateLock) {
                state = State.CLOSED; // 拒絕未來任何操作，但保留 Connection 讓背景執行緒跑完
            }
            return; // 直接返回，不關閉 Connection
        }

        synchronized (stateLock) {
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                    plugin.getLogger().info("資料庫連線已安全關閉。");
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "關閉資料庫連線失敗", e);
            } finally {
                state = State.CLOSED;
                connection = null;
            }
        }
    }
}