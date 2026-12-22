// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

final class LatencyPolicy {
    enum Mode {
        QUANTIZED,
        RANDOMIZED,
        CONSTANT
    }

    private static final int[] THRESHOLDS = {150, 300, 600, 1000};
    // The last vanilla range is open-ended. Only random samples need an upper bound.
    private static final int RANDOM_UPPER_BOUND_EXCLUSIVE = 2000;

    private final Mode mode;
    private final int constantValue;
    private final boolean showExactSelf;

    LatencyPolicy(Mode mode, int constantValue, boolean showExactSelf) {
        this.mode = mode;
        this.constantValue = constantValue;
        this.showExactSelf = showExactSelf;
    }

    int visibleLatency(UUID viewerId, UUID playerId, int measuredMs) {
        if (showExactSelf && viewerId != null && viewerId.equals(playerId)) return measuredMs;
        if (mode == Mode.CONSTANT) return constantValue;
        if (measuredMs < 0) return -1;

        int lower = 0;
        for (int upper : THRESHOLDS) {
            if (measuredMs < upper) return mapRange(lower, upper);
            lower = upper;
        }
        return mapRange(lower, RANDOM_UPPER_BOUND_EXCLUSIVE);
    }

    private int mapRange(int lower, int upper) {
        if (mode == Mode.QUANTIZED) return lower;
        return ThreadLocalRandom.current().nextInt(lower, upper);
    }

    @Override
    public String toString() {
        String detail = "show-exact-self=" + showExactSelf;
        if (mode == Mode.CONSTANT) detail += ", constant-value=" + constantValue;
        return mode + " (" + detail + ")";
    }
}
