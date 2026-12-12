// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.moon;

/** Phase data in Minecraft 26.3 index order, independent of the client. */
public enum LunarPhase {
    FULL_MOON(0, 0, 1),
    WANING_GIBBOUS(1, -diagonal(), diagonal()),
    THIRD_QUARTER(2, -1, 0),
    WANING_CRESCENT(3, -diagonal(), -diagonal()),
    NEW_MOON(4, 0, -1),
    WAXING_CRESCENT(5, diagonal(), -diagonal()),
    FIRST_QUARTER(6, 1, 0),
    WAXING_GIBBOUS(7, diagonal(), diagonal());

    private static final LunarPhase[] BY_INDEX = values();
    public static final long VANILLA_TICKS_PER_PHASE = 24_000;
    public static final long VANILLA_PERIOD_TICKS = 8 * VANILLA_TICKS_PER_PHASE;

    private final int minecraftIndex;
    private final double lightRight;
    private final double lightTowardViewer;

    LunarPhase(int minecraftIndex, double lightRight, double lightTowardViewer) {
        this.minecraftIndex = minecraftIndex;
        this.lightRight = lightRight;
        this.lightTowardViewer = lightTowardViewer;
    }

    private static double diagonal() {
        return Math.sqrt(0.5);
    }

    public int minecraftIndex() {
        return minecraftIndex;
    }

    public double lightRight() {
        return lightRight;
    }

    public double lightTowardViewer() {
        return lightTowardViewer;
    }

    /** Use the resolved SkyRenderState.moonPhase.index() when attached to Minecraft. */
    public static LunarPhase fromMinecraftIndex(int index) {
        if (index < 0 || index >= BY_INDEX.length) {
            throw new IllegalArgumentException("Invalid Minecraft lunar phase index: " + index);
        }
        return BY_INDEX[index];
    }

    /** Deterministic reference for the unmodified timeline, not a live game clock. */
    public static LunarPhase atVanillaTick(long clockTick) {
        long tickInCycle = Math.floorMod(clockTick, VANILLA_PERIOD_TICKS);
        return fromMinecraftIndex((int) (tickInCycle / VANILLA_TICKS_PER_PHASE));
    }

    /** Fraction of a reference spherical disc, not a coverage measurement of the cube. */
    public double referenceLitFraction() {
        return (1 + lightTowardViewer) * 0.5;
    }

    /**
     * Samples the artistic terminator on a unit disc centered on the moon.
     * x increases toward the observer's right, y toward the sky basis's up.
     * Project cube corners inside this disc; the cube supplies the actual silhouette.
     */
    public boolean isLit(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Lunar mask coordinates must be finite.");
        }
        double radiusSquared = x * x + y * y;
        if (radiusSquared > 1) {
            return false;
        }
        if (this == FULL_MOON) {
            return true;
        }
        double front = Math.sqrt(Math.max(0, 1 - radiusSquared));
        return x * lightRight + front * lightTowardViewer > 0;
    }
}
