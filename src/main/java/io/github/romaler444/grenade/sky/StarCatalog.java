// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.sky;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Fixed catalog generated once on first use and shared by all worlds. */
public final class StarCatalog {
    private static final long SEED = 0x4752454E414445L;
    public static final int FIELD_COUNT = 6_144;
    public static final int BAND_COUNT = 2_048;

    /** Unit direction, angular radius in radians, linear RGB tint and relative intensity. */
    public record Star(float x, float y, float z, float radius, float red, float green, float blue, float brightness) {
    }

    private enum Tint {
        BLUE(0.64f, 0.78f), WHITE(0.89f, 0.93f), VIOLET(0.75f, 0.65f), PINK(1.0f, 0.76f);

        final float red;
        final float green;

        Tint(float red, float green) {
            this.red = red;
            this.green = green;
        }
    }

    private static final List<Star> STARS = generate();

    private StarCatalog() {
    }

    public static List<Star> stars() {
        return STARS;
    }

    private static List<Star> generate() {
        var random = new Random(SEED);
        var stars = new ArrayList<Star>(FIELD_COUNT + BAND_COUNT);
        for (int i = 0; i < FIELD_COUNT + BAND_COUNT; i++) {
            double angle = 2 * Math.PI * random.nextDouble();
            double a = StrictMath.cos(angle);
            double b = StrictMath.sin(angle);
            boolean inBand = i >= FIELD_COUNT;
            double height = inBand
                    ? NightSky.spineOffset(a, b) + 0.13 * (random.nextDouble() - random.nextDouble())
                    : 2 * random.nextDouble() - 1;
            double ring = StrictMath.sqrt(1 - height * height);
            double x = a * ring;
            double tangent = b * ring;
            double y = inBand ? NightSky.POLE_Z * tangent + NightSky.POLE_Y * height : height;
            double z = inBand ? -NightSky.POLE_Y * tangent + NightSky.POLE_Z * height : tangent;

            double rank = random.nextDouble();
            double rankSquared = rank * rank;
            float radius = (float) (0.00022 + 0.00088 * rankSquared * rankSquared);
            float brightness = (float) (0.06 + 0.94 * rankSquared * rankSquared);
            int tint = random.nextInt(20);
            Tint color = tint < 10 ? Tint.BLUE : tint < 16 ? Tint.WHITE : tint < 19 ? Tint.VIOLET : Tint.PINK;
            stars.add(new Star((float) x, (float) y, (float) z, radius, color.red, color.green, 1.0f, brightness));
        }
        return List.copyOf(stars);
    }
}
