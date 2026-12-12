// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.sky;

/** CPU reference for the night envelope and the galactic band in celestial space. */
public final class NightSky {
    // Galactic pole (0, 3/5, 4/5); the plane basis is +X and (0, 4/5, -3/5).
    public static final double POLE_Y = 0.6;
    public static final double POLE_Z = 0.8;
    public static final double BAND_HALF_WIDTH = 0.18;

    private NightSky() {
    }

    /** Sun angle is in radians, with zero at zenith as in Minecraft 26.3. */
    public static double intensity(double sunAngle, double starBrightness, double rainBrightness) {
        if (!Double.isFinite(sunAngle) || !Double.isFinite(starBrightness) || !Double.isFinite(rainBrightness)) {
            return 0;
        }
        double sunHeight = StrictMath.cos(sunAngle);
        double twilight = smoothstep((0.02 - sunHeight) / 0.26);
        return twilight * clamp01(starBrightness * 2) * clamp01(rainBrightness);
    }

    /** Relative band radiance in [0, 1]. Directions must be normalized in celestial space. */
    public static double bandDensity(double x, double y, double z) {
        double lengthSquared = x * x + y * y + z * z;
        if (!(Math.abs(lengthSquared - 1) <= 1e-5)) {
            return 0;
        }
        double latitude = poleProjection(y, z);
        double tangent = POLE_Z * y - POLE_Y * z;
        double offset = latitude - spineOffset(x, tangent);
        double band = 1 - smoothstep(Math.abs(offset) / BAND_HALF_WIDTH);

        // A broad bright region, a second harmonic and a narrow, offset dust lane.
        double longitudeDetail = 0.65 + 0.20 * x + 0.15 * (x * x - tangent * tangent);
        double dust = 1 - smoothstep(Math.abs(offset - 0.025 + 0.02 * tangent) / 0.035);
        return clamp01(band * longitudeDetail * (1 - 0.40 * dust));
    }

    static double poleProjection(double y, double z) {
        return POLE_Y * y + POLE_Z * z;
    }

    static double spineOffset(double x, double tangent) {
        return 0.08 * x * tangent;
    }

    private static double smoothstep(double value) {
        double t = clamp01(value);
        return t * t * (3 - 2 * t);
    }

    private static double clamp01(double value) {
        return Math.max(0, Math.min(1, value));
    }
}
