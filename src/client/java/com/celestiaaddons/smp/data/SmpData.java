package com.celestiaaddons.smp.data;

import lombok.Getter;
import lombok.Setter;

public class SmpData {

    @Getter @Setter private ScoreboardProcessor.CelestiaStats stats;
    @Getter @Setter private static float coins;
    @Getter @Setter private static String job;
    @Getter @Setter private static int kills;
    @Getter @Setter private static int deaths;
    @Getter @Setter private static String region;

    public static void setupData(ScoreboardProcessor.CelestiaStats stats) {
        setCoins((float) stats.coins());
        setJob(stats.job());
    }

}
