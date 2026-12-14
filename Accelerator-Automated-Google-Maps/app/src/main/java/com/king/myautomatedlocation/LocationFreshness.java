package com.king.myautomatedlocation;

public final class LocationFreshness {
    public static final long STALE_AFTER_SECONDS = 120L;

    private LocationFreshness() {
    }

    public static long ageSeconds(long nowMillis, long fixTimeMillis) {
        return Math.max(0L, nowMillis - fixTimeMillis) / 1000L;
    }

    public static boolean isStale(long ageSeconds) {
        return ageSeconds >= STALE_AFTER_SECONDS;
    }
}
