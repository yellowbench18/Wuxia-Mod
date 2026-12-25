package com.example.cultivation;

public final class MinorStageHelper {
    public static final int MIN_STAGE = 1;
    public static final int MAX_STAGE = 9;

    private MinorStageHelper() {
    }

    public static int clampStage(int stage) {
        return Math.max(MIN_STAGE, Math.min(MAX_STAGE, stage));
    }

    public static int totalSubStages(int realmOrdinal, int minorStage) {
        return Math.max(0, realmOrdinal) * MAX_STAGE + (clampStage(minorStage) - 1);
    }

    public static boolean canBreakthrough(int minorStage, double qi, double maxQi) {
        return clampStage(minorStage) >= MAX_STAGE && qi >= maxQi;
    }
}
