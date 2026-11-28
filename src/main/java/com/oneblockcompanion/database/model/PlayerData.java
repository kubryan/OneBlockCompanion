package com.oneblockcompanion.database.model;

import java.util.UUID;

public record PlayerData(
        UUID uuid,
        long firstJoin,
        long lastLogin,
        int totalMined,
        long createdAt,
        long updatedAt
) {
    public PlayerData withLastLogin(long newLastLogin) {
        return new PlayerData(uuid, firstJoin, newLastLogin, totalMined, createdAt, System.currentTimeMillis());
    }
}