package com.oneblockcompanion.integration;

/**
 * 不可變的 OneBlock 狀態快照。
 */
public final class OneBlockStatus {

    public enum Phase {
        PHASE_00, PHASE_01, PHASE_02, PHASE_03, PHASE_04,
        PHASE_05, PHASE_06, PHASE_07, PHASE_08, PHASE_09,
        PHASE_10, UPGRADING, AFTER_PHASES, UNKNOWN
    }

    private final boolean markerFound;
    private final String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final int counter;
    private final int allMined;
    private final int playerMined;
    private final Phase phase;
    private final boolean upgrading;
    private final int upgradeSecondsLeft;
    private final String error;

    private OneBlockStatus(Builder builder) {
        this.markerFound = builder.markerFound;
        this.worldName = builder.worldName;
        this.x = builder.x;
        this.y = builder.y;
        this.z = builder.z;
        this.counter = builder.counter;
        this.allMined = builder.allMined;
        this.playerMined = builder.playerMined;
        this.phase = builder.phase;
        this.upgrading = builder.upgrading;
        this.upgradeSecondsLeft = builder.upgradeSecondsLeft;
        this.error = builder.error;
    }

    public static OneBlockStatus markerNotFound(String error) {
        return new Builder().markerFound(false).error(error).phase(Phase.UNKNOWN).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean isMarkerFound() { return markerFound; }
    public String getWorldName() { return worldName; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public int getCounter() { return counter; }
    public int getAllMined() { return allMined; }
    public int getPlayerMined() { return playerMined; }
    public Phase getPhase() { return phase; }
    public boolean isUpgrading() { return upgrading; }
    public int getUpgradeSecondsLeft() { return upgradeSecondsLeft; }
    public String getError() { return error; }

    public static final class Builder {
        private boolean markerFound = true;
        private String worldName = "?";
        private double x, y, z;
        private int counter = -1;
        private int allMined = -1;
        private int playerMined = -1;
        private Phase phase = Phase.UNKNOWN;
        private boolean upgrading = false;
        private int upgradeSecondsLeft = 0;
        private String error;

        public Builder markerFound(boolean v) { this.markerFound = v; return this; }
        public Builder worldName(String v) { this.worldName = v; return this; }
        public Builder x(double v) { this.x = v; return this; }
        public Builder y(double v) { this.y = v; return this; }
        public Builder z(double v) { this.z = v; return this; }
        public Builder counter(int v) { this.counter = v; return this; }
        public Builder allMined(int v) { this.allMined = v; return this; }
        public Builder playerMined(int v) { this.playerMined = v; return this; }
        public Builder phase(Phase v) { this.phase = v; return this; }
        public Builder upgrading(boolean v) { this.upgrading = v; return this; }
        public Builder upgradeSecondsLeft(int v) { this.upgradeSecondsLeft = v; return this; }
        public Builder error(String v) { this.error = v; return this; }

        public OneBlockStatus build() {
            return new OneBlockStatus(this);
        }
    }
}