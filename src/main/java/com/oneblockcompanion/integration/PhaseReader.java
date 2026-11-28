package com.oneblockcompanion.integration;

import com.oneblockcompanion.integration.OneBlockStatus.Phase;

/**
 * 根據 ija-a4-counter 與 ija-a4-upgrade-seconds-left 判斷目前階段。
 * 不使用區間「猜測」，而是明確定義門檻與升級狀態。
 */
public final class PhaseReader {

    private PhaseReader() {}

    private static final int[] UPGRADE_THRESHOLDS = {
            48, 283, 674, 1151, 1704, 2329, 3075, 3815, 4590, 5368, 6249
    };

    private static final int[][] PHASE_RANGES = {
            {1, 47},
            {49, 282},
            {284, 673},
            {675, 1150},
            {1152, 1703},
            {1705, 2328},
            {2330, 3074},
            {3076, 3814},
            {3816, 4589},
            {4591, 5367},
            {5369, 6248}
    };

    public static Phase resolve(int counter, int upgradeSecondsLeft) {
        if (upgradeSecondsLeft > 0) {
            return Phase.UPGRADING;
        }

        if (counter < 1) {
            return Phase.UNKNOWN;
        }

        if (counter >= 6250) {
            return Phase.AFTER_PHASES;
        }

        for (int threshold : UPGRADE_THRESHOLDS) {
            if (counter == threshold) {
                return Phase.UPGRADING;
            }
        }

        for (int i = 0; i < PHASE_RANGES.length; i++) {
            int min = PHASE_RANGES[i][0];
            int max = PHASE_RANGES[i][1];
            if (counter >= min && counter <= max) {
                return Phase.values()[i];
            }
        }

        return Phase.UNKNOWN;
    }

    public static boolean isUpgrading(int counter, int upgradeSecondsLeft) {
        return resolve(counter, upgradeSecondsLeft) == Phase.UPGRADING;
    }
}