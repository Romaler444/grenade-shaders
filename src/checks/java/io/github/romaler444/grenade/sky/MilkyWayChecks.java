// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.sky;

public final class MilkyWayChecks {
    public static void main(String[] args) {
        checkCatalog();
        checkBand();
        checkNight();
        System.out.println("Milky Way catalog, band and night transition checks passed.");
    }

    private static void checkCatalog() {
        var stars = StarCatalog.stars();
        require(stars == StarCatalog.stars(), "Catalog must be reused");
        require(stars.size() == StarCatalog.FIELD_COUNT + StarCatalog.BAND_COUNT, "Catalog size");

        int[] fieldBins = new int[8];
        int faint = 0;
        int pink = 0;
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < stars.size(); i++) {
            var star = stars.get(i);
            double lengthSquared = star.x() * star.x() + star.y() * star.y() + star.z() * star.z();
            require(Math.abs(lengthSquared - 1) < 2e-7, "Unit direction");
            require(star.radius() >= 0.00022f && star.radius() <= 0.0011f, "Angular radius");
            require(star.brightness() >= 0.06f && star.brightness() <= 1, "Brightness");
            require(unit(star.red()) && unit(star.green()) && unit(star.blue()), "Linear tint");
            if (i < StarCatalog.FIELD_COUNT) {
                fieldBins[Math.min(7, (int) ((star.y() + 1) * 4))]++;
            } else {
                double offset = NightSky.poleProjection(star.y(), star.z())
                        - NightSky.spineOffset(star.x(), NightSky.POLE_Z * star.y() - NightSky.POLE_Y * star.z());
                require(Math.abs(offset) < NightSky.BAND_HALF_WIDTH, "Galactic population");
            }
            if (star.brightness() < 0.2) {
                faint++;
            }
            if (star.red() == 1) {
                pink++;
            }
            for (float value : new float[] {star.x(), star.y(), star.z(), star.radius(),
                    star.red(), star.green(), star.blue(), star.brightness()}) {
                hash = (hash ^ Integer.toUnsignedLong(Float.floatToIntBits(value))) * 0x100000001b3L;
            }
        }
        int expectedPerBin = StarCatalog.FIELD_COUNT / fieldBins.length;
        for (int count : fieldBins) {
            require(Math.abs(count - expectedPerBin) < 95, "Equal-area histogram");
        }
        require(faint > stars.size() / 2 && faint < stars.size() * 0.7, "Mostly faint stars");
        require(pink > stars.size() * 0.03 && pink < stars.size() * 0.07, "Sparse pink highlights");
        require(hash == 0xccdb7e43158c6948L, "Fixed catalog fingerprint: " + Long.toHexString(hash));
    }

    private static void checkBand() {
        double center = NightSky.bandDensity(1, 0, 0);
        require(center > NightSky.bandDensity(-1, 0, 0), "Longitude-dependent bright region");
        require(NightSky.bandDensity(0, NightSky.POLE_Y, NightSky.POLE_Z) == 0, "Dark pole");
        require(NightSky.bandDensity(0, 0, 0) == 0, "Invalid direction");
        require(NightSky.bandDensity(Double.NaN, 0, 0) == 0, "Non-finite direction");
        require(NightSky.bandDensity(Double.MAX_VALUE, 0, 0) == 0, "Overflowing direction");
        require(densityAtLatitude(-0.02) > densityAtLatitude(0.025), "Dust depression");
        require(densityAtLatitude(NightSky.BAND_HALF_WIDTH + 0.001) == 0, "Band boundary");
        for (int i = -100; i <= 100; i++) {
            require(unit(densityAtLatitude(i / 100.0)), "Bounded band");
        }
    }

    private static double densityAtLatitude(double height) {
        return NightSky.bandDensity(Math.sqrt(1 - height * height),
                NightSky.POLE_Y * height, NightSky.POLE_Z * height);
    }

    private static void checkNight() {
        require(NightSky.intensity(0, 0.5, 1) == 0, "Zenith");
        require(NightSky.intensity(Math.PI, 0.5, 1) == 1, "Deep night");
        require(NightSky.intensity(Math.PI, 0, 1) == 0, "Vanilla suppresses stars");
        require(NightSky.intensity(Math.PI, 0.5, 0) == 0, "Opaque rain");
        require(NightSky.intensity(Math.PI, 0.25, 0.5) == 0.25, "Independent fades");
        require(NightSky.intensity(Math.PI, Double.MAX_VALUE, 9) == 1, "Clamp high values");
        require(NightSky.intensity(Math.PI, -1, 1) == 0, "Clamp low values");
        require(NightSky.intensity(Double.NaN, 0.5, 1) == 0, "Invalid angle");
        require(NightSky.intensity(Math.PI, 0.5, Double.POSITIVE_INFINITY) == 0, "Invalid weather");
        require(unit(NightSky.intensity(Double.MAX_VALUE, 0.5, 1)), "Large finite angle");

        double previous = 0;
        for (int i = 0; i <= 1_000; i++) {
            double angle = Math.PI * i / 1_000;
            double night = NightSky.intensity(angle, 0.5, 1);
            require(unit(night) && night >= previous && night - previous < 0.02, "Smooth dusk");
            require(Math.abs(night - NightSky.intensity(2 * Math.PI - angle, 0.5, 1)) < 1e-12, "Symmetric dawn");
            require(Math.abs(night - NightSky.intensity(angle + 2 * Math.PI, 0.5, 1)) < 1e-12, "Stable cycle");
            previous = night;
        }
    }

    private static boolean unit(double value) {
        return value >= 0 && value <= 1;
    }

    private static void require(boolean valid, String reason) {
        if (!valid) {
            throw new AssertionError(reason);
        }
    }
}
